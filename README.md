# WMS 倉庫管理システム

[![CI](https://github.com/Nutarak/wms/actions/workflows/ci.yml/badge.svg)](https://github.com/Nutarak/wms/actions/workflows/ci.yml)

倉庫の入荷・出荷・在庫・棚卸を管理する Web アプリケーションです（ポートフォリオ用）。

## 公開デモ

**https://wms-demo-rvuu.onrender.com/login?demo=admin** （開くだけで管理者としてログインします）

- 作業者として試す：https://wms-demo-rvuu.onrender.com/login?demo=operator
- 無料プランのため、しばらくアクセスがないと休止します。最初の表示に 1 分ほどかかることがあります。
- データは再起動のたびに初期状態に戻ります。自由に操作してください。

## 画面

**3D 倉庫ビュー**：入荷・出荷・棚卸の操作に合わせて、フォークリフトやトラックが動きます（別タブで操作すると数秒で反映）。

![3D 倉庫ビュー](docs/screenshots/warehouse-3d.png)

| ダッシュボード | 出荷管理 |
|---|---|
| ![ダッシュボード](docs/screenshots/dashboard.png) | ![出荷一覧](docs/screenshots/outbound-list.png) |
| **ピッキングリスト（引当済）** | **入荷実績登録** |
| ![ピッキングリスト](docs/screenshots/outbound-picking.png) | ![入荷実績登録](docs/screenshots/inbound-receive.png) |
| **在庫履歴** | **棚卸（差異あり）** |
| ![在庫履歴](docs/screenshots/inventory-history.png) | ![棚卸](docs/screenshots/stocktake.png) |

## 技術スタック

| 分類 | 技術 |
|---|---|
| フロントエンド | React 19 / TypeScript / Vite / Ant Design 6 / React Router 7 |
| バックエンド | Java 21 / Spring Boot 4.1 / Spring Security（JWT 認証）/ MyBatis |
| データベース | PostgreSQL 16 / Flyway（マイグレーション） |
| テスト | JUnit 5 / MockMvc / Testcontainers（本物の PostgreSQL で結合テスト） |
| インフラ | Docker Compose / nginx |

## システム構成

```mermaid
flowchart LR
    subgraph browser["ブラウザ"]
        UI["React + TypeScript<br/>Ant Design"]
    end
    subgraph app["Spring Boot"]
        direction LR
        SEC["Spring Security<br/>JWT の検証・権限"] --> CTL["Controller<br/>入力チェック"]
        CTL --> SVC["Service<br/>業務ロジック<br/>トランザクション"]
        SVC --> MAP["MyBatis Mapper<br/>SQL は<br/>XML に記述"]
    end
    DB[("PostgreSQL 16<br/>Flyway で<br/>テーブル管理")]
    UI -- "REST API（JSON）<br/>Bearer トークン" --> SEC
    MAP --> DB
```

- ローカル（Docker Compose）：nginx が画面を配信し、`/api/` を Spring Boot に転送する。
- 公開デモ（Render + Neon）：画面を Spring Boot から配信する 1 つのコンテナにまとめ、DB は Neon の PostgreSQL を使う。

## 業務の流れと在庫

```mermaid
flowchart LR
    subgraph stocktake["棚卸"]
        S1["棚卸中<br/>IN_PROGRESS<br/>（対象エリアの<br/>入庫・引当・出荷を停止）"] -- "実数入力・確定" --> S2["確定<br/>COMPLETED"]
    end
    subgraph outbound["出荷"]
        O1["出荷指示<br/>ORDERED"] -- "引当<br/>（在庫の引当済数 +）" --> O2["引当済<br/>ALLOCATED"]
        O2 -- "ピッキング・出荷確定" --> O3["出荷済<br/>SHIPPED"]
    end
    subgraph inbound["入荷"]
        I1["入荷予定<br/>PLANNED"] -- "入荷実績登録" --> I2["入荷完了<br/>COMPLETED"]
    end
    INV[("在庫<br/>数量・引当済数")]
    I2 -- "数量 +" --> INV
    O3 -- "数量 −、引当済数 −" --> INV
    S2 -- "数量を実数に調整" --> INV
```

- 引当可能数 ＝ 数量 − 引当済数。引当済の在庫は他の出荷指示に使えない。
- 数量が変わるたびに在庫履歴（入荷・出荷・棚卸調整）を記録する。
- 入荷予定・出荷指示は確定前なら取消できる（引当済の場合は引当を解除する）。

## 機能

- [x] ログイン・権限（管理者／作業者）
- [x] マスタ管理（商品・ロケーション・取引先）：検索・ページング・登録・編集・無効化
- [x] 入荷管理：入荷予定登録 → 入荷実績登録（検品・入庫）→ 在庫に反映
- [x] 出荷管理：出荷指示登録 → 引当（在庫の確保）→ ピッキングリスト → 出荷確定
- [x] 在庫照会・在庫履歴
- [x] 棚卸：開始（帳簿数を記録）→ 実数入力（途中保存可）→ 確定（在庫を実数に調整）
- [x] ダッシュボード：本日の入出荷予定・遅延、引当待ち・ピッキング待ち、直近 7 日の入出庫グラフ、在庫アラート（安全在庫割れ）
- [x] 3D 倉庫ビュー（three.js）：ロケーションマスタから棚を自動配置し、在庫を箱の数で表示
  - エリアを色で区別（常温・冷蔵・入荷場・出荷場）。引当済みの在庫はオレンジ色の箱
  - 入荷待ち・出荷待ちがあると扉の外にトラックが止まる
  - 入庫：トラックから荷降ろし → フォークリフトが棚へ運ぶ／出庫：棚から取り出し → トラックに積み込み → トラックが出発
  - 棚卸中のエリアは紫の囲いとスキャン面で表示（入出庫停止中）。進捗（入力済み／全体）も表示し、棚卸調整は該当の棚を光らせる
  - 棚にマウスを乗せると在庫の内訳、クリックで詳細を表示
- [x] 入職前トレーニング（`/training`、ログイン不要）：3D 倉庫ビューの描画エンジンを使い、入荷 → 検品 → 入庫、引当 → ピッキング → 出荷、棚卸の 3 レッスンを手順ごとに再生する（日本語／中国語の切り替え、前へ・次へ・一時停止・自動再生、用語解説）

## 入職前トレーニング

![入職前トレーニング](docs/screenshots/training.png)

WMS の業務を知らない人が、入社前に流れの骨格をつかむための画面です。`/training` を開くとログインなしで見られます（データベースにも接続しません）。

- 3D 倉庫ビューと**同じ描画エンジン**で動きます。本物の画面はデータベースの在庫履歴を一定間隔で読んで動きますが、トレーニングでは、レッスンが持つ「手順ごとの状態」を同じ形のデータに変換して渡します（`frontend/src/training/controller.ts`）。
- どの手順へ戻っても飛んでも、同じ状態から再生できます。手順 i の開始時点の状態は「初期状態に手順 0〜i-1 の変化を順に適用したもの」として計算するためです。
- レッスンは**データとして書く**（`frontend/src/training/scenarios/inbound.ts`）。字幕・説明・用語・画面を真似た表・カメラの向き・3D で再生する動きがすべてここにあり、日本語と中国語を対で持ちます。会社ごとに用語や手順が違う場合は、このファイルを複製して書き換え、`TrainingPage.tsx` の `LESSONS` に加えれば、画面や 3D の部品は変えずに別のレッスンにできます。
- 現在のレッスンは、① 入荷 → 検品 → 入庫（`inbound.ts`）、② 出荷指示 → 引当 → ピッキング → 出荷確定（`outbound.ts`）、③ 棚卸：開始 → 実数入力 → 確定（`stocktake.ts`）の 3 本です。②は①の続きの設定（入庫したボールペンを出荷する）で、引当で箱がオレンジになる様子や、棚からトラックへの積み込みを再生します。③は②の続きで、対象エリアが紫の囲いで止まり、差異のある棚が光って在庫が実数に直る様子を再生します。各社の WMS は画面や用語が異なるため、これは共通する考え方をつかむための予習であり、自社システムでの研修の代わりにはなりません。

## 設計のポイント

- **楽観的ロック**：マスタに `version` 列を持ち、更新時に `WHERE version = ?` で照合する。他のユーザーが先に更新していた場合は 409 を返し、上書きを防ぐ。
- **論理削除**：マスタは入荷・出荷データから参照されるため物理削除せず、「無効」にする。コード（商品コード・棚番など）は登録後に変更できない。
- **権限**：参照は全ユーザー、マスタの登録・更新は管理者のみ（`@PreAuthorize`）。画面側でも管理者以外にはボタンを表示しない。
- **エラー形式の統一**：API のエラーは RFC 9457（Problem Details）形式。入力エラーは項目ごとのメッセージを返し、画面の該当項目の下に表示する。
- **在庫の加算は 1 文の SQL**：`INSERT ... ON CONFLICT DO UPDATE SET quantity = quantity + ?` で行うため、同じ棚に同時に入庫しても数量がずれない。在庫を変えるときは必ず在庫履歴も残す。
- **二重入庫の防止**：入荷確定は `UPDATE ... WHERE status = 'PLANNED'` で状態を変え、更新件数が 0 なら 409 にする。2 人が同時に確定しても在庫が増えるのは 1 回だけ（結合テストで 2 スレッド同時実行して確認）。
- **引当は悲観ロック**：引当では対象商品の在庫行を `SELECT ... FOR UPDATE` でロックしてから引当可能数を計算する。在庫 10 個に対して 7 個の出荷指示 2 件、3 個の出荷指示 5 件を同時に引当するテストで、在庫を超えて引当されないことを確認している。ロックは常に在庫行 ID 順に取るのでデッドロックしない。
  - マスタの更新は競合がまれなので楽観ロック、在庫の引当は同じ商品に注文が集中しやすいので悲観ロック、と使い分けている。
- **全部引当か、何もしないか**：1 商品でも足りなければ何も引当せず、不足している商品と数量（例：`ITM-0002（必要 50／引当可能 30）`）を返す。
- **マイナス在庫・過剰引当を DB でも防ぐ**：`CHECK (quantity >= 0)`、`CHECK (allocated_qty <= quantity)`。ロックを外すとテストが失敗し、この CHECK 制約が不正な更新を止めることも確認済み。
- **棚卸中は入出庫停止**：棚卸中のエリアのロケーションは入庫・引当・出荷ができない（数えている間に在庫が動くと差異が正しく出ないため）。同じエリアの棚卸を 2 つ同時に開始できないよう、開始処理はテーブルロックで直列化している。
- **棚卸調整の整合性**：実数が引当済数より少ない場合は確定できない（出荷予定の在庫が消えてしまうため）。差異は在庫履歴に「棚卸調整」として残る。
- **日本時間で集計**：DB 接続ごとに `SET TIME ZONE 'Asia/Tokyo'` を実行し、「今日」や伝票番号の日付が DB サーバーのタイムゾーン（UTC）に左右されないようにしている。
- **グラフはライブラリを使わず SVG で実装**：凡例・ホバー表示に加え、色が見分けにくい人向けに「表」表示も用意。
- **3D ビューの更新は「差分の履歴」で行う**：画面は 3 秒ごとに `GET /api/warehouse/scene?sinceId=最後に見た履歴 ID` を呼び、それより新しい在庫履歴だけをアニメーションとして再生する。サーバーは状態を持たないので、何人が開いていても、別の画面から戻ってきても（ID を sessionStorage に保存）取りこぼしがない。現在の在庫と「最新の履歴 ID」は `REPEATABLE READ` の 1 トランザクションで読み、両者が同じ時点のデータになるようにしている。
  - 入庫のアニメーションでは、フォークリフトが棚に着くまで箱を増やさない（表示上の在庫を一時的に差し引いておく）。
  - three.js は大きいので 3D 画面だけ遅延読み込み（`React.lazy`）し、他の画面の表示速度に影響しないようにしている。
- **MyBatis の動的 SQL**：検索条件は XML マッパーの `<where>` / `<if>` で組み立てる。

## 自動テスト（CI）

GitHub Actions で、push と Pull Request のたびに次を実行しています（`.github/workflows/ci.yml`）。

- バックエンド：結合テスト 45 件（Testcontainers で実際の PostgreSQL を起動し、同時実行時の在庫の整合性まで確認）
- フロントエンド：TypeScript の型チェック・Lint（oxlint）・本番ビルド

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

デモデータが自動で登録されます。

- マスタ：商品 8 件・ロケーション 8 件・取引先 5 件
- 業務データ：初回起動時に、起動日から見て直近 10 日間の入荷・出荷・棚卸を作成します（本日の予定、遅延、引当待ち、安全在庫割れの商品なども含む）。画面操作と同じ業務ロジックを通して作るので、在庫数と在庫履歴は常に一致します。

本番環境では `DEMO_USERS_ENABLED=false`、`DEMO_DATA_ENABLED=false`、`DEMO_DATA_LOCATION=`（空）にすると、デモユーザー・デモデータ・ワンクリックログインがすべて無効になります。
デモデータを作り直すときは `docker compose down -v` で DB を消してから起動してください。

## 公開デモのデプロイ（Render + Neon）

無料プランで、画面と API を 1 つのサービスとして公開します（ルートの `Dockerfile` でフロントエンドをビルドして Spring Boot から配信）。

1. [Neon](https://neon.tech) で PostgreSQL を作成（リージョン：Singapore）し、接続文字列（`postgresql://...`）をコピー
2. [Render](https://render.com) で **New → Blueprint** を選び、このリポジトリを指定（`render.yaml` を読み込む）
3. `DATABASE_URL` に 1. の接続文字列を入力してデプロイ

- `DEMO_DATA_RESET_ON_STARTUP=true` により、起動のたびにマスタと業務データを作り直します（誰でも管理者でログインできるため）。
- 無料プランは 15 分間アクセスがないと休止し、次のアクセス時の起動に 1 分ほどかかります。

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
    outbound/ 出荷（引当・ピッキング・出荷確定）
    stocktake/ 棚卸
    dashboard/ ダッシュボード集計
    warehouse/ 3D 倉庫ビュー用の API（在庫・入出荷待ち・棚卸中エリア・在庫履歴の差分）
    demo/      デモ用業務データの作成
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
  src/warehouse3d/ 3D 倉庫ビュー（配置計算 layout.ts、three.js の描画 WarehouseScene.ts）
docker-compose.yml
```
