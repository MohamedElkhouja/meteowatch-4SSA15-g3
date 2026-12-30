# Image d'un service Spring Boot (station-service, api-gateway, eureka).
# Etape 1 : Maven compile dans Docker (aucun jar a construire avant).
FROM maven:3.9-eclipse-temurin-17 AS build
WORKDIR /app
COPY pom.xml .
RUN mvn -B -q dependency:go-offline
COPY src ./src
RUN mvn -B -q -DskipTests package

# Etape 2 : image finale, plus legere (JRE seulement).
FROM eclipse-temurin:17-jre
WORKDIR /app
COPY --from=build /app/target/*.jar app.jar
ENTRYPOINT ["java", "-jar", "app.jar"]
