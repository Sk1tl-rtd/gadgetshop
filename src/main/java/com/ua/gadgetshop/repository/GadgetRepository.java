package com.ua.gadgetshop.repository;

import com.ua.gadgetshop.domain.DiscountedGadget;
import com.ua.gadgetshop.domain.Gadget;
import java.math.BigDecimal;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

/** Контракт сховища гаджетів. Сервіс залежить лише від цього інтерфейсу (DIP). */
public interface GadgetRepository {
    List<Gadget> findAll();
    List<Gadget> findByCategory(String category);
    Optional<Gadget> findById(Long id);
    boolean existsById(Long id);
    Gadget save(Gadget gadget);
    boolean deleteById(Long id);

    /** Сторінка гаджетів; category == null — без фільтра. */
    Page<Gadget> findPage(String category, Pageable pageable);

    /** Повнотекстовий пошук (tsvector @@ tsquery), найрелевантніші спершу. */
    List<Gadget> search(String query);

    /** Фільтр з опційними параметрами (null — умова не застосовується). */
    Page<Gadget> filter(String brandPart, BigDecimal minPrice, BigDecimal maxPrice, Pageable pageable);

    /** Кілька гаджетів разом із характеристиками — одним запитом (без N+1). */
    List<Gadget> findAllWithSpecs(Collection<Long> ids);

    /** Читання SQL-view gadgets_discounted. */
    List<DiscountedGadget> findDiscounted();

    /** Виклик збереженої функції count_gadgets_by_brand. */
    int countByBrand(String brand);
}
