package com.ua.gadgetshop.review.service;

import com.ua.gadgetshop.review.web.dto.ReplyRequest;
import com.ua.gadgetshop.review.web.dto.ReviewDto;
import com.ua.gadgetshop.review.web.dto.ReviewRequest;
import java.util.List;

public interface ReviewService {
    List<ReviewDto> listForGadget(Long gadgetId, Integer minRating);
    ReviewDto add(Long gadgetId, ReviewRequest request);
    ReviewDto get(String reviewId);
    ReviewDto update(String reviewId, ReviewRequest request);
    void delete(String reviewId);
    ReviewDto addReply(String reviewId, ReplyRequest request);
    List<ReviewDto> findByReplyAuthor(String author);
}
