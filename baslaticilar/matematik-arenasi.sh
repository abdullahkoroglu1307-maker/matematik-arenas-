#!/bin/sh
# Matematik Arenası — kurulumsuz başlatıcı (Linux)
# ADRES satırına web uygulamasının /exec adresini yazın; sonra:  chmod +x matematik-arenasi.sh
ADRES="https://script.google.com/macros/s/BURAYA_DAGITIM_KIMLIGI/exec"
PROFIL="$HOME/.local/share/matematik-arenasi"
for T in google-chrome google-chrome-stable chromium chromium-browser microsoft-edge brave-browser; do
  if command -v "$T" >/dev/null 2>&1; then
    exec "$T" --app="$ADRES" --user-data-dir="$PROFIL" --start-maximized --no-first-run \
      --disable-features=Translate --disable-pinch --overscroll-history-navigation=0
  fi
done
echo "Chrome / Chromium / Edge bulunamadı." >&2; exit 1
