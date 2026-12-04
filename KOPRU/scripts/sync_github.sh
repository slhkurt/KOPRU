#!/usr/bin/env bash
set -euo pipefail
OWNER="slhkurt"
REPO="KOPRU"
REMOTE_URL="https://github.com/${OWNER}/${REPO}.git"
BRANCH="main"
COMMIT_MESSAGE="${1:-KÖPRÜ: kaynak kodu senkronize et}"
command -v git >/dev/null 2>&1 || { echo "git bulunamadı"; exit 1; }
command -v gh >/dev/null 2>&1 || { echo "GitHub CLI bulunamadı"; exit 1; }
if [[ ! -d .git ]]; then git init -b "${BRANCH}"; fi
gh auth status >/dev/null 2>&1 || { echo "Önce gh auth login çalıştırın"; exit 1; }
if git remote get-url origin >/dev/null 2>&1; then
  [[ "$(git remote get-url origin)" == "${REMOTE_URL}" ]] || git remote set-url origin "${REMOTE_URL}"
else
  git remote add origin "${REMOTE_URL}"
fi
git add .
if ! git diff --cached --quiet; then git commit -m "${COMMIT_MESSAGE}"; fi
git push -u origin "${BRANCH}"
