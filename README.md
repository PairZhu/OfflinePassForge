# Offline Pass Forge

Minimal Forge 1.20.1 server mod that lets offline clients continue through login while `online-mode=true`.

Offline Pass checks whether a username exists through Mojang's profile API. Premium-looking names continue through the normal online-mode session check. Other names are accepted with an offline UUID profile and then return to Forge's normal login negotiation. Names in `config/offlinepass/forced-offline-names.txt` always use the offline path.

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

## Commands

Requires permission level 3:

```text
/offlinepass forcedoffline add <name>
/offlinepass forcedoffline remove <name>
/offlinepass forcedoffline list
/offlinepass forcedoffline reload
```

The forced-offline list is stored in `config/offlinepass/forced-offline-names.txt` and changes apply to future logins immediately.
