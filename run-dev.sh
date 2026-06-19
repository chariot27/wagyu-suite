#!/bin/bash
set -e

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
PROXY_PORT=8081
LOG_DIR="$SCRIPT_DIR/.dev-logs"
mkdir -p "$LOG_DIR"

# ── Gerar config de Firefox ─────────────────────────────────
FF_PROFILE_DIR="/tmp/wagyu-ff-profile"
rm -rf "$FF_PROFILE_DIR"
mkdir -p "$FF_PROFILE_DIR"

cat <<EOF > "$FF_PROFILE_DIR/user.js"
user_pref("network.proxy.type", 1);
user_pref("network.proxy.http", "127.0.0.1");
user_pref("network.proxy.http_port", $PROXY_PORT);
user_pref("network.proxy.ssl", "127.0.0.1");
user_pref("network.proxy.ssl_port", $PROXY_PORT);
user_pref("network.proxy.no_proxies_on", "localhost, 127.0.0.1");
user_pref("network.proxy.share_proxy_settings", true);
user_pref("security.cert_pinning.enforcement_level", 0);
user_pref("security.enterprise_roots.enabled", true);
EOF

# ── Compilar se necessário ──────────────────────────────────
if [ ! -f "$SCRIPT_DIR/wagyu-ui/target/classes/com/wagyu/ui/WagyuUIApplication.class" ]; then
    echo "Compilando projeto..."
    cd "$SCRIPT_DIR"
    mvn install -DskipTests --no-transfer-progress -q
fi

# ── Subir Wagyu Suite UI ────────────────────────────────────
echo "Iniciando Wagyu Suite UI (porta proxy: $PROXY_PORT)..."
cd "$SCRIPT_DIR/wagyu-ui"

# Força a porta no MainController modificando o default antes de rodar
sed -i 's/text="8080"/text="8081"/' src/main/resources/fxml/MainView.fxml || true

mvn org.openjfx:javafx-maven-plugin:0.0.8:run --no-transfer-progress \
    > "$LOG_DIR/wagyu-ui.log" 2>&1 &
WAGYU_PID=$!
echo "Wagyu iniciado com PID: $WAGYU_PID"

# ── Subir Browser (Google Chrome Embutido) ──────────────────
echo "Iniciando Google Chrome com perfil temporário para testes..."
CHROME_PROFILE_DIR="/tmp/wagyu-chrome-profile"
rm -rf "$CHROME_PROFILE_DIR"
mkdir -p "$CHROME_PROFILE_DIR"

google-chrome \
    --user-data-dir="$CHROME_PROFILE_DIR" \
    --proxy-server="http://127.0.0.1:$PROXY_PORT" \
    --ignore-certificate-errors \
    --ignore-certificate-errors-spki-list \
    --no-first-run \
    --no-default-browser-check \
    --disable-web-security \
    "http://github.com" &
BROWSER_PID=$!

echo "=================================================="
echo "Wagyu Suite e Chrome iniciados."
echo "Feche o Wagyu ou o Chrome para encerrar o script."
echo "=================================================="

# ── Aguardar processos ──────────────────────────────────────
wait $WAGYU_PID
wait $BROWSER_PID
