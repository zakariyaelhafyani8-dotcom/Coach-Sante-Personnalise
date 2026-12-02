package com.gymtracker.food;

import com.gymtracker.model.User;
import com.gymtracker.nutrition.FoodSourceType;
import com.gymtracker.service.UserService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/foods")
@Tag(name = "Food Catalog", description = "Catalogue alimentaire interne, externe et personnalisé")
public class FoodController {

    private static final int DEFAULT_PAGE_SIZE = 20;

    private final FoodCatalogService foodCatalogService;
    private final CustomFoodService customFoodService;
    private final ExternalFoodSearchService externalFoodSearchService;
    private final FoodImportService foodImportService;
    private final UserService userService;

    public FoodController(FoodCatalogService foodCatalogService,
                          CustomFoodService customFoodService,
                          ExternalFoodSearchService externalFoodSearchService,
                          FoodImportService foodImportService,
                          UserService userService) {
        this.foodCatalogService = foodCatalogService;
        this.customFoodService = customFoodService;
        this.externalFoodSearchService = externalFoodSearchService;
        this.foodImportService = foodImportService;
        this.userService = userService;
    }

    @GetMapping
    @Operation(summary = "Lister le catalogue interne avec filtres, pagination et tri")
    public Page<FoodDto> list(@AuthenticationPrincipal UserDetails userDetails,
                              @RequestParam(defaultValue = "0") int page,
                              @RequestParam(defaultValue = "20") int size,
                              @RequestParam(required = false) String sort,
                              @RequestParam(required = false) String search,
                              @RequestParam(required = false) String category,
                              @RequestParam(required = false) String brand,
                              @RequestParam(required = false) String barcode,
                              @RequestParam(required = false) FoodSourceType source,
                              @RequestParam(defaultValue = "true") boolean includeCustom) {
        User user = currentUser(userDetails);
        FoodCatalogFilter filter = new FoodCatalogFilter(search, category, brand, barcode, source, includeCustom);
        Pageable pageable = PageRequest.of(Math.max(0, page), boundedSize(size), parseSort(sort));
        return foodCatalogService.list(user, filter, pageable);
    }

    @GetMapping("/search")
    @Operation(summary = "Rechercher dans le catalogue interne")
    public Page<FoodDto> search(@AuthenticationPrincipal UserDetails userDetails,
                                @RequestParam(defaultValue = "0") int page,
                                @RequestParam(defaultValue = "20") int size,
                                @RequestParam(required = false) String sort,
                                @RequestParam(required = false) String search,
                                @RequestParam(required = false) String query,
                                @RequestParam(required = false) String category,
                                @RequestParam(required = false) String brand,
                                @RequestParam(required = false) String barcode,
                                @RequestParam(required = false) FoodSourceType source,
                                @RequestParam(defaultValue = "true") boolean includeCustom) {
        User user = currentUser(userDetails);
        String effectiveSearch = search != null ? search : query;
        FoodCatalogFilter filter = new FoodCatalogFilter(effectiveSearch, category, brand, barcode, source, includeCustom);
        Pageable pageable = PageRequest.of(Math.max(0, page), boundedSize(size), parseSort(sort));
        return foodCatalogService.list(user, filter, pageable);
    }

    @GetMapping("/{id}")
    @Operation(summary = "Détail d'un aliment")
    public FoodDto get(@AuthenticationPrincipal UserDetails userDetails, @PathVariable Long id) {
        return foodCatalogService.getById(currentUser(userDetails), id);
    }

    @GetMapping("/barcode/{barcode}")
    @Operation(summary = "Rechercher un aliment par code-barres")
    public FoodDto barcode(@AuthenticationPrincipal UserDetails userDetails, @PathVariable String barcode) {
        return foodCatalogService.findByBarcode(currentUser(userDetails), barcode);
    }

    @PostMapping("/custom")
    @Operation(summary = "Créer un aliment personnalisé privé")
    public ResponseEntity<FoodDto> createCustom(@AuthenticationPrincipal UserDetails userDetails,
                                                @Valid @RequestBody CustomFoodRequest request) {
        return ResponseEntity.status(201).body(customFoodService.create(currentUser(userDetails), request));
    }

    @GetMapping("/custom")
    @Operation(summary = "Lister mes aliments personnalisés")
    public List<FoodDto> custom(@AuthenticationPrincipal UserDetails userDetails) {
        return customFoodService.list(currentUser(userDetails));
    }

    @PutMapping("/custom/{id}")
    @Operation(summary = "Modifier uniquement mon aliment personnalisé")
    public FoodDto updateCustom(@AuthenticationPrincipal UserDetails userDetails,
                                @PathVariable Long id,
                                @Valid @RequestBody CustomFoodRequest request) {
        return customFoodService.update(currentUser(userDetails), id, request);
    }

    @DeleteMapping("/custom/{id}")
    @Operation(summary = "Supprimer uniquement mon aliment personnalisé")
    public ResponseEntity<Void> deleteCustom(@AuthenticationPrincipal UserDetails userDetails, @PathVariable Long id) {
        customFoodService.delete(currentUser(userDetails), id);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/external/search")
    @Operation(summary = "Rechercher en lecture seule chez un fournisseur externe")
    public List<ExternalFoodDto> externalSearch(@RequestParam(defaultValue = "OPEN_FOOD_FACTS") String provider,
                                                @RequestParam String query,
                                                @RequestParam(defaultValue = "0") int page,
                                                @RequestParam(defaultValue = "20") int size) {
        return externalFoodSearchService.search(provider, query,
                PageRequest.of(Math.max(0, page), boundedSize(size)));
    }

    @GetMapping("/external/barcode/{barcode}")
    @Operation(summary = "Rechercher un aliment externe par code-barres sans l'importer")
    public ExternalFoodDto externalBarcode(@RequestParam(defaultValue = "OPEN_FOOD_FACTS") String provider,
                                           @PathVariable String barcode) {
        return externalFoodSearchService.findByBarcode(provider, barcode)
                .orElseThrow(() -> new FoodNotFoundException("External food not found for barcode: " + barcode));
    }

    @PostMapping("/import")
    @Operation(summary = "Importer explicitement un aliment externe dans le catalogue interne")
    public FoodImportResult importExternal(@AuthenticationPrincipal UserDetails userDetails,
                                           @Valid @RequestBody FoodImportRequest request) {
        return foodImportService.importExternal(currentUser(userDetails), request);
    }

    @PostMapping("/admin/import-ml")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Administrateur : import contrôlé du catalogue FastAPI, preview dry-run par défaut")
    public MlFoodImportReport importMl(@AuthenticationPrincipal UserDetails userDetails,
                                       @Valid @RequestBody MlFoodImportRequest request) {
        return foodImportService.importMlCatalog(currentUser(userDetails), request);
    }

    private int boundedSize(int size) {
        return Math.min(FoodCatalogService.MAX_PAGE_SIZE, Math.max(1, size));
    }

    private Sort parseSort(String sort) {
        if (sort == null || sort.isBlank()) {
            return Sort.by(Sort.Order.asc("name"));
        }
        String[] parts = sort.split(",");
        String field = parts[0].trim();
        if (!List.of("name", "createdAt", "updatedAt").contains(field)) {
            return Sort.by(Sort.Order.asc("name"));
        }
        Sort.Direction direction = parts.length > 1 && "desc".equalsIgnoreCase(parts[1].trim())
                ? Sort.Direction.DESC
                : Sort.Direction.ASC;
        return Sort.by(new Sort.Order(direction, field));
    }

    private User currentUser(UserDetails userDetails) {
        return userService.getUserByEmail(userDetails.getUsername());
    }
}
