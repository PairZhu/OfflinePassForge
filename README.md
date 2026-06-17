# Offline Pass Forge

Minimal Forge 1.20.1 server mod that attempts to let offline clients continue through login while `online-mode=true`.

This project intentionally does not include EasyAuth's registration, login commands, database, UUID migration, permissions integration, or duplicate-name protection.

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
