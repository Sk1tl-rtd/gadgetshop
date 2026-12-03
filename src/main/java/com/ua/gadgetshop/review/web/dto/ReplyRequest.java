package com.ua.gadgetshop.review.web.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record ReplyRequest(@NotBlank @Size(max = 100) String author,
                           @NotBlank @Size(max = 1000) String text) {}
