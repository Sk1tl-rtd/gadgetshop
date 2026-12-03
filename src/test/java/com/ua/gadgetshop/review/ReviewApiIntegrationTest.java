package com.ua.gadgetshop.review;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import com.ua.gadgetshop.domain.Gadget;
import com.ua.gadgetshop.repository.GadgetJpaRepository;
import com.ua.gadgetshop.review.repository.ReviewRepository;
import com.ua.gadgetshop.support.AbstractIntegrationTest;
import java.math.BigDecimal;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

/**
 * Polyglot persistence наскрізно: гаджет у PostgreSQL, відгуки в MongoDB (обидва в контейнерах).
 * Порядок методів випадковий (junit-platform.properties) — тести автономні.
 */
@AutoConfigureMockMvc
class ReviewApiIntegrationTest extends AbstractIntegrationTest {

    @Autowired
    MockMvc mvc;

    @Autowired
    GadgetJpaRepository gadgets;

    @Autowired
    ReviewRepository reviews;

    @BeforeEach
    void clean() {
        reviews.deleteAll();
        gadgets.deleteAll();
    }

    private Long gadget() {
        return gadgets.save(new Gadget(null, "Pixel 8", "Google", "smartphone", new BigDecimal("29999.00"),
                2023, "Смартфон", List.of())).getId();
    }

    private static String reviewJson(String author, int rating, String text) {
        return """
                {"author":"%s","rating":%d,"text":"%s","pros":["камера"],"cons":["ціна"]}
                """.formatted(author, rating, text);
    }

    private String addReview(Long gadgetId, String author, int rating) throws Exception {
        String body = mvc.perform(post("/api/gadgets/" + gadgetId + "/reviews")
                        .contentType(MediaType.APPLICATION_JSON).content(reviewJson(author, rating, "Відгук " + author)))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return JsonPath.read(body, "$.id");
    }

    @Test
    void addAndList_roundTrip_newestFirst() throws Exception {
        Long id = gadget();
        addReview(id, "Перший", 4);
        addReview(id, "Другий", 5);

        mvc.perform(get("/api/gadgets/" + id + "/reviews"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].author").value("Другий"))
                .andExpect(jsonPath("$[1].author").value("Перший"))
                .andExpect(jsonPath("$[0].gadgetId").value(id))
                .andExpect(jsonPath("$[0].pros[0]").value("камера"));
    }

    @Test
    void add_toMissingGadget_returns404_andNothingSaved() throws Exception {
        mvc.perform(post("/api/gadgets/999999/reviews")
                        .contentType(MediaType.APPLICATION_JSON).content(reviewJson("Хтось", 5, "Текст")))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("Гаджет з id=999999 не знайдено"));

        assertThat(reviews.count()).isZero();
    }

    @Test
    void add_blankText_returns400() throws Exception {
        Long id = gadget();

        mvc.perform(post("/api/gadgets/" + id + "/reviews")
                        .contentType(MediaType.APPLICATION_JSON).content(reviewJson("Автор", 9, "")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.details.length()").value(2));

        assertThat(reviews.count()).isZero();
    }

    @Test
    void list_withMinRating_usesDerivedQuery() throws Exception {
        Long id = gadget();
        addReview(id, "Погано", 2);
        addReview(id, "Добре", 5);

        mvc.perform(get("/api/gadgets/" + id + "/reviews").param("minRating", "4"))
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].author").value("Добре"));
        mvc.perform(get("/api/gadgets/" + id + "/reviews").param("minRating", "9"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void getUpdateDelete_review() throws Exception {
        String reviewId = addReview(gadget(), "Автор", 3);

        mvc.perform(get("/api/reviews/" + reviewId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.rating").value(3));

        mvc.perform(put("/api/reviews/" + reviewId)
                        .contentType(MediaType.APPLICATION_JSON).content(reviewJson("Автор", 5, "Змінив думку")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.rating").value(5))
                .andExpect(jsonPath("$.text").value("Змінив думку"));

        mvc.perform(delete("/api/reviews/" + reviewId)).andExpect(status().isNoContent());
        mvc.perform(delete("/api/reviews/" + reviewId)).andExpect(status().isNotFound());
        mvc.perform(get("/api/reviews/" + reviewId)).andExpect(status().isNotFound());
    }

    @Test
    void reply_isNestedDocument_andSearchableByNestedField() throws Exception {
        Long id = gadget();
        String withReply = addReview(id, "Покупець", 4);
        addReview(id, "Інший", 5);

        mvc.perform(post("/api/reviews/" + withReply + "/replies").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"author\":\"Магазин\",\"text\":\"Дякуємо за відгук!\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.replies.length()").value(1))
                .andExpect(jsonPath("$.replies[0].author").value("Магазин"));

        mvc.perform(get("/api/reviews").param("replyAuthor", "Магазин"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].id").value(withReply));
    }

    @Test
    void deletingGadget_alsoDeletesItsReviews() throws Exception {
        Long id = gadget();
        addReview(id, "A", 5);
        addReview(id, "B", 4);

        mvc.perform(delete("/api/gadgets/" + id)).andExpect(status().isNoContent());

        assertThat(reviews.countByGadgetId(id)).isZero();
        mvc.perform(get("/api/gadgets/" + id + "/reviews")).andExpect(status().isNotFound());
    }
}
