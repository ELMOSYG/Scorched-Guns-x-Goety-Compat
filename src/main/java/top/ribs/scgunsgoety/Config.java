package top.ribs.scgunsgoety;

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
   /** Enables handing Scorched Guns guns to eligible ranged Goety servants (skeletons, pillagers, drowned, frozen zombies). */
   public static final ModConfigSpec.BooleanValue SERVANT_GUNS_ENABLED;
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
            "Let the player hand a Scorched Guns gun to eligible Goety ranged servants by right-clicking them (owner only).",
            "Eligible types are listed in the entity type tag #scguns_goety_compat:gun_servants.",
            "Bows/crossbows keep working normally; energy guns are not supported by the mob firing AI yet."
         )
         .define("servant_guns_enabled", true);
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
