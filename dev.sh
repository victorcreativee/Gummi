#!/usr/bin/env bash
# Run GUMMI on this computer.
#
#   ./dev.sh start     database, all services, then the website (production build)
#   ./dev.sh stop      stop the services and the website (the database keeps running)
#   ./dev.sh status    what is up, port by port
#   ./dev.sh logs X    follow one log, e.g. ./dev.sh logs proof-service
#   ./dev.sh create-admin   create the admin account, or set a new password on it
#
# Ports (all in the 6000s so they don't clash with other projects):
#   website 6030 · gateway 6080 · auth 6081 · talent 6082 · user 6083 · proof 6084
#   project 6085 · learning 6086 · opportunity 6087 · ai 6088 · payment 6089 · postgres 6433 · redis 6380

set -u
cd "$(dirname "$0")"
ROOT="$(pwd)"
LOGS="$ROOT/.dev-logs"
mkdir -p "$LOGS"

SERVICES=(
  "auth-service 6081"
  "talent-service 6082"
  "user-service 6083"
  "proof-service 6084"
  "project-service 6085"
  "learning-service 6086"
  "opportunity-service 6087"
  "ai-service 6088"
  "payment-service 6089"
  "api-gateway 6080"
)
WEB_PORT=6030

# No email provider locally, so password reset links go to the auth log: ./dev.sh logs auth-service
export GUMMI_MAIL_LOG_LINKS=true
# Who can open the admin dashboard. The real admin emails live in infrastructure/admin.env, which
# git ignores, so nobody's address ends up in the repository. The test admin always works locally.
[ -f infrastructure/admin.env ] && . infrastructure/admin.env
export GUMMI_ADMIN_EMAILS="admin1110@example.test${GUMMI_ADMIN_EMAILS:+,$GUMMI_ADMIN_EMAILS}"

# Pesapal or Flutterwave keys live in infrastructure/payments.env, which git ignores. Without them, this computer
# uses a test checkout where no money moves. Servers never set GUMMI_PAYMENTS_TEST_MODE.
[ -f infrastructure/payments.env ] && set -a && . infrastructure/payments.env && set +a
export GUMMI_PAYMENTS_TEST_MODE="${GUMMI_PAYMENTS_TEST_MODE:-true}"

listening() { lsof -nP -iTCP:"$1" -sTCP:LISTEN >/dev/null 2>&1; }

wait_for() { # port, seconds
  for _ in $(seq 1 "$2"); do listening "$1" && return 0; sleep 1; done
  return 1
}

start() {
  echo "Database"
  docker compose -f infrastructure/docker-compose.yml up -d >/dev/null || { echo "  Docker isn't running. Open Docker Desktop and try again."; exit 1; }
  for _ in $(seq 1 30); do docker exec gummi-postgres pg_isready -U gummi_user >/dev/null 2>&1 && break; sleep 1; done
  for db in gummi_payment_db; do
    docker exec gummi-postgres psql -U gummi_user -d postgres -tAc "SELECT 1 FROM pg_database WHERE datname='$db'" | grep -q 1 \
      || docker exec gummi-postgres psql -U gummi_user -d postgres -qc "CREATE DATABASE $db" >/dev/null
  done
  echo "  postgres 6433, redis 6380"

  echo "Services"
  for entry in "${SERVICES[@]}"; do
    set -- $entry
    if listening "$2"; then echo "  $1 already on $2"; continue; fi
    (cd "apps/$1" && nohup ./mvnw -q spring-boot:run > "$LOGS/$1.log" 2>&1 < /dev/null &)
    echo "  $1 starting on $2"
  done

  echo "Waiting for the services (first start can take a few minutes)"
  for entry in "${SERVICES[@]}"; do
    set -- $entry
    if wait_for "$2" 240; then echo "  ✓ $1"; else echo "  ✗ $1 didn't start — see ./dev.sh logs $1"; fi
  done

  echo "Website"
  if listening "$WEB_PORT"; then
    echo "  already on $WEB_PORT"
  else
    # A production build: `next dev` was too heavy for this machine.
    (cd apps/web && nohup sh -c "npm run build && npm start" > "$LOGS/web.log" 2>&1 < /dev/null &)
    if wait_for "$WEB_PORT" 300; then echo "  ✓ http://localhost:$WEB_PORT"; else echo "  ✗ didn't start — see ./dev.sh logs web"; fi
  fi
}

stop() {
  for entry in "${SERVICES[@]}" "web $WEB_PORT"; do
    set -- $entry
    pids=$(lsof -ti tcp:"$2" -sTCP:LISTEN 2>/dev/null)
    if [ -n "$pids" ]; then kill $pids && echo "  stopped $1"; fi
  done
}

status() {
  for entry in "web $WEB_PORT" "${SERVICES[@]}" "postgres 6433" "redis 6380"; do
    set -- $entry
    if listening "$2"; then printf "  ✓ %-20s %s\n" "$1" "$2"; else printf "  · %-20s %s (down)\n" "$1" "$2"; fi
  done
}

case "${1:-}" in
  start) start ;;
  stop) stop ;;
  restart) stop; sleep 2; start ;;
  status) status ;;
  create-admin) python3 infrastructure/create-admin.py ;;
  logs) tail -f "$LOGS/${2:?which log? e.g. proof-service or web}.log" ;;
  *) sed -n '2,13p' "$0" | sed 's/^# \{0,1\}//' ;;
esac
