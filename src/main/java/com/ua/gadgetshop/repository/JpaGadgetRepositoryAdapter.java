package com.ua.gadgetshop.repository;

import com.ua.gadgetshop.domain.DiscountedGadget;
import com.ua.gadgetshop.domain.Gadget;
import java.math.BigDecimal;
import java.util.Collection;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import org.springframework.context.annotation.Primary;
import org.springframework.context.annotation.Profile;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

/**
 * Адаптер: реалізує наш контракт GadgetRepository, делегуючи в Spring Data JPA.
 * Завдяки цьому заміна сховища (пам'ять → PostgreSQL) не зачепила сервіс і контролер.
 */
@Primary
@Profile("!inmemory")
@Repository
public class JpaGadgetRepositoryAdapter implements GadgetRepository {

    private final GadgetJpaRepository jpa;

    public JpaGadgetRepositoryAdapter(GadgetJpaRepository jpa) {
        this.jpa = jpa;
    }

    @Override
    public List<Gadget> findAll() {
        return jpa.findAll(Sort.by("id"));
    }

    @Override
    public List<Gadget> findByCategory(String category) {
        return jpa.findByCategoryIgnoreCaseOrderByIdAsc(category);
    }

    @Override
    public Optional<Gadget> findById(Long id) {
        return jpa.findById(id);
    }

    @Override
    public boolean existsById(Long id) {
        return jpa.existsById(id);
    }

    @Override
    public Gadget save(Gadget gadget) {
        return jpa.save(gadget);
    }

    @Override
    @Transactional
    public boolean deleteById(Long id) {
        if (!jpa.existsById(id)) {
            return false;
        }
        jpa.deleteById(id);
        return true;
    }

    @Override
    public Page<Gadget> findPage(String category, Pageable pageable) {
        return category == null ? jpa.findAll(pageable) : jpa.findByCategoryIgnoreCase(category, pageable);
    }

    @Override
    public List<Gadget> search(String query) {
        return jpa.searchFullText(query);
    }

    @Override
    public Page<Gadget> filter(String brandPart, BigDecimal minPrice, BigDecimal maxPrice, Pageable pageable) {
        String pattern = (brandPart == null || brandPart.isBlank())
                ? null
                : "%" + brandPart.trim().toLowerCase(Locale.ROOT) + "%";
        return jpa.filter(pattern, minPrice, maxPrice, pageable);
    }

    @Override
    public List<Gadget> findAllWithSpecs(Collection<Long> ids) {
        return jpa.findByIdInOrderByIdAsc(ids);
    }

    @Override
    public List<DiscountedGadget> findDiscounted() {
        return jpa.findDiscounted().stream()
                .map(r -> new DiscountedGadget(r.getId(), r.getName(), r.getBrand(), r.getCategory(),
                        r.getPrice(), r.getDiscountedPrice()))
                .toList();
    }

    @Override
    public int countByBrand(String brand) {
        Integer count = jpa.countByBrandFunction(brand);
        return count == null ? 0 : count;
    }
}
