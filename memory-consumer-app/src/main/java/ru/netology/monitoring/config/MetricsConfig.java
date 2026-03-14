package ru.netology.monitoring.config;

import org.springframework.context.annotation.Configuration;

/**
 * Конфигурация кастомных метрик.
 * Счётчики вызовов контроллера создаются в контроллере через MeterRegistry с тегами по эндпоинтам.
 */
@Configuration
public class MetricsConfig {
}
