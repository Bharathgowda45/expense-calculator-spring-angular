# ---- Stage 1: build the Angular frontend ----
FROM node:24-alpine AS frontend
WORKDIR /build/frontend
COPY frontend/package.json frontend/package-lock.json ./
RUN npm ci
COPY frontend/ ./
RUN npm run build
# Angular 22 outputs to dist/frontend/browser

# ---- Stage 2: build the Spring Boot jar (frontend copied into static/) ----
FROM eclipse-temurin:21-jdk AS backend
WORKDIR /build
COPY .mvn/ .mvn/
COPY mvnw pom.xml ./
RUN sh ./mvnw -B -q dependency:go-offline || true
COPY src/ src/
COPY --from=frontend /build/frontend/dist/frontend/browser/ src/main/resources/static/
RUN sh ./mvnw -B -DskipTests package

# ---- Stage 3: run ----
FROM eclipse-temurin:21-jre-alpine
WORKDIR /app
RUN addgroup -S app && adduser -S app -G app
COPY --from=backend /build/target/expense-calculator.jar app.jar
USER app
ENV PORT=8080
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "app.jar"]
