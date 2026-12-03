# Gadgetshop — магазин електроніки на Spring Boot

Власний проєкт за практичними заняттями дисципліни «Розробка застосунків на Spring Boot».
Предметна область — **гаджети** (`Gadget`), а **відгуки** до них (`Review`) зберігаються в MongoDB.

| Заняття | Що зроблено |
|---|---|
| 1.1 | шари domain / repository / service / web, DTO, ендпоінти читання |
| 1.3 | повний CRUD (5 ендпоінтів), вхідний `GadgetRequest`, фільтр `?category=`, валідація |
| 1.5 | модульні тести сервісу (Mockito), `@WebMvcTest` контролера, `GlobalExceptionHandler`, єдиний формат помилки |
| 2.3 | PostgreSQL + JPA, схема й 25 стартових записів через Liquibase, `ddl-auto: validate`, пагінація й сортування, VIEW і збережена функція, тести з Testcontainers |
| 2.6 | MongoDB: документ `Review` з вкладеними відповідями, `MongoRepository`, похідні методи, під-ресурс `/api/gadgets/{id}/reviews`, polyglot persistence, тести з Testcontainers |

## Технології

Spring Boot 3.4.13, Java 17+ (перевірено на JDK 17), Maven Wrapper, PostgreSQL 16, MongoDB 7,
Liquibase, Spring Data JPA / MongoDB, JUnit 5, Mockito, Testcontainers.

## Запуск

```bash
docker compose up -d          # PostgreSQL (5432) + MongoDB (27017)
./mvnw spring-boot:run        # застосунок на http://localhost:8080
```

Liquibase на чистій базі сам створює таблиці, VIEW, функцію і 25 гаджетів.
Профіль Модуля 1 (сховище в пам'яті, без PostgreSQL): `./mvnw spring-boot:run -Dspring-boot.run.profiles=inmemory`
(MongoDB для відгуків потрібна й тут: `docker compose up -d mongo`).

## Тести

```bash
./mvnw test                   # потрібен запущений Docker (Testcontainers)
```

Запускати під JDK 17 або 21: під новішими JDK Mockito падає. На macOS:
`export JAVA_HOME=$(/usr/libexec/java_home -v 17)`.

## Структура

```
com.ua.gadgetshop
├── domain/        Gadget (@Entity), DiscountedGadget (рядок VIEW)
├── repository/    GadgetRepository (контракт), JpaGadgetRepositoryAdapter (@Primary),
│                  GadgetJpaRepository (Spring Data), InMemoryGadgetRepository (@Profile "inmemory")
├── service/       GadgetService + GadgetServiceImpl, mapper/GadgetMapper
├── web/           GadgetController, GlobalExceptionHandler, dto/ (Card, Detail, Request, PageDto, ErrorResponse…)
├── exception/     GadgetNotFoundException
├── review/        Review (@Document), repository/ReviewRepository (MongoRepository),
│                  service/ReviewService(Impl) + ReviewMapper, web/ReviewController + dto/
└── config/        GadgetSeeder (лише профіль "inmemory")
```

## Ендпоінти

### Гаджети (PostgreSQL)

| Метод | Шлях | Відповідь |
|---|---|---|
| GET | `/api/gadgets?category=audio` | масив `GadgetCardDto` (фільтр опційний) |
| GET | `/api/gadgets/page?page=0&size=10&sort=price,desc&category=` | `PageDto<GadgetCardDto>` |
| GET | `/api/gadgets/{id}` | `GadgetDetailDto` / 404 |
| POST | `/api/gadgets` | 201 / 400 |
| PUT | `/api/gadgets/{id}` | 200 / 400 / 404 |
| DELETE | `/api/gadgets/{id}` | 204 / 404 (видаляє й відгуки в Mongo) |
| GET | `/api/gadgets/discounted` | рядки VIEW `gadgets_discounted` |
| GET | `/api/gadgets/brands/{brand}/count` | результат функції `count_gadgets_by_brand` |

### Відгуки (MongoDB)

| Метод | Шлях | Відповідь |
|---|---|---|
| GET | `/api/gadgets/{id}/reviews?minRating=4` | відгуки гаджета, найновіші спершу / 404 |
| POST | `/api/gadgets/{id}/reviews` | 201 / 400 / 404 (гаджета немає) |
| GET | `/api/reviews/{reviewId}` | 200 / 404 |
| PUT | `/api/reviews/{reviewId}` | 200 / 400 / 404 |
| DELETE | `/api/reviews/{reviewId}` | 204 / 404 |
| POST | `/api/reviews/{reviewId}/replies` | 201: додає вкладену відповідь |
| GET | `/api/reviews?replyAuthor=Магазин` | пошук за вкладеним полем `replies.author` |

Приклади `curl` для всіх операцій є в [requests.md](requests.md).

Формат помилки однаковий для всіх ендпоінтів:

```json
{"status":404,"error":"Not Found","message":"Гаджет з id=999 не знайдено","details":[]}
```

## Пагінація (2.3)

`Pageable` збирається з параметрів `page` (з 0), `size` (типово 10, максимум 100) і `sort=поле,asc|desc`.
Репозиторій повертає `Page<Gadget>`: це додатковий count-запит, зате відомі `totalElements` і `totalPages`.
`Slice` такого запиту не робить і знає лише, чи є наступний зріз.
Назовні віддається власний `PageDto` (`content`, `page`, `size`, `totalElements`, `totalPages`), а не Spring-тип `Page`.
Невідоме поле сортування дає 400.

Заміна сховища з пам'яті на PostgreSQL не зачепила сервіс і контролер (DIP).
Змінилась лише реалізація `GadgetRepository`: адаптер `JpaGadgetRepositoryAdapter` делегує в `GadgetJpaRepository`.

## Чому відгуки в MongoDB, а гаджети в PostgreSQL (2.6)

**Гаджети** — це каталог із чіткою, стабільною схемою: назва, бренд, категорія, ціна, рік.
Їм потрібні SQL-запити з фільтрами, сортування, пагінація, VIEW та агрегатні функції, тож це реляційні дані.

**Відгуки** краще підходять для документної моделі:

- **Гнучка структура.** Списки переваг і недоліків (`pros` / `cons`) мають різну довжину, а з часом можуть з'явитися фото, оцінки окремих характеристик тощо.
  У Mongo нове поле додається без міграції схеми.
- **Вкладені дані.** Відповіді на відгук (`replies`) зберігаються **всередині** документа відгуку.
  Відгук читається одним запитом, без окремої таблиці й `JOIN`.
- **Документ — самодостатня одиниця.** Відгук завжди читається й показується цілком, разом зі своїми відповідями.
- **Багато записів, прості запити.** Запити — «усі відгуки гаджета, найновіші спершу» та фільтр за оцінкою.
  Це індексоване поле `gadgetId` і сортування, транзакції між кількома таблицями тут не потрібні.

**Узгодженість двох сховищ.** Між PostgreSQL і MongoDB немає зовнішнього ключа (`gadgetId` — звичайне поле),
тому цілісність гарантує застосунок:

1. перед додаванням або читанням відгуків `ReviewServiceImpl` перевіряє `gadgetRepository.existsById(id)`, інакше 404;
2. під час видалення гаджета `GadgetServiceImpl` видаляє і його відгуки (`deleteByGadgetId`) — це «каскад» на рівні коду.

Спільної транзакції між двома базами немає. Якщо видалення в Mongo не вдасться після видалення в Postgres,
залишаться «осиротілі» відгуки. Для навчального проєкту це прийнятно.

## Звіт про покриття тестами (1.5)

41 тест, усі зелені (`./mvnw test`). Порядок методів випадковий (`junit-platform.properties`):
кожен тест сам готує дані, а `@BeforeEach` чистить базу.

| Клас | Тип | Що покрито |
|---|---|---|
| `GadgetServiceImplTest` | модульний (Mockito) | findById (є / немає), create, update (є / немає), delete (немає; є → відгуки видаляються), фільтр |
| `GadgetControllerTest` | `@WebMvcTest` + MockMvc | GET список і фільтр, GET один, 404 з тілом, 400 на `id=abc`, POST 201 / 400 з `details`, PUT 200 / 404, DELETE 204 / 404 |
| `GadgetApiIntegrationTest` | Testcontainers (Postgres + Mongo) | створення → читання, пагінація 25 записів по 10, сортування за ціною, 400 на невідоме поле сортування, фільтр, PUT / DELETE, VIEW, функція |
| `LiquibaseSeedIntegrationTest` | Testcontainers | Liquibase створює VIEW, функцію і всі changeSet'и |
| `ReviewRepositoryMongoTest` | `@DataMongoTest` + Testcontainers | CRUD, похідні методи (за гаджетом, за оцінкою, за вкладеним `replies.author`), `@Query`, `deleteByGadgetId` |
| `ReviewApiIntegrationTest` | Testcontainers (Postgres + Mongo) | додати → перелік (найновіші спершу), 404 для неіснуючого гаджета (нічого не збережено), 400 на порожній текст, `minRating`, GET / PUT / DELETE, відповіді, видалення гаджета видаляє відгуки |

**Непокрито:**

- модульні тести `ReviewServiceImpl` — його логіку повністю перевіряють інтеграційні тести на реальних базах;
- профіль `inmemory` окремо не тестується, бо це спадок Модуля 1;
- збій однієї з баз посеред операції (див. «Узгодженість») — потребує імітації відмови, що виходить за межі заняття;
- конкурентні зміни одного відгуку.
