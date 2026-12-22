#!/bin/bash
# Temporary, with try.yml: installs Quests with the line for Terminal the way a
# person would, first on a Mac without it and then over an older one, and shows
# every step in the log.
files=$1
out="$RUNNER_TEMP/pictures"; mkdir -p "$out"
say() { echo "== $(date +%T) $*"; }
within() { perl -e 'alarm shift; exec @ARGV' "$@"; }
events() { within 20 osascript -e "tell application \"System Events\" to $1" 2>&1; }
show() { # <file.png> <name> <width> <quality>
  sips -s format jpeg -s formatOptions "${4:-70}" ${3:+--resampleWidth "$3"} "$1" --out "$out/$2.jpg" > /dev/null 2>&1
  echo "PICTURE $2"; base64 -i "$out/$2.jpg" | fold -w 8000; echo; echo "PICTURE END"
}
exact() { echo "PICTURE $2.png"; base64 -i "$1" | fold -w 8000; echo; echo "PICTURE END"; } # <file.png> <name>
screen() { within 20 screencapture -x "$out/$1.png" && show "$out/$1.png" "$1" 1400 50 || say "no picture of $1"; }
# The windows on the screen: owner, x, y, width, height, number.
windows() {
  within 20 osascript -l JavaScript -e '
    ObjC.import("CoreGraphics");
    const all = ObjC.deepUnwrap(ObjC.castRefToObject($.CGWindowListCopyWindowInfo(1 | 16, 0)));
    all.filter(w => w.kCGWindowLayer < 25 && w.kCGWindowBounds.Height > 60)
       .map(w => [w.kCGWindowOwnerName, w.kCGWindowBounds.X, w.kCGWindowBounds.Y, w.kCGWindowBounds.Width, w.kCGWindowBounds.Height, w.kCGWindowNumber].join("|")).join("\n")' 2>&1
}
# where <owner>: the place of its first window, as screencapture wants it
where() { windows | awk -F'|' -v o="$1" '$1 == o { print $2-30 "," $3-20 "," $4+60 "," $5+70; exit }'; }
number() { windows | awk -F'|' -v o="$1" '$1 == o { print $6; exit }'; }
await() { # <owner>: until it has a window, and that has drawn itself
  local n; for n in $(seq 1 60); do [ -n "$(where "$1")" ] && { sleep 3; say "$1 has a window after about $n s"; return; }; sleep 0.7; done
  say "NO WINDOW of $1"
}
gone() { # until the installer has left
  local n; for n in $(seq 1 30); do pgrep -f 'quests.*/Quests/Quests.app/Contents/MacOS/Quests|/Volumes/Quests/Quests.app/Contents/MacOS/Quests' > /dev/null || { say "the installer has left after about $n s"; return; }; sleep 0.7; done
  say "THE INSTALLER IS STILL THERE"
}
window() { # <owner> <name>
  local at; at=$(where "$1")
  [ -n "$at" ] || { say "no window of $1 for $2; there are: $(windows | tr '\n' ' ')"; screen "$2"; return; }
  within 20 screencapture -x -R "$at" "$out/$2.png" && show "$out/$2.png" "$2" "" 60
}
alone() { within 20 screencapture -x -o -l "$(number "$1")" "$out/$2.png" && exact "$out/$2.png" "$2"; } # nothing but the window
appearance() { events "tell appearance preferences to set dark mode to $1"; sleep 3; }
running() { pgrep -fl 'Quests.app/Contents/MacOS/Quests' | tr '\n' ';'; }
mounted() { mount | grep -i quests | grep -v "$RUNNER_TEMP/old" | sed 's/.* on \(.*\) (.*/\1/'; }
ejected() { # until the image is put away, and who keeps it if that takes long
  local n at; for n in $(seq 1 70); do
    at=$(mounted); [ -z "$at" ] && { say "EJECTED after about $n s"; return; }
    case $n in 5|15|30|60) say "still mounted: $at"; ps -axo pid,pgid,args | grep '[ ]eject [0-9]'; sudo lsof +f -- "$at" 2> /dev/null | cut -c1-200 | head -8 ;; esac
    sleep 1
  done
  say "STILL MOUNTED: $at"; diskutil eject "$at"
}
# The line, as somebody types it. A runner's desktop is not always up to opening Terminal.
line() {
  local n; open -a Terminal "$RUNNER_TEMP/line.command"
  for n in $(seq 1 40); do [ -n "$(where Terminal)" ] && return; sleep 1; done
  say "NO TERMINAL here, so without it"; bash "$RUNNER_TEMP/line.command"
}
install() { # presses the button and waits until the app has its place
  local n; perl -MTime::HiRes=time -e 'printf "== pressed at %.2f\n", time'; events 'key code 36'
  for n in $(seq 1 60); do sleep 0.5; [ -d /Applications/Quests.app ] && [ -z "$(find /Applications -maxdepth 1 -name '.quests-*')" ] && [ "$(stat -f %c /Applications/Quests.app)" -ge "$1" ] && break; done
  say "in place after about $((n / 2)) s"; sleep 3
}

say "$(sw_vers -productName) $(sw_vers -productVersion) $(sw_vers -buildVersion), $(uname -m)"
say "Gatekeeper: $(spctl --status 2>&1 | tr '\n' ' '), $(csrutil status 2>&1)"
clang -w -fobjc-arc -framework Foundation -framework CoreGraphics -o "$RUNNER_TEMP/retina" .github/try/retina.m
# Intel with macOS 26 had no Dock and no icons with it.
case "$(uname -m) $(sw_vers -productVersion)" in "x86_64 26"*) ;; *) "$RUNNER_TEMP/retina" & sleep 8 ;; esac
sed "s#^from=.*#from=file://$files#" packaging/macos/install.sh > "$RUNNER_TEMP/install.sh"
printf '#!/bin/zsh\ncurl -fsSL "file://%s/install.sh" | bash\n' "$RUNNER_TEMP" > "$RUNNER_TEMP/line.command"; chmod +x "$RUNNER_TEMP/line.command"
image=$(ls "$files"/*-"$(uname -m)".dmg)

say "1. the disk image itself, opened as with a double click"
appearance false
open "$image"; await Finder; sleep 4
say "volumes: $(ls /Volumes | tr '\n' ';')"
ls -la /Volumes/Quests
window Finder 1-image-light
appearance true
window Finder 1-image-dark
iconutil -c iconset -o "$RUNNER_TEMP/icon.iconset" /Volumes/Quests/Quests.app/Contents/Resources/Quests.icns
ls -l "$RUNNER_TEMP/icon.iconset"
exact "$RUNNER_TEMP/icon.iconset/icon_16x16.png" icon-16
exact "$RUNNER_TEMP/icon.iconset/icon_32x32.png" icon-32
within 20 osascript -e 'tell application "Finder" to close every window'
hdiutil detach /Volumes/Quests

say "2. the line, in Terminal"
line; await Quests
say "windows: $(windows | tr '\n' ' ')"
say "mounted: $(mount | grep -i quests)"
screen 2-line
window Quests 2-ready-dark
alone Quests installer-dark
appearance false
window Quests 2-ready-light
alone Quests installer-light

say "3. Return: install"
at=$(where Quests); now=$(date +%s)
(for n in $(seq -w 1 24); do screencapture -x -R "$at" "$out/3-step-$n.png"; perl -MTime::HiRes=time -e 'printf "%.2f\n", time' > "$out/3-step-$n.time"; done) & steps=$!
install "$now"
wait $steps
say "pictures at: $(cat "$out"/3-step-*.time | tr '\n' ' ')"
for n in 04 06 08 10; do show "$out/3-step-$n.png" "3-step-$n" 500; done
window Quests 3-done
ls -la /Applications | grep -i quests
say "marks on it: $(xattr /Applications/Quests.app 2>&1 | tr '\n' ' ')"
codesign --verify --deep --strict --verbose=1 /Applications/Quests.app

say "4. Return: open"
events 'key code 36'; gone; await Quests
say "running: $(running)"
ejected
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
open /Applications/Quests.app; await Quests; old=$(number Quests)
say "running: $(running) $before"
line
for n in $(seq 1 60); do [ "$(number Quests)" != "$old" ] && break; sleep 1; done; sleep 4
say "running: $(running)"
window Quests 5-update
now=$(date +%s); install "$now"
say "running: $(running)"
window Quests 5-updated
say "was $before, is $(codesign -dvvv /Applications/Quests.app 2>&1 | grep '^CDHash=')"
codesign --verify --deep --strict --verbose=1 /Applications/Quests.app
ls -la /Applications | grep -i quests
events 'key code 36'; gone; await Quests
say "running: $(running)"
ejected
screen 5-opened
pkill -f 'Quests.app/Contents/MacOS/Quests'; sleep 3

say "6. the app opened in the window of the disk image, over the same version"
open "$image"; await Finder
open /Volumes/Quests/Quests.app; await Quests
screen 6-from-the-window
now=$(date +%s); install "$now"
events 'key code 36'; gone; await Quests
say "running: $(running)"
ejected
exit 0
