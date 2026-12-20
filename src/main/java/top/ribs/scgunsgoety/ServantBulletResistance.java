package top.ribs.scgunsgoety;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.common.EventBusSubscriber.Bus;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import top.ribs.scguns.attributes.SCAttributes;

/**
 * Gives Goety servants a bullet / beam damage resistance by lowering Scorched Guns' own
 * {@code scguns:bullet_resistance} attribute (1.0 default; damage is multiplied by it in
 * {@code ProjectileEntity.onHitEntity} and {@code BeamWeaponHandler}).
 *
 * <p>Boss-tier servants in {@code #goety:powerful_servants} use their own value; other servants in
 * {@code #goety:servants} use the general value. By default only player-owned servants are
 * affected so hostile necromancer summons do not get harder to shoot.</p>
 *
 * <p>The modifier is transient and re-applied in {@link EntityJoinLevelEvent}, which NeoForge also
 * fires for entities loaded from disk ({@code PersistentEntitySectionManager}). That keeps the
 * value in sync with the config and avoids leaving a permanent modifier in old saves.</p>
 */
@EventBusSubscriber(modid = ScgunsGoetyCompat.MOD_ID, bus = Bus.GAME)
public final class ServantBulletResistance {
   private static final ResourceLocation MODIFIER_ID =
      ResourceLocation.fromNamespaceAndPath(ScgunsGoetyCompat.MOD_ID, "servant_bullet_resistance");
   // Kept as plain tag keys instead of Goety API classes, so the addon also loads harmlessly on a
   // server/client that has no Goety: the tags are simply empty there.
   private static final TagKey<EntityType<?>> SERVANTS =
      TagKey.create(Registries.ENTITY_TYPE, ResourceLocation.fromNamespaceAndPath("goety", "servants"));
   private static final TagKey<EntityType<?>> POWERFUL_SERVANTS =
      TagKey.create(Registries.ENTITY_TYPE, ResourceLocation.fromNamespaceAndPath("goety", "powerful_servants"));

   private ServantBulletResistance() {
   }

   @SubscribeEvent
   public static void onEntityJoin(EntityJoinLevelEvent event) {
      if (event.getLevel().isClientSide()) {
         return;
      }
      if (!(event.getEntity() instanceof LivingEntity living)) {
         return;
      }

      EntityType<?> type = living.getType();
      boolean powerful = type.is(POWERFUL_SERVANTS);
      boolean servant = type.is(SERVANTS);
      AttributeInstance attribute = living.getAttribute(SCAttributes.BULLET_RESISTANCE);
      if (attribute == null) {
         return;
      }

      boolean qualifies = powerful || servant;
      if (qualifies && Config.ONLY_PLAYER_OWNED.get()) {
         // Goety's Owned/Summoned base classes implement vanilla's OwnableEntity.
         qualifies = living instanceof OwnableEntity owned && owned.getOwner() instanceof Player;
      }

      if (!qualifies) {
         // Clean up a modifier left by a previous version/config (e.g. only_player_owned toggled on).
         attribute.removeModifier(MODIFIER_ID);
         return;
      }

      double resistance = powerful
         ? Config.POWERFUL_SERVANT_BULLET_RESISTANCE.get()
         : Config.SERVANT_BULLET_RESISTANCE.get();
      // A zero value for the boss tier means "use the general value too".
      if (powerful && resistance <= 0.0D) {
         resistance = Config.SERVANT_BULLET_RESISTANCE.get();
      }
      resistance = Math.max(0.0D, Math.min(1.0D, resistance));

      if (resistance <= 0.0D) {
         attribute.removeModifier(MODIFIER_ID);
         return;
      }

      // BULLET_RESISTANCE is a multiplier (1.0 = full damage), so adding -resistance turns
      // 1.0 into 1 - resistance: 0.5 = half damage, 0.2 = 80% less damage.
      attribute.addOrUpdateTransientModifier(
         new AttributeModifier(MODIFIER_ID, -resistance, AttributeModifier.Operation.ADD_VALUE)
      );
   }
}
