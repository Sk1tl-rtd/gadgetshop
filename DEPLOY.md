# Розгортання gadgetshop (курс «Прискорений курс з розгортання»)

Тут зібрано все для ПЗ 2, 4 і 5. ПЗ 3 (підключення по SSH) — передумова для 4–5.
Шлях: **ноутбук (Docker) → спільна ВМ (Docker) → Nginx → HTTPS через піддомен**.

| Файл | Заняття | Призначення |
|---|---|---|
| `Dockerfile`, `.dockerignore` | 1 (передумова) | багатоетапний образ застосунку |
| `docker-compose.yml`, `.env.example` | 2 | `server` + PostgreSQL + MongoDB, томи, healthcheck |
| `PORTS.md` | 2 | карта портів групи |
| `src/main/resources/application.yaml` | 2 | адреси баз беруться зі змінних оточення |
| `nginx/gadgetshop.conf` | 4 | блок зворотного проксі |
| `scripts/redeploy.sh` | 5 | повторне розгортання на ВМ |
| `docker-compose.dev.yml` | — | лише розробка: бази з відкритими портами |

---

## ПЗ 2. Compose, томи, порти

### 1. Погодьте індекси в групі і заповніть `PORTS.md`
Кожен студент бере індекс `0`, `1` або `2`. `OFFSET = індекс × 10`.

| Сервіс | Формула | Індекс 0 | Індекс 1 | Індекс 2 |
|---|---|---|---|---|
| API (`API_PORT`) | 5000 + OFFSET | 5000 | 5010 | 5020 |
| PostgreSQL (лише всередині) | 5432 + OFFSET | 5432 | 5442 | 5452 |
| MongoDB (лише всередині) | 27017 + OFFSET | 27017 | 27027 | 27037 |
| Nginx (публічний) | 8080 + OFFSET | 8080 | 8090 | 8100 |

### 2. Створіть `.env`
```bash
cp .env.example .env
```
У `.env` змініть `STUDENT` (ваше прізвище латиницею), порти зі свого рядка `PORTS.md` і `DB_PASSWORD`.
`.env` у `.gitignore` — він не потрапляє в Git.

### 3. Підніміть стек
```bash
docker compose up -d --build
docker compose ps
```
`db` і `mongo` мають стати `(healthy)` ще до старту `server` (`depends_on: condition: service_healthy`).

> **macOS:** порт `5000` займає системний AirPlay Receiver, тому `API_PORT=5000` локально не стартує
> (`address already in use`). Для локальної перевірки: `API_PORT=5050 docker compose up -d`.
> На ВМ (Linux) такої проблеми немає.

### 4. Перевірка
```bash
curl http://localhost:$API_PORT/api/gadgets/page?size=2
docker compose ps                 # у db і mongo немає опублікованих портів
docker compose down && docker compose up -d     # дані лишаються (іменовані томи)
```
`docker compose down -v` видаляє томи разом із даними — користуйтеся ним свідомо.

### Що пояснити вголос
- **Чому база не публікується:** `server` ходить до неї через внутрішню мережу `backend-net`. На спільній ВМ кожен опублікований порт — зайвий ризик і можливий конфлікт.
- **Чому `DB_HOST=db`, а не `localhost`:** усередині контейнера `server` `localhost` — це сам `server`. Compose дає DNS за іменами сервісів.
- **Порт усередині контейнера і порт на хості:** рядок `command: ["-p", "${DB_PORT}"]` змушує Postgres слухати саме `${DB_PORT}` усередині контейнера.
- **Чому `application.yaml` із плейсхолдерами:** `${DB_HOST:localhost}` читає змінну оточення, а якщо її немає — бере значення після `:`, тож той самий файл працює і локально, і в Docker.
- **Образ `eclipse-temurin:17-jre`, а не `-alpine`:** `17-jre-alpine` не має збірки для arm64 (Mac на Apple Silicon). Універсальний образ працює і на Mac, і на ВМ.

---

## ПЗ 3 (коротко): підключення до ВМ і запуск стеку

Деталі — в `student-connect-guide-ua.md` з курсу. Потрібні дані від викладача (рядок із CSV).
1. `ssh-keygen -t ed25519 -C "<ваш-email>"`
2. `ssh-copy-id <username>@<vm-ip>` — пароль з CSV потрібен лише для цього; далі вхід за ключем.
   Якщо в CSV є `domain_name`, підключайтеся через `cloudflared` за `student-connect-guide-ua.md`.
3. У `~/.ssh/config`: `Host deploy-vm` / `HostName <vm-ip>` / `User <username>` / `IdentityFile ~/.ssh/id_ed25519`.
4. На ВМ:
   ```bash
   ssh deploy-vm
   git clone <url-вашого-репозиторію> <прізвище>-app
   cd <прізвище>-app
   cp .env.example .env && nano .env      # порти зі свого рядка PORTS.md, справжній пароль
   docker compose up -d --build && docker compose ps
   ```
5. З ноутбука: `curl http://<vm-ip>:<API_PORT>/api/gadgets/1`.

На спільній ВМ **ніколи** не запускайте `docker system prune -a --volumes` і `docker image prune -a`
без згоди групи. Зупиняйте лише контейнери зі своїм префіксом `<прізвище>-`.

---

## ПЗ 4. Nginx як зворотний проксі + фаєрвол

Nginx працює на **хості ВМ** (не в Compose): один екземпляр, по одному файлу конфігу на студента.

### 1. Встановіть Nginx (якщо немає)
```bash
nginx -v || (sudo apt update && sudo apt install -y nginx)
```

### 2. Налаштуйте свій блок
Конфіг лежить у репозиторії — `nginx/gadgetshop.conf`. Змініть у ньому **лише два числа** за `PORTS.md`:
`listen` (Nginx) і `proxy_pass` (API). Потім:
```bash
sudo cp nginx/gadgetshop.conf /etc/nginx/sites-available/<прізвище>
sudo ln -s /etc/nginx/sites-available/<прізвище> /etc/nginx/sites-enabled/<прізвище>
sudo nginx -t && sudo systemctl reload nginx
curl http://<vm-ip>:<порт-nginx>/api/gadgets/1
```
Симлінк, а не копія: Nginx читає лише `sites-enabled/`. Вимкнути сайт = видалити симлінк, а файл у
`sites-available/` лишається.

### 3. Заголовки безпеки
Вже є в конфігу (`nosniff`, `X-Frame-Options`, `Referrer-Policy`, `Permissions-Policy`, усі з `always`):
```bash
curl -I http://<vm-ip>:<порт-nginx>/api/gadgets/1
```
HSTS і CSP на цьому етапі не вмикаємо: HSTS має сенс лише з HTTPS.

### 4. Закрийте сирий порт API
Подивіться, що слухає ВМ, **разом із групою**:
```bash
sudo ss -tulpn | grep LISTEN
```
**Важливо.** Порти, опубліковані самим Docker, **обходять правила `ufw`** (Docker сам додає правила iptables).
Тому одного `ufw deny` недостатньо. Надійний спосіб: у `.env` на ВМ поставити
```
API_BIND=127.0.0.1
```
і перезапустити `docker compose up -d`. Тоді API слухає лише loopback, а Nginx (на тому ж хості) до нього
звертається через `127.0.0.1`. Додатково, як у курсі:
```bash
sudo ufw status
sudo ufw allow <порт-nginx>/tcp
sudo ufw deny <API_PORT>/tcp
```
Не чіпайте правила для чужих портів.

Перевірте:
```bash
curl http://<vm-ip>:<порт-nginx>/api/gadgets/1    # працює
curl --max-time 5 http://<vm-ip>:<API_PORT>/      # має не пройти ззовні
```

### Що пояснити вголос
- **Навіщо зворотний проксі:** єдині «парадні двері» на звичайному порту, одне місце для HTTPS пізніше, сирий порт застосунку можна закрити.
- **Чотири `proxy_set_header`:** `Host` — оригінальний хост запиту; `X-Real-IP` і `X-Forwarded-For` — справжня адреса клієнта (інакше в логах скрізь `127.0.0.1`); `X-Forwarded-Proto` — HTTP чи HTTPS був у клієнта.
- **Пастка зі слешем у `proxy_pass`:** шлях у `proxy_pass` (навіть голий `/`) змушує Nginx замінювати частину URI, що збіглася з `location`. У нас `location /` і `proxy_pass` без шляху, тож URI передається як є.
- **Типові помилки:** `502 Bad Gateway` — контейнер не запущений або неправильний порт у `proxy_pass`; `nginx -t` падає — пропущена `;`.

---

## ПЗ 5. Повторне розгортання і HTTPS

### 1. Вправа з повторного розгортання
Локально змініть щось помітне (наприклад, опис гаджета в сидері чи рядок відповіді), потім:
```bash
git add -A && git commit -m "capstone: redeploy drill" && git push
```
На ВМ:
```bash
ssh deploy-vm
cd <прізвище>-app
./scripts/redeploy.sh        # git pull + docker compose up -d --build server + ps
curl http://<vm-ip>:<порт-nginx>/api/gadgets/1
```
Перезбирається лише `server`. `.env`, конфіг Nginx, фаєрвол і томи баз **не змінюються**: якщо для
доставки коду доводиться чіпати їх, щось налаштовано неправильно раніше.
Якщо змін не видно — `docker compose logs server`: найчастіше збірка тихо впала, а старий контейнер лишився.

### 2. Публічний HTTPS
Піддомен `https://<прізвище>.csit-mitit.com` викладач підключає через Cloudflare Tunnel (він веде на порт Nginx).
Вам нічого налаштовувати не треба, лише перевірити:
```bash
curl -I https://<прізвище>.csit-mitit.com/api/gadgets/1
```
Очікуйте `HTTP/2 200` і чинний сертифікат без `-k`. Certbot і TLS на ВМ не потрібні: сертифікат видає Cloudflare.
Поки хостнейм не підключено — перевіряйте `http://<vm-ip>:<порт-nginx>`. Якщо працює за IP, але не за піддоменом — це
тунель чи DNS на боці викладача, повідомте його.

### 3. Підсумковий чекліст
- [ ] (1) `Dockerfile` багатоетапний, збирає справжній бекенд.
- [ ] (2) `docker compose up -d --build` піднімає `server` + PostgreSQL + MongoDB з томами; бази не опубліковані на хост.
- [ ] (2) `PORTS.md` заповнено й збігається з `docker ps` та `ss -tulpn`.
- [ ] (3) `ssh deploy-vm` входить за ключем, без пароля.
- [ ] (4) Застосунок доступний через Nginx; сирий порт API ззовні не відкривається.
- [ ] (5) Один раз виконано вправу redeploy: зміна коду з'явилася після `git pull` і пересборки.
- [ ] (5) `https://<прізвище>.csit-mitit.com` відповідає з чинним сертифікатом.
