#!/usr/bin/env bash
# Run locally, NOT in GitHub Actions. Never commit the signing key or password.
set -euo pipefail
umask 077
repo="ZakTreister/RestoringControl"
dir="$HOME/.nightphone-signing"
key="$dir/nightphone.p12"
password="$dir/password"
for cmd in gh keytool openssl base64 tr; do
  command -v "$cmd" >/dev/null || { echo "Missing $cmd. Install GitHub CLI, JDK 17 and OpenSSL, then retry." >&2; exit 1; }
done
gh auth status --hostname github.com
# Refuse to generate a replacement key when secrets already exist.
existing=$(gh secret list --repo "$repo" --json name --jq '.[].name')
if [[ -f "$key" && -f "$password" ]]; then
  echo "Local signing backup already exists; not generating a new key."
  if grep -Eq '^NIGHTPHONE_KEYSTORE_(B64|PASSWORD)$' <<< "$existing"; then
    echo "Signing secrets already exist (or setup was partially completed)."
    echo "No secrets were changed. To finish a partial setup, use your original backup and set only the missing secret manually."
    exit 0
  fi
elif [[ -e "$key" || -e "$password" ]]; then
  echo "Incomplete local signing backup. Refusing to overwrite. Restore the original files." >&2
  exit 1
else
  if grep -Eq '^NIGHTPHONE_KEYSTORE_(B64|PASSWORD)$' <<< "$existing"; then
    echo "Signing secrets already exist. Do not generate a replacement. Use the original backup." >&2
    exit 1
  fi
  mkdir -p "$dir"
  chmod 700 "$dir"
  openssl rand -hex 32 > "$password"
  export NIGHTPHONE_KEYSTORE_PASSWORD="$(cat "$password")"
  keytool -genkeypair -keystore "$key" -storetype PKCS12 \
    -alias nightphone -keyalg RSA -keysize 3072 -validity 10000 \
    -dname "CN=NightPhone Signing" \
    -storepass:env NIGHTPHONE_KEYSTORE_PASSWORD -keypass:env NIGHTPHONE_KEYSTORE_PASSWORD
fi
export NIGHTPHONE_KEYSTORE_PASSWORD="$(cat "$password")"
# Verify local backup before writing any secret.
keytool -list -keystore "$key" -storetype PKCS12 -alias nightphone -storepass:env NIGHTPHONE_KEYSTORE_PASSWORD >/dev/null
echo "Uploading signing secrets without displaying their values..."
base64 < "$key" | tr -d '\r\n' | gh secret set NIGHTPHONE_KEYSTORE_B64 --repo "$repo"
printf '%s' "$NIGHTPHONE_KEYSTORE_PASSWORD" | gh secret set NIGHTPHONE_KEYSTORE_PASSWORD --repo "$repo"
unset NIGHTPHONE_KEYSTORE_PASSWORD
echo "Signing configured. Keep a secure backup of $dir (both files)."
echo "Start the next build with: gh workflow run build-apk.yml --repo $repo --ref main"
