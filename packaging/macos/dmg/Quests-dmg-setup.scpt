-- What the window of the disk image looks like. jpackage runs this in place of
-- its own script and fills in the words in capitals.

tell application "Finder"
  set theDisk to a reference to (disks whose URL = "DEPLOY_VOLUME_URL")
  open theDisk
  set theWindow to a reference to (container window of disks whose URL = "DEPLOY_VOLUME_URL")

  set current view of theWindow to icon view
  set toolbar visible of theWindow to false
  set statusbar visible of theWindow to false
  set pathbar visible of theWindow to false
  -- The picture is 600 by 380. The title bar is 28 more.
  set the bounds of theWindow to {200, 140, 800, 548}

  set theView to a reference to the icon view options of theWindow
  set arrangement of theView to not arranged
  set icon size of theView to 128
  set text size of theView to 13
  set label position of theView to bottom
  set background picture of theView to POSIX file "DEPLOY_BG_FILE"

  make new alias file at POSIX file "DEPLOY_VOLUME_PATH" to POSIX file "DEPLOY_INSTALL_LOCATION" with properties {name:"DEPLOY_INSTALL_LOCATION_DISPLAY_NAME"}

  -- Where background.svg expects them.
  set position of item "DEPLOY_TARGET" of theWindow to {160, 208}
  set position of item "DEPLOY_INSTALL_LOCATION_DISPLAY_NAME" of theWindow to {440, 208}

  update theDisk without registering applications
  -- The Finder writes all this down in its own time.
  delay 5
  close (get window of theDisk)
end tell
