package com.ua.gadgetshop.web;

import com.ua.gadgetshop.service.GadgetService;
import com.ua.gadgetshop.web.dto.BrandCountDto;
import com.ua.gadgetshop.web.dto.DiscountedGadgetDto;
import com.ua.gadgetshop.web.dto.GadgetCardDto;
import com.ua.gadgetshop.web.dto.GadgetDetailDto;
import com.ua.gadgetshop.web.dto.GadgetRequest;
import com.ua.gadgetshop.web.dto.PageDto;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/gadgets")
public class GadgetController {

    private final GadgetService gadgetService;

    public GadgetController(GadgetService gadgetService) {
        this.gadgetService = gadgetService;
    }

    @GetMapping
    public List<GadgetCardDto> list(@RequestParam(required = false) String category) {
        return gadgetService.findAll(category);
    }

    /** Пагінований і сортований перелік: ?page=0&size=10&sort=price,desc&category=audio */
    @GetMapping("/page")
    public PageDto<GadgetCardDto> page(@RequestParam(required = false) String category,
                                       @PageableDefault(size = 10, sort = "id", direction = Sort.Direction.ASC)
                                       Pageable pageable) {
        return gadgetService.findPage(category, pageable);
    }

    /** Читання SQL-view gadgets_discounted. */
    @GetMapping("/discounted")
    public List<DiscountedGadgetDto> discounted() {
        return gadgetService.findDiscounted();
    }

    /** Виклик збереженої функції count_gadgets_by_brand. */
    @GetMapping("/brands/{brand}/count")
    public BrandCountDto countByBrand(@PathVariable String brand) {
        return gadgetService.countByBrand(brand);
    }

    @GetMapping("/{id}")
    public GadgetDetailDto getOne(@PathVariable Long id) {
        return gadgetService.findById(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public GadgetDetailDto create(@Valid @RequestBody GadgetRequest request) {
        return gadgetService.create(request);
    }

    @PutMapping("/{id}")
    public GadgetDetailDto update(@PathVariable Long id, @Valid @RequestBody GadgetRequest request) {
        return gadgetService.update(id, request);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id) {
        gadgetService.delete(id);
    }
}
