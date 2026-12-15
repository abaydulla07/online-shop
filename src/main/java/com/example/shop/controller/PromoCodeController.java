package com.example.shop.controller;

import com.example.shop.entity.PromoCode;
import com.example.shop.service.PromoCodeService;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/**
 * REST-контроллер для управления промокодами и их проверки в корзине.
 * Базовый URL: /api/promocodes
 */
@RestController
@RequestMapping("/api/promocodes")
public class PromoCodeController {

    private final PromoCodeService promoCodeService;

    public PromoCodeController(PromoCodeService promoCodeService) {
        this.promoCodeService = promoCodeService;
    }

    // Получить все промокоды (админка)
    @GetMapping
    public List<PromoCode> getAllPromoCodes() {
        return promoCodeService.getAllPromoCodes();
    }

    // Проверить промокод при вводе в корзине покупателя
    @GetMapping("/validate")
    public PromoCode validatePromoCode(@RequestParam String code) {
        return promoCodeService.validateAndGetPromoCode(code);
    }

    // Создать новый промокод (админка)
    @PostMapping
    public PromoCode createPromoCode(@RequestBody PromoCode promoCode) {
        return promoCodeService.createPromoCode(promoCode);
    }

    // Включить / выключить активность промокода (админка)
    @PatchMapping("/{id}/toggle")
    public PromoCode togglePromoCode(@PathVariable Long id) {
        return promoCodeService.togglePromoCode(id);
    }

    // Удалить промокод (админка)
    @DeleteMapping("/{id}")
    public Map<String, String> deletePromoCode(@PathVariable Long id) {
        promoCodeService.deletePromoCode(id);
        return Map.of("message", "Промокод успешно удалён.");
    }
}
