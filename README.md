# Bank

Bank — учебный Java-бэкенд банковского приложения. Через HTTP API клиент может зарегистрироваться, войти, посмотреть свой профиль и справочник отделений. Сервисный слой также поддерживает открытие и закрытие счетов, пополнение, списание и переводы. Веб-маршруты для операций со счетами и рабочее место сотрудника запланированы.

## Технологии

Java 21, Spring Boot 4.2, Spring MVC, встроенный Tomcat, PostgreSQL 16, JDBC и HikariCP. JSON обрабатывает Jackson 3, входные данные проверяет Jakarta Bean Validation. Сборка на Maven, логирование через Log4j2, тесты на JUnit, Mockito и Testcontainers.

## Быстрый запуск через Docker Compose

Понадобятся Docker и Docker Compose. Создай в корне проекта файл `.env` с данными для локальной базы. Значения ниже предназначены для учебного запуска.

```dotenv
POSTGRES_DB=bank
POSTGRES_USER=bank
POSTGRES_PASSWORD=local-bank-password
```

Запусти базу и приложение:

```sh
docker compose up --build -d
curl -i http://localhost:8080/actuator/health
```

При исправном запуске Actuator вернёт `200` и `{"status":"UP"}`. Compose передаёт приложению настройки подключения и запускает его после проверки готовности PostgreSQL.

При первой инициализации тома PostgreSQL загружает [schema.sql](src/main/resources/schema.sql) с таблицами и справочниками. Данные хранятся в томе `pgdata`. Для существующего тома изменения схемы применяются отдельно. Остановить сервисы с сохранением данных можно командой `docker compose down`.

### Запуск Java локально

Понадобятся JDK 21, Maven и PostgreSQL. Можно поднять только базу командой `docker compose up -d db`. Если используешь отдельный PostgreSQL, сначала создай пустую базу и примени к ней [schema.sql](src/main/resources/schema.sql).

В тот же `.env` добавь параметры приложения со значениями своей БД:

```dotenv
DB_HOST=localhost
DB_PORT=5432
DB_NAME=bank
DB_USER=bank
DB_PASSWORD=local-bank-password
```

```sh
mvn package
java -jar target/Bank-1.0-SNAPSHOT.jar
```

Приложение читает `.env` из рабочего каталога, поэтому запускай JAR из корня проекта. Настройки описаны в [application.yml](src/main/resources/application.yml). Файл `.env` исключён из Git.

## HTTP API

| Метод и путь | Требуется сессия | Результат |
|---|---|---|
| `POST /api/persons` | Нет | Регистрирует клиента, возвращает `201`, JSON с UUID и `Location` карточки |
| `POST /api/auth/login` | Нет | Принимает логин и пароль, возвращает `200` с профилем и устанавливает cookie `JSESSIONID` |
| `POST /api/auth/logout` | Нет | Завершает существующую сессию, возвращает `204` |
| `GET /api/me` | Да | Возвращает профиль вошедшего клиента |
| `GET /api/persons/{id}` | Да | Возвращает собственную карточку. Для чужого UUID возвращает `404` |
| `GET /api/branches` | Да | Список отделений из памяти приложения. Поддерживает `city`, `openOnly` и `limit` от 1 до 20, по умолчанию 5 |
| `GET /api/branches/{id}` | Да | Карточка отделения по числовому ID |
| `GET /actuator/health` | Нет | Проверка состояния приложения |

Ошибка чтения JSON или валидации полей регистрации даёт `400`, неподдерживаемый формат тела — `415`, занятый логин — `409`. Запрос к защищённому маршруту без сессии получает `401`.

### Пример клиентского сценария

Выполни запросы на учебной базе. Для повторной регистрации выбери новый логин.

```sh
curl -i http://localhost:8080/api/persons \
  -H 'Content-Type: application/json' \
  -d '{"person":{"firstName":"Анна","subName":"Иванова","birthDate":"1990-01-01"},"credentials":{"login":"anna-demo","password":"StudyPass42!"}}'

curl -i -c bank.cookies http://localhost:8080/api/auth/login \
  -H 'Content-Type: application/json' \
  -d '{"login":"anna-demo","password":"StudyPass42!"}'

curl -i -b bank.cookies http://localhost:8080/api/me
curl -i -b bank.cookies --get http://localhost:8080/api/branches \
  --data-urlencode 'city=Тюмень' --data-urlencode 'limit=2'
curl -i -b bank.cookies -X POST http://localhost:8080/api/auth/logout
```

В Postman сделай те же запросы на одном хосте. После входа клиент хранит `JSESSIONID` и отправляет её с последующими запросами. Адрес из `Location` можно открыть отдельным GET после входа. Сессия истекает после 15 минут бездействия.

## Как устроен Bank

- [BankApplication](src/main/java/org/example/BankApplication.java) запускает Spring Boot. [WebConfig](src/main/java/org/example/WebConfig.java) регистрирует фильтры и сервлет входа и выхода. Профиль, регистрация и отделения обслуживаются [контроллерами Spring MVC](src/main/java/org/example/web/controller).
- [Фильтры](src/main/java/org/example/web/filter) назначают идентификатор запроса для логов и проверяют сессию защищённых маршрутов. При входе сервер проверяет пароль по хешу с солью и сохраняет UUID клиента в сессии.
- [Сервисы](src/main/java/org/example/service) реализуют бизнес-операции. Перевод меняет балансы двух счетов и записывает исходящую и входящую операции в одной JDBC-транзакции.
- [Репозитории](src/main/java/org/example/repository) обмениваются данными с PostgreSQL через JDBC. В базе лежат клиенты, учётные данные, счета, история операций и справочники. Подключениями управляет HikariCP, границами транзакций — [JDBCTransactionManager](src/main/java/org/example/util/transaction_manager/JDBCTransactionManager.java).
- [Log4j2](src/main/resources/log4j2.xml) пишет журнал в `logs/app.log` и архивирует старые файлы в gzip. Аспект `TimingAspect` замеряет вызовы методов с `@Timed`.

## Тесты

```sh
mvn test
mvn verify
```

`mvn test` запускает модульные тесты. `mvn verify` также запускает интеграционные тесты JDBC-репозиториев и справочников на временной PostgreSQL через Testcontainers. Для них нужен работающий Docker. Checkstyle запускается при компиляции.

## В работе

- **Личные шаблоны переводов.** Планируется хранить название, счета списания и получателя, сумму и необязательное описание. Клиент сможет управлять своими шаблонами. Чтение шаблона показывает реквизиты, исполнение будущего перевода потребует отдельного запроса.
- **Клиентские операции.** Просмотр счетов, истории и выписок, выполнение переводов через API.
- **Рабочее место сотрудника.** Поиск клиентов и обработка заявок на открытие и закрытие счетов после добавления ролей и правил доступа.
