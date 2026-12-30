# scguns_goety_compat Changelog

## 1.1.5

This release consolidates all updates from 1.1.1-1.1.14 (performance work, melee servant guns and configuration, Crusher fixes, etc.).

### Goety servant performance

- **Ominous Pyre / Barracks training**: cache getTrainedMob, training requirements, ModIllagerType checks and per-mob results for 1 second; large training teams no longer rescan the multiblock every tick.
- **Crusher recipe checks**: cache isCraftingIngredient / canBeSmelted for 30 seconds (automatically invalidated after recipe reloads), instead of re-running full recipe matching for every chest slot every tick.
- **Illager breeding (MakeLove)**: cache partner/bed checks and throttle path updates, removing the work/breed oscillation.
- **Vindicator Chef**: cache cooking/recipe checks and filter useless raw food pickups, stopping the take/put-back loop.
- **Target, avoid and guard scans**: use 10-tick cooldowns/staggering for servants' NearestAttackableTargetGoal, AvoidEntityGoal and IOwned.targetingTick entity queries; found targets have no delay, only failed searches are throttled.
- **Gun servants**: refresh gun range only when the main-hand item changes and every 40 ticks, skip non-servant entities and redundant goal scans, and stop building debug strings when debug logging is off.

### Melee servant guns (disabled by default, configurable)

- New option **servant_guns.melee_servant_guns_enabled = false**: **off by default**. When off, melee servants cannot receive or use guns; right-click is refused with a message, no gun goal/pose/target lock is installed, and existing melee gun goals are removed. Normal Goety melee behaviour is unchanged.
- **Ranged servants are unaffected**: skeletons, pillagers and other #scguns_goety_compat:gun_servants types keep their existing gun support (servant_guns_enabled remains true by default).
- Set the option to true to enable restricted guns for #scguns_goety_compat:melee_gun_servants: by default vindicator_servant, zombie_servant, husk_servant, frayed_servant, jungle_zombie_servant, zombie_vindicator.
  - Allowed gun types are configured by **melee_servant_weapon_types**, default ["pistol", "magnum", "smg", "shotgun"].
  - Heavy tagged guns and entity_blacklisted_gun tagged guns are excluded (melee_servants_respect_entity_gun_blacklist = true), as are energy, air and Osborne guns.
  - Add "rifle" (or other types) to melee_servant_weapon_types to allow them; sniper, lmg, heavy, flamethrower, shock, plasma, laser and special types are excluded by default.
  - When enabled, melee servants reuse the burst/reload loop with 15-block bow-style movement; zombie-type models get gun hold/charge poses (Vindicator does too).
- mountaineer_servant (uses only its mountaineer pickaxe special weapon) and vindicator_chef_servant (does not render a held weapon model) are **not** supported by default; other canHaveWeapon=false or custom-model melee servants are not included either.

### Other recent fixes

- **Crusher full inventory**: deposits excess ingots/gems/nuggets, excess non-smeltable crafting ingredients (sticks, string, tripwire hooks, etc.) and duplicate bows into the bound chest so smelting/forging can continue; no longer deposits the only material stack or finished equipment.
- **Crusher hoarding**: bows/finished equipment are capped at one per type; non-smeltable ingredients are capped at one stack per type with at least 4 free slots reserved, preventing ingredient hoarding from filling the inventory.
- **Stability**: fixed the 1.1.6 startup crash from accessing an inherited target-goal field in a mixin; added optional-API audit coverage and fixed the ShockCoil no-Sable crash (scguns 1.2.6).

- Fixed the attack pause when a Goety staff is held in the offhand alongside a Better Combat main-hand weapon: Better Combat treated the attack-less empty staff attributes as a dual-wieldable offhand weapon, alternating to the staff where no attack could run. A new optional Better Combat mixin excludes attributes without attacks from dual-wield detection. Staves stay blacklisted from Better Combat attacks and offhand casting still sees the staff.

- Fixed a Better Combat offhand-visibility compatibility bug for Goety's two-handed hammers/scythes (and Blade of Ender): while the main hand is a two_handed Better Combat weapon, Better Combat hides the offhand from getItemBySlot as EMPTY. Goety's player.getOffhandItem().isEmpty() check therefore always returned true: the +25% two-handed attack speed bonus applied even with an occupied offhand, and offhand Dark Staff checks never saw the staff. A new optional mixin makes getOffhandItem return the real offhand for these Goety two-handed weapons, restoring the empty-offhand-only speed bonus and offhand item checks.

Configuration: config/scguns_goety_compat-common.toml, section servant_guns.
