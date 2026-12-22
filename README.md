<div align="center">

<img src="assets/logo_banner_ave_addon.png" alt="AVE Addon Banner" width="650">

# ⚡ AVE Addon (Dev Branch)

**Work in progress. Things here can break.**

![Minecraft](https://img.shields.io/badge/Minecraft-1.21.11-brightgreen?style=for-the-badge)
![Java](https://img.shields.io/badge/Java-21-blue?style=for-the-badge)
![Branch](https://img.shields.io/badge/Branch-dev-orange?style=for-the-badge)

</div>

This is where new features and fixes land first. If you just want something that works, use the stable version on [`master`](https://github.com/67Gamercaz/AVE-Addon/tree/master). The full module list lives in that README.

Many servers don't allow this kind of mod. Check the rules before you use it.

## Get a dev build

1. Open the [Dev Build release](https://github.com/67Gamercaz/AVE-Addon/releases/tag/snapshot).
2. Download the `.jar` under **Assets**.
3. Put it in `.minecraft/mods/` with Fabric API and Meteor Client (Fabric Loader `0.18.2`, Java `21`).

A new dev build is made on each push to `dev`, except pushes that only change `.md` files.

Back up `.minecraft/AVE_Addon/Config/` before trying one. A dev build may change how settings are saved.

## Build it yourself

```bash
git clone -b dev https://github.com/67Gamercaz/AVE-Addon.git
cd AVE-Addon
./gradlew build        # Windows: gradlew.bat build
```

The jar ends up in `build/libs/`.

## Branches

| Branch | Purpose | Release |
|---|---|---|
| `dev` | New work and testing | Dev Build (automatic, pre-release) |
| `master` | Stable code | Versioned release (run manually) |

Send changes to `dev` first. Merge into `master` once they're tested.

## Reporting bugs

Open an [issue](https://github.com/67Gamercaz/AVE-Addon/issues) and include:

- The commit shown in the Dev Build notes
- Your Meteor Client version
- Steps to make the bug happen
- The crash report or `latest.log`, if there is one

## License

[MIT](LICENSE)
