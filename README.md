# Учебный проект: мониторинг (Spring Boot Actuator, Prometheus, Grafana)

Учебный проект по курсу Нетологии: приложение на Java с эмуляцией высокого потребления памяти, экспортом метрик в Prometheus и дашбордом в Grafana. Задание и материалы хранятся в каталоге `Docs/`.

## Назначение проекта

- **Приложение** — Spring Boot с Actuator и эндпоинтом метрик в формате Prometheus; алгоритм, потребляющий оперативную память; контроллер с кодами ответа 200, 404, 500 и кастомной метрикой вызовов.
- **Стек** — приложение, Prometheus и Grafana запускаются через `docker compose` одной командой; конфигурации (включая алерты и дашборд) заданы в файлах репозитория.

## Структура проекта

```
.
├── memory-consumer-app/          # Spring Boot приложение
│   ├── src/main/java/ru/netology/monitoring/
│   │   ├── MemoryConsumerApplication.java
│   │   ├── config/MetricsConfig.java
│   │   ├── controller/MetricsController.java
│   │   └── service/MemoryConsumerService.java
│   ├── src/main/resources/application.yml
│   ├── pom.xml
│   └── Dockerfile
├── prometheus/
│   ├── prometheus.yml            # Конфиг сбора метрик
│   └── alerts.yml                # Правила алертов
├── grafana/
│   └── provisioning/
│       ├── datasources/datasource.yml   # Источник данных Prometheus
│       └── dashboards/
│           ├── dashboard.yml            # Загрузка дашбордов
│           └── my-dashboard.json       # Дашборд с графиками
├── docker-compose.yml
├── Docs/
│   └── assignment.md            # Исходное задание
└── README.md
```

- **Код приложения** — в `memory-consumer-app/src/`.
- **Конфигурация Prometheus** — `prometheus/prometheus.yml`, алерты — `prometheus/alerts.yml`.
- **Конфигурация Grafana** — `grafana/provisioning/`: источник данных (Prometheus), загрузка дашбордов и сам дашборд в JSON.

## Установка и запуск

**Требования:** Docker и Docker Compose.

1. Клонировать репозиторий и перейти в корень проекта.
2. Запустить все сервисы одной командой:

```bash
docker compose up --build
```

Дополнительных настроек не требуется: приложение собирается, Prometheus и Grafana поднимаются с конфигами из репозитория.

После запуска:

- **Приложение:** <http://localhost:8080>  
  - Успешный ответ: `GET /api/ok` (200)  
  - Не найдено: `GET /api/not-found` (404)  
  - Ошибка сервера: `GET /api/error` (500)  
  - Снятие кастомной метрики: `GET /api/metric` (200)  
  - Метрики Prometheus: <http://localhost:8080/actuator/prometheus>
- **Prometheus:** <http://localhost:9090> — целевой объект `memory-consumer-app`, алерты в разделе Alerts.
- **Grafana:** <http://localhost:3000> — логин `admin`, пароль `admin`. Дашборд «Memory Consumer App — метрики» загружается автоматически.

## Описание решения

### Приложение

- **Spring Boot Actuator** и **Micrometer Prometheus** — метрики доступны по пути `/actuator/prometheus`.
- **Потребление памяти** — сервис `MemoryConsumerService` по расписанию выделяет блоки по 1 МБ (до заданного лимита), чтобы наглядно увеличить heap и сработать алерт по памяти.
- **Контроллер** — три метода с кодами 200, 404, 500 и один метод `/api/metric`, при каждом вызове увеличивающий счётчик вызовов (кастомная метрика `controller_calls_total` с тегом `endpoint`).

### Prometheus

- Скрейп приложения по `http://app:8080/actuator/prometheus` каждые 15 секунд.
- В `alerts.yml` заданы правила:
  - **HighJvmMemoryUsage** — срабатывает, когда суммарное использование heap JVM превышает 300 МБ в течение 1 минуты.
  - **AppScrapeDown** — срабатывает, если приложение недоступно для сбора метрик более 30 секунд.

### Grafana

- Источник данных Prometheus задаётся в `provisioning/datasources/datasource.yml`.
- Дашборд подключается через `provisioning/dashboards/dashboard.yml` и описан в `my-dashboard.json`.
- На дашборде: JVM heap (использованная память), кастомная метрика `controller_calls_total` по эндпоинтам, HTTP-запросы по URI и статусу, JVM memory по областям.

## Основные переменные и компоненты

| Компонент | Назначение |
|-----------|------------|
| `MemoryConsumerService` | Периодически выделяет блоки по 1 МБ для эмуляции потребления памяти. |
| `MetricsController` | Эндпоинты `/api/ok`, `/api/not-found`, `/api/error`, `/api/metric`; инкремент счётчика `controller_calls_total` с тегом `endpoint`. |
| `controller_calls_total` | Кастомная метрика (Micrometer Counter) — количество вызовов методов контроллера по эндпоинтам. |
| `prometheus.yml` | `scrape_configs` для приложения, `rule_files` для алертов. |
| `alerts.yml` | Правила HighJvmMemoryUsage (heap > 300 МБ) и AppScrapeDown (приложение недоступно). |
| `datasource.yml` | Provisioning источника данных Prometheus в Grafana. |
| `my-dashboard.json` | Панели: JVM heap, controller_calls_total, HTTP-запросы, JVM memory по областям. |

## Проверка результата

1. **Метрики в Prometheus:** открыть <http://localhost:9090/targets> — цель `memory-consumer-app` в состоянии UP; в Graph выполнить запросы `jvm_memory_used_bytes`, `controller_calls_total`.
2. **Метрики в Grafana:** войти в Grafana, открыть дашборд «Memory Consumer App — метрики», убедиться, что графики заполняются (при необходимости вызвать несколько раз `/api/ok`, `/api/metric` и т.д.).
3. **Алерты:** дать приложению поработать несколько минут (память будет расти); в Prometheus → Alerts ожидать перехода правила HighJvmMemoryUsage в состояние Firing при превышении порога по heap. AppScrapeDown можно проверить, остановив контейнер приложения.

### Быстрая проверка из терминала (при запущенном стеке)

```bash
# Коды ответа контроллера (200, 404, 500)
curl -s -o /dev/null -w "%{http_code}" http://localhost:8080/api/ok       # 200
curl -s -o /dev/null -w "%{http_code}" http://localhost:8080/api/not-found # 404
curl -s -o /dev/null -w "%{http_code}" http://localhost:8080/api/error    # 500

# Кастомная метрика в Actuator
curl -s http://localhost:8080/actuator/prometheus | grep controller_calls_total

# Prometheus собирает метрики
curl -s 'http://localhost:9090/api/v1/query?query=controller_calls_total' | head -c 300

# Состояние алертов (ожидается firing для HighJvmMemoryUsage при heap > 300 МБ)
curl -s "http://localhost:9090/api/v1/rules" | grep -E '"name"|"state"'
```

## История версий

- **1.0** — Реализация задания: Spring Boot приложение с Actuator и потреблением памяти; контроллер с кодами 200/404/500 и кастомной метрикой; docker-compose с приложением, Prometheus и Grafana; конфигурации Prometheus (сбор метрик и алерты) и Grafana (datasource, дашборд); запуск одной командой `docker compose up --build`.
- **1.1** — Проверка соответствия заданию; добавлен раздел «Быстрая проверка из терминала» в README; актуализирована документация.
