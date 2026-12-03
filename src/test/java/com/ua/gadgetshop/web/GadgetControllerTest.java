package com.ua.gadgetshop.web;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.ua.gadgetshop.exception.GadgetNotFoundException;
import com.ua.gadgetshop.service.GadgetService;
import com.ua.gadgetshop.web.dto.GadgetCardDto;
import com.ua.gadgetshop.web.dto.GadgetDetailDto;
import java.math.BigDecimal;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

/** Тест веб-шару: сервіс підмінено mock-біном, GlobalExceptionHandler бере участь. */
@WebMvcTest(GadgetController.class)
class GadgetControllerTest {

    private static final String VALID_JSON = """
            {"name":"Pixel 8","brand":"Google","category":"smartphone","price":29999.00,
             "releaseYear":2023,"description":"Смартфон","specs":["6.2\\" OLED"]}
            """;

    @Autowired
    MockMvc mvc;

    @MockitoBean
    GadgetService service;

    private static GadgetDetailDto detail(Long id) {
        return new GadgetDetailDto(id, "Pixel 8", "Google", "smartphone", new BigDecimal("29999.00"),
                2023, "Смартфон", List.of("6.2\" OLED"));
    }

    @Test
    void list_returns200() throws Exception {
        when(service.findAll(isNull())).thenReturn(List.of(
                new GadgetCardDto(1L, "Pixel 8", "Google", "smartphone", new BigDecimal("29999.00"))));

        mvc.perform(get("/api/gadgets"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].name").value("Pixel 8"));
    }

    @Test
    void list_withCategory_passesFilter() throws Exception {
        when(service.findAll("audio")).thenReturn(List.of());

        mvc.perform(get("/api/gadgets").param("category", "audio"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));
    }

    @Test
    void getOne_returns200() throws Exception {
        when(service.findById(1L)).thenReturn(detail(1L));

        mvc.perform(get("/api/gadgets/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.brand").value("Google"))
                .andExpect(jsonPath("$.specs[0]").value("6.2\" OLED"));
    }

    @Test
    void getOne_missing_returns404WithBody() throws Exception {
        when(service.findById(999L)).thenThrow(new GadgetNotFoundException(999L));

        mvc.perform(get("/api/gadgets/999"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.error").value("Not Found"))
                .andExpect(jsonPath("$.message").value("Гаджет з id=999 не знайдено"))
                .andExpect(jsonPath("$.details").isArray());
    }

    @Test
    void getOne_badId_returns400() throws Exception {
        mvc.perform(get("/api/gadgets/abc"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));
    }

    @Test
    void create_valid_returns201() throws Exception {
        when(service.create(any())).thenReturn(detail(6L));

        mvc.perform(post("/api/gadgets").contentType(MediaType.APPLICATION_JSON).content(VALID_JSON))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(6));
    }

    @Test
    void create_invalid_returns400WithDetails() throws Exception {
        String invalid = """
                {"name":"","brand":"Google","category":"smartphone","price":-5,"releaseYear":2023}
                """;

        mvc.perform(post("/api/gadgets").contentType(MediaType.APPLICATION_JSON).content(invalid))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.details").isArray())
                .andExpect(jsonPath("$.details.length()").value(2));
        verifyNoInteractions(service);
    }

    @Test
    void update_existing_returns200() throws Exception {
        when(service.update(eq(1L), any())).thenReturn(detail(1L));

        mvc.perform(put("/api/gadgets/1").contentType(MediaType.APPLICATION_JSON).content(VALID_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Pixel 8"));
    }

    @Test
    void update_missing_returns404() throws Exception {
        when(service.update(eq(42L), any())).thenThrow(new GadgetNotFoundException(42L));

        mvc.perform(put("/api/gadgets/42").contentType(MediaType.APPLICATION_JSON).content(VALID_JSON))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404));
    }

    @Test
    void search_returnsCards() throws Exception {
        when(service.search("galaxy buds")).thenReturn(List.of(
                new GadgetCardDto(12L, "Galaxy Buds2 Pro", "Samsung", "audio", new BigDecimal("7999.00"))));

        mvc.perform(get("/api/gadgets/search").param("q", "galaxy buds"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].name").value("Galaxy Buds2 Pro"));
    }

    @Test
    void search_blankQuery_returns400() throws Exception {
        mvc.perform(get("/api/gadgets/search").param("q", " "))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));
        mvc.perform(get("/api/gadgets/search"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Відсутній параметр 'q'"));
        verifyNoInteractions(service);
    }

    @Test
    void filter_negativePrice_returns400() throws Exception {
        mvc.perform(get("/api/gadgets/filter").param("minPrice", "-1"))
                .andExpect(status().isBadRequest());
        verifyNoInteractions(service);
    }

    @Test
    void delete_existing_returns204() throws Exception {
        mvc.perform(delete("/api/gadgets/1")).andExpect(status().isNoContent());
    }

    @Test
    void delete_missing_returns404() throws Exception {
        doThrow(new GadgetNotFoundException(42L)).when(service).delete(42L);

        mvc.perform(delete("/api/gadgets/42"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("Гаджет з id=42 не знайдено"));
    }
}
