package com.example.shop.service;

import com.example.shop.DataInitializer;
import com.example.shop.entity.Product;
import com.example.shop.repository.ProductRepository;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.List;

/**
 * Сервис управления товарами и складскими остатками.
 * Содержит всю бизнес-логику валидации, создания, редактирования, удаления и пополнения товаров.
 */
@Service
public class ProductService {

    private final ProductRepository productRepository;

    public ProductService(ProductRepository productRepository) {
        this.productRepository = productRepository;
    }

    /**
     * Получить список всех товаров (или отфильтровать по названию, если передан параметр search).
     */
    public List<Product> getAllProducts(String search) {
        if (search != null && !search.trim().isEmpty()) {
            return productRepository.findByNameContainingIgnoreCase(search.trim());
        }
        return productRepository.findAll();
    }

    /**
     * Найти товар по ID. Если товар не найден — выбрасывает исключение с понятным текстом.
     */
    public Product getProductById(Long id) {
        return productRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Товар с ID " + id + " не найден."));
    }

    /**
     * Создание нового товара с проверкой корректности введённых полей.
     */
    public Product createProduct(Product product) {
        validateProduct(product);

        // Если ссылка на картинку не указана — подставляем красивую SVG-заглушку по умолчанию
        if (product.getImageUrl() == null || product.getImageUrl().trim().isEmpty()) {
            product.setImageUrl(DataInitializer.createSvgPlaceholder("#3b82f6", product.getName()));
        }

        return productRepository.save(product);
    }

    /**
     * Обновление существующего товара.
     */
    public Product updateProduct(Long id, Product updatedData) {
        Product existingProduct = getProductById(id);
        validateProduct(updatedData);

        existingProduct.setName(updatedData.getName().trim());
        existingProduct.setDescription(updatedData.getDescription());
        existingProduct.setCategory(updatedData.getCategory().trim());
        existingProduct.setPrice(updatedData.getPrice());
        existingProduct.setStockQuantity(updatedData.getStockQuantity());

        if (updatedData.getImageUrl() == null || updatedData.getImageUrl().trim().isEmpty()) {
            existingProduct.setImageUrl(DataInitializer.createSvgPlaceholder("#3b82f6", existingProduct.getName()));
        } else {
            existingProduct.setImageUrl(updatedData.getImageUrl().trim());
        }

        return productRepository.save(existingProduct);
    }

    /**
     * Быстрое изменение остатка товара на складе (для админ-панели).
     * Параметр delta может быть положительным (+1, +5) или отрицательным (-1).
     */
    public Product changeStock(Long id, int delta) {
        Product product = getProductById(id);
        int newStock = product.getStockQuantity() + delta;

        if (newStock < 0) {
            throw new IllegalArgumentException("Остаток товара на складе не может быть меньше 0.");
        }

        product.setStockQuantity(newStock);
        return productRepository.save(product);
    }

    /**
     * Удаление товара по ID.
     */
    public void deleteProduct(Long id) {
        Product product = getProductById(id);
        try {
            productRepository.delete(product);
            productRepository.flush();
        } catch (DataIntegrityViolationException e) {
            throw new IllegalArgumentException(
                    "Нельзя удалить товар «" + product.getName() + "», так как он уже есть в оформленных заказах. " +
                    "Вы можете уменьшить его остаток до 0."
            );
        }
    }

    /**
     * Внутренний метод проверки полей товара.
     */
    private void validateProduct(Product product) {
        if (product.getName() == null || product.getName().trim().isEmpty()) {
            throw new IllegalArgumentException("Название товара не может быть пустым.");
        }
        if (product.getCategory() == null || product.getCategory().trim().isEmpty()) {
            throw new IllegalArgumentException("Категория товара должна быть указана.");
        }
        if (product.getPrice() == null || product.getPrice().compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("Цена товара должна быть больше 0.");
        }
        if (product.getStockQuantity() == null || product.getStockQuantity() < 0) {
            throw new IllegalArgumentException("Остаток на складе не может быть отрицательным.");
        }
    }
}
