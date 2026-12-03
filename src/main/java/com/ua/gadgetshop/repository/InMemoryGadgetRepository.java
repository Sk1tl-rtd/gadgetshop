package com.ua.gadgetshop.repository;

import com.ua.gadgetshop.domain.DiscountedGadget;
import com.ua.gadgetshop.domain.Gadget;
import java.math.BigDecimal;
import java.util.Arrays;
import java.util.Collection;
import java.util.Locale;
import java.util.Set;
import java.util.stream.Collectors;
import java.math.RoundingMode;
import java.time.Year;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;
import org.springframework.context.annotation.Profile;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Repository;

/** Реалізація з Модуля 1 (у пам'яті). Лишилась, вмикається профілем "inmemory". */
@Repository
@Profile("inmemory")
public class InMemoryGadgetRepository implements GadgetRepository {

    private final Map<Long, Gadget> storage = new ConcurrentHashMap<>();
    private final AtomicLong sequence = new AtomicLong(0);

    @Override
    public List<Gadget> findAll() {
        return storage.values().stream().sorted(Comparator.comparing(Gadget::getId)).toList();
    }

    @Override
    public List<Gadget> findByCategory(String category) {
        return findAll().stream().filter(g -> g.getCategory().equalsIgnoreCase(category)).toList();
    }

    @Override
    public Optional<Gadget> findById(Long id) {
        return Optional.ofNullable(storage.get(id));
    }

    @Override
    public boolean existsById(Long id) {
        return storage.containsKey(id);
    }

    @Override
    public Gadget save(Gadget gadget) {
        if (gadget.getId() == null) {
            gadget.setId(sequence.incrementAndGet());
        }
        storage.put(gadget.getId(), gadget);
        return gadget;
    }

    @Override
    public boolean deleteById(Long id) {
        return storage.remove(id) != null;
    }

    @Override
    public Page<Gadget> findPage(String category, Pageable pageable) {
        List<Gadget> all = category == null ? findAll() : findByCategory(category);
        Comparator<Gadget> cmp = comparator(pageable.getSort());
        if (cmp != null) {
            all = all.stream().sorted(cmp).toList();
        }
        int from = (int) Math.min(pageable.getOffset(), all.size());
        int to = Math.min(from + pageable.getPageSize(), all.size());
        return new PageImpl<>(all.subList(from, to), pageable, all.size());
    }

    /** Спрощений аналог FTS: усі слова запиту мають бути серед слів назви/бренду/категорії/опису. */
    @Override
    public List<Gadget> search(String query) {
        Set<String> wanted = words(query);
        return findAll().stream()
                .filter(g -> !wanted.isEmpty() && words(g.getName() + " " + g.getBrand() + " "
                        + g.getCategory() + " " + g.getDescription()).containsAll(wanted))
                .toList();
    }

    @Override
    public Page<Gadget> filter(String brandPart, BigDecimal minPrice, BigDecimal maxPrice, Pageable pageable) {
        List<Gadget> all = findAll().stream()
                .filter(g -> brandPart == null || brandPart.isBlank()
                        || g.getBrand().toLowerCase(Locale.ROOT).contains(brandPart.trim().toLowerCase(Locale.ROOT)))
                .filter(g -> minPrice == null || g.getPrice().compareTo(minPrice) >= 0)
                .filter(g -> maxPrice == null || g.getPrice().compareTo(maxPrice) <= 0)
                .toList();
        Comparator<Gadget> cmp = comparator(pageable.getSort());
        if (cmp != null) {
            all = all.stream().sorted(cmp).toList();
        }
        int from = (int) Math.min(pageable.getOffset(), all.size());
        int to = Math.min(from + pageable.getPageSize(), all.size());
        return new PageImpl<>(all.subList(from, to), pageable, all.size());
    }

    @Override
    public List<Gadget> findAllWithSpecs(Collection<Long> ids) {
        return findAll().stream().filter(g -> ids.contains(g.getId())).toList();
    }

    private static Set<String> words(String text) {
        return Arrays.stream(String.valueOf(text).toLowerCase(Locale.ROOT).split("[^\\p{L}\\p{N}]+"))
                .filter(w -> !w.isBlank())
                .collect(Collectors.toSet());
    }

    @Override
    public List<DiscountedGadget> findDiscounted() {
        int limit = Year.now().getValue() - 2;
        return findAll().stream()
                .filter(g -> g.getReleaseYear() <= limit)
                .map(g -> new DiscountedGadget(g.getId(), g.getName(), g.getBrand(), g.getCategory(),
                        g.getPrice(), g.getPrice().multiply(new BigDecimal("0.85")).setScale(2, RoundingMode.HALF_UP)))
                .toList();
    }

    @Override
    public int countByBrand(String brand) {
        return (int) storage.values().stream().filter(g -> g.getBrand().equalsIgnoreCase(brand)).count();
    }

    private static Comparator<Gadget> comparator(Sort sort) {
        Comparator<Gadget> result = null;
        for (Sort.Order order : sort) {
            Comparator<Gadget> c = switch (order.getProperty()) {
                case "id" -> Comparator.comparing(Gadget::getId);
                case "name" -> Comparator.comparing(Gadget::getName);
                case "brand" -> Comparator.comparing(Gadget::getBrand);
                case "price" -> Comparator.comparing(Gadget::getPrice);
                case "releaseYear" -> Comparator.comparingInt(Gadget::getReleaseYear);
                default -> null;
            };
            if (c == null) {
                continue;
            }
            if (order.isDescending()) {
                c = c.reversed();
            }
            result = result == null ? c : result.thenComparing(c);
        }
        return result;
    }
}
