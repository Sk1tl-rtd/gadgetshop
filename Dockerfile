# ПЗ 1 (передумова для ПЗ 2): багатоетапний образ для gadgetshop (Spring Boot 3.4, Java 17).

# ---------- Етап 1: збірка (важкий образ із Maven, у фінальний образ не потрапляє) ----------
FROM maven:3.9-eclipse-temurin-17 AS build
WORKDIR /build
# Спершу лише pom.xml: залежності кешуються окремим шаром і не завантажуються
# заново, поки не змінився pom.xml.
COPY pom.xml .
RUN mvn -B dependency:go-offline
COPY src ./src
ARG APP_VERSION=dev
RUN mvn -B -DskipTests package && \
    cp target/*-SNAPSHOT.jar target/app.jar

# ---------- Етап 2: виконання (легкий JRE, це і є образ, який ми доставляємо) ----------
# Примітка: у eclipse-temurin:17-jre-alpine немає збірки під arm64 (Mac на Apple Silicon),
# тому беремо універсальний 17-jre — він працює і на arm64, і на amd64 (ВМ).
FROM eclipse-temurin:17-jre AS runtime
WORKDIR /app
# Не запускаємо застосунок від root.
RUN useradd --system --create-home app
USER app
COPY --from=build --chown=app:app /build/target/app.jar ./app.jar

# ARG — значення часу збірки (версія), ENV — значення часу виконання (порт).
# Spring Boot сам прив'язує змінну SERVER_PORT до server.port.
ARG APP_VERSION=dev
ARG SERVER_PORT=5000
LABEL version=${APP_VERSION}
ENV SERVER_PORT=${SERVER_PORT}
EXPOSE ${SERVER_PORT}
ENTRYPOINT ["java", "-jar", "/app/app.jar"]
