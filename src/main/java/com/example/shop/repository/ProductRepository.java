package com.example.shop.repository;

import com.example.shop.entity.Product;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

/**
 * Репозиторий для работы с таблицей товаров (products).
 * Наследуется от JpaRepository, поэтому базовые методы (save, findById, findAll, deleteById)
 * создаются Spring Data JPA автоматически.
 */
@Repository
public interface ProductRepository extends JpaRepository<Product, Long> {

    // Поиск товаров по части названия без учёта регистра
    List<Product> findByNameContainingIgnoreCase(String name);
}
