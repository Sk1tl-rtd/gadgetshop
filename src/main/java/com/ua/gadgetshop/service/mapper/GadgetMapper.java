package com.ua.gadgetshop.service.mapper;

import com.ua.gadgetshop.domain.Gadget;
import com.ua.gadgetshop.web.dto.GadgetCardDto;
import com.ua.gadgetshop.web.dto.GadgetDetailDto;
import com.ua.gadgetshop.web.dto.GadgetRequest;
import java.util.List;
import org.springframework.stereotype.Component;

@Component
public class GadgetMapper {

    public GadgetCardDto toCard(Gadget g) {
        return new GadgetCardDto(g.getId(), g.getName(), g.getBrand(), g.getCategory(), g.getPrice());
    }

    public GadgetDetailDto toDetail(Gadget g) {
        return new GadgetDetailDto(g.getId(), g.getName(), g.getBrand(), g.getCategory(), g.getPrice(),
                g.getReleaseYear(), g.getDescription(), List.copyOf(g.getSpecs()));
    }

    /** id тут не встановлюється — його задає сховище. */
    public Gadget toDomain(GadgetRequest r) {
        Gadget g = new Gadget();
        apply(r, g);
        return g;
    }

    /** Переносить поля запиту в наявний об'єкт (для PUT). */
    public void apply(GadgetRequest r, Gadget g) {
        g.setName(r.name());
        g.setBrand(r.brand());
        g.setCategory(r.category());
        g.setPrice(r.price());
        g.setReleaseYear(r.releaseYear());
        g.setDescription(r.description());
        g.setSpecs(r.specs());
    }
}
