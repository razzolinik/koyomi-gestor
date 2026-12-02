FROM eclipse-temurin:24-jdk AS build
WORKDIR /app
COPY .mvn .mvn
COPY mvnw pom.xml ./
RUN sh ./mvnw -q -B dependency:go-offline -DskipTests
COPY src src
RUN sh ./mvnw -q -B package -Dmaven.test.skip=true && cp target/*.jar app.jar

FROM eclipse-temurin:24-jre
RUN useradd --system --no-create-home app
USER app
COPY --from=build /app/app.jar /app.jar
EXPOSE 8080
ENTRYPOINT ["java", "-XX:MaxRAMPercentage=75", "-jar", "/app.jar"]
