FROM eclipse-temurin:21-jdk-alpine
ARG JAR_FILE=./target/backend.jar
COPY ./target/*.jar app.jar
ENTRYPOINT ["java", "-jar", "/app.jar"]