package com.example.shop;

import com.example.shop.entity.*;
import com.example.shop.repository.OrderRepository;
import com.example.shop.repository.ProductRepository;
import com.example.shop.repository.PromoCodeRepository;
import com.example.shop.service.OrderService;
import com.example.shop.service.ProductService;
import com.example.shop.service.PromoCodeService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.math.BigDecimal;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Модульные и интеграционные тесты (JUnit 5) для проверки бизнес-логики магазина.
 */
@SpringBootTest
class ShopApplicationTests {

    @Autowired
    private ProductService productService;

    @Autowired
    private PromoCodeService promoCodeService;

    @Autowired
    private OrderService orderService;

    @Autowired
    private ProductRepository productRepository;

    @Autowired
    private PromoCodeRepository promoCodeRepository;

    @Autowired
    private OrderRepository orderRepository;

    @BeforeEach
    void setUp() {
        orderRepository.deleteAll();
        productRepository.deleteAll();
        promoCodeRepository.deleteAll();
    }

    @Test
    void test1_CreateOrderSuccessAndStockDecrease() {
        Product laptop = productService.createProduct(
                new Product("Ноутбук Pro", "Описание", "Ноутбуки", new BigDecimal("300000"), 5, "")
        );
        promoCodeService.createPromoCode(
                new PromoCode("SALE10", DiscountType.PERCENT, new BigDecimal("10"), true)
        );

        OrderService.OrderItemRequest item = new OrderService.OrderItemRequest();
        item.setProductId(laptop.getId());
        item.setQuantity(2);

        OrderService.CreateOrderRequest req = new OrderService.CreateOrderRequest();
        req.setCustomerName("Тестовый Клиент");
        req.setPromoCode("SALE10");
        req.setItems(List.of(item));

        Order created = orderService.createOrder(req);

        assertNotNull(created.getId());
        assertEquals(0, new BigDecimal("600000").compareTo(created.getSubtotalAmount()));
        assertEquals(0, new BigDecimal("60000").compareTo(created.getDiscountAmount()));
        assertEquals(0, new BigDecimal("540000").compareTo(created.getTotalAmount()));

        Product updatedLaptop = productService.getProductById(laptop.getId());
        assertEquals(3, updatedLaptop.getStockQuantity());
    }

    @Test
    void test2_InsufficientStockThrowsException() {
        Product camera = productService.createProduct(
                new Product("Веб-камера HD", "Описание", "Периферия", new BigDecimal("15000"), 2, "")
        );

        OrderService.OrderItemRequest item = new OrderService.OrderItemRequest();
        item.setProductId(camera.getId());
        item.setQuantity(5);

        OrderService.CreateOrderRequest req = new OrderService.CreateOrderRequest();
        req.setItems(List.of(item));

        assertThrows(IllegalArgumentException.class, () -> orderService.createOrder(req));
        assertEquals(2, productService.getProductById(camera.getId()).getStockQuantity());
    }

    @Test
    void test3_InvalidPromoCodeAndFixedDiscountCap() {
        assertThrows(IllegalArgumentException.class,
                () -> promoCodeService.validateAndGetPromoCode("UNKNOWN_CODE"));

        PromoCode fixedPromo = promoCodeService.createPromoCode(
                new PromoCode("MINUS500", DiscountType.FIXED, new BigDecimal("500"), true)
        );
        BigDecimal discount = promoCodeService.calculateDiscountAmount(fixedPromo, new BigDecimal("300"));
        assertEquals(0, new BigDecimal("300").compareTo(discount));
    }

    @Test
    void test4_CancelOrderRestoresStock() {
        Product mouse = productService.createProduct(
                new Product("Мышь Wireless", "Описание", "Периферия", new BigDecimal("20000"), 10, "")
        );

        OrderService.OrderItemRequest item = new OrderService.OrderItemRequest();
        item.setProductId(mouse.getId());
        item.setQuantity(4);

        OrderService.CreateOrderRequest req = new OrderService.CreateOrderRequest();
        req.setItems(List.of(item));

        Order order = orderService.createOrder(req);
        assertEquals(6, productService.getProductById(mouse.getId()).getStockQuantity());

        orderService.updateOrderStatus(order.getId(), OrderStatus.CANCELLED);
        assertEquals(10, productService.getProductById(mouse.getId()).getStockQuantity());
    }

    @Test
    void test5_ChangeStockPreventsNegativeQuantity() {
        Product ssd = productService.createProduct(
                new Product("SSD 1 ТБ", "Описание", "Накопители", new BigDecimal("49000"), 3, "")
        );

        productService.changeStock(ssd.getId(), 2);
        assertEquals(5, productService.getProductById(ssd.getId()).getStockQuantity());

        assertThrows(IllegalArgumentException.class, () -> productService.changeStock(ssd.getId(), -10));
    }
}
