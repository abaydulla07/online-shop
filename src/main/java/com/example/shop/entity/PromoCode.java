package com.example.shop.entity;

import jakarta.persistence.*;
import java.math.BigDecimal;

/**
 * Сущность «Промокод» (таблица promo_codes).
 * Хранит код скидки, её тип (процент или фиксированная сумма), значение и флаг активности.
 */
@Entity
@Table(name = "promo_codes")
public class PromoCode {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // Уникальный текстовый код (например, SALE10)
    @Column(nullable = false, unique = true)
    private String code;

    // Тип скидки: PERCENT или FIXED
    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private DiscountType discountType;

    // Размер скидки (процент или фиксированная сумма)
    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal discountValue;

    // Активен ли промокод в данный момент
    @Column(nullable = false)
    private boolean active;

    public PromoCode() {
    }

    public PromoCode(String code, DiscountType discountType, BigDecimal discountValue, boolean active) {
        this.code = code;
        this.discountType = discountType;
        this.discountValue = discountValue;
        this.active = active;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getCode() {
        return code;
    }

    public void setCode(String code) {
        this.code = code;
    }

    public DiscountType getDiscountType() {
        return discountType;
    }

    public void setDiscountType(DiscountType discountType) {
        this.discountType = discountType;
    }

    public BigDecimal getDiscountValue() {
        return discountValue;
    }

    public void setDiscountValue(BigDecimal discountValue) {
        this.discountValue = discountValue;
    }

    public boolean isActive() {
        return active;
    }

    public void setActive(boolean active) {
        this.active = active;
    }
}
