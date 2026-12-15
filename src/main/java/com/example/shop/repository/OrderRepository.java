package com.example.shop.repository;

import com.example.shop.entity.Order;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

/**
 * Репозиторий для работы с таблицей заказов (orders).
 */
@Repository
public interface OrderRepository extends JpaRepository<Order, Long> {

    // Получение всех заказов, отсортированных от самых новых к старым
    List<Order> findAllByOrderByCreatedAtDesc();
}
