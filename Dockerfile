# ==========================================
# BUILD STAGE
# ==========================================

FROM eclipse-temurin:21-jdk AS build

WORKDIR /app

# Copy Maven project
COPY . .

# Give Maven wrapper permission
RUN chmod +x mvnw

# Build Spring Boot application
RUN ./mvnw clean package -DskipTests


# ==========================================
# RUNTIME STAGE
# ==========================================

FROM eclipse-temurin:21-jre

WORKDIR /app

# Copy generated JAR
COPY --from=build /app/target/car-rental-backend-1.0.0.jar app.jar

# Render port
EXPOSE 8080

# Start Spring Boot
ENTRYPOINT ["sh", "-c", "java -Dserver.port=${PORT:-8080} -jar app.jar"]