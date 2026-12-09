# OmniWarfront

OmniWarfront is a modular Paper and Folia 1.21+ open-world PvP and objective suite written in Kotlin. It consolidates team territory control wards, souls-like death echo recovery, PvP aura progression, and boss damage contribution leaderboards into one plugin with a unified Conquest Hub GUI and live admin controls.

## Modules

- **Control Wards**: Plantable team beacons rendered with `BlockDisplay` crystals and floating `TextDisplay` status labels. Repeating Folia region tasks grant configurable aura buffs to nearby allies and process enemy channel-capture (`FLIP` or `DESTROY`).
- **Death Echo**: Spawns a glowing `BlockDisplay` and `TextDisplay` recovery crystal on player death, holding a configurable percentage of XP and optional loot drops. Owners can reclaim their echo, or rivals can contest it after a configurable grace period.
- **PvP Aura**: Four-tier English PvP progression (`Novice`, `Vanguard`, `Warlord`, `Sovereign`) with anti-farm cooldowns, elimination bonuses, one-time milestone rewards, persistent attribute scaling, and PlaceholderAPI support.
- **Boss Contribution**: Thread-safe per-player damage contribution tracker for vanilla and MythicMobs bosses with a live Adventure BossBar leaderboard and tiered percentage reward distribution on kill.

## Requirements

- Paper, Purpur, or Folia 1.21+
- Java 21
- Optional soft dependencies: MythicMobs, Vault, PlaceholderAPI

## Commands

- `/warfront` (aliases: `/wf`, `/omniwarfront`, `/conquest`): Open the Conquest Hub GUI.
- `/warfront aura | wards | echoes | bosses`: Open a specific module menu directly.
- `/warfront ward plant`: Plant a Control Ward at your current location.
- `/warfront admin`: Open the Admin Control GUI (plant showcase Control Ward, spawn test Death Echo crystal, boost Aura tier, toggle modules, reload).
- `/warfront toggle <module>`: Enable or disable a module at runtime.
- `/warfront boost <player> <amount>`: Adjust a player's PvP Aura points.
- `/warfront reload`: Reload `config.yml` and refresh online player attributes.
- `/warfront version`: Show installed version and async update check status.

## Permissions

- `omniwarfront.use`: Access `/warfront` and player modules (default: true).
- `omniwarfront.admin`: Access `/warfront admin` and administrative commands (default: op).

## Placeholders (PlaceholderAPI)

Identifier: `omniwarfront`

- `%omniwarfront_aura%`: Player's current Aura score.
- `%omniwarfront_tier%`: Plain Aura tier name (`Novice`, `Vanguard`, `Warlord`, `Sovereign`).
- `%omniwarfront_tier_colored%`: Colored Aura tier name.
- `%omniwarfront_kills%`: Recorded PvP kills.
- `%omniwarfront_deaths%`: Recorded PvP deaths.
- `%omniwarfront_active_wards%`: Active Control Wards owned by the player.
- `%omniwarfront_active_echoes%`: Active Death Echo crystals owned by the player.
- `%omniwarfront_boss_kills%`: Total boss kills with recorded contribution.
- `%omniwarfront_boss_damage%`: Cumulative tracked boss damage.

## Building

```bash
./gradlew test assemble --no-daemon
```

The shaded plugin JAR is written to `build/libs/OmniWarfront-1.0.0.jar`.

## License

MIT License. See [LICENSE](LICENSE).
