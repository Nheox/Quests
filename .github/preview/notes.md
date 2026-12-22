A preview of the new planner, from [pull request 10](https://github.com/Nheox/Quests/pull/10). It is not in the main version yet.

### On a Mac

Paste this line into Terminal. It downloads the right file for your Mac, Apple silicon or Intel, and opens it:

```sh
curl -fL -o /tmp/Quests.dmg "https://github.com/Nheox/Quests/releases/download/v0.1.0-preview.1/Quests-0.1.0-$(uname -m).dmg" && open /tmp/Quests.dmg
```

Agree to the licence, drag Quests onto Applications and start it from there. It opens like any other app, and no security setting has to be changed.

The same file downloaded with a browser is stopped by macOS the first time. Browsers mark what they save, macOS checks marked apps with Apple, and Quests is not registered there because that takes a paid developer account.

### On Ubuntu or Debian

Download the `.deb`, `amd64` for most computers, and install it:

```sh
sudo apt install ./quests_0.1.0_amd64.deb
```

`SHA256SUMS` holds the checksum of every file.
