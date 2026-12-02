package com.gymtracker.food;

import com.gymtracker.nutrition.FoodItem;
import com.gymtracker.nutrition.FoodItemRepository;
import com.gymtracker.nutrition.FoodSourceType;
import com.gymtracker.model.User;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

@Service
public class FoodCatalogService {

    public static final int MAX_PAGE_SIZE = 100;
    private static final List<String> SORTABLE_FIELDS = List.of("name", "createdAt", "updatedAt");

    private final FoodItemRepository foodItemRepository;

    public FoodCatalogService(FoodItemRepository foodItemRepository) {
        this.foodItemRepository = foodItemRepository;
    }

    @Transactional(readOnly = true)
    public Page<FoodDto> list(User user, FoodCatalogFilter filter, Pageable pageable) {
        FoodCatalogFilter effective = filter != null ? filter : FoodCatalogFilter.empty();
        Page<FoodItem> result = foodItemRepository.findAll(specification(user, effective), normalize(pageable));
        return result.map(FoodDtoMapper::toDto);
    }

    @Transactional(readOnly = true)
    public List<FoodItem> listLegacy(User user, String category, String search) {
        Long userId = user != null ? user.getId() : null;
        return foodItemRepository.findAll(specification(user,
                        new FoodCatalogFilter(search, category, null, null, null, true)))
                .stream()
                .filter(food -> food.getOwnerUserId() == null || food.getOwnerUserId().equals(userId))
                .sorted((a, b) -> a.getName().compareToIgnoreCase(b.getName()))
                .toList();
    }

    @Transactional(readOnly = true)
    public FoodDto getById(User user, Long id) {
        FoodItem food = requireAccessibleFood(user, id);
        return FoodDtoMapper.toDto(food);
    }

    @Transactional(readOnly = true)
    public FoodDto findByBarcode(User user, String barcode) {
        String normalized = normalizeBarcode(barcode);
        FoodItem food = foodItemRepository.findByBarcode(normalized)
                .filter(item -> isAccessible(user, item))
                .orElseThrow(() -> new FoodNotFoundException("Food not found for barcode: " + normalized));
        return FoodDtoMapper.toDto(food);
    }

    @Transactional(readOnly = true)
    public List<FoodDto> customFoods(User user) {
        return foodItemRepository.findCustomByOwnerUserId(user.getId())
                .stream()
                .map(FoodDtoMapper::toDto)
                .toList();
    }

    public Optional<FoodItem> findDuplicate(FoodItem candidate) {
        if (candidate.getBarcode() != null && !candidate.getBarcode().isBlank()) {
            Optional<FoodItem> byBarcode = foodItemRepository.findByBarcode(candidate.getBarcode())
                    .filter(existing -> existing.getSourceType() != FoodSourceType.CUSTOM
                            || (candidate.getOwnerUserId() != null
                            && candidate.getOwnerUserId().equals(existing.getOwnerUserId())));
            if (byBarcode.isPresent()) {
                return byBarcode;
            }
        }
        if (candidate.getExternalProvider() != null && candidate.getExternalId() != null) {
            Optional<FoodItem> byExternal = foodItemRepository.findByExternalProviderAndExternalId(
                    candidate.getExternalProvider(), candidate.getExternalId())
                    .filter(existing -> existing.getSourceType() != FoodSourceType.CUSTOM
                            || (candidate.getOwnerUserId() != null
                            && candidate.getOwnerUserId().equals(existing.getOwnerUserId())));
            if (byExternal.isPresent()) {
                return byExternal;
            }
        }
        List<FoodItem> sameNameBrand = foodItemRepository.findByNameAndBrandIgnoreCase(
                candidate.getName(), blankToNull(candidate.getBrand()));
        return sameNameBrand.stream()
                .filter(existing -> existing.getSourceType() != FoodSourceType.CUSTOM
                        || (candidate.getOwnerUserId() != null
                        && candidate.getOwnerUserId().equals(existing.getOwnerUserId())))
                .filter(existing -> referenceUnit(existing).equals(referenceUnit(candidate)))
                .filter(existing -> sameNutrition(existing, candidate))
                .filter(existing -> existing.getId() == null || candidate.getId() == null || !existing.getId().equals(candidate.getId()))
                .findFirst();
    }

    FoodItem requireAccessibleFood(User user, Long id) {
        FoodItem food = foodItemRepository.findById(id)
                .orElseThrow(() -> new FoodNotFoundException("Food not found: " + id));
        if (!isAccessible(user, food)) {
            throw new SecurityException("Unauthorized access to food");
        }
        return food;
    }

    boolean isAccessible(User user, FoodItem food) {
        if (food.getSourceType() != FoodSourceType.CUSTOM) {
            return true;
        }
        return user != null && food.getOwnerUserId() != null && food.getOwnerUserId().equals(user.getId());
    }

    public FoodItemRepository repository() {
        return foodItemRepository;
    }

    private Specification<FoodItem> specification(User user, FoodCatalogFilter filter) {
        return (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            Long userId = user != null ? user.getId() : null;

            Predicate global = root.get("sourceType").in(FoodSourceType.INTERNAL, FoodSourceType.EXTERNAL_IMPORTED);
            if (filter.source() != null) {
                if (filter.source() == FoodSourceType.CUSTOM) {
                    predicates.add(cb.equal(root.get("sourceType"), FoodSourceType.CUSTOM));
                    predicates.add(cb.equal(root.get("ownerUserId"), userId));
                } else {
                    predicates.add(cb.equal(root.get("sourceType"), filter.source()));
                }
            } else if (!filter.includeCustom()) {
                predicates.add(global);
            } else {
                predicates.add(cb.or(global, cb.and(
                        cb.equal(root.get("sourceType"), FoodSourceType.CUSTOM),
                        cb.equal(root.get("ownerUserId"), userId)
                )));
            }

            if (notBlank(filter.search())) {
                String pattern = "%" + filter.search().trim().toLowerCase(Locale.ROOT) + "%";
                predicates.add(cb.or(
                        cb.like(cb.lower(root.get("name")), pattern),
                        cb.like(cb.lower(root.get("brand")), pattern),
                        cb.like(cb.lower(root.get("barcode")), pattern),
                        cb.like(cb.lower(root.get("description")), pattern)
                ));
            }
            if (notBlank(filter.category())) {
                predicates.add(cb.equal(cb.lower(root.get("category")), filter.category().trim().toLowerCase(Locale.ROOT)));
            }
            if (notBlank(filter.brand())) {
                predicates.add(cb.equal(cb.lower(root.get("brand")), filter.brand().trim().toLowerCase(Locale.ROOT)));
            }
            if (notBlank(filter.barcode())) {
                predicates.add(cb.equal(root.get("barcode"), normalizeBarcode(filter.barcode())));
            }
            return cb.and(predicates.toArray(new Predicate[0]));
        };
    }

    private Pageable normalize(Pageable pageable) {
        int pageNumber = Math.max(0, pageable.getPageNumber());
        int pageSize = Math.min(MAX_PAGE_SIZE, Math.max(1, pageable.getPageSize()));
        Sort sort = pageable.getSort();
        List<Sort.Order> orders = new ArrayList<>();
        for (Sort.Order order : sort) {
            if (SORTABLE_FIELDS.contains(order.getProperty())) {
                orders.add(order);
            }
        }
        if (orders.isEmpty()) {
            orders.add(Sort.Order.asc("name"));
        }
        return PageRequest.of(pageNumber, pageSize, Sort.by(orders));
    }

    static String normalizeBarcode(String barcode) {
        return barcode == null ? null : barcode.trim();
    }

    static boolean notBlank(String value) {
        return value != null && !value.isBlank();
    }

    static String blankToNull(String value) {
        return notBlank(value) ? value.trim() : null;
    }

    private static boolean sameNutrition(FoodItem left, FoodItem right) {
        if (left.getNutritionBasis() != right.getNutritionBasis()) return false;
        return sameNullable(left.getKcal(), right.getKcal())
                && sameNullable(left.getProteinG(), right.getProteinG())
                && sameNullable(left.getCarbsG(), right.getCarbsG())
                && sameNullable(left.getFatG(), right.getFatG())
                && sameNullable(left.getFiberG(), right.getFiberG())
                && sameNullable(left.getSugarG(), right.getSugarG())
                && sameNullable(left.getSatFatG(), right.getSatFatG())
                && sameNullable(left.getSodiumMg(), right.getSodiumMg())
                && sameNullable(left.getMagnesiumMg(), right.getMagnesiumMg())
                && sameNullable(left.getPotassiumMg(), right.getPotassiumMg());
    }

    private static boolean sameNullable(Double left, Double right) {
        if (left == null && right == null) return true;
        if (left == null || right == null) return false;
        return Math.abs(left - right) < 0.0001;
    }

    static String referenceUnit(FoodItem food) {
        return food.getReferenceUnit() != null ? food.getReferenceUnit() : "g";
    }
}
