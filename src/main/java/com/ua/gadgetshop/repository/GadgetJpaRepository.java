package com.ua.gadgetshop.repository;

import com.ua.gadgetshop.domain.Gadget;
import java.math.BigDecimal;
import java.util.List;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/** Spring Data JPA: реалізацію генерує фреймворк. */
public interface GadgetJpaRepository extends JpaRepository<Gadget, Long> {

    /** Похідний метод (derived query): фільтр за категорією без урахування регістру. */
    List<Gadget> findByCategoryIgnoreCaseOrderByIdAsc(String category);

    /** Похідний метод з пагінацією. */
    Page<Gadget> findByCategoryIgnoreCase(String category, Pageable pageable);

    /** Нативний запит до SQL-view. */
    @Query(value = """
            SELECT id, name, brand, category, price, discounted_price AS "discountedPrice"
            FROM gadgets_discounted ORDER BY id
            """, nativeQuery = true)
    List<DiscountedRow> findDiscounted();

    /** Виклик збереженої функції PostgreSQL. */
    @Query(value = "SELECT count_gadgets_by_brand(:brand)", nativeQuery = true)
    Integer countByBrandFunction(@Param("brand") String brand);

    /** Проєкція рядка view. */
    interface DiscountedRow {
        Long getId();
        String getName();
        String getBrand();
        String getCategory();
        BigDecimal getPrice();
        BigDecimal getDiscountedPrice();
    }
}
