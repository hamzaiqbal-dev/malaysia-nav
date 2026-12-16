#!/usr/bin/env bash
# Temporary: is an English (Malaysia) phone switched to Malay on the first start, and is a later choice kept?
P=com.sampai.maps.debug
SDK=$(adb shell getprop ro.build.version.sdk | tr -d '\r')
adb root; sleep 5
adb shell setprop persist.sys.locale en-MY
adb shell stop; sleep 3; adb shell start; sleep 20; adb wait-for-device
for _ in $(seq 60); do [ "$(adb shell getprop init.svc.bootanim | tr -d '\r')" = stopped ] && break; sleep 3; done; sleep 20
adb shell input keyevent 82
show() {
  echo "RESULT api=$SDK $1 locales=$([ "$SDK" -ge 33 ] && adb shell cmd locale get-app-locales $P | tr -d '\r\n')"
  adb shell 'uiautomator dump /sdcard/ui.xml >/dev/null; cat /sdcard/ui.xml' | grep -oE '(text|content-desc)="[^"]+"' | sort -u | head -15 | sed "s|^|RESULT api=$SDK $1 ui |"; adb logcat -d -s LOCALECHECK | grep first -A1 | sed "s|^|RESULT |"; adb logcat -c
}
launch() { adb shell am force-stop $P; adb shell monkey -p $P -c android.intent.category.LAUNCHER 1 >/dev/null; sleep 30; }
echo "RESULT api=$SDK system=$(adb shell getprop persist.sys.locale) config=$(adb shell am get-config | head -1) settings=$(adb shell settings get system system_locales)"
for v in before after; do
  adb uninstall $P >/dev/null; adb install -g $v.apk
  launch; show "$v/first"
  launch; show "$v/second"
  if [ "$SDK" -ge 33 ]; then adb shell cmd locale set-app-locales $P --locales en; launch; show "$v/user-picked-en"; fi
done
adb logcat -d -b crash | tail -20
