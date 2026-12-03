package com.ua.gadgetshop.review.web.dto;

import java.time.Instant;
import java.util.List;

public record ReviewDto(String id, Long gadgetId, String author, int rating, String text,
                        List<String> pros, List<String> cons, Instant createdAt, List<ReplyDto> replies) {

    public record ReplyDto(String author, String text, Instant createdAt) {}
}
