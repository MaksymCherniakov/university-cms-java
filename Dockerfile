FROM maven:3-eclipse-temurin-25 AS build
WORKDIR /build
COPY pom.xml .
COPY src src
RUN --mount=type=cache,target=/root/.m2 mvn -B -DskipTests package

FROM eclipse-temurin:25-jre
WORKDIR /app
RUN useradd --system --no-create-home university
COPY --from=build /build/target/university-cms-*.jar app.jar
USER university
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "app.jar"]
