FROM maven:3.9-eclipse-temurin-17 AS build
WORKDIR /workspace
COPY pom.xml .
COPY src/main ./src/main
RUN mvn -B -ntp -Dmaven.test.skip=true package

FROM eclipse-temurin:17-jre
WORKDIR /app
COPY --from=build /workspace/target/*.jar /app/ms4.jar
USER 10001:10001
EXPOSE 8040
ENTRYPOINT ["java", "-jar", "/app/ms4.jar"]
