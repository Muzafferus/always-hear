#!/usr/bin/env bash
# Device test for Always Hear. Runs inside reactivecircus/android-emulator-runner.
# Uses made-up names and numbers only.
set -u

PKG=io.github.muzafferus.alwayshear
OUT=ci-out
mkdir -p "$OUT"
REPORT="$OUT/report.md"
FAILED=0

log()  { echo "$*" | tee -a "$REPORT"; }
pass() { log "- ✅ $*"; }
fail() { log "- ❌ $*"; FAILED=1; }
note() { log "- ℹ️ $*"; }

shot() {
  sleep "${2:-2}"
  adb exec-out screencap -p > "$OUT/$1.png"
}

launch() { # launch [extra am args...]
  adb shell am start -S -W -n "$PKG/.MainActivity" "$@" >/dev/null
}

# Tap the first on-screen element whose text or description equals $1.
tap_text() {
  adb shell uiautomator dump /sdcard/ui.xml >/dev/null 2>&1
  adb pull /sdcard/ui.xml /tmp/ui.xml >/dev/null 2>&1
  local xy
  xy=$(python3 - "$1" <<'PY'
import re, sys, xml.etree.ElementTree as ET
want = sys.argv[1]
for n in ET.parse('/tmp/ui.xml').iter('node'):
    if n.get('text') == want or n.get('content-desc') == want:
        x1, y1, x2, y2 = map(int, re.findall(r'\d+', n.get('bounds')))
        print((x1 + x2) // 2, (y1 + y2) // 2)
        break
PY
)
  if [ -z "$xy" ]; then echo "tap_text: '$1' not found"; return 1; fi
  adb shell input tap $xy
}

swipe_up() { adb shell input swipe 540 1900 540 700 300; sleep 1; }

alert_seen() { # alert_seen <reason>  -> 0 if our app logged an alert with that reason
  adb logcat -d -s AlwaysHear:I | grep -q "ALERT start .*reason=$1"
}

call() { # call <number>: ring for 4 s, then hang up
  adb emu gsm call "$1" >/dev/null
  sleep 4
  adb emu gsm cancel "$1" >/dev/null
  sleep 2
}

log "# Always Hear device test"
log ""
log "Commit: ${GITHUB_SHA:-local} · $(adb shell getprop ro.build.version.release | tr -d '\r') (API $(adb shell getprop ro.build.version.sdk | tr -d '\r'))"
log ""
log "## Upgrade from v1.2"

adb install -r app/build/outputs/apk/debug/app-debug.apk >/dev/null

# --- Data exactly as v1.2 stored it (made-up names and numbers) ---
cat > /tmp/settings.xml <<'EOF'
<?xml version='1.0' encoding='utf-8' standalone='yes' ?>
<map>
    <boolean name="enabled" value="true" />
    <string name="names">Mom
anna.smith
Anna | Designer</string>
    <string name="numbers">+994 50 111 22 33
+994 55 444 55 66</string>
</map>
EOF
printf "<?xml version='1.0' encoding='utf-8' standalone='yes' ?>\n<map>\n    <string name=\"log\">16:21\tWhatsApp\tMom\n16:20\tTelegram\tAnna Smith</string>\n</map>\n" > /tmp/recent.xml

adb shell "run-as $PKG mkdir -p shared_prefs"
adb shell "run-as $PKG sh -c 'cat > shared_prefs/settings.xml'" < /tmp/settings.xml
adb shell "run-as $PKG sh -c 'cat > shared_prefs/recent.xml'" < /tmp/recent.xml

launch
shot 01-setup-needed 4

adb shell "run-as $PKG cat shared_prefs/settings.xml" > "$OUT/settings-after-upgrade.xml"
if grep -q "people_json" "$OUT/settings-after-upgrade.xml" \
   && grep -q "anna.smith" "$OUT/settings-after-upgrade.xml" \
   && grep -q "+994 55 444 55 66" "$OUT/settings-after-upgrade.xml"; then
  pass "v1.2 names and numbers moved into one card"
else
  fail "v1.2 data was not migrated (see settings-after-upgrade.xml)"
fi
if grep -q '<string name="names">' "$OUT/settings-after-upgrade.xml"; then
  pass "old v1.2 keys kept untouched"
else
  fail "old v1.2 keys were removed"
fi

# --- Permissions a user would grant ---
adb shell pm grant $PKG android.permission.READ_PHONE_STATE
adb shell pm grant $PKG android.permission.READ_CALL_LOG
adb shell pm grant $PKG android.permission.POST_NOTIFICATIONS
adb shell pm grant $PKG android.permission.READ_CONTACTS
adb shell cmd notification allow_listener "$PKG/$PKG.WatchService"
adb shell cmd notification allow_dnd $PKG
adb shell dumpsys deviceidle whitelist +$PKG >/dev/null

launch
shot 02-people 4
if tap_text "Got it"; then pass "migration hint shown"; else fail "migration hint missing"; fi
shot 02b-people-after-hint 1

log ""
log "## Screens"
launch --ez open_first true
shot 03-editor 3
swipe_up; shot 04-editor-numbers 1
swipe_up; shot 05-editor-sound 1

# Move a name to its own card through the chip menu.
launch --ez open_first true
sleep 2
if tap_text "anna.smith" && sleep 1 && tap_text "New card"; then
  sleep 2
  shot 06-moved-to-new-card 1
  adb shell "run-as $PKG cat shared_prefs/settings.xml" > /tmp/after-move.xml
  if [ "$(grep -o '\\"id\\"' /tmp/after-move.xml | wc -l)" -ge 2 ] || [ "$(grep -o '&quot;id&quot;' /tmp/after-move.xml | wc -l)" -ge 2 ]; then
    pass "moving a name created a second card"
  else
    fail "move to new card did not create a card"
  fi
else
  fail "could not open the chip menu"
fi

launch --ei tab 2
shot 07-settings 3
if tap_text "Urgent words"; then pass "urgent words switched on"; else note "urgent words switch not found"; fi
shot 08-settings-keywords 1
swipe_up; shot 09-settings-apps 1
swipe_up; swipe_up; shot 10-settings-backup 1

launch
sleep 2
if tap_text "1 hour"; then
  shot 11-paused 2
  if tap_text "Resume"; then pass "pause and resume"; else fail "resume button missing"; fi
else
  fail "pause chips missing"
fi

log ""
log "## Calls"
adb shell cmd notification set_dnd on
sleep 1
adb logcat -c

call 994501112233
if alert_seen PERSON; then pass "call from a number on the card rings through Do Not Disturb"; else fail "matched call did not ring"; fi

adb logcat -c
call 994709998877
if alert_seen REPEAT; then fail "first call from a stranger rang"; else pass "first call from a stranger stays silent"; fi
sleep 8
call 994709998877
if alert_seen REPEAT; then pass "second call within 3 minutes rings (repeated calls)"; else fail "repeated call did not ring"; fi

adb shell cmd notification set_dnd off
adb shell input keyevent KEYCODE_VOLUME_UP >/dev/null
sleep 12
adb logcat -c
call 994501112233
if alert_seen PERSON; then fail "rang although the phone was not silent"; else pass "does nothing when the phone is not silent"; fi

log ""
log "## SMS (best effort, depends on the emulator's Messages app)"
adb shell cmd notification set_dnd on
sleep 12
adb logcat -c
adb emu sms send 994554445566 "Hello" >/dev/null
sleep 6
if alert_seen PERSON; then pass "SMS from a number on the card rings"; else note "no SMS alert seen"; fi
adb logcat -c
adb emu sms send 994701231234 "Please call me, urgent" >/dev/null
sleep 6
if alert_seen KEYWORD; then pass "SMS with an urgent word rings"; else note "no keyword alert seen"; fi
adb shell cmd notification set_dnd off

launch --ei tab 1
shot 12-activity 3

log ""
log "## Azerbaijani"
if adb shell cmd locale set-app-locales $PKG --locales az >/dev/null 2>&1; then
  launch; shot 13-az-people 4
  launch --ez open_first true; shot 14-az-editor 3
  launch --ei tab 2; shot 15-az-settings 3
  launch --ei tab 1; shot 16-az-activity 3
  adb shell cmd locale set-app-locales $PKG --locales en >/dev/null 2>&1
else
  note "per-app language not available"
fi

log ""
log "## Release build (R8) installed over the same data"
adb install -r app/build/outputs/apk/release/app-release.apk >/dev/null 2>&1 \
  && pass "release build installs as an update" || fail "release build did not install over debug"
adb logcat -c
launch
sleep 4
if adb shell pidof $PKG >/dev/null && ! adb logcat -d | grep -q "FATAL EXCEPTION"; then
  pass "release build starts without crashing"
else
  fail "release build crashed"
  adb logcat -d | grep -A 30 "FATAL EXCEPTION" > "$OUT/crash.txt"
fi
shot 17-release-people 1
for t in 1 2; do launch --ei tab $t; sleep 2; done
launch --ez open_first true; sleep 2
if adb logcat -d | grep -q "FATAL EXCEPTION"; then fail "release build crashed on a screen"; adb logcat -d | grep -A 30 "FATAL EXCEPTION" > "$OUT/crash.txt"; else pass "release build opens every screen"; fi

adb logcat -d -s AlwaysHear:I > "$OUT/alerts.log"
log ""
[ $FAILED -eq 0 ] && log "**All checks passed.**" || log "**Some checks failed.**"
exit $FAILED
