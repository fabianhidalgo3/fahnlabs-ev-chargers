#!/usr/bin/env bash
# Deploys the committed code (git HEAD) to the server (SSH host "tcgserver") at https://chargers.fahnlabs.cl.
# Usage: bash scripts/deploy.sh
#
# Server layout:
#   /opt/fahnlabs-ev-chargers/app   code of the last deployment (replaced on every run)
#   /opt/fahnlabs-ev-chargers/.env  secrets (created with random values on the first run, then kept)
set -euo pipefail

HOST=${HOST:-tcgserver}
REMOTE=/opt/fahnlabs-ev-chargers
CADDYFILE=/opt/emob/deploy/Caddyfile
CADDY=emob-caddy-1
DOMAIN=chargers.fahnlabs.cl
ROOT="$(cd "$(dirname "$0")/.." && pwd)"

# One SSH connection for the whole run (the server's sshd penalises bursts of connections).
SSH_OPTS=(-o ControlMaster=auto -o ControlPath="$HOME/.ssh/cm-%C" -o ControlPersist=120 -o ServerAliveInterval=15)
export RSYNC_RSH="ssh ${SSH_OPTS[*]}"
TARBALL=$(mktemp --suffix=.tar.gz)
trap 'rm -f "$TARBALL"; ssh "${SSH_OPTS[@]}" -O exit "$HOST" 2>/dev/null || true' EXIT

cd "$ROOT"
if [ -n "$(git status --porcelain --untracked-files=no)" ]; then
  echo "!! Uncommitted changes are NOT deployed (only git HEAD $(git rev-parse --short HEAD))."
fi

echo "==> Uploading $(git rev-parse --short HEAD)"
git archive --format=tar.gz -o "$TARBALL" HEAD
ssh "${SSH_OPTS[@]}" "$HOST" "mkdir -p $REMOTE"
rsync -az --partial "$TARBALL" "$HOST:$REMOTE/release.tar.gz"

echo "==> Activating on the server"
ssh "${SSH_OPTS[@]}" "$HOST" "REMOTE=$REMOTE CADDYFILE=$CADDYFILE CADDY=$CADDY DOMAIN=$DOMAIN bash -s" <<'EOF'
set -euo pipefail
cd "$REMOTE"
rm -rf app.new && mkdir app.new
tar -C app.new -xzf release.tar.gz && rm release.tar.gz

# Secrets: generated once, then kept across deployments
if [ ! -f .env ]; then
  umask 077
  {
    echo "DB_PASSWORD=$(openssl rand -hex 24)"
    echo "JWT_SECRET=$(openssl rand -hex 32)"
    echo "ADMIN_USERNAME=admin"
    echo "ADMIN_PASSWORD=$(openssl rand -base64 18 | tr -d '/+=')"
    echo "OPERATOR_USERNAME=operator"
    echo "OPERATOR_PASSWORD=$(openssl rand -base64 18 | tr -d '/+=')"
  } > .env
  echo "Created $REMOTE/.env with random secrets (read the passwords with: ssh tcgserver cat $REMOTE/.env)"
fi

# Atomic swap of the code folder
rm -rf app.old
if [ -d app ]; then mv app app.old; fi
mv app.new app

docker compose -f app/deploy/docker-compose.prod.yml --env-file .env up -d --build --wait --quiet-pull 2>&1 \
  | grep -vE '^ *#|^ *=>' || true
docker compose -f app/deploy/docker-compose.prod.yml --env-file .env ps --format '{{.Name}} {{.Status}}'

# Add the Caddy block only the first time (append keeps the inode of the bind mount)
if ! grep -q "^$DOMAIN {" "$CADDYFILE"; then
  cp "$CADDYFILE" "$CADDYFILE.bak-$(date +%Y%m%d-%H%M%S)"
  cat "$CADDYFILE" app/deploy/Caddyfile.chargers > /tmp/Caddyfile.candidate
  docker cp /tmp/Caddyfile.candidate "$CADDY":/tmp/Caddyfile.candidate
  docker exec "$CADDY" caddy validate --adapter caddyfile --config /tmp/Caddyfile.candidate
  cat app/deploy/Caddyfile.chargers >> "$CADDYFILE"
  docker exec "$CADDY" caddy reload --adapter caddyfile --config /etc/caddy/Caddyfile
  echo "Caddy: $DOMAIN block added and reloaded"
else
  echo "Caddy: $DOMAIN block already present"
fi

# Internal check: Caddy -> container
docker exec "$CADDY" wget -qO- http://fahnlabs-ev-chargers:8080/actuator/health
echo
EOF
echo "==> Done: https://$DOMAIN/swagger-ui.html"
