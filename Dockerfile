# Stage 1: Build the Spring Boot JAR using JDK 19
FROM eclipse-temurin:19-jdk AS build
WORKDIR /app
COPY pom.xml mvnw .
COPY .mvn .mvn
COPY src ./src
RUN chmod +x ./mvnw && ./mvnw -q -DskipTests package

# Stage 2: Run the JAR using JRE 19
FROM eclipse-temurin:19-jre
WORKDIR /app
COPY --from=build /app/target/*.jar app.jar
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "app.jar"]