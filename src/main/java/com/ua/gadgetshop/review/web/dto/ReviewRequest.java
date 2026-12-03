package com.ua.gadgetshop.review.web.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.util.List;

public record ReviewRequest(
        @NotBlank @Size(max = 100) String author,
        @Min(1) @Max(5) int rating,
        @NotBlank @Size(max = 2000) String text,
        List<@NotBlank String> pros,
        List<@NotBlank String> cons) {}
