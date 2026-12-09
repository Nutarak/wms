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
- [x] マスタ管理（商品・ロケーション・取引先）：検索・ページング・登録・編集・無効化
- [x] 入荷管理：入荷予定登録 → 入荷実績登録（検品・入庫）→ 在庫に反映
- [ ] 出荷管理（出荷指示 → ピッキング → 出庫）
- [x] 在庫照会・在庫履歴
- [ ] 棚卸
- [ ] ダッシュボード

## 設計のポイント

- **楽観的ロック**：マスタに `version` 列を持ち、更新時に `WHERE version = ?` で照合する。他のユーザーが先に更新していた場合は 409 を返し、上書きを防ぐ。
- **論理削除**：マスタは入荷・出荷データから参照されるため物理削除せず、「無効」にする。コード（商品コード・棚番など）は登録後に変更できない。
- **権限**：参照は全ユーザー、マスタの登録・更新は管理者のみ（`@PreAuthorize`）。画面側でも管理者以外にはボタンを表示しない。
- **エラー形式の統一**：API のエラーは RFC 9457（Problem Details）形式。入力エラーは項目ごとのメッセージを返し、画面の該当項目の下に表示する。
- **在庫の加算は 1 文の SQL**：`INSERT ... ON CONFLICT DO UPDATE SET quantity = quantity + ?` で行うため、同じ棚に同時に入庫しても数量がずれない。在庫を変えるときは必ず在庫履歴も残す。
- **二重入庫の防止**：入荷確定は `UPDATE ... WHERE status = 'PLANNED'` で状態を変え、更新件数が 0 なら 409 にする。2 人が同時に確定しても在庫が増えるのは 1 回だけ（結合テストで 2 スレッド同時実行して確認）。
- **マイナス在庫を DB でも防ぐ**：`inventory.quantity` に `CHECK (quantity >= 0)`。
- **MyBatis の動的 SQL**：検索条件は XML マッパーの `<where>` / `<if>` で組み立てる。

## 起動方法

Docker と Docker Compose が必要です。

```bash
cp .env.example .env   # JWT_SECRET を変更する
docker compose up -d --build
```

ブラウザで http://localhost:8000 を開きます。ログイン画面の「デモアカウントでログイン」ボタンを押すと、すぐに操作できます。

次の URL を開くと自動でログインします。

- 管理者：http://localhost:8000/login?demo=admin
- 作業者：http://localhost:8000/login?demo=operator

| ユーザー名 | パスワード | 権限 |
|---|---|---|
| admin | admin123 | 管理者 |
| operator | operator123 | 作業者 |

デモデータ（商品 8 件・ロケーション 8 件・取引先 5 件）が自動で登録されます。
本番環境では `DEMO_USERS_ENABLED=false`、`DEMO_DATA_LOCATION=`（空）にすると、デモユーザー・デモデータ・ワンクリックログインがすべて無効になります。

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
    master/   マスタ（item 商品 / location ロケーション / partner 取引先）
    inbound/  入荷
    inventory/ 在庫・在庫履歴
    config/   セキュリティ設定
    common/   共通（エラー処理）
  src/main/resources/
    db/migration/  Flyway の SQL（テーブル定義）
    db/demo/       デモデータ
    mapper/        MyBatis の SQL（XML）
frontend/   React（画面）
  src/api/      API クライアント
  src/auth/     ログイン状態の管理
  src/components/ 共通部品（マスタ一覧・登録画面、マスタ選択）
  src/hooks/    共通フック（検索・ページング）
  src/layouts/  共通レイアウト（メニュー）
  src/pages/    各画面
docker-compose.yml
```
