# 公開デモ用の単一イメージ（Render などで 1 サービスとして動かす）
# フロントエンドをビルドして Spring Boot の static/ に入れ、1 つの jar から画面と API を配信する。
# ローカルでは docker-compose.yml（バックエンドとフロントエンドを別コンテナ）を使う。

# ---- frontend ----
FROM node:24-alpine AS frontend
WORKDIR /app
RUN npm install -g pnpm@10
COPY frontend/package.json frontend/pnpm-lock.yaml ./
RUN pnpm install --frozen-lockfile
COPY frontend/ .
RUN pnpm build

# ---- backend ----
FROM maven:3.9-eclipse-temurin-21 AS backend
WORKDIR /app
COPY backend/pom.xml .
RUN mvn -q -B dependency:go-offline
COPY backend/src ./src
COPY --from=frontend /app/dist ./src/main/resources/static
RUN mvn -q -B package -DskipTests

# ---- run ----
FROM eclipse-temurin:21-jre
WORKDIR /app
RUN useradd --system --uid 1001 app
COPY --from=backend /app/target/*.jar app.jar
COPY docker-entrypoint.sh /docker-entrypoint.sh
USER app
# 無料プラン（メモリ 512MB・CPU 少なめ）向け：ヒープを抑え、起動を速くする
ENV JAVA_TOOL_OPTIONS="-XX:MaxRAMPercentage=70 -XX:+UseSerialGC -XX:TieredStopAtLevel=1 -Xss512k"
EXPOSE 8080
ENTRYPOINT ["/docker-entrypoint.sh"]
