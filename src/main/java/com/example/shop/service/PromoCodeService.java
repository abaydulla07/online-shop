package com.example.shop.service;

import com.example.shop.entity.DiscountType;
import com.example.shop.entity.PromoCode;
import com.example.shop.repository.PromoCodeRepository;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import java.util.Optional;

/**
 * Сервис для управления промокодами и расчёта размера скидки.
 */
@Service
public class PromoCodeService {

    private final PromoCodeRepository promoCodeRepository;

    public PromoCodeService(PromoCodeRepository promoCodeRepository) {
        this.promoCodeRepository = promoCodeRepository;
    }

    /**
     * Получить список всех промокодов (для админки).
     */
    public List<PromoCode> getAllPromoCodes() {
        return promoCodeRepository.findAll();
    }

    /**
     * Создать новый промокод.
     */
    public PromoCode createPromoCode(PromoCode promoCode) {
        if (promoCode.getCode() == null || promoCode.getCode().trim().isEmpty()) {
            throw new IllegalArgumentException("Код промокода не может быть пустым.");
        }
        String normalizedCode = promoCode.getCode().trim().toUpperCase();

        // Проверяем, что такого промокода ещё нет
        Optional<PromoCode> existing = promoCodeRepository.findByCodeIgnoreCase(normalizedCode);
        if (existing.isPresent()) {
            throw new IllegalArgumentException("Промокод «" + normalizedCode + "» уже существует.");
        }

        if (promoCode.getDiscountType() == null) {
            throw new IllegalArgumentException("Необходимо указать тип скидки (PERCENT или FIXED).");
        }
        if (promoCode.getDiscountValue() == null || promoCode.getDiscountValue().compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("Размер скидки должен быть больше 0.");
        }
        if (promoCode.getDiscountType() == DiscountType.PERCENT
                && promoCode.getDiscountValue().compareTo(BigDecimal.valueOf(100)) > 0) {
            throw new IllegalArgumentException("Процентная скидка не может превышать 100%.");
        }

        promoCode.setCode(normalizedCode);
        return promoCodeRepository.save(promoCode);
    }

    /**
     * Переключение активности промокода (включить / выключить).
     */
    public PromoCode togglePromoCode(Long id) {
        PromoCode promoCode = promoCodeRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Промокод с ID " + id + " не найден."));
        promoCode.setActive(!promoCode.isActive());
        return promoCodeRepository.save(promoCode);
    }

    /**
     * Удаление промокода.
     */
    public void deletePromoCode(Long id) {
        if (!promoCodeRepository.existsById(id)) {
            throw new IllegalArgumentException("Промокод с ID " + id + " не найден.");
        }
        promoCodeRepository.deleteById(id);
    }

    /**
     * Проверка промокода при вводе в корзине покупателя.
     * Возвращает объект PromoCode, если он существует и активен.
     */
    public PromoCode validateAndGetPromoCode(String code) {
        if (code == null || code.trim().isEmpty()) {
            throw new IllegalArgumentException("Введите код промокода.");
        }

        PromoCode promoCode = promoCodeRepository.findByCodeIgnoreCase(code.trim())
                .orElseThrow(() -> new IllegalArgumentException("Промокод «" + code.trim() + "» не найден."));

        if (!promoCode.isActive()) {
            throw new IllegalArgumentException("Промокод «" + promoCode.getCode() + "» сейчас неактивен.");
        }

        return promoCode;
    }

    /**
     * Расчёт суммы скидки в денежном выражении для заданной суммы заказа (subtotal).
     */
    public BigDecimal calculateDiscountAmount(PromoCode promoCode, BigDecimal subtotal) {
        if (promoCode == null || subtotal == null || subtotal.compareTo(BigDecimal.ZERO) <= 0) {
            return BigDecimal.ZERO;
        }

        BigDecimal discount;
        if (promoCode.getDiscountType() == DiscountType.PERCENT) {
            // Скидка в процентах: subtotal * discountValue / 100
            discount = subtotal
                    .multiply(promoCode.getDiscountValue())
                    .divide(BigDecimal.valueOf(100), 2, RoundingMode.HALF_UP);
        } else {
            // Фиксированная скидка
            discount = promoCode.getDiscountValue();
        }

        // Скидка не может превышать общую стоимость товаров (итоговая сумма не уходит в минус)
        if (discount.compareTo(subtotal) > 0) {
            discount = subtotal;
        }

        return discount;
    }
}
