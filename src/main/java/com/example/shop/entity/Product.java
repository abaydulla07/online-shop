package com.example.shop.entity;

import jakarta.persistence.*;
import java.math.BigDecimal;

/**
 * Сущность «Товар» (таблица products в базе данных).
 * Описывает карточку товара в каталоге и его текущий остаток на складе.
 */
@Entity
@Table(name = "products")
public class Product {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String name;

    @Column(length = 1000)
    private String description;

    @Column(nullable = false)
    private String category;

    // Используем BigDecimal для точных денежных расчётов без погрешности округления
    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal price;

    // Количество единиц товара на складе
    @Column(nullable = false)
    private Integer stockQuantity;

    // Ссылка на изображение товара
    @Column(length = 2000)
    private String imageUrl;

    // Обязательный пустой конструктор для JPA/Hibernate
    public Product() {
    }

    public Product(String name, String description, String category, BigDecimal price, Integer stockQuantity, String imageUrl) {
        this.name = name;
        this.description = description;
        this.category = category;
        this.price = price;
        this.stockQuantity = stockQuantity;
        this.imageUrl = imageUrl;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public String getCategory() {
        return category;
    }

    public void setCategory(String category) {
        this.category = category;
    }

    public BigDecimal getPrice() {
        return price;
    }

    public void setPrice(BigDecimal price) {
        this.price = price;
    }

    public Integer getStockQuantity() {
        return stockQuantity;
    }

    public void setStockQuantity(Integer stockQuantity) {
        this.stockQuantity = stockQuantity;
    }

    public String getImageUrl() {
        return imageUrl;
    }

    public void setImageUrl(String imageUrl) {
        this.imageUrl = imageUrl;
    }
}
