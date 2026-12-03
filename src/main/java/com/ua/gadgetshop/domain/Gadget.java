package com.ua.gadgetshop.domain;

import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OrderColumn;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

/**
 * Доменна модель гаджета, відображена на таблицю gadgets (схему створює Liquibase).
 * Контракт (поля, гетери/сетери) не змінився з Модуля 1 — сервіс і контролер лишилися як були.
 * Колонка search_vector (FTS) свідомо НЕ змаплена: її веде тригер у БД.
 * specs — LAZY: перелік карток їх не читає; де вони потрібні, репозиторій бере їх через @EntityGraph.
 */
@Entity
@Table(name = "gadgets")
public class Gadget {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 200)
    private String name;

    @Column(nullable = false, length = 100)
    private String brand;

    @Column(nullable = false, length = 50)
    private String category;

    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal price;

    @Column(name = "release_year", nullable = false)
    private int releaseYear;

    @Column(length = 2000)
    private String description;

    @ElementCollection(fetch = FetchType.LAZY)
    @CollectionTable(name = "gadget_specs", joinColumns = @JoinColumn(name = "gadget_id"))
    @OrderColumn(name = "spec_order")
    @Column(name = "spec", nullable = false, length = 200)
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
        this.specs.clear();
        if (specs != null) {
            this.specs.addAll(specs);
        }
    }
}
