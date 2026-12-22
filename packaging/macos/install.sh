#!/bin/bash
#
# Fetches Quests for this Mac, whichever kind it is, and opens its installer.
# In Terminal:
#
#   curl -fsSL https://github.com/Nheox/Quests/releases/latest/download/install.sh | bash
#
# It changes nothing about how the Mac is protected. What a browser downloads is
# marked, and macOS opens a marked app only when its author pays Apple to sign
# it. Quests is not signed, and nothing marks what is fetched here: README.md,
# beside this file.

set -euo pipefail

# Every release carries this file with its own address here instead.
from=https://github.com/Nheox/Quests/releases/latest/download

fail() {
  echo "$*" >&2
  exit 1
}

# All of it is a function, so that a copy cut off half way does nothing at all.
main() {
  local kind folder image
  [ "$(uname)" = Darwin ] || fail "This installs Quests on a Mac. For Linux there is a .deb on https://github.com/Nheox/Quests/releases."
  kind=$(uname -m)
  # A Terminal that runs translated calls an Apple silicon Mac an Intel one.
  if [ "$(sysctl -in hw.optional.arm64)" = 1 ]; then kind=arm64; fi

  folder=$(mktemp -d "${TMPDIR:-/tmp}/quests.XXXXXX")
  cd "$folder"
  curl -fsSL -O "$from/SHA256SUMS" || fail "Quests could not be reached. Is this Mac online?"
  grep -- "-$kind\.dmg\$" SHA256SUMS > this-mac || fail "This release has no Quests for a Mac with $kind."
  image=$(awk '{ print $2 }' this-mac)

  echo "Fetching $image"
  curl -fL --progress-bar -O "$from/$image" || fail "The download stopped. Run the line again."
  shasum -a 256 --check --status this-mac || fail "The download arrived damaged. Run the line again."

  # In a place of its own, whatever else called Quests is open on this Mac.
  mkdir Quests
  hdiutil attach -nobrowse -readonly -noautoopen -mountpoint "$folder/Quests" "$image" > said 2>&1 ||
    fail "The disk image did not open: $(cat said)"
  open -n Quests/Quests.app
  echo "Its installer is open. You can close Terminal."
}

main
