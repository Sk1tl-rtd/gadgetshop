package com.ua.gadgetshop.web.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.util.List;

/** Вхідний DTO для POST/PUT. Без id — його задає сервер. */
public record GadgetRequest(
        @NotBlank @Size(max = 200) String name,
        @NotBlank @Size(max = 100) String brand,
        @NotBlank @Size(max = 50) String category,
        @NotNull @Positive BigDecimal price,
        @Min(1970) @Max(2100) int releaseYear,
        @Size(max = 2000) String description,
        List<@NotBlank String> specs) {}
