package com.ua.gadgetshop.repository;

import com.ua.gadgetshop.domain.DiscountedGadget;
import com.ua.gadgetshop.domain.Gadget;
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

    /** Читання SQL-view gadgets_discounted. */
    List<DiscountedGadget> findDiscounted();

    /** Виклик збереженої функції count_gadgets_by_brand. */
    int countByBrand(String brand);
}
