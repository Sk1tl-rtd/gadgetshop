package com.ua.gadgetshop.review.repository;

import com.ua.gadgetshop.review.Review;
import java.util.List;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.data.mongodb.repository.Query;

/** CRUD дає MongoRepository; нижче — запити за полями документа. */
public interface ReviewRepository extends MongoRepository<Review, String> {

    /** Похідний метод: відгуки одного гаджета, найновіші спершу (_id — для стабільного порядку). */
    List<Review> findByGadgetIdOrderByCreatedAtDescIdDesc(Long gadgetId);

    /** Похідний метод: фільтр за гаджетом і мінімальною оцінкою. */
    List<Review> findByGadgetIdAndRatingGreaterThanEqualOrderByCreatedAtDescIdDesc(Long gadgetId, int minRating);

    /** Похідний метод за ВКЛАДЕНИМ полем: відгуки, де є відповідь певного автора (replies.author). */
    List<Review> findByRepliesAuthorOrderByCreatedAtDesc(String author);

    /** Те саме через @Query (JSON-запит MongoDB): відгуки, де серед переваг є вказаний рядок. */
    @Query(value = "{ 'gadgetId': ?0, 'pros': ?1 }", sort = "{ 'createdAt': -1 }")
    List<Review> findByGadgetIdWithPro(Long gadgetId, String pro);

    long countByGadgetId(Long gadgetId);

    void deleteByGadgetId(Long gadgetId);
}
