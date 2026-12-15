package com.example.shop.entity;

/**
 * Перечисление статусов заказа:
 * NEW — новый оформленный заказ.
 * PAID — заказ оплачен.
 * CANCELLED — заказ отменён (товары возвращаются на склад).
 */
public enum OrderStatus {
    NEW,
    PAID,
    CANCELLED
}
