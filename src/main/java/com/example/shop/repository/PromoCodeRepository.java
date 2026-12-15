package com.example.shop.repository;

import com.example.shop.entity.PromoCode;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

/**
 * Репозиторий для работы с таблицей промокодов (promo_codes).
 */
@Repository
public interface PromoCodeRepository extends JpaRepository<PromoCode, Long> {

    // Поиск промокода по его строковому значению без учёта регистра
    Optional<PromoCode> findByCodeIgnoreCase(String code);
}
