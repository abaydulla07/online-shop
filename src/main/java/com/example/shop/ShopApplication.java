package com.example.shop;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * Главный класс запуска Spring Boot приложения.
 * Аннотация @SpringBootApplication автоматически сканирует все пакеты
 * (entity, repository, service, controller) и настраивает веб-сервер.
 */
@SpringBootApplication
public class ShopApplication {

    public static void main(String[] args) {
        SpringApplication.run(ShopApplication.class, args);
        System.out.println("====================================================");
        System.out.println("Интернет-магазин запущен: http://localhost:8080");
        System.out.println("Консоль базы данных H2:   http://localhost:8080/h2-console");
        System.out.println("====================================================");
    }
}
