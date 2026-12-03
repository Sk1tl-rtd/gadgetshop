# Приклади запитів

```bash
docker compose up -d && ./mvnw spring-boot:run
```

## Гаджети — CRUD (1.3)

```bash
# перелік
curl http://localhost:8080/api/gadgets

# фільтр за категорією
curl "http://localhost:8080/api/gadgets?category=audio"

# один
curl http://localhost:8080/api/gadgets/1

# неіснуючий → 404
curl -i http://localhost:8080/api/gadgets/999

# створити → 201
curl -i -X POST http://localhost:8080/api/gadgets \
  -H "Content-Type: application/json" \
  -d '{"name":"Nothing Phone 2","brand":"Nothing","category":"smartphone","price":24999.00,"releaseYear":2023,"description":"Смартфон з Glyph-підсвіткою","specs":["6.7\" OLED","256 ГБ"]}'

# оновити → 200
curl -i -X PUT http://localhost:8080/api/gadgets/1 \
  -H "Content-Type: application/json" \
  -d '{"name":"iPhone 15","brand":"Apple","category":"smartphone","price":35999.00,"releaseYear":2023,"description":"Знижена ціна","specs":["6.1\" OLED","128 ГБ"]}'

# оновити неіснуючий → 404
curl -i -X PUT http://localhost:8080/api/gadgets/999 \
  -H "Content-Type: application/json" \
  -d '{"name":"X","brand":"Y","category":"audio","price":1,"releaseYear":2023}'

# видалити → 204 (повторно → 404)
curl -i -X DELETE http://localhost:8080/api/gadgets/2
```

## Помилки (1.5)

```bash
# невалідне тіло → 400 зі списком проблем
curl -i -X POST http://localhost:8080/api/gadgets \
  -H "Content-Type: application/json" \
  -d '{"name":"","brand":"Apple","category":"phone","price":-1,"releaseYear":2023}'
# {"status":400,"error":"Bad Request","message":"Некоректні дані запиту","details":["name: ...","price: ..."]}

# некоректний id → 400
curl -i http://localhost:8080/api/gadgets/abc
```

## Пагінація й сортування (2.3)

```bash
# перша сторінка (5 найдорожчих)
curl "http://localhost:8080/api/gadgets/page?page=0&size=5&sort=price,desc"

# друга сторінка
curl "http://localhost:8080/api/gadgets/page?page=1&size=5&sort=price,desc"

# сторінка з фільтром і сортуванням за двома полями
curl "http://localhost:8080/api/gadgets/page?category=smartphone&size=3&sort=brand,asc&sort=price,desc"

# невідоме поле сортування → 400
curl -i "http://localhost:8080/api/gadgets/page?sort=nope,asc"
```

Відповідь: `{"content":[...],"page":1,"size":5,"totalElements":25,"totalPages":5}`.

## VIEW і збережена функція (2.3)

```bash
# VIEW gadgets_discounted: моделі, старші за 2 роки, зі знижкою 15%
curl http://localhost:8080/api/gadgets/discounted

# функція count_gadgets_by_brand
curl http://localhost:8080/api/gadgets/brands/Apple/count
# {"brand":"Apple","count":7}
```

## Відгуки в MongoDB (2.6)

```bash
# додати відгук → 201
curl -i -X POST http://localhost:8080/api/gadgets/1/reviews \
  -H "Content-Type: application/json" \
  -d '{"author":"Олег","rating":5,"text":"Чудова камера","pros":["камера","екран"],"cons":["ціна"]}'

# ще один (щоб перевірити порядок)
curl -i -X POST http://localhost:8080/api/gadgets/1/reviews \
  -H "Content-Type: application/json" \
  -d '{"author":"Ірина","rating":3,"text":"Батарея слабка","pros":["розмір"],"cons":["батарея"]}'

# перелік — найновіші спершу
curl http://localhost:8080/api/gadgets/1/reviews

# лише з оцінкою від 4 (похідний метод)
curl "http://localhost:8080/api/gadgets/1/reviews?minRating=4"

# відгук до неіснуючого гаджета → 404
curl -i -X POST http://localhost:8080/api/gadgets/999/reviews \
  -H "Content-Type: application/json" \
  -d '{"author":"Хтось","rating":5,"text":"Текст"}'

# порожній текст → 400
curl -i -X POST http://localhost:8080/api/gadgets/1/reviews \
  -H "Content-Type: application/json" \
  -d '{"author":"Хтось","rating":5,"text":""}'

# один відгук / оновити / видалити (підставте id з відповіді POST)
curl http://localhost:8080/api/reviews/<reviewId>
curl -i -X PUT http://localhost:8080/api/reviews/<reviewId> \
  -H "Content-Type: application/json" \
  -d '{"author":"Олег","rating":4,"text":"Після місяця — 4 з 5"}'
curl -i -X DELETE http://localhost:8080/api/reviews/<reviewId>

# вкладена відповідь на відгук → 201
curl -i -X POST http://localhost:8080/api/reviews/<reviewId>/replies \
  -H "Content-Type: application/json" \
  -d '{"author":"Магазин","text":"Дякуємо за відгук!"}'

# пошук за вкладеним полем replies.author
curl "http://localhost:8080/api/reviews?replyAuthor=Магазин"
```
