#!/usr/bin/env bash
# ПЗ 5: повторне розгортання на ВМ. Запускати з кореня проєкту на ВМ.
# Змінюється лише код, тому перезбираємо й перезапускаємо тільки server:
# .env, Nginx, фаєрвол і томи баз не чіпаємо.
set -euo pipefail

git pull
docker compose up -d --build server
docker compose ps
