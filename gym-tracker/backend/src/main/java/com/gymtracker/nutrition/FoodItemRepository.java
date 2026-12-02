package com.gymtracker.nutrition;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface FoodItemRepository extends JpaRepository<FoodItem, Long>, JpaSpecificationExecutor<FoodItem> {
    Optional<FoodItem> findBySlug(String slug);
    List<FoodItem> findByCategoryIgnoreCaseOrderByNameAsc(String category);
    List<FoodItem> findByNameContainingIgnoreCaseOrderByNameAsc(String name);
    Optional<FoodItem> findByBarcode(String barcode);
    Optional<FoodItem> findByExternalProviderAndExternalId(String externalProvider, String externalId);

    @Query("""
            SELECT f FROM FoodItem f
            WHERE LOWER(f.name) = LOWER(:name)
              AND ((:brand IS NULL AND f.brand IS NULL) OR LOWER(f.brand) = LOWER(:brand))
            """)
    List<FoodItem> findByNameAndBrandIgnoreCase(@Param("name") String name, @Param("brand") String brand);

    @Query("""
            SELECT f FROM FoodItem f
            WHERE f.sourceType = com.gymtracker.nutrition.FoodSourceType.CUSTOM
              AND f.ownerUserId = :ownerUserId
              AND LOWER(f.name) = LOWER(:name)
            """)
    Optional<FoodItem> findCustomByOwnerAndNameIgnoreCase(@Param("ownerUserId") Long ownerUserId,
                                                          @Param("name") String name);

    @Query("SELECT f FROM FoodItem f WHERE f.sourceType = com.gymtracker.nutrition.FoodSourceType.CUSTOM AND f.ownerUserId = :ownerUserId ORDER BY f.name ASC")
    List<FoodItem> findCustomByOwnerUserId(@Param("ownerUserId") Long ownerUserId);
}
