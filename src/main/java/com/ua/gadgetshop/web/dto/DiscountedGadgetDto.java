package com.ua.gadgetshop.web.dto;

import java.math.BigDecimal;

public record DiscountedGadgetDto(Long id, String name, String brand, String category,
                                  BigDecimal price, BigDecimal discountedPrice) {}
