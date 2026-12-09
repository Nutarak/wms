#!/bin/sh
# DATABASE_URL（Neon などが発行する接続文字列）を Spring Boot 用の DB_URL / DB_USER / DB_PASSWORD に変換する。
# 受け付ける形式：
#   postgresql://user:password@host[:port]/db?sslmode=require   （postgres:// も可）
#   psql 'postgresql://...'                                       （Neon の psql スニペットをそのまま貼った場合）
#   jdbc:postgresql://host/db?user=...&password=...              （JDBC 形式はそのまま使う）
set -e

if [ -n "$DATABASE_URL" ]; then
  # 前後の空白・改行・引用符と「psql 」などの前置きを取り除く
  url=$(printf '%s' "$DATABASE_URL" | tr -d '\r\n' | sed -e "s/^[^a-z]*//" -e "s/^psql[[:space:]]*//" -e "s/^[\"']//" -e "s/[\"'[:space:]]*$//")
  case "$url" in
    jdbc:postgresql://*)
      export DB_URL="$url"
      ;;
    postgres://*|postgresql://*)
      rest=${url#*://}
      case "$rest" in
        *@*) creds=${rest%@*}; hostdb=${rest##*@} ;;
        *) echo "ERROR: DATABASE_URL にユーザー名とパスワード（user:password@）が含まれていません" >&2; exit 1 ;;
      esac
      hostdb=${hostdb%%\?*}
      export DB_USER="${creds%%:*}"
      export DB_PASSWORD="${creds#*:}"
      export DB_URL="jdbc:postgresql://${hostdb}?sslmode=${DB_SSLMODE:-require}"
      ;;
    *)
      echo "ERROR: DATABASE_URL の形式が違います（postgresql:// で始まる接続文字列を設定してください）。先頭: $(printf '%s' "$url" | cut -c1-12)..." >&2
      exit 1
      ;;
  esac
  # パスワードは出さずに接続先だけログに出す
  echo "DB 接続先: $(printf '%s' "$DB_URL" | sed -e 's/[?].*//' -e 's/^jdbc:postgresql:\/\///') (user=${DB_USER:-JDBC URL 内})"
elif [ -n "$RENDER" ] && [ -z "$DB_URL" ]; then
  echo "ERROR: 環境変数 DATABASE_URL が設定されていません。Render の Environment に Neon の接続文字列（postgresql://...）を設定してください。" >&2
  exit 1
fi

exec java -jar /app/app.jar
