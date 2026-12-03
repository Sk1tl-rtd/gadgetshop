package com.ua.gadgetshop.service;

import com.ua.gadgetshop.web.dto.BrandCountDto;
import com.ua.gadgetshop.web.dto.DiscountedGadgetDto;
import com.ua.gadgetshop.web.dto.GadgetCardDto;
import com.ua.gadgetshop.web.dto.GadgetDetailDto;
import com.ua.gadgetshop.web.dto.GadgetRequest;
import com.ua.gadgetshop.web.dto.PageDto;
import java.math.BigDecimal;
import java.util.Collection;
import java.util.List;
import org.springframework.data.domain.Pageable;

public interface GadgetService {
    List<GadgetCardDto> findAll(String category);
    GadgetDetailDto findById(Long id);
    GadgetDetailDto create(GadgetRequest request);
    GadgetDetailDto update(Long id, GadgetRequest request);
    void delete(Long id);
    PageDto<GadgetCardDto> findPage(String category, Pageable pageable);
    List<GadgetCardDto> search(String query);
    PageDto<GadgetCardDto> filter(String brand, BigDecimal minPrice, BigDecimal maxPrice, Pageable pageable);
    List<GadgetDetailDto> compare(Collection<Long> ids);
    List<DiscountedGadgetDto> findDiscounted();
    BrandCountDto countByBrand(String brand);
}
