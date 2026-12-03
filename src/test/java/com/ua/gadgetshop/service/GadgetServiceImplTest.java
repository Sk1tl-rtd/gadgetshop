package com.ua.gadgetshop.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.ua.gadgetshop.domain.Gadget;
import com.ua.gadgetshop.exception.GadgetNotFoundException;
import com.ua.gadgetshop.repository.GadgetRepository;
import com.ua.gadgetshop.review.repository.ReviewRepository;
import com.ua.gadgetshop.service.mapper.GadgetMapper;
import com.ua.gadgetshop.web.dto.GadgetDetailDto;
import com.ua.gadgetshop.web.dto.GadgetRequest;
import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** Модульний тест сервісу: репозиторій підмінено mock, маппер — справжній (простий). */
class GadgetServiceImplTest {

    private GadgetRepository repository;
    private ReviewRepository reviews;
    private GadgetServiceImpl service;

    @BeforeEach
    void setUp() {
        repository = mock(GadgetRepository.class);
        reviews = mock(ReviewRepository.class);
        service = new GadgetServiceImpl(repository, new GadgetMapper(), reviews);
    }

    private static Gadget gadget(Long id) {
        return new Gadget(id, "Pixel 8", "Google", "smartphone", new BigDecimal("29999.00"), 2023,
                "Смартфон", List.of("6.2\" OLED"));
    }

    private static GadgetRequest request() {
        return new GadgetRequest("Pixel 8", "Google", "smartphone", new BigDecimal("29999.00"), 2023,
                "Смартфон", List.of("6.2\" OLED"));
    }

    @Test
    void findById_existing_returnsDetail() {
        when(repository.findById(1L)).thenReturn(Optional.of(gadget(1L)));

        GadgetDetailDto dto = service.findById(1L);

        assertThat(dto.id()).isEqualTo(1L);
        assertThat(dto.name()).isEqualTo("Pixel 8");
        assertThat(dto.specs()).containsExactly("6.2\" OLED");
    }

    @Test
    void findById_missing_throwsNotFound() {
        when(repository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.findById(99L))
                .isInstanceOf(GadgetNotFoundException.class)
                .hasMessageContaining("99");
    }

    @Test
    void create_savesAndReturnsAssignedId() {
        when(repository.save(any(Gadget.class))).thenAnswer(inv -> {
            Gadget g = inv.getArgument(0);
            g.setId(10L);
            return g;
        });

        GadgetDetailDto dto = service.create(request());

        assertThat(dto.id()).isEqualTo(10L);
        assertThat(dto.brand()).isEqualTo("Google");
        verify(repository).save(any(Gadget.class));
    }

    @Test
    void update_existing_changesFields() {
        when(repository.findById(1L)).thenReturn(Optional.of(gadget(1L)));
        when(repository.save(any(Gadget.class))).thenAnswer(inv -> inv.getArgument(0));
        GadgetRequest changed = new GadgetRequest("Pixel 8 Pro", "Google", "smartphone",
                new BigDecimal("39999.00"), 2023, "Оновлено", List.of());

        GadgetDetailDto dto = service.update(1L, changed);

        assertThat(dto.name()).isEqualTo("Pixel 8 Pro");
        assertThat(dto.price()).isEqualByComparingTo("39999.00");
    }

    @Test
    void update_missing_throwsAndDoesNotSave() {
        when(repository.findById(5L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.update(5L, request())).isInstanceOf(GadgetNotFoundException.class);
        verify(repository, never()).save(any());
    }

    @Test
    void delete_missing_throwsNotFound() {
        when(repository.deleteById(7L)).thenReturn(false);

        assertThatThrownBy(() -> service.delete(7L)).isInstanceOf(GadgetNotFoundException.class);
        verify(reviews, never()).deleteByGadgetId(any());
    }

    @Test
    void delete_existing_alsoDeletesReviewsInMongo() {
        when(repository.deleteById(3L)).thenReturn(true);

        service.delete(3L);

        verify(reviews).deleteByGadgetId(3L);
    }

    @Test
    void findAll_withCategory_usesFilter() {
        when(repository.findByCategory("audio")).thenReturn(List.of(gadget(3L)));

        assertThat(service.findAll("audio")).hasSize(1);
        verify(repository, never()).findAll();
    }
}
