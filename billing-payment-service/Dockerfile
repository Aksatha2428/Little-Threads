# Stage 1: Build and test with Maven + JDK 21
FROM maven:3.9-eclipse-temurin-21 AS build
WORKDIR /workspace

COPY billing-payment-service/pom.xml billing-payment-service/pom.xml
COPY shared-proto shared-proto
RUN mvn -B -f billing-payment-service/pom.xml -DskipTests dependency:go-offline

COPY billing-payment-service/src billing-payment-service/src
RUN mvn -B -f billing-payment-service/pom.xml test -DargLine="-Dnet.bytebuddy.experimental=true"
RUN mvn -B -f billing-payment-service/pom.xml -DskipTests package

# Stage 2: Runtime JRE 21
FROM eclipse-temurin:21-jre
WORKDIR /app

COPY --from=build /workspace/billing-payment-service/target/billing-service-*.jar /app/app.jar

EXPOSE 8080
ENV JAVA_OPTS="-XX:MaxRAMPercentage=75.0"

ENTRYPOINT ["sh", "-c", "java $JAVA_OPTS -jar /app/app.jar"]
