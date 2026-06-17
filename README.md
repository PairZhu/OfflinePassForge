# Offline Pass Forge

Minimal Forge 1.20.1 server mod that lets offline clients continue through login while `online-mode=true`.

All players first go through the normal online-mode session check. If that check succeeds, the player keeps the authenticated premium profile. If it fails, Offline Pass can replace the failed session with an offline UUID profile and then returns the connection to Forge's normal login negotiation.

This project intentionally does not include EasyAuth's registration, login commands, database, UUID migration, permissions integration, or password-based account protection.

## Build

```powershell
./gradlew build
```

The jar is written to `build/libs/offlinepass-0.1.0.jar`.

## Runtime switches

Set JVM system properties when starting the server:

- `-Dofflinepass.enabled=true`
- `-Dofflinepass.logAllowedPlayers=true`
- `-Dofflinepass.blacklist=name1,name2`
- `-Dofflinepass.whitelist=name3,name4`

The whitelist is optional. If it is empty, all non-blacklisted names are allowed.
