package com.ua.gadgetshop.service;

import com.ua.gadgetshop.domain.Gadget;
import com.ua.gadgetshop.exception.GadgetNotFoundException;
import com.ua.gadgetshop.repository.GadgetRepository;
import com.ua.gadgetshop.service.mapper.GadgetMapper;
import com.ua.gadgetshop.web.dto.GadgetCardDto;
import com.ua.gadgetshop.web.dto.GadgetDetailDto;
import com.ua.gadgetshop.web.dto.GadgetRequest;
import java.util.List;
import org.springframework.stereotype.Service;

@Service
public class GadgetServiceImpl implements GadgetService {

    private final GadgetRepository repository;
    private final GadgetMapper mapper;

    public GadgetServiceImpl(GadgetRepository repository, GadgetMapper mapper) {
        this.repository = repository;
        this.mapper = mapper;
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
    }

    private Gadget getOrThrow(Long id) {
        return repository.findById(id).orElseThrow(() -> new GadgetNotFoundException(id));
    }
}
