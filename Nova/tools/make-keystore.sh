#!/usr/bin/env bash
# Makes the signing key for your Nova builds, once.
#
# Why: Android only lets an app be updated by a file signed with the SAME key. GitHub builds on a fresh
# machine every time, so without your own key each build looks like a different app and "Update"
# fails with "App not installed". With this key, every build installs over the last one.
#
# Needs Java (keytool). On a PC: install any JDK. On a phone: Termux -> pkg install openjdk-17
set -euo pipefail

command -v keytool >/dev/null || { echo "keytool not found. Install a JDK first."; exit 1; }

read -r -s -p "Choose a password for the key (remember it): " PASS; echo
[ "${#PASS}" -ge 6 ] || { echo "Use at least 6 characters."; exit 1; }

keytool -genkeypair -keystore nova-release.jks -alias nova -keyalg RSA -keysize 4096 \
  -validity 36500 -storepass "$PASS" -keypass "$PASS" -dname "CN=Nova, O=Personal, C=US"

B64=$(base64 < nova-release.jks | tr -d '\n')

cat <<MSG

Done. Keep nova-release.jks somewhere safe (a lost key means you can never update the app again).
Do NOT upload the .jks file to GitHub.

Now open your GitHub repo -> Settings -> Secrets and variables -> Actions -> New repository secret,
and add these four secrets:

  KEYSTORE_BASE64    (the long text below)
  KEYSTORE_PASSWORD  $PASS
  KEY_ALIAS          nova
  KEY_PASSWORD       $PASS

KEYSTORE_BASE64 value:
$B64
MSG
