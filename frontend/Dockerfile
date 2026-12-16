# Requires the additional build context "backend":
#   docker build --build-context backend=backend frontend

# ==== GENERATE API TYPES ====
FROM maven:3-eclipse-temurin-21 AS api-types

WORKDIR /app/backend

COPY --from=backend pom.xml .
RUN mvn -B dependency:go-offline

COPY --from=backend src ./src
RUN mvn -B process-classes

# ==== BUILD ====
FROM node:24-alpine AS build

WORKDIR /app

# Install dependencies
COPY package.json package-lock.json ./
RUN npm ci

# Build project
COPY . .
COPY --from=api-types /app/frontend/src/generated ./src/generated
RUN npm run build

# ==== RUNTIME ====
FROM nginx:alpine
COPY nginx.conf.template /etc/nginx/templates/default.conf.template
COPY --from=build /app/dist /usr/share/nginx/html
EXPOSE 80
