#!/bin/sh
# DATABASE_URL（postgresql://user:password@host/db?sslmode=require 形式。Neon などがこの形で発行する）
# が渡されたら、Spring Boot 用の DB_URL / DB_USER / DB_PASSWORD に分解する。
set -e
if [ -n "$DATABASE_URL" ]; then
  rest=${DATABASE_URL#*://}
  creds=${rest%%@*}
  hostdb=${rest#*@}
  hostdb=${hostdb%%\?*}
  export DB_USER="${creds%%:*}"
  export DB_PASSWORD="${creds#*:}"
  export DB_URL="jdbc:postgresql://${hostdb}?sslmode=${DB_SSLMODE:-require}"
fi
exec java -jar /app/app.jar
