# Scorched Guns x Goety Compat

A small compatibility add-on that lets Goety's ranged servants use Scorched Guns firearms.

## Features

- Hold a Scorched Guns firearm in your main hand and right-click a ranged Goety servant to equip it. Magazine guns, projectile guns and beam guns are supported; energy guns, air guns and Osborne-slug guns are not.
- Servants keep Goety's original approach, strafing and back-away movement while using gun rate, bursts and reload timers. Empty magazines reload automatically.
- Most guns fire a short burst then pause; BURST guns use their own burst settings.
- Player-owned Goety servants take reduced gun damage: 50% for regular servants and 80% for powerful servants by default. Values are configurable.
- Friendly-fire protection keeps owners and allied servants safe from servant gunshots, beams and shock chain lightning.
- With GeckoLib installed, GeckoLib armor renders on standard illager servant models.
- Switch a servant back to a bow, crossbow or sword to restore its normal behavior. Guns are returned when the servant dies.

## Requirements

- Minecraft 1.21.1
- NeoForge 21.1.x
- Scorched Guns
- Goety
- GeckoLib (optional, for Geo armor rendering)
- License: GNU GPL 3.0

Config: config/scguns_goety_compat-common.toml

---

# 赤焦枪械 x 诡厄巫法 兼容

让诡厄巫法的远程仆从使用赤焦枪械的小型联动模组。

## 功能

- 主手拿赤焦枪械，右键自己的远程 Goety 仆从即可装备。支持弹匣枪、弹道枪与光束枪；能量枪、空气枪与使用奥斯本弹的枪械不支持。
- 仆从保留 Goety 原有的接近、侧移和后退走位，并使用枪械的射速、点射和换弹节奏。弹匣打空后自动换弹。
- 多数枪械会短点射后停顿；BURST 枪械沿用自身的点射设置。
- 玩家拥有的 Goety 仆从获得枪械伤害减免：普通仆从 50%，强力仆从 80%，数值可配置。
- 友军保护：仆从的枪械、光束与电击连锁不会伤到主人和同主盟友。
- 安装 GeckoLib 后，标准灾厄仆从模型可正常渲染 GeckoLib 护甲。
- 给仆从换回弓、弩或剑，就会恢复原来的行为；仆从死亡时枪械会掉落返还。

## 环境

- Minecraft 1.21.1
- NeoForge 21.1.x
- Scorched Guns
- Goety
- GeckoLib（可选，用于护甲渲染）
- 许可证：GNU GPL 3.0

配置文件：config/scguns_goety_compat-common.toml


Scorched Guns x Goety Compat 1.1.1 — performance: cache Goety Barracks/Ominous Pyre getTrainedMob (stops repeated EntityType.create per tick during training), throttle corrupted/armed servant goal repair, cache servant gun fire range, fast-path ally checks and gate GunAI INFO logging.


Scorched Guns x Goety Compat 1.1.2 — cache Ominous Pyre trainingRequirements predicate and per-mob eligibility for 20 ticks (removes per-tick RitualChecker multiblock scan + mobCanTrainTo during training), invalidated when training target/level/pos changes.


Scorched Guns x Goety Compat 1.1.3 — cache CrusherServant recipe checks (LootOreGoal.isChestRaidable was 8.5 s/2687 ticks), cache MakeLove getFreePartner/hasVacantBed and throttle per-tick love pathfinding (work/breeding loops), and cache ModIllagerType getIllager/mobCanTrainTo for Ominous Pyre training.


Scorched Guns x Goety Compat 1.1.4 — Vindicator Chef: cache canCook/validCook/isCraftingIngredient/findSatisfiableRecipe(container-signature) and stop PutFood from returning cookable/crafting ingredients so LootUncookedFoodGoal no longer loops take/put with the chest.


Scorched Guns x Goety Compat 1.1.5 — restore CrusherServant SMITH (armor/weapon/saddle/putty forging) animation: Goety's client tick reset any non-ATTACK animation state to IDLE; skip that reset for SMITH via @Redirect on getCurrentAnimation in tick.


Scorched Guns x Goety Compat 1.1.6 — throttle servant entity queries: IOwned.targetingTick all-Mob defence scan every 10 ticks, nearest-target failed scans cached 10 ticks (covers SummonTargetGoal), AvoidEntityGoal failed scans cached 10 ticks. Only IServant mobs affected.


Scorched Guns x Goety Compat 1.1.8 — backport 1.20.1 CrusherServant StoreSmeltedGoal (deposit excess smelted ingots/gems/nuggets into bound chest when inventory is full), SmeltingGoal overflow to ground + output-room check, and LootOreGoal ingredient free-slot guard (>=4 empty slots for non-smeltable crafting ingredients), preventing full-inventory work stalls.


Scorched Guns x Goety Compat 1.1.9 — stop Crusher hoarding bows/equipment as crafting ingredients (Spartan heavy crossbow recipes use minecraft:bow): cap finished-equipment ingredients at one existing item type, and deposit duplicate bows into the bound chest when full while keeping one.


Scorched Guns x Goety Compat 1.1.10 — generalize Crusher ingredient hoarding fix: reserve 8 free slots and cap all non-smeltable crafting ingredients (sticks, string, tripwire hooks, planks...) at one stack per item type; full-inventory StoreSmeltedGoal now deposits excess non-smeltable ingredient stacks to the bound chest (keeping one stack), in addition to excess ingots/gems/nuggets and duplicate bows.


Scorched Guns x Goety Compat 1.1.11 — fix 1.1.10 Crusher stuck-on-chest regression: restore 4 free ingredient slots, add 1.20.1-style hasAnythingToTake check to LootOreGoal.canUse (so it yields when nothing is actually takeable), and keep one full stack of each non-smeltable ingredient in StoreSmeltedGoal (only deposit extra duplicate stacks).


Scorched Guns x Goety Compat 1.1.12 — Goety melee servants (Vindicator, Vindicator Chef, Mountaineer) can now use Scorched Guns via a separate melee_gun_servants tag; melee servants have a restricted gun whitelist (default weapon types pistol/magnum/smg/shotgun, excluding entity-blacklisted/heavy/energy/air/Osborne guns), reusing ServantGunAttackGoal and IllagerServantModel crossbow hold/charge poses.


Scorched Guns x Goety Compat 1.1.13 — correct melee gun servant defaults: remove mountaineer_servant (ice-axe-only special weapon) and vindicator_chef_servant (does not render held weapon); default melee_gun_servants now vindicator_servant + zombie/husk/frayed/jungle_zombie/zombie_vindicator, with zombie HumanoidModel gun-hold/charge pose mixins. Restricted gun whitelist unchanged (default pistol/magnum/smg/shotgun; excludes entity-blacklisted/heavy/energy/air/Osborne).


Scorched Guns x Goety Compat 1.1.14 — melee servant gun use is now opt-in: add melee_servant_guns_enabled (default false). With the default, tagged Goety melee servants refuse guns with a message, no gun goal/pose/target-lock is installed and existing melee gun goals are removed; ranged servants are unaffected. Set true to enable the restricted melee gun whitelist from 1.1.13.


Scorched Guns x Goety Compat 1.1.5 (consolidated release) — consolidates all 1.1.1–1.1.14 updates: Goety servant performance optimizations and opt-in melee servant guns (melee_servant_guns_enabled default false, melee_servant_weapon_types default pistol/magnum/smg/shotgun), plus Crusher inventory/hoarding fixes. See CHANGELOG.md / CHANGELOG-en.md.


Scorched Guns x Goety Compat 1.1.5 (supplement, 2026-12-30) — fixed Goety staff offhand attack pause: Better Combat 2.4.0 counted the attack-less empty weapon attributes from our staff blacklist datapack as a dual-wield offhand weapon and alternated attacks into it. New optional BetterCombatEmptyWeaponDualWieldMixin makes isDualWielding ignore attributes without attacks; staves stay non-Better-Combat weapons and offhand casting still sees them (no two_handed workaround, which Better Combat would hide from getItemBySlot).


Scorched Guns x Goety Compat 1.1.5 (supplement 2, 2026-12-30) — fixed Better Combat offhand hiding breaking Goety two-handed hammer/scythe logic: add GoetyTwoHandedOffhandVisibilityMixin so getOffhandItem returns the real offhand for Goety HammerItem/DarkScytheItem/BladeOfEnderItem when Better Combat marks them two_handed. Restores the +25% two-handed attack speed bonus only when the offhand is truly empty and offhand Dark Staff checks; Better Combat dual-wield logic stays off for two_handed main hand.
