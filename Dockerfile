# ---- Build ------------------------------------------------------------------
FROM gradle:8.14.3-jdk21 AS build
WORKDIR /workspace
COPY . .
RUN gradle bootJar --no-daemon -x test

# ---- Runtime ----------------------------------------------------------------
FROM eclipse-temurin:21-jre
RUN useradd --system --uid 1001 --no-create-home bytebank
WORKDIR /app
COPY --from=build /workspace/build/libs/bytebank-ai.jar /app/bytebank-ai.jar
USER bytebank
EXPOSE 8080
ENTRYPOINT ["java", "-XX:MaxRAMPercentage=75", "-jar", "/app/bytebank-ai.jar"]
