package com.ua.gadgetshop.review.service;

import com.ua.gadgetshop.exception.GadgetNotFoundException;
import com.ua.gadgetshop.repository.GadgetRepository;
import com.ua.gadgetshop.review.Review;
import com.ua.gadgetshop.review.ReviewNotFoundException;
import com.ua.gadgetshop.review.repository.ReviewRepository;
import com.ua.gadgetshop.review.web.dto.ReplyRequest;
import com.ua.gadgetshop.review.web.dto.ReviewDto;
import com.ua.gadgetshop.review.web.dto.ReviewRequest;
import java.time.Instant;
import java.util.List;
import org.springframework.stereotype.Service;

/**
 * Polyglot persistence: гаджети — у PostgreSQL (GadgetRepository), відгуки — у MongoDB (ReviewRepository).
 * Між сховищами немає зовнішнього ключа, тож перед записом документа сервіс сам перевіряє,
 * що гаджет існує (інакше 404).
 */
@Service
public class ReviewServiceImpl implements ReviewService {

    private final ReviewRepository reviews;
    private final GadgetRepository gadgets;
    private final ReviewMapper mapper;

    public ReviewServiceImpl(ReviewRepository reviews, GadgetRepository gadgets, ReviewMapper mapper) {
        this.reviews = reviews;
        this.gadgets = gadgets;
        this.mapper = mapper;
    }

    @Override
    public List<ReviewDto> listForGadget(Long gadgetId, Integer minRating) {
        requireGadget(gadgetId);
        List<Review> found = minRating == null
                ? reviews.findByGadgetIdOrderByCreatedAtDescIdDesc(gadgetId)
                : reviews.findByGadgetIdAndRatingGreaterThanEqualOrderByCreatedAtDescIdDesc(gadgetId, minRating);
        return found.stream().map(mapper::toDto).toList();
    }

    @Override
    public ReviewDto add(Long gadgetId, ReviewRequest req) {
        requireGadget(gadgetId);
        Review review = new Review(gadgetId, req.author(), req.rating(), req.text(),
                req.pros(), req.cons(), Instant.now());
        return mapper.toDto(reviews.save(review));
    }

    @Override
    public ReviewDto get(String reviewId) {
        return mapper.toDto(getOrThrow(reviewId));
    }

    @Override
    public ReviewDto update(String reviewId, ReviewRequest req) {
        Review review = getOrThrow(reviewId);
        review.setAuthor(req.author());
        review.setRating(req.rating());
        review.setText(req.text());
        review.setPros(req.pros());
        review.setCons(req.cons());
        return mapper.toDto(reviews.save(review));
    }

    @Override
    public void delete(String reviewId) {
        if (!reviews.existsById(reviewId)) {
            throw new ReviewNotFoundException(reviewId);
        }
        reviews.deleteById(reviewId);
    }

    @Override
    public ReviewDto addReply(String reviewId, ReplyRequest req) {
        Review review = getOrThrow(reviewId);
        review.getReplies().add(new Review.Reply(req.author(), req.text(), Instant.now()));
        return mapper.toDto(reviews.save(review));
    }

    @Override
    public List<ReviewDto> findByReplyAuthor(String author) {
        return reviews.findByRepliesAuthorOrderByCreatedAtDesc(author).stream().map(mapper::toDto).toList();
    }

    private void requireGadget(Long gadgetId) {
        if (!gadgets.existsById(gadgetId)) {
            throw new GadgetNotFoundException(gadgetId);
        }
    }

    private Review getOrThrow(String reviewId) {
        return reviews.findById(reviewId).orElseThrow(() -> new ReviewNotFoundException(reviewId));
    }
}
