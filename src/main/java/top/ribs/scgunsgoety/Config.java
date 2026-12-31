package top.ribs.scgunsgoety;

import java.util.List;
import net.neoforged.neoforge.common.ModConfigSpec;

/**
 * Common config: loaded on both sides, but the attribute is only applied server-side.
 */
public final class Config {
   public static final ModConfigSpec SPEC;
   /** Fraction of bullet/beam damage removed from ordinary Goety servants (0.5 = half damage taken). */
   public static final ModConfigSpec.DoubleValue SERVANT_BULLET_RESISTANCE;
   /** Fraction removed from boss-tier Goety servants (#goety:powerful_servants); overrides the general value. */
   public static final ModConfigSpec.DoubleValue POWERFUL_SERVANT_BULLET_RESISTANCE;
   /** If true, only servants whose Goety true owner is a player are affected. */
   public static final ModConfigSpec.BooleanValue ONLY_PLAYER_OWNED;
   /** Enables handing Scorched Guns guns to eligible ranged (skeletons, pillagers) and tagged melee Goety servants. */
   public static final ModConfigSpec.BooleanValue SERVANT_GUNS_ENABLED;
   /** Opt-in: allow tagged Goety melee servants to receive/use guns. Default false. */
   public static final ModConfigSpec.BooleanValue MELEE_SERVANT_GUNS_ENABLED;
   /** Gun weapon types that Goety melee servants may use (pistol, magnum, smg, shotgun, rifle, ...). */
   public static final ModConfigSpec.ConfigValue<List<? extends String>> MELEE_SERVANT_WEAPON_TYPES;
   /** Whether melee servants also refuse guns tagged #scguns:entity_blacklisted_gun. */
   public static final ModConfigSpec.BooleanValue MELEE_SERVANTS_RESPECT_ENTITY_GUN_BLACKLIST;
   /** Prevents a gun-armed servant from damaging its owner or other entities owned by that same player. */
   public static final ModConfigSpec.BooleanValue PROTECT_OWNER_AND_ALLIES;

   static {
      ModConfigSpec.Builder builder = new ModConfigSpec.Builder();
      builder.push("bullet_resistance");
      SERVANT_BULLET_RESISTANCE = builder
         .comment(
            "Fraction of Scorched Guns bullet/beam damage negated for Goety servants in #goety:servants.",
            "0.0 = no resistance (vanilla behaviour), 0.5 = half damage, 1.0 = immune. Default 0.5.",
            "Only applies to player-owned servants while only_player_owned is true."
         )
         .defineInRange("servant_bullet_resistance", 0.5D, 0.0D, 1.0D);
      POWERFUL_SERVANT_BULLET_RESISTANCE = builder
         .comment(
            "Fraction of bullet/beam damage negated for boss-tier Goety servants in #goety:powerful_servants",
            "(Redstone Monstrosity, Grave Golem, Redstone Golem, Wildfire, Brood Mother, Black Beast, etc.).",
            "Overrides servant_bullet_resistance for those types. 0.0 = use the general value too.",
            "Default 0.8 (80% reduction) so gun-wielding elites cannot burst boss summons down."
         )
         .defineInRange("powerful_servant_bullet_resistance", 0.8D, 0.0D, 1.0D);
      ONLY_PLAYER_OWNED = builder
         .comment(
            "If true, only Goety-owned creatures whose true owner is a player get the resistance.",
            "This covers staff/ritual/servant-spell summons, and excludes hostile necromancer summons.",
            "Set false to apply to every entity whose type is tagged as a Goety servant."
         )
         .define("only_player_owned", true);
      builder.pop();
      builder.push("servant_guns");
         SERVANT_GUNS_ENABLED = builder
            .comment(
               "Let the player hand a Scorched Guns gun to eligible Goety servants by right-clicking them (owner only).",
               "Ranged types are in #scguns_goety_compat:gun_servants; melee types in #scguns_goety_compat:melee_gun_servants.",
               "Bows/crossbows keep working normally; energy guns are not supported by the mob firing AI yet."
            )
            .define("servant_guns_enabled", true);
         MELEE_SERVANT_GUNS_ENABLED = builder
            .comment(
               "Allow tagged Goety MELEE servants (#scguns_goety_compat:melee_gun_servants) to receive and use guns.",
               "Default: false. When false, right-clicking a melee servant with a gun is refused, no gun goal is installed,",
               "existing melee gun goals are removed, and melee servants keep their normal melee behaviour.",
               "Ranged servants (#scguns_goety_compat:gun_servants) are not affected by this option.",
               "Set true to opt in; the melee gun whitelist below then applies."
            )
            .define("melee_servant_guns_enabled", false);
         MELEE_SERVANT_WEAPON_TYPES = builder
            .comment(
               "Gun weapon types (scguns Gun.WeaponType names) that Goety MELEE servants may use.",
               "Melee servant types are listed in #scguns_goety_compat:melee_gun_servants.",
               "Default: pistol, magnum, smg, shotgun. Add e.g. \"rifle\" if you want melee servants to use rifles too.",
               "Excluded by default: lmg, sniper, heavy, flamethrower, shock, plasma, laser, special.",
               "Energy/air guns and Osborne guns remain refused for every servant."
            )
            .defineList("melee_servant_weapon_types",
               List.of("pistol", "magnum", "smg", "shotgun"),
               o -> o instanceof String);
         MELEE_SERVANTS_RESPECT_ENTITY_GUN_BLACKLIST = builder
            .comment(
               "If true, all gun-using Goety servants (ranged and melee) refuse guns in the #scguns:entity_blacklisted_gun item tag.",
               "Those guns are already marked as not meant for entities (e.g. explosives/heavy special weapons, gyrojet_pistol).",
               "The key keeps its old melee_ name for config compatibility; set false to ignore the entity gun blacklist for servants.",
               "Default true."
            )
            .define("melee_servants_respect_entity_gun_blacklist", true);
         PROTECT_OWNER_AND_ALLIES = builder
         .comment(
            "Cancel friendly-fire damage between a player, that player's pets/servants, and the player's Goety servants (both directions).",
            "Also prevents owner/ally damage from setting ServantHurtByTargetGoal to the owner/ally and locking the servant's AI.",
            "Default true."
         )
         .define("protect_owner_and_allies", true);
      builder.pop();
      SPEC = builder.build();
   }

   private Config() {
   }
}
