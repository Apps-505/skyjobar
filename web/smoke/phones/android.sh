#!/usr/bin/env bash
# Essais sur l'émulateur déjà démarré : Chrome puis l'appli ; les deux sont joués même si le premier échoue.
# Usage : android.sh <dossier du site> <dossier de l'APK>
set -uo pipefail
failed=0
# Téléphone en français, comme les textes attendus par le scénario : la langue change au redémarrage du système.
is_french() { adb shell am get-config 2> /dev/null | head -1 | grep -q fr; }
adb root
for attempt in 1 2 3; do
  is_french && break
  echo "Passage en français, essai $attempt"
  adb wait-for-device
  adb shell settings put system system_locales fr-FR
  adb shell setprop persist.sys.locale fr-FR
  adb shell 'setprop sys.boot_completed 0; stop; sleep 2; start'
  timeout 120 bash -c 'until [ "$(adb shell getprop sys.boot_completed | tr -d "\r")" = 1 ]; do sleep 2; done'
  sleep 5
done
is_french || { echo "::error::Android : le téléphone n'est pas en français"; exit 1; }
adb shell input keyevent 82
adb shell dumpsys package com.android.chrome | grep -m1 versionName
adb reverse tcp:8123 tcp:8123 # http://localhost:8123 du téléphone = site servi par run.mjs
# Chrome sans ses écrans d'accueil
adb shell 'echo "chrome --disable-fre --no-first-run --no-default-browser-check" > /data/local/tmp/chrome-command-line'
adb shell am set-debug-app --persistent com.android.chrome
adb shell pm grant com.android.chrome android.permission.POST_NOTIFICATIONS
node run.mjs chrome "$1" || { failed=1; adb exec-out screencap -p > chrome-final.png; }
adb shell am force-stop com.android.chrome
adb install -r "$2"/*.apk
node run.mjs app || { failed=1; adb exec-out screencap -p > app-final.png; }
exit $failed
