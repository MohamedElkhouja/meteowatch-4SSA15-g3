# Etape 1 : compiler le service avec Maven
FROM maven:3.9-eclipse-temurin-17 AS build
WORKDIR /app
COPY pom.xml .
RUN mvn -q dependency:go-offline
COPY src ./src
RUN mvn -q package -DskipTests

# Etape 2 : image finale, avec Java seulement (sans Maven ni code source)
FROM eclipse-temurin:17-jre
WORKDIR /app
COPY --from=build /app/target/*.jar app.jar
# sinon les previsions deja enregistrees ne sont pas retrouvees (doublons).
ENV TZ=Africa/Tunis
EXPOSE 8085
ENTRYPOINT ["java", "-jar", "app.jar"]
