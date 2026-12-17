#!/usr/bin/env bash
# Temporary: does the voice language follow the app language?
P=com.sampai.maps.debug
adb root; sleep 5
adb shell cmd package list packages | grep -i tts
adb shell settings get secure tts_default_synth
adb shell input keyevent 82
show() {
  echo "RESULT $1 locales=$(adb shell cmd locale get-app-locales $P | tr -d '\r\n')"
  adb logcat -d -s TTSCHECK | grep voice= | sed "s|^|RESULT $1 |"
  adb logcat -d -s TTSCHECK | grep engine | grep -E ' (en|ms|id|zh-Hans|de|es) ' | sort -u -k8 | sed "s|^|RESULT $1 |" | tail -8
  adb logcat -c
}
launch() { adb shell monkey -p $P -c android.intent.category.LAUNCHER 1 >/dev/null; sleep 30; }
for v in before after; do
  adb uninstall $P >/dev/null; adb install -g $v.apk; adb logcat -c
  launch; show "$v/1-first-start-en-US"
  for l in ms id de; do
    adb shell cmd locale set-app-locales $P --locales $l; launch; show "$v/2-app-set-to-$l-no-restart"
    adb shell am force-stop $P; launch; show "$v/3-app-$l-restarted"
  done
done
adb logcat -d -b crash | tail -20
