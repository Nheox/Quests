#!/bin/bash
# Temporary, with preview.yml: runs the line from the release's own text in
# Terminal on a fresh Mac, installs Quests the way a person would, and shows
# every step in the log.
out="$RUNNER_TEMP/pictures"; mkdir -p "$out"
say() { echo "== $*"; }
# within <seconds> <command...>
within() { perl -e 'alarm shift; exec @ARGV' "$@"; }
picture() {
  within 20 screencapture -x "$out/$1.png" || { say "no picture of $1"; return; }
  sips -s format jpeg -s formatOptions 50 --resampleWidth 1200 "$out/$1.png" --out "$out/$1.jpg" >/dev/null 2>&1
  echo "PICTURE $1"; base64 -i "$out/$1.jpg" | fold -w 8000; echo; echo "PICTURE END"
}
windows() {
  within 20 osascript -l JavaScript -e '
    ObjC.import("CoreGraphics");
    const all = ObjC.deepUnwrap(ObjC.castRefToObject($.CGWindowListCopyWindowInfo(1 | 16, 0)));
    all.filter(w => w.kCGWindowLayer < 25 && w.kCGWindowBounds.Height > 60)
       .map(w => w.kCGWindowOwnerName + " " + w.kCGWindowBounds.Width + "x" + w.kCGWindowBounds.Height).join("; ")' 2>&1
}
events() { within 20 osascript -e "tell application \"System Events\" to $1" 2>&1; }

say "$(sw_vers -productName) $(sw_vers -productVersion) $(sw_vers -buildVersion), $(uname -m), $(sysctl -n machdep.cpu.brand_string)"
say "Gatekeeper: $(spctl --status 2>&1 | tr '\n' ' ')"
line=$(gh release view "$TAG" --repo "$GITHUB_REPOSITORY" --json body --jq .body | grep -m1 '^curl ')
[ -n "$line" ] || { say "no line in the text of the release"; exit 1; }
say "the line: $line"

say "1. the line, in Terminal"
printf '#!/bin/zsh\n%s\n' "$line" > "$RUNNER_TEMP/line.command"; chmod +x "$RUNNER_TEMP/line.command"
open -a Terminal "$RUNNER_TEMP/line.command"
for i in $(seq 1 120); do
  size=$(stat -f %z /tmp/Quests.dmg 2>/dev/null || echo 0)
  [ "$size" -gt 80000000 ] && [ "$size" = "$before" ] && break
  before=$size; sleep 1
done
sleep 12
say "downloaded $size bytes in $i s, marks on it: $(xattr /tmp/Quests.dmg 2>&1 | tr '\n' ' ')"
say "windows: $(windows)"
picture 1-line

say "2. the agreement"
if [ ! -d /Volumes/Quests ]; then events 'key code 36'; sleep 10; fi
say "volumes: $(ls /Volumes | tr '\n' ';')"
say "windows: $(windows)"
picture 2-agreed
if [ ! -d /Volumes/Quests ]; then
  say "not mounted by the Return key, so its buttons are: $(events 'get name of every button of window 1 of (first process whose frontmost is true)')"
  for name in DiskImageMounter 'DiskImages UI Agent'; do events "tell process \"$name\" to click button \"Agree\" of window 1"; done
  sleep 10; picture 2b-agreed
fi
if [ ! -d /Volumes/Quests ]; then
  say "FALLBACK: mounted on the command line"
  yes | PAGER=cat hdiutil attach /tmp/Quests.dmg > /dev/null
fi
say "in the image: $(ls -l /Volumes/Quests | tail -n +2 | awk '{print $9, $10, $11}' | tr '\n' ';')"

say "3. dragged onto Applications"
within 120 osascript -e 'tell application "Finder" to duplicate (POSIX file "/Volumes/Quests/Quests.app" as alias) to (POSIX file "/Applications" as alias) with replacing' 2>&1 \
  || { say "FALLBACK: copied on the command line"; ditto /Volumes/Quests/Quests.app /Applications/Quests.app; }
say "marks on the app: $(xattr /Applications/Quests.app 2>&1 | tr '\n' ' ')"
say "files in it with a browser's mark: $(xattr -r /Applications/Quests.app 2>/dev/null | grep -c com.apple.quarantine)"
say "what Gatekeeper would say if asked: $(spctl --assess --type execute -vv /Applications/Quests.app 2>&1 | tr '\n' ' ')"

say "4. started"
open /Applications/Quests.app; say "open said $?"
sleep 25
say "running: $(pgrep -fl /Applications/Quests.app/Contents/MacOS/Quests)"
say "windows: $(windows)"
picture 3-started
kill $(pgrep -f /Applications/Quests.app/Contents/MacOS/Quests); sleep 3

say "5. the same app as a browser would have left it, for comparison"
mkdir -p "$RUNNER_TEMP/browser"; ditto /Applications/Quests.app "$RUNNER_TEMP/browser/Quests.app"
xattr -r -w com.apple.quarantine "0083;$(printf '%x' "$(date +%s)");Safari;" "$RUNNER_TEMP/browser/Quests.app"
open "$RUNNER_TEMP/browser/Quests.app"; say "open said $?"
sleep 20
say "running: $(pgrep -fl "$RUNNER_TEMP/browser/Quests.app/Contents/MacOS/Quests")"
say "windows: $(windows)"
picture 4-with-the-mark
