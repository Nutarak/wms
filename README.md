# WMS 倉庫管理システム

倉庫の入荷・出荷・在庫・棚卸を管理する Web アプリケーションです（ポートフォリオ用）。

## 技術スタック

| 分類 | 技術 |
|---|---|
| フロントエンド | React 19 / TypeScript / Vite / Ant Design 6 / React Router 7 |
| バックエンド | Java 21 / Spring Boot 4.1 / Spring Security（JWT 認証）/ MyBatis |
| データベース | PostgreSQL 16 / Flyway（マイグレーション） |
| テスト | JUnit 5 / MockMvc / Testcontainers（本物の PostgreSQL で結合テスト） |
| インフラ | Docker Compose / nginx |

## 機能

- [x] ログイン・権限（管理者／作業者）
- [ ] マスタ管理（商品・ロケーション・取引先）
- [ ] 入荷管理（入荷予定 → 検品 → 入庫）
- [ ] 出荷管理（出荷指示 → ピッキング → 出庫）
- [ ] 在庫照会・在庫履歴
- [ ] 棚卸
- [ ] ダッシュボード

## 起動方法

Docker と Docker Compose が必要です。

```bash
cp .env.example .env   # JWT_SECRET を変更する
docker compose up -d --build
```

ブラウザで http://localhost:8000 を開きます。

| ユーザー名 | パスワード | 権限 |
|---|---|---|
| admin | admin123 | 管理者 |
| operator | operator123 | 作業者 |

## ローカル開発

```bash
docker compose up -d db                 # DB だけ起動（localhost:5433）

cd backend && ./mvnw spring-boot:run    # http://localhost:8080
cd frontend && pnpm install && pnpm dev # http://localhost:5173（/api は 8080 へ転送）
```

テスト（Docker が必要）：

```bash
cd backend && ./mvnw test
```

## ディレクトリ構成

```
backend/    Spring Boot（API）
  src/main/java/com/example/wms/
    auth/     ログイン・JWT 発行
    user/     ユーザー
    config/   セキュリティ設定
    common/   共通（エラー処理）
  src/main/resources/db/migration/  Flyway の SQL
frontend/   React（画面）
  src/api/      API クライアント
  src/auth/     ログイン状態の管理
  src/layouts/  共通レイアウト（メニュー）
  src/pages/    各画面
docker-compose.yml
```
