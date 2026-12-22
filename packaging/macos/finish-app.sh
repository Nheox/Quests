#!/bin/bash
#
# finish-app.sh Quests.app
#
# Finishes the app Gradle has just built, before it goes into the disk image:
# takes out what this kind of Mac cannot run, and puts in the classes Quests
# uses, already loaded and checked. README.md, beside this file, says what that
# is worth and why it is done this way.
#
# A Quests window opens and closes by itself while it runs. It has a folder of
# its own, and touches neither your quests nor an installed Quests.

set -euo pipefail
shopt -s nullglob

app=$1
settings="Contents/app/$(basename "$app" .app).cfg"

# The drawing library is published for both kinds of Mac at once. The half this
# app uses already lies beside the package it came in, and the other half is
# still inside it.
leave_out_the_other_mac() {
  local jar
  for jar in "$app"/Contents/app/skiko-awt-runtime-macos-*.jar; do
    zip --quiet --delete "$jar" 'libskiko-macos-*' || [ $? -eq 12 ] # there was none
  done
}

# One file that Java maps into memory, instead of going through every library
# at each launch.
store_classes() {
  # Java only uses the file when the app's libraries are where they were when
  # it was made, so it has to say /Applications. It is made in a folder whose
  # name is exactly as long, and that name is then written over with the real
  # one.
  local installed staged classpath
  installed="/Applications/$(basename "$app")"
  staged="$stage/$(basename "$app")"
  if [ "${#staged}" -ne "${#installed}" ]; then
    echo "error: $staged and $installed have to be equally long." >&2
    return 1
  fi
  ditto "$app" "$staged"

  # It also has to find them unchanged, by their size and time. Copying the app
  # into the disk image gives them another time. One of zero is not looked at.
  find "$staged/Contents/app" -name '*.jar' -exec env TZ=UTC0 touch -t 197001010000.00 {} +

  # Which classes: every one that is loaded while the app goes through its
  # screens and quits (Rehearsal.kt).
  mkdir -p "$stage/config/quests" "$stage/data"
  printf '%s' "$stage/data" > "$stage/config/quests/vault"
  if ! XDG_CONFIG_HOME="$stage/config" XDG_RUNTIME_DIR="$stage" \
    JAVA_TOOL_OPTIONS="-Dcompose.aot.training-run=true -XX:DumpLoadedClassList=$stage/classes" \
    "$staged/Contents/MacOS/Quests" > "$stage/log" 2>&1; then
    cat "$stage/log" >&2
    echo "warning: Quests could not open its window here. The app will work, but start more slowly." >&2
    return 0
  fi

  # The class path is said again because macOS turns /tmp into /private/tmp.
  classpath=$(sed -n "s#^app.classpath=\$APPDIR#$staged/Contents/app#p" "$staged/$settings" | paste -s -d : -)
  if ! _JAVA_OPTIONS="-Xshare:dump -XX:SharedClassListFile=$stage/classes -XX:SharedArchiveFile=$stage/quests.jsa -Djava.class.path=$classpath" \
    "$staged/Contents/MacOS/Quests" > "$stage/log" 2>&1; then
    cat "$stage/log" >&2
    return 1
  fi
  chmod 644 "$stage/quests.jsa"
  LC_ALL=C perl -pi -e "s#\Q$staged\E/#$installed/#g" "$stage/quests.jsa"

  # Off its usual place the app ignores the file, and need not say so each time.
  cp "$stage/quests.jsa" "$app/Contents/app/quests.jsa"
  perl -pi -e 's/^\[JavaOptions\]\n/$&java-options=-XX:SharedArchiveFile=\$APPDIR\/quests.jsa\njava-options=-Xlog:cds=off\n/' "$app/$settings"
  echo "Stored $(grep -c . "$stage/classes") classes, $(($(wc -c < "$stage/quests.jsa") / 1048576)) MB."
}

# An app with something changed inside no longer matches its signature, and
# macOS calls it damaged. Signed again by whoever signed it, or by nobody ("-").
sign_again() {
  local signer
  if codesign --display "$app" 2> /dev/null; then
    signer=$(codesign --display --verbose=2 "$app" 2>&1 | sed -n 's/^Authority=//p' | head -1)
    codesign --force --sign "${signer:--}" ${signer:+--timestamp} --preserve-metadata=identifier,entitlements,flags,runtime "$app"
  fi
}

stage=$(mktemp -d /tmp/qXXXXXXX)
trap 'rm -rf "$stage"' EXIT

leave_out_the_other_mac
store_classes
sign_again
