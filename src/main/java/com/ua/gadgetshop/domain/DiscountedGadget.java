package com.ua.gadgetshop.domain;

import java.math.BigDecimal;

/** Рядок SQL-view gadgets_discounted: гаджет зі знижкою 15% (моделі, старші за 2 роки). */
public record DiscountedGadget(Long id, String name, String brand, String category,
                               BigDecimal price, BigDecimal discountedPrice) {}
