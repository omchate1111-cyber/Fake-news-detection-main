FROM maven:3.9-eclipse-temurin-21 AS build

WORKDIR /app

COPY health-backend/pom.xml health-backend/pom.xml
COPY health-backend/src health-backend/src
COPY healthai-frontend healthai-frontend

WORKDIR /app/health-backend

RUN mvn -B clean package -DskipTests

FROM eclipse-temurin:21-jre

WORKDIR /app

COPY --from=build /app/health-backend/target/health-0.0.1-SNAPSHOT.jar app.jar

ENV BIND_ADDRESS=0.0.0.0
ENV PORT=10000

EXPOSE 10000

ENTRYPOINT ["java", "-Xms64m", "-Xmx192m", "-XX:+UseSerialGC", "-jar", "app.jar"]