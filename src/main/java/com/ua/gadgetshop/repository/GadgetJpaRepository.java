package com.ua.gadgetshop.repository;

import com.ua.gadgetshop.domain.Gadget;
import java.math.BigDecimal;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/** Spring Data JPA: реалізацію генерує фреймворк. */
public interface GadgetJpaRepository extends JpaRepository<Gadget, Long> {

    /** Деталі одного гаджета: specs підвантажуються тим самим запитом (LEFT JOIN). */
    @Override
    @EntityGraph(attributePaths = {"specs"})
    Optional<Gadget> findById(Long id);

    /** Порівняння кількох гаджетів: усі specs одним запитом замість 1 + N. */
    @EntityGraph(attributePaths = {"specs"})
    List<Gadget> findByIdInOrderByIdAsc(Collection<Long> ids);

    /**
     * Повнотекстовий пошук. Нативний SQL, бо в JPQL немає операторів FTS.
     * plainto_tsquery перетворює текст користувача на tsquery (слова через «І»),
     * @@ — збіг документа із запитом, ts_rank — релевантність (з урахуванням ваг A/B/C).
     */
    @Query(value = """
            SELECT g.id, g.name, g.brand, g.category, g.price, g.release_year, g.description
            FROM gadgets g
            WHERE g.search_vector @@ plainto_tsquery('simple', :q)
            ORDER BY ts_rank(g.search_vector, plainto_tsquery('simple', :q)) DESC, g.id
            """, nativeQuery = true)
    List<Gadget> searchFullText(@Param("q") String q);

    /**
     * Фільтр через @Query (JPQL) з опційними параметрами: null — умову пропущено.
     * Шаблон LIKE будує адаптер; CAST(... AS string) потрібен, щоб Postgres знав тип null-параметра.
     */
    @Query("""
            SELECT g FROM Gadget g
            WHERE (CAST(:brandPattern AS string) IS NULL OR LOWER(g.brand) LIKE CAST(:brandPattern AS string))
              AND (:minPrice IS NULL OR g.price >= :minPrice)
              AND (:maxPrice IS NULL OR g.price <= :maxPrice)
            """)
    Page<Gadget> filter(@Param("brandPattern") String brandPattern,
                        @Param("minPrice") BigDecimal minPrice,
                        @Param("maxPrice") BigDecimal maxPrice,
                        Pageable pageable);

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
