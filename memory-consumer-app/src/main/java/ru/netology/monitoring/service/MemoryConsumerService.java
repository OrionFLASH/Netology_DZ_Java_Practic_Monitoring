package ru.netology.monitoring.service;

import jakarta.annotation.PostConstruct;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

/**
 * Сервис для эмуляции высокого потребления оперативной памяти.
 * Периодически выделяет и удерживает блоки памяти (byte[]),
 * что приводит к росту использования heap для демонстрации метрик в Prometheus/Grafana.
 */
@Service
public class MemoryConsumerService {

    /**
     * Список удерживаемых массивов байт для намеренного потребления памяти.
     * Каждый элемент — массив размером около 1 МБ.
     */
    private final List<byte[]> memoryChunks = new ArrayList<>();

    /**
     * Размер одного блока в байтах (1 МБ).
     */
    private static final int CHUNK_SIZE = 1024 * 1024;

    /**
     * Максимальное количество блоков для ограничения роста (например, ~500 МБ).
     */
    private static final int MAX_CHUNKS = 500;

    @PostConstruct
    void init() {
        // Начальное выделение памяти при старте приложения
        allocateChunk();
    }

    /**
     * По расписанию добавляет новый блок памяти для эмуляции нагрузки.
     * Вызывается каждые 2 секунды до достижения MAX_CHUNKS.
     */
    @Scheduled(fixedRate = 2000)
    public void consumeMemory() {
        if (memoryChunks.size() < MAX_CHUNKS) {
            allocateChunk();
        }
    }

    /**
     * Выделяет один блок памяти (1 МБ) и добавляет его в список.
     */
    private void allocateChunk() {
        memoryChunks.add(new byte[CHUNK_SIZE]);
    }

    /**
     * Возвращает текущее количество удерживаемых блоков (для метрик/отладки).
     */
    public int getChunkCount() {
        return memoryChunks.size();
    }
}
