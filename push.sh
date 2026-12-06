#!/data/data/com.termux/files/usr/bin/bash
# Uso (Termux):  bash push.sh
# Carica il progetto su GitHub, aspetta la compilazione e scarica l'APK.
set -e
cd "$(dirname "$0")"

command -v git >/dev/null && command -v curl >/dev/null && command -v jq >/dev/null || pkg install -y git curl jq

[ -f .gh_config ] && . ./.gh_config

# 1) login già fatto con gh → uso quello
if command -v gh >/dev/null && gh auth status >/dev/null 2>&1; then
  GH_TOKEN=$(gh auth token)
  GH_USER=$(gh api user -q .login)
  # per pushare il workflow serve lo scope "workflow"
  if ! curl -sI -H "Authorization: Bearer $GH_TOKEN" https://api.github.com/user | tr -d '\r' | grep -i '^x-oauth-scopes:' | grep -qw workflow; then
    echo "Aggiungo il permesso 'workflow' al login gh (segui le istruzioni)…"
    gh auth refresh -h github.com -s workflow
    GH_TOKEN=$(gh auth token)
  fi
else
  # 2) altrimenti chiedo un token
  if [ -z "$GH_USER" ]; then read -rp "Utente GitHub: " GH_USER; fi
  if [ -z "$GH_TOKEN" ]; then
    echo "Serve un token (github.com/settings/tokens → classic → spunta 'repo' e 'workflow')"
    read -rsp "Token: " GH_TOKEN; echo
  fi
fi
if [ -z "$GH_REPO" ]; then read -rp "Nome repository [mappe]: " GH_REPO; GH_REPO=${GH_REPO:-mappe}; fi
printf 'GH_REPO=%s\n' "$GH_REPO" > .gh_config
chmod 600 .gh_config

API=https://api.github.com
AUTH="Authorization: Bearer $GH_TOKEN"

# crea il repo se non esiste (pubblico, così le build sono gratuite e l'APK è scaricabile)
code=$(curl -s -o /dev/null -w '%{http_code}' -H "$AUTH" "$API/repos/$GH_USER/$GH_REPO")
if [ "$code" = "404" ]; then
  echo "Creo il repository $GH_REPO…"
  curl -s -H "$AUTH" -d "{\"name\":\"$GH_REPO\",\"private\":false}" "$API/user/repos" >/dev/null
fi

[ -d .git ] || { git init -q; git checkout -q -b main; }
git config user.name  >/dev/null || git config user.name  "$GH_USER"
git config user.email >/dev/null || git config user.email "$GH_USER@users.noreply.github.com"
git add -A
git commit -q -m "Aggiornamento $(date +%F_%H:%M)" || echo "Nessuna modifica da committare"
echo "Push…"
git push -q --force "https://$GH_USER:$GH_TOKEN@github.com/$GH_USER/$GH_REPO.git" HEAD:main

echo "Attendo la compilazione (circa 4-6 minuti)…"
sleep 15
while :; do
  r=$(curl -s -H "$AUTH" "$API/repos/$GH_USER/$GH_REPO/actions/runs?per_page=1")
  st=$(echo "$r" | jq -r '.workflow_runs[0].status')
  cc=$(echo "$r" | jq -r '.workflow_runs[0].conclusion')
  printf '\r stato: %s        ' "$st"
  [ "$st" = "completed" ] && break
  sleep 10
done
echo
if [ "$cc" != "success" ]; then
  echo "Build fallita ($cc). Guarda i log: https://github.com/$GH_USER/$GH_REPO/actions"
  exit 1
fi

[ -d ~/storage/downloads ] || termux-setup-storage
sleep 2
out=~/storage/downloads/Mappe.apk
curl -sL "https://github.com/$GH_USER/$GH_REPO/releases/download/latest/Mappe.apk" -o "$out"
echo "APK scaricato in Download/Mappe.apk"
termux-open "$out" 2>/dev/null || echo "Aprilo dal file manager per installarlo."
