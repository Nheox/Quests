### On a Mac

Paste this line into Terminal. It fetches Quests for your kind of Mac, Apple silicon or Intel, and opens the installer:

```sh
curl -fsSL https://github.com/Nheox/Quests/releases/download/TAG/install.sh | bash
```

<img src="https://raw.githubusercontent.com/Nheox/Quests/TAG/docs/installer.png" width="560" alt="The installer: the Q of the icon, and one button that says Install">

The same line updates a Quests you have. No security setting is changed, and none has to be. A `.dmg` fetched with a browser instead is stopped by macOS the first time, for [this reason](https://github.com/Nheox/Quests/blob/TAG/packaging/macos/README.md#installing-without-a-signature).

### On Ubuntu or Debian

Download the `.deb`, `amd64` for most computers, and install it:

```sh
sudo apt install ./quests_*.deb
```

What is new is in the [changelog](https://github.com/Nheox/Quests/blob/TAG/CHANGELOG.md). `SHA256SUMS` has the checksum of every package.
