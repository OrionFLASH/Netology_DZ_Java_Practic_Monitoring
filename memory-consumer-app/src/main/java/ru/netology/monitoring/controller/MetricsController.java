package ru.netology.monitoring.controller;

import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import ru.netology.monitoring.service.MemoryConsumerService;

import java.util.Map;

/**
 * Контроллер с эндпоинтами, возвращающими разные HTTP-коды ответа (200, 404, 500),
 * и методом для снятия кастомной метрики — счётчика вызовов методов контроллера.
 */
@RestController
@RequestMapping("/api")
public class MetricsController {

    private static final String METRIC_NAME = "controller_calls_total";

    private final MeterRegistry meterRegistry;
    private final MemoryConsumerService memoryConsumerService;

    public MetricsController(MeterRegistry meterRegistry,
                             MemoryConsumerService memoryConsumerService) {
        this.meterRegistry = meterRegistry;
        this.memoryConsumerService = memoryConsumerService;
    }

    /**
     * Успешный ответ — HTTP 200.
     * Увеличивает кастомную метрику controller_calls_total с тегом endpoint=ok.
     */
    @GetMapping("/ok")
    public ResponseEntity<Map<String, String>> ok() {
        meterRegistry.counter(METRIC_NAME, "endpoint", "ok").increment();
        return ResponseEntity.ok(Map.of("status", "ok", "message", "Успешный ответ"));
    }

    /**
     * Ответ «не найдено» — HTTP 404.
     * Увеличивает кастомную метрику с тегом endpoint=not_found.
     */
    @GetMapping("/not-found")
    public ResponseEntity<Map<String, String>> notFound() {
        meterRegistry.counter(METRIC_NAME, "endpoint", "not_found").increment();
        return ResponseEntity.status(HttpStatus.NOT_FOUND)
                .body(Map.of("status", "error", "message", "Ресурс не найден"));
    }

    /**
     * Внутренняя ошибка сервера — HTTP 500.
     * Увеличивает кастомную метрику с тегом endpoint=error.
     */
    @GetMapping("/error")
    public ResponseEntity<Map<String, String>> error() {
        meterRegistry.counter(METRIC_NAME, "endpoint", "error").increment();
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                .body(Map.of("status", "error", "message", "Внутренняя ошибка сервера"));
    }

    /**
     * Эндпоинт для снятия кастомной метрики: увеличивает счётчик вызовов с тегом endpoint=metric.
     * Возвращает 200 и суммарное количество вызовов по всем эндпоинтам (для проверки).
     * Метрика controller_calls_total доступна на /actuator/prometheus.
     */
    @GetMapping("/metric")
    public ResponseEntity<Map<String, Object>> recordMetric() {
        meterRegistry.counter(METRIC_NAME, "endpoint", "metric").increment();
        double totalCalls = meterRegistry.find(METRIC_NAME).counters().stream()
                .mapToDouble(Counter::count)
                .sum();
        int chunks = memoryConsumerService.getChunkCount();
        return ResponseEntity.ok(Map.of(
                "controller_calls_total", totalCalls,
                "memory_chunks_held", chunks,
                "message", "Кастомная метрика зафиксирована"
        ));
    }
}
