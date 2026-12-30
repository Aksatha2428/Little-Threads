# ============================================================================
# Stage 1: Builder - compiles Protobuf/gRPC code and packages the Spring Boot JAR
# ============================================================================
FROM maven:3.9.9-eclipse-temurin-21 AS builder

WORKDIR /app

# Copy pom.xml first and download dependencies so Docker caches this layer
COPY pom.xml .
RUN mvn dependency:go-offline -B

# Copy source code (including src/main/proto) and build the executable fat JAR
COPY src ./src
RUN mvn clean package -DskipTests -B

# ============================================================================
# Stage 2: Runtime - lightweight JRE-only image (much smaller than JDK/Maven)
# ============================================================================
FROM eclipse-temurin:21-jre-alpine

WORKDIR /app

# Copy only the compiled JAR from the builder stage
COPY --from=builder /app/target/*.jar app.jar

# 8082 = REST API, 9092 = internal gRPC server
EXPOSE 8082 9092

ENTRYPOINT ["java", "-jar", "app.jar"]
