# macOS package

```sh
./gradlew packageDmg
```

Makes a `.dmg` in `composeApp/build/compose/binaries/main/dmg/`. Must be run on
macOS, since `jpackage` cannot make one anywhere else. A Quests window opens and
closes by itself while it builds, for [a reason](#what-is-added-after-jpackage),
and so does the disk image, while the Finder lays out its window. macOS may ask
once whether Terminal may control the Finder.

## The installer

Opened from the disk image, Quests is its own installer
([`InstallerWindow.kt`](../../composeApp/src/desktopMain/kotlin/cl/nheox/quests/InstallerWindow.kt)).
One button copies it into `/Applications`, or into the Applications folder of the
person's home where the account may not change the shared one. Then it opens the
copy and puts the disk image away.

An older Quests is closed and replaced. The new one is copied beside it first and
only then takes its place, so stopping in the middle, or a full disk, leaves the
old one as it was. The data folder has nothing to do with any of it.

Dragging the app onto Applications in the image's window does the same.

## Installing without a signature

macOS stops an app that came through a browser unless its author pays Apple for a
developer account, signs it and has it checked. Quests has no such account yet, so
a `.dmg` downloaded with a browser gives "Apple could not verify “Quests” is free
of malware", and opens only after *System Settings → Privacy & Security → Open
Anyway*. That is not an acceptable thing to ask of anyone.

[`install.sh`](install.sh) installs it without any of that:

```sh
curl -fsSL https://github.com/Nheox/Quests/releases/latest/download/install.sh | bash
```

macOS checks the apps that are marked as downloaded. Browsers put that mark on
what they save, and `curl` does not, as nothing does on an app you build yourself.
So Quests opens like any other app, and nothing about the Mac's protection is
changed, for this app or for the next. The script picks the image for this kind of
Mac, compares it with the checksum in the release and opens the installer in it.

[SPEC.md §1](../../docs/SPEC.md#1-decisions-settled) commits to a signed,
notarised `.dmg`, which would open from a browser too. It is **not yet
configured**: the account costs money and is the author's call to make.

## What the disk image looks like

[`dmg/`](dmg) holds what `jpackage` would otherwise take from its own templates:
the picture behind the icons, and the script that has the Finder lay out the
window. `render.py` makes the picture from `background.svg`; run it after changing
that one, and move the icons in the script and the drawing together.

The Finder writes the names under the icons in black or in white, by the Mac's
appearance, and a picture cannot follow that. They stand on a grey that both can
be read on.

## What is added after jpackage

[`finish-app.sh`](finish-app.sh) finishes the app before it goes into the
image. Gradle runs it by itself. It does two things, and then signs the app
again, because an app changed after it was signed counts as damaged.

**It takes out the other Mac's drawing library.** Skia is published for both
processors in one file, and jpackage packs that file whole. Taking out the half
that cannot run here makes the download 9 MB smaller.

**It stores the app's classes ready loaded.** Quests uses some 8 000 classes,
its libraries included, and Java normally reads, checks and links them at every
launch, most of them before the first window is up. Done once here, the result
is a file it only has to map into memory. Measured on GitHub's Macs, from the
start of the process to the first frame:

| | Without | With |
|---|---|---|
| Apple silicon, a new folder | 2.4–3.9 s | 2.3–2.5 s |
| Apple silicon, two years of quests | 2.6–3.8 s | 1.9–3.0 s |
| Intel, a new folder | 2.4–4.5 s | 1.5–1.9 s |
| Intel, two years of quests | 4.6–7.2 s | 3.2–6.1 s |

It costs 62 MB on disk, and about 20 in the download.

Things to know about that file:

- **It only counts in `/Applications`.** Java compares where the libraries are
  with where they were when the file was made, and ignores the file when that
  differs. An app started from the disk image or the desktop works just as well
  and starts more slowly.
- **Which classes go in is found by rehearsing.** The app runs through its
  screens once, with a data folder of its own
  ([`Rehearsal.kt`](../../composeApp/src/desktopMain/kotlin/cl/nheox/quests/Rehearsal.kt)).
  That needs a desktop to open a window on. Without one, over SSH for instance,
  the build says so and makes an app without the file.
- **A new screen needs nothing done.** Classes that are not in the file are
  loaded as they always were. If a screen that people start on is added,
  rehearse it too.
- **CI checks it is used**, since nothing would break if it were not.

From JDK 25 on Java does all of this itself, and the Compose plugin asks it to
from 1.13 on (`aot { }`). Once both are in use here, the script can shrink to
the drawing library.

## What signing will need

Once a Developer ID Application certificate is in the login keychain, add to the
`macOS` block in `composeApp/build.gradle.kts`:

```kotlin
macOS {
    signing {
        sign.set(true)
        identity.set("Developer ID Application: Your Name (TEAMID)")
    }
    notarization {
        appleID.set(providers.environmentVariable("NOTARIZE_APPLE_ID"))
        password.set(providers.environmentVariable("NOTARIZE_PASSWORD"))
        teamID.set(providers.environmentVariable("NOTARIZE_TEAM_ID"))
    }
    entitlementsFile.set(project.file("../packaging/macos/entitlements.plist"))
}
```

`NOTARIZE_PASSWORD` is an app-specific password, not the Apple ID password. Then:

```sh
./gradlew notarizeDmg
```

Never commit the identity string or the credentials.

## Entitlements

`entitlements.plist` in this directory is the minimum a JVM app needs: the JIT
requires an unsigned-executable-memory entitlement, which is unavoidable rather
than careless. Notably absent is any network entitlement, because the
application contains no networking code.

## Bundle version

macOS will not accept a version whose first component is zero. `jpackage`
rejects it outright:

```
The first number in an app-version cannot be zero or negative.
```

That makes a pre-1.0 project unpackageable on macOS as-is, so
`composeApp/build.gradle.kts` maps it: while the project version is `0.x`, the
bundle is built as `1.0.0`. See `macAppVersion` there.

This affects only `CFBundleVersion` and `CFBundleShortVersionString`. Everything
a person actually reads still reports the real version — `quests --version`, the
About section in Settings, the calendar feed's `PRODID`, the `.deb`, and the
release artefacts. Once the project reaches 1.0.0 the mapping returns the real
version unchanged and can be deleted.

## Platform notes

- **Global hotkeys work properly on macOS**, unlike Wayland
  ([HOTKEY.md](../../docs/HOTKEY.md)). `quests --capture` works, and a native
  in-app hotkey would also be possible here; it is not implemented, since the
  keybinding route has to exist for Linux regardless.
- Commands are given with `Cmd`, and shown that way in the menus, the hints and
  the manual. `Ctrl` by itself is left to macOS, which uses it inside text:
  `Ctrl`+`F` is one character forward.
- The commands are in the menu bar at the top of the screen, which stays when
  the last window is closed. The app then runs on, as Mac apps do, and `Cmd`+`Q`
  quits it.
- The app writes to `~/Library/Application Support/quests` for its device name
  and vault pointer, and the vault itself defaults to `~/Quests`.
- Universal binaries are not built. The package targets the architecture of the
  machine that built it; Apple silicon and Intel need separate runs. `arm64` in
  the name of a download is for Apple silicon (M1 and later), `x86_64` for
  Intel. *Apple menu → About This Mac* says which a Mac has.
- On an Intel Mac with two graphics chips, Quests leaves the choice to macOS and
  so runs on the economical one.
