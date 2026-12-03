package com.ua.gadgetshop.service;

import com.ua.gadgetshop.domain.Gadget;
import com.ua.gadgetshop.exception.GadgetNotFoundException;
import com.ua.gadgetshop.repository.GadgetRepository;
import com.ua.gadgetshop.review.repository.ReviewRepository;
import com.ua.gadgetshop.service.mapper.GadgetMapper;
import com.ua.gadgetshop.web.dto.BrandCountDto;
import com.ua.gadgetshop.web.dto.DiscountedGadgetDto;
import com.ua.gadgetshop.web.dto.GadgetCardDto;
import com.ua.gadgetshop.web.dto.GadgetDetailDto;
import com.ua.gadgetshop.web.dto.GadgetRequest;
import com.ua.gadgetshop.web.dto.PageDto;
import java.math.BigDecimal;
import java.util.Collection;
import java.util.List;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;

@Service
public class GadgetServiceImpl implements GadgetService {

    private final GadgetRepository repository;
    private final GadgetMapper mapper;
    private final ReviewRepository reviews;

    public GadgetServiceImpl(GadgetRepository repository, GadgetMapper mapper, ReviewRepository reviews) {
        this.repository = repository;
        this.mapper = mapper;
        this.reviews = reviews;
    }

    @Override
    public List<GadgetCardDto> findAll(String category) {
        List<Gadget> gadgets = (category == null || category.isBlank())
                ? repository.findAll()
                : repository.findByCategory(category);
        return gadgets.stream().map(mapper::toCard).toList();
    }

    @Override
    public GadgetDetailDto findById(Long id) {
        return mapper.toDetail(getOrThrow(id));
    }

    @Override
    public GadgetDetailDto create(GadgetRequest request) {
        return mapper.toDetail(repository.save(mapper.toDomain(request)));
    }

    @Override
    public GadgetDetailDto update(Long id, GadgetRequest request) {
        Gadget gadget = getOrThrow(id);
        mapper.apply(request, gadget);
        return mapper.toDetail(repository.save(gadget));
    }

    @Override
    public void delete(Long id) {
        if (!repository.deleteById(id)) {
            throw new GadgetNotFoundException(id);
        }
        // Зовнішнього ключа між PostgreSQL і MongoDB немає — «каскад» робить застосунок.
        reviews.deleteByGadgetId(id);
    }

    @Override
    public PageDto<GadgetCardDto> findPage(String category, Pageable pageable) {
        String filter = (category == null || category.isBlank()) ? null : category;
        return toPageDto(repository.findPage(filter, pageable));
    }

    private PageDto<GadgetCardDto> toPageDto(Page<Gadget> page) {
        return new PageDto<>(page.getContent().stream().map(mapper::toCard).toList(),
                page.getNumber(), page.getSize(), page.getTotalElements(), page.getTotalPages());
    }

    @Override
    public List<GadgetCardDto> search(String query) {
        return repository.search(query.trim()).stream().map(mapper::toCard).toList();
    }

    @Override
    public PageDto<GadgetCardDto> filter(String brand, BigDecimal minPrice, BigDecimal maxPrice, Pageable pageable) {
        return toPageDto(repository.filter(brand, minPrice, maxPrice, pageable));
    }

    @Override
    public List<GadgetDetailDto> compare(Collection<Long> ids) {
        return repository.findAllWithSpecs(ids).stream().map(mapper::toDetail).toList();
    }

    @Override
    public List<DiscountedGadgetDto> findDiscounted() {
        return repository.findDiscounted().stream()
                .map(d -> new DiscountedGadgetDto(d.id(), d.name(), d.brand(), d.category(),
                        d.price(), d.discountedPrice()))
                .toList();
    }

    @Override
    public BrandCountDto countByBrand(String brand) {
        return new BrandCountDto(brand, repository.countByBrand(brand));
    }

    private Gadget getOrThrow(Long id) {
        return repository.findById(id).orElseThrow(() -> new GadgetNotFoundException(id));
    }
}
