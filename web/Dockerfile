# Комплексна лаба: образ веб-модуля. Збірка багатоетапна, контекст — корінь репозиторію
# (модулю web потрібні core і persistence):
#     docker build -f web/Dockerfile -t bookcatalog .
# Render виконує ту саму збірку з репозиторію (Dockerfile Path: ./web/Dockerfile, Docker Context: .).

# ---------- етап 1: збірка JAR (Maven + JDK 21) ----------
FROM maven:3.9-eclipse-temurin-21 AS build
WORKDIR /src
# спершу лише POM-и: шар із залежностями кешується, поки вони не змінюються
COPY pom.xml .
COPY core/pom.xml core/
COPY persistence/pom.xml persistence/
COPY web/pom.xml web/
COPY core/src core/src
COPY persistence/src persistence/src
COPY web/src web/src
# тести запускає GitHub Actions; тут лише пакування web разом із core і persistence (-am)
RUN mvn -B -q -pl web -am package -DskipTests

# ---------- етап 2: запуск (лише JRE, без Maven і вихідного коду) ----------
FROM eclipse-temurin:21-jre-alpine
WORKDIR /app
RUN addgroup -S app && adduser -S app -G app
COPY --from=build /src/web/target/bookcatalog.jar app.jar
USER app
ENV SPRING_PROFILES_ACTIVE=prod \
    JAVA_TOOL_OPTIONS="-XX:MaxRAMPercentage=75 -XX:+UseSerialGC -Dfile.encoding=UTF-8 -Dstdout.encoding=UTF-8"
EXPOSE 8080
ENTRYPOINT ["java", "--enable-native-access=ALL-UNNAMED", "-jar", "app.jar"]
