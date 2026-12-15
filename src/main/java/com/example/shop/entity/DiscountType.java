package com.example.shop.entity;

/**
 * Перечисление типов скидки по промокоду:
 * PERCENT — процент от суммы заказа (например, 10%).
 * FIXED — фиксированная денежная сумма (например, 500 единиц валюты).
 */
public enum DiscountType {
    PERCENT,
    FIXED
}
