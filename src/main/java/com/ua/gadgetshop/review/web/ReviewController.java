package com.ua.gadgetshop.review.web;

import com.ua.gadgetshop.review.service.ReviewService;
import com.ua.gadgetshop.review.web.dto.ReplyRequest;
import com.ua.gadgetshop.review.web.dto.ReviewDto;
import com.ua.gadgetshop.review.web.dto.ReviewRequest;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** Відгуки — під-ресурс гаджета. */
@RestController
public class ReviewController {

    private final ReviewService service;

    public ReviewController(ReviewService service) {
        this.service = service;
    }

    @GetMapping("/api/gadgets/{gadgetId}/reviews")
    public List<ReviewDto> list(@PathVariable Long gadgetId,
                                @RequestParam(required = false) @Min(1) @Max(5) Integer minRating) {
        return service.listForGadget(gadgetId, minRating);
    }

    @PostMapping("/api/gadgets/{gadgetId}/reviews")
    @ResponseStatus(HttpStatus.CREATED)
    public ReviewDto add(@PathVariable Long gadgetId, @Valid @RequestBody ReviewRequest request) {
        return service.add(gadgetId, request);
    }

    @GetMapping("/api/reviews/{reviewId}")
    public ReviewDto get(@PathVariable String reviewId) {
        return service.get(reviewId);
    }

    @PutMapping("/api/reviews/{reviewId}")
    public ReviewDto update(@PathVariable String reviewId, @Valid @RequestBody ReviewRequest request) {
        return service.update(reviewId, request);
    }

    @DeleteMapping("/api/reviews/{reviewId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable String reviewId) {
        service.delete(reviewId);
    }

    @PostMapping("/api/reviews/{reviewId}/replies")
    @ResponseStatus(HttpStatus.CREATED)
    public ReviewDto addReply(@PathVariable String reviewId, @Valid @RequestBody ReplyRequest request) {
        return service.addReply(reviewId, request);
    }

    /** Запит за вкладеним полем: відгуки, на які відповів вказаний автор. */
    @GetMapping("/api/reviews")
    public List<ReviewDto> byReplyAuthor(@RequestParam String replyAuthor) {
        return service.findByReplyAuthor(replyAuthor);
    }
}
