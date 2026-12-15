package com.example.shop;

import com.example.shop.entity.DiscountType;
import com.example.shop.entity.Product;
import com.example.shop.entity.PromoCode;
import com.example.shop.repository.ProductRepository;
import com.example.shop.repository.PromoCodeRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;

/**
 * Класс начального заполнения базы данных (CommandLineRunner).
 * Метод run() автоматически выполняется один раз сразу после запуска Spring Boot.
 * Добавляет тестовые товары и рабочие промокоды, чтобы магазин был готов к работе.
 */
@Component
public class DataInitializer implements CommandLineRunner {

    private final ProductRepository productRepository;
    private final PromoCodeRepository promoCodeRepository;

    public DataInitializer(ProductRepository productRepository, PromoCodeRepository promoCodeRepository) {
        this.productRepository = productRepository;
        this.promoCodeRepository = promoCodeRepository;
    }

    @Override
    public void run(String... args) {
        // Заполняем базу товарами только если таблица пуста
        if (productRepository.count() == 0) {
            productRepository.save(new Product(
                    "Ноутбук UltraBook Pro 14",
                    "Лёгкий алюминиевый ноутбук для учёбы и разработки: 16 ГБ ОЗУ, SSD 512 ГБ, IPS-экран.",
                    "Ноутбуки",
                    new BigDecimal("420000"),
                    5,
                    createSvgPlaceholder("#2563eb", "Ноутбук")
            ));

            productRepository.save(new Product(
                    "Беспроводные наушники SoundMax",
                    "Активное шумоподавление (ANC), до 35 часов работы без подзарядки, Bluetooth 5.3.",
                    "Аудио",
                    new BigDecimal("45000"),
                    12,
                    createSvgPlaceholder("#7c3aed", "Наушники")
            ));

            productRepository.save(new Product(
                    "Механическая клавиатура KeyChron K2",
                    "Компактная 75% механика с тактильными переключателями и белой подсветкой клавиш.",
                    "Периферия",
                    new BigDecimal("38500"),
                    8,
                    createSvgPlaceholder("#059669", "Клавиатура")
            ));

            productRepository.save(new Product(
                    "Игровая мышь HyperClick Wireless",
                    "Сверхлёгкий корпус 58 г, оптический сенсор 26000 DPI, работа по радиоканалу 2.4 ГГц.",
                    "Периферия",
                    new BigDecimal("24900"),
                    15,
                    createSvgPlaceholder("#d97706", "Мышь")
            ));

            productRepository.save(new Product(
                    "Монитор 27\" 2K IPS 165Hz",
                    "Чёткая матрица QHD (2560x1440), частота обновления 165 Гц, регулировка по высоте.",
                    "Мониторы",
                    new BigDecimal("135000"),
                    4,
                    createSvgPlaceholder("#0891b2", "Монитор")
            ));

            productRepository.save(new Product(
                    "Умные часы FitWatch Active",
                    "AMOLED-экран, мониторинг пульса и сна, влагозащита IP68, 100+ спортивных режимов.",
                    "Гаджеты",
                    new BigDecimal("32000"),
                    10,
                    createSvgPlaceholder("#db2777", "Смарт-часы")
            ));

            productRepository.save(new Product(
                    "Внешний SSD накопитель 1 ТБ",
                    "Скорость чтения до 1050 МБ/с, ударопрочный металлический корпус, кабель USB-C в комплекте.",
                    "Накопители",
                    new BigDecimal("49000"),
                    7,
                    createSvgPlaceholder("#4f46e5", "SSD 1 ТБ")
            ));

            productRepository.save(new Product(
                    "Веб-камера FullHD 1080p Stream",
                    "Автофокус, встроенный стереомикрофон с шумоподавлением и защитная шторка.",
                    "Периферия",
                    new BigDecimal("18500"),
                    2,
                    createSvgPlaceholder("#dc2626", "Веб-камера")
            ));
        }

        // Добавляем 2 рабочих промокода
        if (promoCodeRepository.count() == 0) {
            promoCodeRepository.save(new PromoCode("SALE10", DiscountType.PERCENT, new BigDecimal("10"), true));
            promoCodeRepository.save(new PromoCode("MINUS500", DiscountType.FIXED, new BigDecimal("500"), true));
        }
    }

    /**
     * Вспомогательный метод: генерирует аккуратную SVG-заглушку в формате Data URI,
     * чтобы картинки товаров красиво отображались даже без доступа к интернету.
     */
    public static String createSvgPlaceholder(String bgColor, String label) {
        String svg = "<svg xmlns='http://www.w3.org/2000/svg' width='400' height='260' viewBox='0 0 400 260'>"
                + "<rect width='400' height='260' fill='" + bgColor + "'/>"
                + "<circle cx='340' cy='40' r='70' fill='rgba(255,255,255,0.12)'/>"
                + "<circle cx='60' cy='230' r='90' fill='rgba(255,255,255,0.08)'/>"
                + "<text x='50%' y='52%' dominant-baseline='middle' text-anchor='middle' "
                + "fill='#ffffff' font-family='Arial, sans-serif' font-size='26' font-weight='bold'>"
                + label + "</text></svg>";
        return "data:image/svg+xml;utf8," + svg.replace("#", "%23");
    }
}
