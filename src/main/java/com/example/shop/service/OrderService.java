package com.example.shop.service;

import com.example.shop.entity.*;
import com.example.shop.repository.OrderRepository;
import com.example.shop.repository.ProductRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

/**
 * Сервис оформления и управления заказами.
 * Ключевой метод createOrder() выполняется внутри транзакции (@Transactional),
 * что гарантирует целостность данных при проверке и списании складских остатков.
 */
@Service
public class OrderService {

    private final OrderRepository orderRepository;
    private final ProductRepository productRepository;
    private final PromoCodeService promoCodeService;

    public OrderService(OrderRepository orderRepository,
                        ProductRepository productRepository,
                        PromoCodeService promoCodeService) {
        this.orderRepository = orderRepository;
        this.productRepository = productRepository;
        this.promoCodeService = promoCodeService;
    }

    /**
     * Получить все заказы (от новых к старым).
     */
    public List<Order> getAllOrders() {
        return orderRepository.findAllByOrderByCreatedAtDesc();
    }

    /**
     * Оформление нового заказа в единой транзакции.
     * Если хотя бы для одного товара не хватит остатка на складе или промокод окажется неверным,
     * выбросится исключение, и Spring автоматически откатит все изменения в базе данных.
     */
    @Transactional
    public Order createOrder(CreateOrderRequest request) {
        if (request == null || request.getItems() == null || request.getItems().isEmpty()) {
            throw new IllegalArgumentException("Корзина пуста. Добавьте хотя бы один товар для оформления заказа.");
        }

        Order order = new Order();
        String customer = (request.getCustomerName() != null && !request.getCustomerName().trim().isEmpty())
                ? request.getCustomerName().trim()
                : "Покупатель";
        order.setCustomerName(customer);
        order.setCreatedAt(LocalDateTime.now());
        order.setStatus(OrderStatus.NEW);

        BigDecimal subtotal = BigDecimal.ZERO;

        // Проходим по каждой позиции из корзины в классическом цикле for
        for (int i = 0; i < request.getItems().size(); i++) {
            OrderItemRequest itemReq = request.getItems().get(i);

            if (itemReq.getQuantity() == null || itemReq.getQuantity() <= 0) {
                throw new IllegalArgumentException("Количество товара в заказе должно быть больше 0.");
            }

            Product product = productRepository.findById(itemReq.getProductId())
                    .orElseThrow(() -> new IllegalArgumentException("Товар с ID " + itemReq.getProductId() + " не найден."));

            // Проверяем, достаточно ли товара на складе
            if (product.getStockQuantity() < itemReq.getQuantity()) {
                throw new IllegalArgumentException(
                        "Недостаточно товара «" + product.getName() + "» на складе. " +
                        "Запрошено: " + itemReq.getQuantity() + ", доступно: " + product.getStockQuantity() + "."
                );
            }

            // Уменьшаем остаток товара на складе и сохраняем
            product.setStockQuantity(product.getStockQuantity() - itemReq.getQuantity());
            productRepository.save(product);

            // Создаём позицию заказа с фиксацией текущей цены (priceAtPurchase)
            OrderItem orderItem = new OrderItem(product, itemReq.getQuantity(), product.getPrice());
            order.addItem(orderItem);

            // Прибавляем стоимость позиции к сумме заказа
            BigDecimal itemTotal = product.getPrice().multiply(BigDecimal.valueOf(itemReq.getQuantity()));
            subtotal = subtotal.add(itemTotal);
        }

        // Проверяем и применяем промокод, если покупатель его ввёл
        BigDecimal discountAmount = BigDecimal.ZERO;
        if (request.getPromoCode() != null && !request.getPromoCode().trim().isEmpty()) {
            PromoCode promoCode = promoCodeService.validateAndGetPromoCode(request.getPromoCode());
            discountAmount = promoCodeService.calculateDiscountAmount(promoCode, subtotal);
            order.setAppliedPromoCode(promoCode.getCode());
        }

        BigDecimal totalAmount = subtotal.subtract(discountAmount);
        if (totalAmount.compareTo(BigDecimal.ZERO) < 0) {
            totalAmount = BigDecimal.ZERO;
        }

        order.setSubtotalAmount(subtotal);
        order.setDiscountAmount(discountAmount);
        order.setTotalAmount(totalAmount);

        return orderRepository.save(order);
    }

    /**
     * Изменение статуса заказа (NEW, PAID, CANCELLED).
     * При переводе заказа в статус CANCELLED товары автоматически возвращаются на склад.
     */
    @Transactional
    public Order updateOrderStatus(Long orderId, OrderStatus newStatus) {
        if (newStatus == null) {
            throw new IllegalArgumentException("Необходимо указать новый статус заказа.");
        }

        Order order = orderRepository.findById(orderId)
                .orElseThrow(() -> new IllegalArgumentException("Заказ №" + orderId + " не найден."));

        OrderStatus currentStatus = order.getStatus();

        // Если статус не изменился — просто возвращаем заказ
        if (currentStatus == newStatus) {
            return order;
        }

        // Защита от повторной отмены или восстановления отменённого заказа
        if (currentStatus == OrderStatus.CANCELLED) {
            throw new IllegalArgumentException("Отменённый заказ нельзя перевести в другой статус.");
        }

        // Если заказ отменяется — возвращаем все товары из заказа обратно на склад
        if (newStatus == OrderStatus.CANCELLED) {
            List<OrderItem> items = order.getItems();
            for (int i = 0; i < items.size(); i++) {
                OrderItem item = items.get(i);
                Product product = item.getProduct();
                if (product != null) {
                    product.setStockQuantity(product.getStockQuantity() + item.getQuantity());
                    productRepository.save(product);
                }
            }
        }

        order.setStatus(newStatus);
        return orderRepository.save(order);
    }

    /**
     * Вспомогательный класс входных данных для оформления заказа (JSON от фронтенда).
     */
    public static class CreateOrderRequest {
        private String customerName;
        private String promoCode;
        private List<OrderItemRequest> items;

        public String getCustomerName() {
            return customerName;
        }

        public void setCustomerName(String customerName) {
            this.customerName = customerName;
        }

        public String getPromoCode() {
            return promoCode;
        }

        public void setPromoCode(String promoCode) {
            this.promoCode = promoCode;
        }

        public List<OrderItemRequest> getItems() {
            return items;
        }

        public void setItems(List<OrderItemRequest> items) {
            this.items = items;
        }
    }

    /**
     * Вспомогательный класс одной позиции в запросе на создание заказа.
     */
    public static class OrderItemRequest {
        private Long productId;
        private Integer quantity;

        public Long getProductId() {
            return productId;
        }

        public void setProductId(Long productId) {
            this.productId = productId;
        }

        public Integer getQuantity() {
            return quantity;
        }

        public void setQuantity(Integer quantity) {
            this.quantity = quantity;
        }
    }
}
