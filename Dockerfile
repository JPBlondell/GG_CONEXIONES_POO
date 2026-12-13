# Stage 1: Compilacion con Maven 3.9 + Temurin 17
FROM maven:3.9-eclipse-temurin-17 AS build
WORKDIR /workspace

COPY pom.xml .
RUN mvn -B dependency:go-offline

COPY src ./src
RUN mvn -B clean package -DskipTests

# Stage 2: Imagen de ejecucion ligera (JRE 17 Alpine)
FROM eclipse-temurin:17-jre-alpine
WORKDIR /app

RUN mkdir -p /app/storage/documentos_pdf

COPY --from=build /workspace/target/sistema-inmobiliario-*.jar /app/app.jar

ENV PORT=8080
ENV INMOBILIARIA_STORAGE_ROOT=/app/storage/documentos_pdf

EXPOSE 8080

ENTRYPOINT ["java", "-XX:MaxRAMPercentage=75.0", "-jar", "/app/app.jar"]
