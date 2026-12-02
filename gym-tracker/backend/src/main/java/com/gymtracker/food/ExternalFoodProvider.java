package com.gymtracker.food;

import org.springframework.data.domain.Pageable;

import java.util.List;
import java.util.Optional;

public interface ExternalFoodProvider {

    String name();

    boolean isEnabled();

    List<ExternalFoodDto> search(String query, Pageable pageable);

    Optional<ExternalFoodDto> findByBarcode(String barcode);
}
