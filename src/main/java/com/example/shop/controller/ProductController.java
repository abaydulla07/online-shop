package com.example.shop.controller;

import com.example.shop.entity.Product;
import com.example.shop.service.ProductService;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/**
 * REST-контроллер для операций с товарами (CRUD и изменение остатков на складе).
 * Базовый URL: /api/products
 */
@RestController
@RequestMapping("/api/products")
public class ProductController {

    private final ProductService productService;

    public ProductController(ProductService productService) {
        this.productService = productService;
    }

    // Получить все товары (с необязательным поиском по названию ?search=...)
    @GetMapping
    public List<Product> getAllProducts(@RequestParam(required = false) String search) {
        return productService.getAllProducts(search);
    }

    // Получить один товар по ID
    @GetMapping("/{id}")
    public Product getProductById(@PathVariable Long id) {
        return productService.getProductById(id);
    }

    // Создать новый товар (админка)
    @PostMapping
    public Product createProduct(@RequestBody Product product) {
        return productService.createProduct(product);
    }

    // Обновить существующий товар (админка)
    @PutMapping("/{id}")
    public Product updateProduct(@PathVariable Long id, @RequestBody Product product) {
        return productService.updateProduct(id, product);
    }

    // Быстро изменить остаток товара на величину delta (например, {"delta": 5} или {"delta": -1})
    @PatchMapping("/{id}/stock")
    public Product changeStock(@PathVariable Long id, @RequestBody Map<String, Integer> body) {
        Integer delta = body.get("delta");
        if (delta == null) {
            throw new IllegalArgumentException("Не передано значение изменения остатка (delta).");
        }
        return productService.changeStock(id, delta);
    }

    // Удалить товар (админка)
    @DeleteMapping("/{id}")
    public Map<String, String> deleteProduct(@PathVariable Long id) {
        productService.deleteProduct(id);
        return Map.of("message", "Товар успешно удалён.");
    }
}
