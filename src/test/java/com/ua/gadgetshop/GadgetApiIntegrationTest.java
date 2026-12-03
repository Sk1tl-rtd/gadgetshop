package com.ua.gadgetshop;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.ua.gadgetshop.domain.Gadget;
import com.ua.gadgetshop.repository.GadgetJpaRepository;
import com.ua.gadgetshop.support.AbstractIntegrationTest;
import java.math.BigDecimal;
import java.time.Year;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

/** Повний стек (контролер → сервіс → JPA → PostgreSQL у контейнері). Кожен тест готує свої дані. */
@AutoConfigureMockMvc
class GadgetApiIntegrationTest extends AbstractIntegrationTest {

    @Autowired
    MockMvc mvc;

    @Autowired
    GadgetJpaRepository jpa;

    @BeforeEach
    void cleanDb() {
        jpa.deleteAll();
    }

    private Gadget saved(String name, String brand, String category, String price, int year) {
        return jpa.save(new Gadget(null, name, brand, category, new BigDecimal(price), year,
                "Опис " + name, List.of("spec-1", "spec-2")));
    }

    @Test
    void create_thenGetById_roundTrip() throws Exception {
        String json = """
                {"name":"Pixel 8","brand":"Google","category":"smartphone","price":29999.00,
                 "releaseYear":2023,"description":"Смартфон","specs":["6.2\\" OLED","128 ГБ"]}
                """;
        mvc.perform(post("/api/gadgets").contentType(MediaType.APPLICATION_JSON).content(json))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").isNumber());

        Long id = jpa.findAll().get(0).getId();
        mvc.perform(get("/api/gadgets/" + id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Pixel 8"))
                .andExpect(jsonPath("$.specs.length()").value(2))
                .andExpect(jsonPath("$.specs[1]").value("128 ГБ"));
    }

    @Test
    void pagination_25records_size10() throws Exception {
        for (int i = 1; i <= 25; i++) {
            saved("Gadget " + i, "Brand", "smartphone", String.valueOf(1000 + i), 2023);
        }

        mvc.perform(get("/api/gadgets/page").param("page", "0").param("size", "10"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(10))
                .andExpect(jsonPath("$.totalElements").value(25))
                .andExpect(jsonPath("$.totalPages").value(3))
                .andExpect(jsonPath("$.page").value(0));

        mvc.perform(get("/api/gadgets/page").param("page", "2").param("size", "10"))
                .andExpect(jsonPath("$.content.length()").value(5))
                .andExpect(jsonPath("$.page").value(2));
    }

    @Test
    void pagination_sortByPriceDesc() throws Exception {
        saved("Cheap", "A", "audio", "100.00", 2023);
        saved("Expensive", "B", "audio", "900.00", 2023);
        saved("Middle", "C", "audio", "500.00", 2023);

        mvc.perform(get("/api/gadgets/page").param("sort", "price,desc"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].name").value("Expensive"))
                .andExpect(jsonPath("$.content[2].name").value("Cheap"));
    }

    @Test
    void pagination_unknownSortField_returns400() throws Exception {
        mvc.perform(get("/api/gadgets/page").param("sort", "nope,asc"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));
    }

    @Test
    void filterByCategory_list_andPage() throws Exception {
        saved("Phone", "A", "smartphone", "100.00", 2023);
        saved("Buds", "B", "audio", "200.00", 2023);
        saved("Speaker", "C", "Audio", "300.00", 2023);

        mvc.perform(get("/api/gadgets").param("category", "audio"))
                .andExpect(jsonPath("$.length()").value(2));
        mvc.perform(get("/api/gadgets/page").param("category", "AUDIO").param("size", "1"))
                .andExpect(jsonPath("$.totalElements").value(2))
                .andExpect(jsonPath("$.totalPages").value(2));
    }

    @Test
    void update_andDelete() throws Exception {
        Long id = saved("Old", "A", "audio", "100.00", 2022).getId();
        String json = """
                {"name":"New","brand":"A","category":"audio","price":150.00,"releaseYear":2022,"specs":["x"]}
                """;

        mvc.perform(put("/api/gadgets/" + id).contentType(MediaType.APPLICATION_JSON).content(json))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("New"))
                .andExpect(jsonPath("$.specs.length()").value(1));

        mvc.perform(delete("/api/gadgets/" + id)).andExpect(status().isNoContent());
        mvc.perform(delete("/api/gadgets/" + id)).andExpect(status().isNotFound());
        assertThat(jpa.existsById(id)).isFalse();
    }

    @Test
    void search_endpoint_byWords_rankedByRelevance() throws Exception {
        saved("Galaxy Buds2 Pro", "Samsung", "audio", "7999.00", 2022);
        saved("Galaxy Tab S9", "Samsung", "tablet", "36999.00", 2023);
        saved("Smartphone holder", "Ugreen", "accessory", "499.00", 2023);

        mvc.perform(get("/api/gadgets/search").param("q", "galaxy"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2));
        mvc.perform(get("/api/gadgets/search").param("q", "Galaxy Tab"))
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].name").value("Galaxy Tab S9"));
        mvc.perform(get("/api/gadgets/search").param("q", "phone"))
                .andExpect(jsonPath("$.length()").value(0));
    }

    @Test
    void filter_endpoint_optionalParams_paged() throws Exception {
        saved("iPhone", "Apple", "smartphone", "40000.00", 2023);
        saved("iPad", "Apple", "tablet", "30000.00", 2023);
        saved("Galaxy", "Samsung", "smartphone", "35000.00", 2023);

        mvc.perform(get("/api/gadgets/filter").param("brand", "APP").param("sort", "price,desc"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(2))
                .andExpect(jsonPath("$.content[0].name").value("iPhone"));
        mvc.perform(get("/api/gadgets/filter").param("minPrice", "31000").param("maxPrice", "39000"))
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.content[0].name").value("Galaxy"));
        mvc.perform(get("/api/gadgets/filter").param("size", "2"))
                .andExpect(jsonPath("$.totalElements").value(3))
                .andExpect(jsonPath("$.totalPages").value(2));
    }

    @Test
    void compare_returnsDetailsWithSpecs() throws Exception {
        Long a = saved("A", "X", "audio", "100.00", 2023).getId();
        Long b = saved("B", "Y", "audio", "200.00", 2023).getId();

        mvc.perform(get("/api/gadgets/compare").param("ids", a + "," + b))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].specs.length()").value(2))
                .andExpect(jsonPath("$[1].name").value("B"));
    }

    @Test
    void view_returnsOnlyOldModelsWithDiscount() throws Exception {
        int oldYear = Year.now().getValue() - 3;
        saved("Old phone", "A", "smartphone", "1000.00", oldYear);
        saved("New phone", "A", "smartphone", "1000.00", Year.now().getValue());

        mvc.perform(get("/api/gadgets/discounted"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].name").value("Old phone"))
                .andExpect(jsonPath("$[0].discountedPrice").value(850.00));
    }

    @Test
    void function_countsByBrandIgnoringCase() throws Exception {
        saved("One", "Apple", "laptop", "100.00", 2023);
        saved("Two", "apple", "tablet", "100.00", 2023);
        saved("Three", "Sony", "audio", "100.00", 2023);

        mvc.perform(get("/api/gadgets/brands/APPLE/count"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.count").value(2));
    }
}
