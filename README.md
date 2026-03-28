# Remote Administration

Платформа для удаленного администрирования парка ПК с веб-интерфейсом, агентом на целевых машинах, Wake-on-LAN relay, удаленным доступом через браузер и модулем установки ПО.

Проект состоит из нескольких сервисов:
- `server` — основной backend на Spring Boot.
- `frontend` — веб-интерфейс на Vue 3 + Vite.
- `ClientMachine` — агент, который ставится на управляемые ПК.
- `wol-relay` — отдельный relay-сервис для Wake-on-LAN.
- `guacd` + `guacamole` — браузерный удаленный доступ для `VNC`, `RDP`, `SSH`.
- `helm/diplom` и `deployment.yaml` — deployment в Kubernetes.

## Возможности
- учет ПК по группам, статусам и ОС;
- карточка ПК с командами, удаленным доступом и списком программ;
- массовые действия по группе или выбранным ПК;
- автонастройка `VNC`, `RDP`, `Wake-on-LAN`;
- автоматическое развертывание агента через `SSH`;
- хранение и переиспользование учетных данных;
- установка ПО:
  - `winget` на Windows,
  - архивы `MSI/MST`,
  - Linux-пакеты через пакетные менеджеры;
- отчеты:
  - различия ПО по группе,
  - время работы ПК по группе и диапазону `дата + время`,
  - выгрузка отчетов в `xlsx`;
- enrollment token для подключения новых ПК;
- `Swagger/OpenAPI`, `Actuator`, `Prometheus`-метрики.

## Архитектура

```text
Frontend (Vue/Nginx)
        |
        v
Server (Spring Boot) ---- PostgreSQL
   |        |        \
   |        |         \---- Guacamole / guacd
   |        |
   |        \---- WOL relay
   |
   \---- ClientMachine agents on target PCs
```

## Структура репозитория

| Путь | Назначение |
| --- | --- |
| `server/` | основной backend: API, бизнес-логика, отчеты, provisioning, remote desktop, software install |
| `frontend/` | SPA для администрирования |
| `ClientMachine/` | Python-агент для Windows и Linux |
| `wol-relay/` | relay для отправки Wake-on-LAN magic packet |
| `helm/diplom/` | Helm chart для Kubernetes |
| `deployment.yaml` | пример ручного Kubernetes deployment |
| `docker-compose.yml` | локальный запуск всего стека |
| `psp-client/`, `psplinkusb/` | отдельные/вспомогательные PSP-модули, не обязательны для core-платформы |

## Технологии
- Backend: Java 21, Spring Boot 3.5, Spring Web, JPA, Validation, Actuator, Springdoc OpenAPI
- Frontend: Vue 3, Pinia, Vue Router, Vite, axios
- Agent: Python 3.11+
- База данных: PostgreSQL
- Удаленный доступ: Apache Guacamole + guacd
- Контейнеризация: Docker, Docker Compose
- Kubernetes: raw manifests + Helm

## Требования
- Docker и Docker Compose для быстрого локального старта
- Java 21 и Maven wrapper для локальной разработки backend
- Node.js для локальной разработки frontend
- Python 3.11+ для `ClientMachine`
- PostgreSQL 16/17

## Быстрый старт через Docker Compose

Самый простой способ поднять проект локально:

```bash
docker compose up --build
```

После старта будут доступны:
- frontend: `http://localhost:3000`
- server API: `http://localhost:8080`
- Swagger UI: `http://localhost:8080/swagger-ui/index.html`
- Guacamole: `http://localhost:8081`
- WOL relay: `http://localhost:8082`
- PostgreSQL: `localhost:5432`

Compose поднимает:
- `postgres`
- `server`
- `frontend`
- `wol-relay`
- `guacd`
- `guacamole`
- `machineapp` — демонстрационный агент

Важно:
- значения секретов в `docker-compose.yml` являются примером для локальной среды;
- для production их нужно заменить;
- каталог `software-install-storage` должен быть на постоянном томе.

## Локальная разработка

### 1. PostgreSQL

Если не используешь `docker compose`, можно отдельно поднять БД:

```bash
docker compose up -d postgres
```

### 2. Backend

```bash
./server/mvnw -f server/pom.xml spring-boot:run
```

Минимально нужны переменные окружения:

```bash
export DB_URL=jdbc:postgresql://localhost:5432/diplom
export DB_USER=postgres
export DB_PASSWORD=postgres
```

Полезные endpoint'ы:
- `GET /swagger-ui/index.html`
- `GET /v3/api-docs`
- `GET /actuator/health`
- `GET /actuator/prometheus`

### 3. Frontend

```bash
npm --prefix frontend install
npm --prefix frontend run dev -- --host
```

По умолчанию фронтенд использует API, заданный через `VITE_API_URL`.

### 4. WOL relay

```bash
mvn -f wol-relay/pom.xml spring-boot:run
```

### 5. ClientMachine

```bash
python -m venv .venv
source .venv/bin/activate
pip install -r ClientMachine/requirements.txt
python ClientMachine/src/main.py --config ClientMachine/conf.json
```

Пример конфига агента:

```json
{
  "name": "MainPc",
  "ip/url": "https://api.remote-administration.zyzf.space",
  "port_machine": "9876",
  "adapter": "eth0",
  "group": "class1"
}
```

Поля:
- `name` — имя ПК;
- `ip/url` — адрес backend;
- `port_machine` — порт локального REST API агента;
- `adapter` — сетевой интерфейс для MAC/WOL;
- `group` — группа ПК при регистрации.

## Основные переменные окружения

### Server

| Переменная | Назначение |
| --- | --- |
| `DB_URL`, `DB_USER`, `DB_PASSWORD` | подключение к PostgreSQL |
| `HEALTHCHECK_FIXED_RATE_MS` | период опроса ПК |
| `HEALTHCHECK_ASYNC_POOL_SIZE` | пул healthcheck worker'ов |
| `AUTH_TOKEN_SECRET` | секрет токенов веб-аутентификации |
| `AUTH_TOKEN_TTL_HOURS` | TTL токена |
| `AUTH_USER_PASSWORD_LEGACY_SECRET` | legacy-secret для миграции старых паролей |
| `PROVISIONING_CRYPTO_SECRET` | шифрование provisioning credential'ов |
| `PROVISIONING_CLIENT_LATEST_RELEASE_API_URL` | API latest release агента |
| `PROVISIONING_CLIENT_RELEASE_PRIVATE_TOKEN` | private token для скачивания релизов |
| `REMOTE_DESKTOP_ENABLED` | включить интеграцию с Guacamole |
| `REMOTE_DESKTOP_JSON_SECRET_KEY` | секрет JSON-auth для Guacamole |
| `REMOTE_DESKTOP_SESSION_TTL_SEC` | TTL remote desktop session |
| `WOL_RELAY_BASE_URL` | адрес `wol-relay` |
| `SOFTWARE_INSTALL_STORAGE_PATH` | каталог хранения загруженных архивов |
| `SOFTWARE_INSTALL_MAX_UPLOAD_SIZE` | лимит размера upload'ов ПО |

Актуальные значения по умолчанию лежат в:
- [server/src/main/resources/application.properties](/home/zyzf/Code/diplom/server/src/main/resources/application.properties)
- [docker-compose.yml](/home/zyzf/Code/diplom/docker-compose.yml)
- [helm/diplom/values.yaml](/home/zyzf/Code/diplom/helm/diplom/values.yaml)

### Frontend

| Переменная | Назначение |
| --- | --- |
| `VITE_API_URL` | базовый URL backend API |
| `GUACAMOLE_PROXY_URL` | URL reverse-proxy до Guacamole |

### WOL relay

| Переменная | Назначение |
| --- | --- |
| `WOL_RELAY_SERVER_PORT` | HTTP-порт сервиса |

### ClientMachine

| Способ | Назначение |
| --- | --- |
| `--config <path>` | путь к `conf.json` |
| `--service` | запуск как Windows service |
| `--service-name` | имя Windows-сервиса |

## Основные страницы frontend

- `/login` — вход
- `/register` — регистрация
- `/computers` — группы компьютеров, дерево, массовые действия
- `/computers/:id` — карточка конкретного ПК
- `/computers/:id/remote-desktop` — удаленный доступ через браузер
- `/provisioning` — автоматическое развертывание и credential'ы
- `/software-install` — пакеты, архивы, install job
- `/reports/software-diff` — отчет по ПО
- `/reports/uptime` — отчет по времени работы
- `/users` — пользователи

## Возможности backend по модулям

- `user` — пользователи и аутентификация
- `pc` — регистрация ПК, группы, статистика, WOL, uptime report
- `command` — команды на ПК, массовые команды
- `program` — сбор и сравнение установленного ПО
- `provisioning` — credential'ы, enrollment token, задания развертывания
- `remotedesktop` — SSH/RDP/VNC, autosetup, Guacamole session
- `softwareinstall` — пакеты, upload архивов, install job
- `healthcheck` — периодическая проверка доступности агентов

Контроллеры находятся в:
- [server/src/main/java/com/lazydev](/home/zyzf/Code/diplom/server/src/main/java/com/lazydev)

## Kubernetes

В репозитории есть два варианта деплоя:

### 1. Готовый manifest

Файл:
- [deployment.yaml](/home/zyzf/Code/diplom/deployment.yaml)

Применение:

```bash
kubectl apply -f deployment.yaml
```

Он поднимает:
- namespace
- secret'ы
- `server`
- `frontend`
- `wol-relay`
- `guacd`
- `guacamole`
- PVC для `software-install-storage`

### 2. Helm chart

Chart:
- [helm/diplom/Chart.yaml](/home/zyzf/Code/diplom/helm/diplom/Chart.yaml)
- [helm/diplom/values.yaml](/home/zyzf/Code/diplom/helm/diplom/values.yaml)

Установка:

```bash
helm upgrade --install diplom ./helm/diplom -n diplom --create-namespace
```

Перед деплоем обязательно проверь:
- secret'ы БД;
- `AUTH_TOKEN_SECRET`;
- `PROVISIONING_CRYPTO_SECRET`;
- `REMOTE_DESKTOP_JSON_SECRET_KEY`;
- ingress host'ы;
- storage class и размер PVC;
- пути/URL для скачивания релизов `ClientMachine`.

## Тесты и проверка

### Backend

```bash
./server/mvnw -f server/pom.xml clean test
```

Для unit/integration тестов backend использует Testcontainers, поэтому нужен доступный Docker.

### Frontend

```bash
npm --prefix frontend run build
```

### ClientMachine

```bash
python -m compileall ClientMachine/src
```

### WOL relay

```bash
mvn -f wol-relay/pom.xml test
```

## Особенности эксплуатации

### Remote Desktop
- Для browser-based удаленного доступа нужны `guacd` и `guacamole`.
- Для backend должен быть включен `REMOTE_DESKTOP_ENABLED=true`.
- Для Guacamole JSON auth нужен `REMOTE_DESKTOP_JSON_SECRET_KEY`.

### Software Install
- Загруженные архивы хранятся на файловой системе backend.
- Для production нужен постоянный volume.
- Список пакетов теперь грузится быстро, а содержимое архивов догружается лениво по запросу.

### Горизонтальное масштабирование

`frontend` масштабируется относительно просто, но `server` сейчас следует считать single-replica сервисом, если не вынесены наружу:
- хранилище архивов ПО,
- фоновые job'ы,
- scheduler/healthcheck.

Именно поэтому в текущих манифестах и Helm по умолчанию у backend `replicaCount: 1`.

## Полезные файлы

- [docker-compose.yml](/home/zyzf/Code/diplom/docker-compose.yml)
- [deployment.yaml](/home/zyzf/Code/diplom/deployment.yaml)
- [server/src/main/resources/application.properties](/home/zyzf/Code/diplom/server/src/main/resources/application.properties)
- [wol-relay/src/main/resources/application.properties](/home/zyzf/Code/diplom/wol-relay/src/main/resources/application.properties)
- [frontend/package.json](/home/zyzf/Code/diplom/frontend/package.json)
- [ClientMachine/conf.json](/home/zyzf/Code/diplom/ClientMachine/conf.json)

## Статус проекта

Проект активно развивается. В репозитории есть и production-ориентированные части, и вспомогательные/экспериментальные директории. Для быстрого старта и оценки платформы лучше всего использовать `docker-compose.yml`, а для production Kubernetes — Helm chart из `helm/diplom`.
