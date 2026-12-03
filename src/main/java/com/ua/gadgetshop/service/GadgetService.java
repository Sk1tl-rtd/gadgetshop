package com.ua.gadgetshop.service;

import com.ua.gadgetshop.web.dto.GadgetCardDto;
import com.ua.gadgetshop.web.dto.GadgetDetailDto;
import com.ua.gadgetshop.web.dto.GadgetRequest;
import java.util.List;

public interface GadgetService {
    List<GadgetCardDto> findAll(String category);
    GadgetDetailDto findById(Long id);
    GadgetDetailDto create(GadgetRequest request);
    GadgetDetailDto update(Long id, GadgetRequest request);
    void delete(Long id);
}
