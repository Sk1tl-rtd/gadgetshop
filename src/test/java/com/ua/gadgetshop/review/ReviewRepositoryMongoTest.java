package com.ua.gadgetshop.review;

import static org.assertj.core.api.Assertions.assertThat;

import com.ua.gadgetshop.review.repository.ReviewRepository;
import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.data.mongo.DataMongoTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.testcontainers.containers.MongoDBContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

/** Тест лише Mongo-шару (зріз @DataMongoTest) проти реального MongoDB у контейнері. */
@DataMongoTest
@Testcontainers
class ReviewRepositoryMongoTest {

    @Container
    @ServiceConnection
    static MongoDBContainer mongo = new MongoDBContainer("mongo:7");

    @Autowired
    ReviewRepository repository;

    @BeforeEach
    void clean() {
        repository.deleteAll();
    }

    private Review review(long gadgetId, String author, int rating, Instant createdAt, List<String> pros) {
        return new Review(gadgetId, author, rating, "Текст від " + author, pros, List.of(), createdAt);
    }

    @Test
    void crud_saveFindUpdateDelete() {
        Review saved = repository.save(review(1L, "Олена", 5, Instant.now(), List.of("батарея")));
        assertThat(saved.getId()).isNotBlank();

        Review loaded = repository.findById(saved.getId()).orElseThrow();
        assertThat(loaded.getAuthor()).isEqualTo("Олена");
        assertThat(loaded.getPros()).containsExactly("батарея");

        loaded.setRating(3);
        repository.save(loaded);
        assertThat(repository.findById(saved.getId()).orElseThrow().getRating()).isEqualTo(3);

        repository.deleteById(saved.getId());
        assertThat(repository.existsById(saved.getId())).isFalse();
    }

    @Test
    void derived_byGadgetId_newestFirst_onlyThatGadget() {
        Instant t = Instant.parse("2026-01-01T10:00:00Z");
        repository.save(review(1L, "old", 4, t, List.of()));
        repository.save(review(1L, "new", 5, t.plusSeconds(60), List.of()));
        repository.save(review(2L, "other", 1, t.plusSeconds(120), List.of()));

        List<Review> found = repository.findByGadgetIdOrderByCreatedAtDescIdDesc(1L);

        assertThat(found).extracting(Review::getAuthor).containsExactly("new", "old");
    }

    @Test
    void derived_byMinRating() {
        Instant t = Instant.now();
        repository.save(review(1L, "a", 2, t, List.of()));
        repository.save(review(1L, "b", 4, t, List.of()));
        repository.save(review(1L, "c", 5, t, List.of()));

        assertThat(repository.findByGadgetIdAndRatingGreaterThanEqualOrderByCreatedAtDescIdDesc(1L, 4))
                .extracting(Review::getAuthor).containsExactlyInAnyOrder("b", "c");
    }

    @Test
    void derived_byNestedReplyAuthor() {
        Review withReply = review(1L, "a", 5, Instant.now(), List.of());
        withReply.getReplies().add(new Review.Reply("Підтримка", "Дякуємо!", Instant.now()));
        repository.save(withReply);
        repository.save(review(1L, "b", 4, Instant.now(), List.of()));

        List<Review> found = repository.findByRepliesAuthorOrderByCreatedAtDesc("Підтримка");

        assertThat(found).hasSize(1);
        assertThat(found.get(0).getReplies()).extracting(Review.Reply::getText).containsExactly("Дякуємо!");
    }

    @Test
    void query_byPro() {
        repository.save(review(1L, "a", 5, Instant.now(), List.of("камера", "екран")));
        repository.save(review(1L, "b", 4, Instant.now(), List.of("ціна")));

        assertThat(repository.findByGadgetIdWithPro(1L, "камера")).extracting(Review::getAuthor).containsExactly("a");
    }

    @Test
    void deleteByGadgetId_removesOnlyThatGadget() {
        repository.save(review(1L, "a", 5, Instant.now(), List.of()));
        repository.save(review(2L, "b", 5, Instant.now(), List.of()));

        repository.deleteByGadgetId(1L);

        assertThat(repository.countByGadgetId(1L)).isZero();
        assertThat(repository.countByGadgetId(2L)).isEqualTo(1);
    }
}
