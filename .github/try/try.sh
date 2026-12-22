#!/bin/bash
# Temporary, with try.yml: installs Quests with the line for Terminal the way a
# person would, first on a Mac without it and then over an older one, and shows
# every step in the log.
files=$1
out="$RUNNER_TEMP/pictures"; mkdir -p "$out"
say() { echo "== $*"; }
within() { perl -e 'alarm shift; exec @ARGV' "$@"; }
events() { within 20 osascript -e "tell application \"System Events\" to $1" 2>&1; }
show() { # <file.png> <name> <width>
  sips -s format jpeg -s formatOptions "${4:-70}" ${3:+--resampleWidth "$3"} "$1" --out "$out/$2.jpg" > /dev/null 2>&1
  echo "PICTURE $2"; base64 -i "$out/$2.jpg" | fold -w 8000; echo; echo "PICTURE END"
}
screen() { within 20 screencapture -x "$out/$1.png" && show "$out/$1.png" "$1" 1200 50 || say "no picture of $1"; }
# The windows on the screen: owner, x, y, width, height.
windows() {
  within 20 osascript -l JavaScript -e '
    ObjC.import("CoreGraphics");
    const all = ObjC.deepUnwrap(ObjC.castRefToObject($.CGWindowListCopyWindowInfo(1 | 16, 0)));
    all.filter(w => w.kCGWindowLayer < 25 && w.kCGWindowBounds.Height > 60)
       .map(w => [w.kCGWindowOwnerName, w.kCGWindowBounds.X, w.kCGWindowBounds.Y, w.kCGWindowBounds.Width, w.kCGWindowBounds.Height].join("|")).join("\n")' 2>&1
}
# where <owner>: the place of its first window, as screencapture wants it
where() { windows | awk -F'|' -v o="$1" '$1 == o { print $2-30 "," $3-20 "," $4+60 "," $5+70; exit }'; }
window() { # <owner> <name>
  local at; at=$(where "$1")
  [ -n "$at" ] || { say "no window of $1 for $2; there are: $(windows | tr '\n' ' ')"; screen "$2"; return; }
  within 20 screencapture -x -R "$at" "$out/$2.png" && show "$out/$2.png" "$2"
}
appearance() { events "tell appearance preferences to set dark mode to $1"; sleep 3; }
running() { pgrep -fl 'Quests.app/Contents/MacOS/Quests' | tr '\n' ';'; }

say "$(sw_vers -productName) $(sw_vers -productVersion) $(sw_vers -buildVersion), $(uname -m)"
say "Gatekeeper: $(spctl --status 2>&1 | tr '\n' ' '), $(csrutil status 2>&1)"
sed "s#^from=.*#from=file://$files#" packaging/macos/install.sh > "$RUNNER_TEMP/install.sh"
printf '#!/bin/zsh\ncurl -fsSL "file://%s/install.sh" | bash\n' "$RUNNER_TEMP" > "$RUNNER_TEMP/line.command"; chmod +x "$RUNNER_TEMP/line.command"

say "1. the disk image itself, opened as with a double click"
appearance false
open "$files"/*.dmg; sleep 8
say "volumes: $(ls /Volumes | tr '\n' ';')"
ls -la /Volumes/Quests
window Finder 1-image-light
appearance true
window Finder 1-image-dark
within 20 osascript -e 'tell application "Finder" to close every window'
hdiutil detach /Volumes/Quests

say "2. the line, in Terminal"
open -a Terminal "$RUNNER_TEMP/line.command"; sleep 14
say "windows: $(windows | tr '\n' ' ')"
say "mounted: $(mount | grep -i quests)"
screen 2-line
window Quests 2-ready-dark
appearance false
window Quests 2-ready-light

say "3. Return: install"
at=$(where Quests)
(for n in $(seq -w 1 24); do screencapture -x -R "$at" "$out/3-step-$n.png"; perl -MTime::HiRes=time -e 'printf "%.2f\n", time' > "$out/3-step-$n.time"; done) &
perl -MTime::HiRes=time -e 'printf "== pressed at %.2f\n", time'
events 'key code 36'
wait $!
say "pictures at: $(cat "$out"/3-step-*.time | tr '\n' ' ')"
for n in 02 03 04 05 06 08 10 14 18 24; do show "$out/3-step-$n.png" "3-step-$n" 420; done
window Quests 3-done
ls -la /Applications | grep -i quests
say "marks on it: $(xattr /Applications/Quests.app 2>&1 | tr '\n' ' ')"
codesign --verify --deep --strict --verbose=1 /Applications/Quests.app
say "Gatekeeper if asked: $(spctl --assess --type execute -vv /Applications/Quests.app 2>&1 | tr '\n' ' ')"

say "4. Return: open"
events 'key code 36'; sleep 15
say "running: $(running)"
say "mounted: $(mount | grep -i quests)"
screen 4-opened
JAVA_TOOL_OPTIONS=-Xshare:on /Applications/Quests.app/Contents/MacOS/Quests --version
pkill -f 'Quests.app/Contents/MacOS/Quests'; sleep 3

say "5. the first preview, installed as before and left open"
curl -fsSL -o "$RUNNER_TEMP/old.dmg" "https://github.com/Nheox/Quests/releases/download/v0.1.0-preview.1/Quests-0.1.0-$(uname -m).dmg"
hdiutil convert -quiet -format UDTO -o "$RUNNER_TEMP/old.cdr" "$RUNNER_TEMP/old.dmg"
mkdir -p "$RUNNER_TEMP/old"; hdiutil attach -quiet -nobrowse -readonly -mountpoint "$RUNNER_TEMP/old" "$RUNNER_TEMP/old.cdr"
rm -rf /Applications/Quests.app
within 120 osascript -e "tell application \"Finder\" to duplicate (POSIX file \"$RUNNER_TEMP/old/Quests.app\" as alias) to (POSIX file \"/Applications\" as alias)" > /dev/null || { say "FALLBACK: copied on the command line"; ditto "$RUNNER_TEMP/old/Quests.app" /Applications/Quests.app; }
before=$(codesign -dvvv /Applications/Quests.app 2>&1 | grep '^CDHash=')
open /Applications/Quests.app; sleep 15
say "running: $(running) $before"
open -a Terminal "$RUNNER_TEMP/line.command"; sleep 14
say "running: $(running)"
window Quests 5-update
screen 5-update-screen
events 'key code 36'; sleep 12
say "running: $(running)"
window Quests 5-updated
screen 5-updated-screen
say "was $before, is $(codesign -dvvv /Applications/Quests.app 2>&1 | grep '^CDHash=')"
codesign --verify --deep --strict --verbose=1 /Applications/Quests.app
ls -la /Applications | grep -i quests
events 'key code 36'; sleep 15
say "running: $(running)"
say "mounted: $(mount | grep -i quests)"
screen 5-opened
exit 0
