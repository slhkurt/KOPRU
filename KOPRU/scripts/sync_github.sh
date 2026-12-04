#!/usr/bin/env bash
set -euo pipefail
OWNER="slhkurt"
REPO="KOPRU"
REMOTE_URL="https://github.com/${OWNER}/${REPO}.git"
BRANCH="main"
COMMIT_MESSAGE="${1:-KÖPRÜ: kaynak kodu senkronize et}"

command -v git >/dev/null 2>&1 || { echo "HATA: git bulunamadı."; exit 1; }
command -v gh >/dev/null 2>&1 || { echo "HATA: GitHub CLI (gh) bulunamadı."; exit 1; }

if [[ ! -d .git ]]; then git init -b "${BRANCH}"; fi
gh auth status >/dev/null 2>&1 || { echo "Önce gh auth login çalıştırın."; exit 1; }

if ! gh repo view "${OWNER}/${REPO}" >/dev/null 2>&1; then
  gh repo create "${OWNER}/${REPO}" --private --source=. --remote=origin
fi

if git remote get-url origin >/dev/null 2>&1; then
  [[ "$(git remote get-url origin)" == "${REMOTE_URL}" ]] || git remote set-url origin "${REMOTE_URL}"
else
  git remote add origin "${REMOTE_URL}"
fi

git add .
if ! git diff --cached --quiet; then git commit -m "${COMMIT_MESSAGE}"; else echo "Yeni değişiklik yok."; fi
git push -u origin "${BRANCH}"
echo "KÖPRÜ GitHub senkronizasyonu tamamlandı."
