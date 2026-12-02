package com.gymtracker.food;

import com.gymtracker.nutrition.FoodItemRepository;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Optional;

@Service
public class ExternalFoodSearchService {

    private final List<ExternalFoodProvider> providers;
    private final FoodItemRepository foodItemRepository;

    public ExternalFoodSearchService(List<ExternalFoodProvider> providers,
                                     FoodItemRepository foodItemRepository) {
        this.providers = providers;
        this.foodItemRepository = foodItemRepository;
    }

    public List<ExternalFoodDto> search(String providerName, String query, Pageable pageable) {
        ExternalFoodProvider provider = provider(providerName);
        return provider.search(query, pageable).stream()
                .map(this::markAlreadyImported)
                .toList();
    }

    public Optional<ExternalFoodDto> findByBarcode(String providerName, String barcode) {
        ExternalFoodProvider provider = provider(providerName);
        return provider.findByBarcode(barcode).map(this::markAlreadyImported);
    }

    public ExternalFoodProvider provider(String providerName) {
        String name = providerName == null ? OpenFoodFactsProvider.PROVIDER_NAME : providerName.trim();
        return providers.stream()
                .filter(candidate -> candidate.name().equalsIgnoreCase(name))
                .findFirst()
                .orElseThrow(() -> new ExternalFoodProviderException(name, "Unsupported external food provider: " + name));
    }

    private ExternalFoodDto markAlreadyImported(ExternalFoodDto food) {
        boolean alreadyImported = false;
        if (food.barcode() != null && foodItemRepository.findByBarcode(food.barcode()).isPresent()) {
            alreadyImported = true;
        } else if (food.externalProvider() != null && food.externalId() != null
                && foodItemRepository.findByExternalProviderAndExternalId(food.externalProvider(), food.externalId()).isPresent()) {
            alreadyImported = true;
        }
        return food.withAlreadyImported(alreadyImported);
    }
}
