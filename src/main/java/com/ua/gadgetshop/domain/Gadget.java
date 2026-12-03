package com.ua.gadgetshop.domain;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

/** Доменна модель гаджета. */
public class Gadget {
    private Long id;
    private String name;
    private String brand;
    private String category;
    private BigDecimal price;
    private int releaseYear;
    private String description;
    private List<String> specs = new ArrayList<>();

    public Gadget() {
    }

    public Gadget(Long id, String name, String brand, String category, BigDecimal price,
                  int releaseYear, String description, List<String> specs) {
        this.id = id;
        this.name = name;
        this.brand = brand;
        this.category = category;
        this.price = price;
        this.releaseYear = releaseYear;
        this.description = description;
        setSpecs(specs);
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getBrand() { return brand; }
    public void setBrand(String brand) { this.brand = brand; }
    public String getCategory() { return category; }
    public void setCategory(String category) { this.category = category; }
    public BigDecimal getPrice() { return price; }
    public void setPrice(BigDecimal price) { this.price = price; }
    public int getReleaseYear() { return releaseYear; }
    public void setReleaseYear(int releaseYear) { this.releaseYear = releaseYear; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public List<String> getSpecs() { return specs; }
    public void setSpecs(List<String> specs) {
        this.specs = specs == null ? new ArrayList<>() : new ArrayList<>(specs);
    }
}
