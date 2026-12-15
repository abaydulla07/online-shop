package com.example.shop.controller;

import com.example.shop.entity.Order;
import com.example.shop.entity.OrderStatus;
import com.example.shop.service.OrderService;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/**
 * REST-контроллер для оформления заказов, просмотра списка заказов и смены их статусов.
 * Базовый URL: /api/orders
 */
@RestController
@RequestMapping("/api/orders")
public class OrderController {

    private final OrderService orderService;

    public OrderController(OrderService orderService) {
        this.orderService = orderService;
    }

    // Получить список всех оформленных заказов
    @GetMapping
    public List<Order> getAllOrders() {
        return orderService.getAllOrders();
    }

    // Оформить новый заказ из корзины
    @PostMapping
    public Order createOrder(@RequestBody OrderService.CreateOrderRequest request) {
        return orderService.createOrder(request);
    }

    // Изменить статус заказа (например, {"status": "PAID"} или {"status": "CANCELLED"})
    @PatchMapping("/{id}/status")
    public Order updateOrderStatus(@PathVariable Long id, @RequestBody Map<String, String> body) {
        String statusStr = body.get("status");
        if (statusStr == null || statusStr.trim().isEmpty()) {
            throw new IllegalArgumentException("Не передан новый статус заказа.");
        }

        OrderStatus newStatus;
        try {
            newStatus = OrderStatus.valueOf(statusStr.trim().toUpperCase());
        } catch (IllegalArgumentException e) {
            throw new IllegalArgumentException("Неизвестный статус заказа: " + statusStr);
        }

        return orderService.updateOrderStatus(id, newStatus);
    }
}
