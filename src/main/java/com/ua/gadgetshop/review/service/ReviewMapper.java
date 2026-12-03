package com.ua.gadgetshop.review.service;

import com.ua.gadgetshop.review.Review;
import com.ua.gadgetshop.review.web.dto.ReviewDto;
import java.util.List;
import org.springframework.stereotype.Component;

@Component
public class ReviewMapper {

    public ReviewDto toDto(Review r) {
        List<ReviewDto.ReplyDto> replies = r.getReplies().stream()
                .map(x -> new ReviewDto.ReplyDto(x.getAuthor(), x.getText(), x.getCreatedAt()))
                .toList();
        return new ReviewDto(r.getId(), r.getGadgetId(), r.getAuthor(), r.getRating(), r.getText(),
                List.copyOf(r.getPros()), List.copyOf(r.getCons()), r.getCreatedAt(), replies);
    }
}
