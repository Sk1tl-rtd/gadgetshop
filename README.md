# Gadgetshop — магазин електроніки на Spring Boot

[![Тести](https://github.com/Sk1tl-rtd/gadgetshop/actions/workflows/1-tests.yml/badge.svg)](https://github.com/Sk1tl-rtd/gadgetshop/actions/workflows/1-tests.yml)
[![Docker Compose](https://github.com/Sk1tl-rtd/gadgetshop/actions/workflows/2-docker.yml/badge.svg)](https://github.com/Sk1tl-rtd/gadgetshop/actions/workflows/2-docker.yml)
[![Розгортання](https://github.com/Sk1tl-rtd/gadgetshop/actions/workflows/3-deploy.yml/badge.svg)](https://github.com/Sk1tl-rtd/gadgetshop/actions/workflows/3-deploy.yml)

Власний проєкт за практичними заняттями дисципліни «Розробка застосунків на Spring Boot».
Предметна область — **гаджети** (`Gadget`), а **відгуки** до них (`Review`) зберігаються в MongoDB.

| Заняття | Що зроблено |
|---|---|
| 1.1 | шари domain / repository / service / web, DTO, ендпоінти читання |
| 1.3 | повний CRUD (5 ендпоінтів), вхідний `GadgetRequest`, фільтр `?category=`, валідація |
| 1.5 | модульні тести сервісу (Mockito), `@WebMvcTest` контролера, `GlobalExceptionHandler`, єдиний формат помилки |
| 2.3 | PostgreSQL + JPA, схема й 25 стартових записів через Liquibase, `ddl-auto: validate`, пагінація й сортування, VIEW і збережена функція, тести з Testcontainers |
| 2.5 | повнотекстовий пошук (`tsvector` + GIN + тригер, `ts_rank`), фільтр через `@Query` з опційними параметрами, тести `@DataJpaTest` на реальному Postgres, N+1 → `@EntityGraph` |
| 2.6 | MongoDB: документ `Review` з вкладеними відповідями, `MongoRepository`, похідні методи, під-ресурс `/api/gadgets/{id}/reviews`, polyglot persistence, тести з Testcontainers |
| Розгортання (ПЗ 2, 4, 5) | `Dockerfile`, `docker-compose.yml` (сервер + PostgreSQL + MongoDB, томи, healthcheck), порти за формулою в `PORTS.md`, Nginx як зворотний проксі, повторне розгортання на ВМ — див. [DEPLOY.md](DEPLOY.md) |

## Технології

Spring Boot 3.4.13, Java 17+ (перевірено на JDK 17), Maven Wrapper, PostgreSQL 16, MongoDB 7,
Liquibase, Spring Data JPA / MongoDB, JUnit 5, Mockito, Testcontainers.

## Запуск

```bash
docker compose -f docker-compose.dev.yml up -d   # PostgreSQL (5432) + MongoDB (27017)
./mvnw spring-boot:run        # застосунок на http://localhost:8080
```

Весь стек у Docker (застосунок + бази, без відкритих портів баз) — `docker compose up -d --build` за `.env`, див. [DEPLOY.md](DEPLOY.md).

Liquibase на чистій базі сам створює таблиці, VIEW, функцію і 25 гаджетів.
Профіль Модуля 1 (сховище в пам'яті, без PostgreSQL): `./mvnw spring-boot:run -Dspring-boot.run.profiles=inmemory`
(MongoDB для відгуків потрібна й тут: `docker compose -f docker-compose.dev.yml up -d mongo`).

## Пайплайни GitHub Actions

Запускаються на кожен push у `main` і вручну (вкладка **Actions** → пайплайн → **Run workflow**).

| Пайплайн | Що перевіряє |
|---|---|
| 1. Тести | `./mvnw test` на JDK 17, PostgreSQL і MongoDB через Testcontainers |
| 2. Docker Compose (ПЗ 2) | збірка образу, стек піднімається, бази не опубліковані, дані переживають `down`/`up` |
| 3. Розгортання (ПЗ 4–5) | Nginx перед застосунком, заголовки безпеки, закритий сирий порт, `scripts/redeploy.sh` |

Пайплайн 3 розгортає стек у тимчасовому середовищі GitHub, а не на навчальній ВМ.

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
│                  GadgetJpaRepository (Spring Data: FTS, @Query-фільтр, @EntityGraph),
│                  InMemoryGadgetRepository (@Profile "inmemory")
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
| GET | `/api/gadgets/search?q=galaxy tab` | повнотекстовий пошук, найрелевантніші спершу / 400 на порожній `q` |
| GET | `/api/gadgets/filter?brand=sam&minPrice=&maxPrice=&page=&size=&sort=` | `PageDto` (усі параметри опційні) |
| GET | `/api/gadgets/compare?ids=1,4,17` | кілька `GadgetDetailDto` з характеристиками (один SQL-запит) |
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

## Повнотекстовий пошук (2.5)

Міграція `004-full-text-search.yaml` — **новий** changeSet, уже застосовані 001–003 не змінювались
(інакше не зійдеться checksum). Вона:

1. додає колонку `search_vector tsvector` і заповнює її для наявних рядків;
2. створює **GIN-індекс** `idx_gadgets_search_vector`;
3. створює тригер `BEFORE INSERT OR UPDATE`, який перераховує вектор з полів рядка (`NEW`).

Конфігурація `'simple'` розбиває текст на слова без стемінгу (вбудованої для української немає).
Поля мають ваги: назва — `A`, бренд і категорія — `B`, опис — `C`, тож `ts_rank` ставить вище гаджет,
у назві якого є шукане слово.
Колонка `search_vector` **не змаплена** в `@Entity`: її веде база, а `ddl-auto: validate` зайвих колонок не вимагає.

Запит — нативний SQL (у JPQL немає операторів FTS):
`WHERE search_vector @@ plainto_tsquery('simple', :q) ORDER BY ts_rank(...) DESC, id`.
`plainto_tsquery` ставить між словами «І», тому кожне нове слово звужує результат.

**Чим це краще за `LIKE '%...%'`:**

- шукає **за словами**, а не підрядком: `phone` не знаходить «Smartphone»;
- ранжує результати за релевантністю;
- працює через GIN-індекс, а `LIKE` з `%` на початку змушує сканувати всю таблицю.

## Фільтр через `@Query` (2.5)

`/api/gadgets/filter` — JPQL з опційними параметрами: умова `(:param IS NULL OR ...)` пропускається, коли параметр не передано.
Шаблон `%sam%` будує адаптер (`JpaGadgetRepositoryAdapter`), а в JPQL стоїть `LIKE CAST(:brandPattern AS string)`.
Без `CAST` Postgres не може визначити тип null-параметра.
Є й похідний метод `findByCategoryIgnoreCase(String, Pageable)` для `?category=` у `/page`.

## Проблема N+1 і `@EntityGraph` (2.5)

У гаджета є колекція характеристик `specs` (`@ElementCollection`, таблиця `gadget_specs`).
Спершу вона була `EAGER`, і лог SQL на `GET /api/gadgets/page?size=5` показував **1 + N** запитів:

```
select ... from gadgets g1_0 order by g1_0.id offset ? rows fetch first ? rows only   ← 1 (список)
select ... from gadget_specs s1_0 where s1_0.gadget_id=?                               ← N = 5
select ... from gadget_specs s1_0 where s1_0.gadget_id=?
select ... from gadget_specs s1_0 where s1_0.gadget_id=?
select ... from gadget_specs s1_0 where s1_0.gadget_id=?
select ... from gadget_specs s1_0 where s1_0.gadget_id=?
select count(g1_0.id) from gadgets g1_0
```

**Як виправлено:**

- `specs` тепер `LAZY`. Картці в переліку характеристики не потрібні, тож сторінка — це **1 запит + count**.
- Там, де характеристики потрібні, репозиторій бере їх **разом** зі списком через
  `@EntityGraph(attributePaths = {"specs"})`. Це `findById` (сторінка деталей) і `findByIdInOrderByIdAsc` (порівняння `/compare`).
  Hibernate робить **один** `select ... from gadgets left join gadget_specs ...`.

Подивитися лог SQL самому:

```bash
./mvnw spring-boot:run -Dspring-boot.run.profiles=sqllog
```

Підрахунок запитів автоматично перевіряють тести в `GadgetRepositoryDataJpaTest` через Hibernate Statistics:
лінива колекція дає 1 + 5, `@EntityGraph` — 1, сторінка карток — 2.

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

59 тестів, усі зелені (`./mvnw test`). Порядок методів випадковий (`junit-platform.properties`):
кожен тест сам готує дані, а `@BeforeEach` чистить базу.

| Клас | Тип | Що покрито |
|---|---|---|
| `GadgetServiceImplTest` | модульний (Mockito) | findById (є / немає), create, update (є / немає), delete (немає; є → відгуки видаляються), фільтр |
| `GadgetControllerTest` | `@WebMvcTest` + MockMvc | GET список і фільтр, GET один, 404 з тілом, 400 на `id=abc`, `/search` (200; 400 на порожній або відсутній `q`), `/filter` 400, POST 201 / 400 з `details`, PUT 200 / 404, DELETE 204 / 404 |
| `GadgetApiIntegrationTest` | Testcontainers (Postgres + Mongo) | створення → читання, пагінація 25 записів по 10, сортування за ціною, 400 на невідоме поле сортування, фільтр, `/search`, `/filter`, `/compare`, PUT / DELETE, VIEW, функція |
| `GadgetRepositoryDataJpaTest` | `@DataJpaTest` + `replace = NONE` + Testcontainers | FTS: за словом, а не підрядком; кілька слів звужують; регістр; релевантність (назва вище за опис); тригер на UPDATE. Пагінація 25 / 10, сортування, похідний метод, `@Query` з опційними параметрами, N+1 проти `@EntityGraph` (підрахунок SQL-запитів) |
| `LiquibaseSeedIntegrationTest` | Testcontainers | Liquibase створює VIEW, функцію, GIN-індекс і заповнює `search_vector` |
| `ReviewRepositoryMongoTest` | `@DataMongoTest` + Testcontainers | CRUD, похідні методи (за гаджетом, за оцінкою, за вкладеним `replies.author`), `@Query`, `deleteByGadgetId` |
| `ReviewApiIntegrationTest` | Testcontainers (Postgres + Mongo) | додати → перелік (найновіші спершу), 404 для неіснуючого гаджета (нічого не збережено), 400 на порожній текст, `minRating`, GET / PUT / DELETE, відповіді, видалення гаджета видаляє відгуки |

**Непокрито:**

- модульні тести `ReviewServiceImpl` — його логіку повністю перевіряють інтеграційні тести на реальних базах;
- профіль `inmemory` окремо не тестується, бо це спадок Модуля 1;
- збій однієї з баз посеред операції (див. «Узгодженість») — потребує імітації відмови, що виходить за межі заняття;
- конкурентні зміни одного відгуку.
