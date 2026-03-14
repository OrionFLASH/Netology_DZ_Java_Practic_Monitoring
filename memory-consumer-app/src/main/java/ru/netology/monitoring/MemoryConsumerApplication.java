package ru.netology.monitoring;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

/**
 * Точка входа приложения.
 * Приложение эмулирует высокое потребление оперативной памяти
 * и предоставляет метрики через Spring Boot Actuator для сбора Prometheus.
 */
@SpringBootApplication
@EnableScheduling
public class MemoryConsumerApplication {

    public static void main(String[] args) {
        SpringApplication.run(MemoryConsumerApplication.class, args);
    }
}
