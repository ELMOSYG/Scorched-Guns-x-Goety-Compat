package top.ribs.scgunsgoety;

import com.Polarice3.Goety.api.entities.ally.IServant;
import com.Polarice3.Goety.api.items.magic.IWand;
import com.Polarice3.Goety.common.entities.ally.Summoned;
import com.Polarice3.Goety.common.entities.ally.illager.PillagerServant;
import com.Polarice3.Goety.common.entities.ally.undead.skeleton.SunkenSkeletonServant;
import com.Polarice3.Goety.common.entities.neutral.AbstractSkeletonPillager;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.TagKey;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.WrappedGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.living.LivingChangeTargetEvent;
import net.neoforged.neoforge.event.entity.living.LivingEquipmentChangeEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.tick.EntityTickEvent;
   import org.slf4j.Logger;
   import org.slf4j.LoggerFactory;
   import org.jetbrains.annotations.Nullable;
   import top.ribs.scguns.common.Gun;
   import top.ribs.scguns.config.GunnerMobSpawner;
import top.ribs.scguns.entity.ai.GunAttackGoal;
import top.ribs.scguns.entity.ai.MobGunFire;
import top.ribs.scguns.init.ModTags;
import top.ribs.scguns.interfaces.IAirGun;
import top.ribs.scguns.interfaces.IEnergyGun;
import top.ribs.scguns.item.GunItem;

/**
 * Gives player-owned Goety servants (ranged types plus tagged melee types) a Scorched Guns
 * firearm and servant-aware gun AI. Melee servants use a restricted gun whitelist (see
 * {@link #isSupportedGunFor}); ranged servants keep the full existing support.
 *
 * <p>Goety's own {@code mobInteract} handlers only accept bows, crossbows, swords/axes and armor.
 * This class recognises a gun right-click on the owner's servant before Goety's handler runs, does
 * Goety's usual swap (new weapon in, old weapon dropped, guaranteed drop on death, sound, consume
 * one unless creative) and installs {@link ServantGunAttackGoal}.</p>
 *
 * <p>The eligible entity types live in the data-pack tag
 * {@code #scguns_goety_compat:gun_servants} (default: skeleton family, skeleton pillagers,
 * pillagers, drowned servants and frozen zombies). A pack can add/remove types without code.
 * Energy guns are deliberately refused: Scorched Guns' mob firing path uses {@code AmmoCount} and
 * has no FE charging for mobs. Bow/crossbow behaviour is untouched when a servant is given a bow or
 * crossbow; the gun goal is simply not usable without a gun in the main hand.</p>
 */
public final class GoetyServantGuns {
   private static final Logger AI_LOG = LoggerFactory.getLogger("scguns_goety_compat.gunai");

   static void aiLog(String message) {
      // Debug level: the old unconditional INFO state log wrote a line per gun servant every
      // 20 ticks (and built the string even when nobody was reading it). Keep diagnostics
      // available via the normal log4j level, without the per-tick bookkeeping cost.
      AI_LOG.debug("[GunAI] {}", message);
   }

   static boolean isAiDebugEnabled() {
      return AI_LOG.isDebugEnabled();
   }

   /** Entity types allowed to receive a gun. Kept in sync with resources/.../gun_servants.json. */
   public static final TagKey<net.minecraft.world.entity.EntityType<?>> GUN_SERVANTS =
      TagKey.create(Registries.ENTITY_TYPE, ResourceLocation.fromNamespaceAndPath(ScgunsGoetyCompat.MOD_ID, "gun_servants"));
   /**
    * Goety melee servant types allowed to receive a gun. Kept separate from the ranged
    * {@link #GUN_SERVANTS} tag so the melee gun whitelist (and their pose support) only applies to
    * these types. Kept in sync with resources/.../melee_gun_servants.json.
    */
   public static final TagKey<net.minecraft.world.entity.EntityType<?>> MELEE_GUN_SERVANTS =
      TagKey.create(Registries.ENTITY_TYPE, ResourceLocation.fromNamespaceAndPath(ScgunsGoetyCompat.MOD_ID, "melee_gun_servants"));

   private GoetyServantGuns() {
   }

   public static void register() {
      NeoForge.EVENT_BUS.register(GoetyServantGuns.class);
   }

   // ---------------------------------------------------------------------------------------------
   // Handing a gun to a servant
   // ---------------------------------------------------------------------------------------------

   @SubscribeEvent
   public static void onInteractWithServant(PlayerInteractEvent.EntityInteractSpecific event) {
      if (event.getHand() != InteractionHand.MAIN_HAND) {
         return;
      }
      Entity target = event.getTarget();
      ItemStack stack = event.getItemStack();
      if (!(target instanceof PathfinderMob mob) || !(mob instanceof Summoned summoned)
         || !(stack.getItem() instanceof GunItem) || !isEligibleServant(mob)) {
         return;
      }
      Player player = event.getEntity();
      if (getPlayerOwner(mob) != player || player.isSpectator()) {
         return;
      }
      // Same reservation Goety's own weapon handlers use: an IWand in the off hand means the
      // player is casting/commanding, not handing over equipment.
      if (player.getOffhandItem().getItem() instanceof IWand) {
         return;
      }
      // Sneak-right-click on a ridden servant is Goety's dismount gesture; do not steal it.
      if (player.isCrouching() && target.isVehicle()) {
         return;
      }
      if (!Config.SERVANT_GUNS_ENABLED.get()) {
         return;
      }

      boolean unsupportedGun = stack.getItem() instanceof IEnergyGun || stack.getItem() instanceof IAirGun;
      boolean osborneGun = !unsupportedGun && MobGunFire.isOsborneRound(stack);
      boolean meleeDisabled = isMeleeGunServant(mob) && !Config.MELEE_SERVANT_GUNS_ENABLED.get();
      boolean meleeDisallowed = !unsupportedGun && !osborneGun && !meleeDisabled && !isSupportedGunFor(mob, stack);
      if (player.level().isClientSide()) {
         if (!unsupportedGun && !osborneGun && !meleeDisabled && !meleeDisallowed) {
            event.setCanceled(true);
            event.setCancellationResult(InteractionResult.SUCCESS);
         }
         return;
      }

      if (unsupportedGun || osborneGun || meleeDisabled || meleeDisallowed) {
         player.displayClientMessage(
            Component.translatable(meleeDisabled
               ? "message.scguns_goety_compat.melee_guns_disabled"
               : meleeDisallowed
               ? "message.scguns_goety_compat.melee_gun_disallowed"
               : osborneGun
               ? "message.scguns_goety_compat.osborne_round_disabled"
               : "message.scguns_goety_compat.special_gun_unsupported"), true);
         event.setCanceled(true);
         event.setCancellationResult(InteractionResult.FAIL);
         return;
      }

      ItemStack toGive = stack.copyWithCount(1);
      ItemStack old = summoned.getMainHandItem();

      // Install the servant goal BEFORE setItemSlot: Scorched Guns listens to LivingEquipmentChangeEvent
      // and, seeing a GunItem, would otherwise add its generic GunAttackGoal (no MOVE/LOOK flags). Our
      // subclass is a GunAttackGoal too, so hasGunAttackGoal() then leaves it alone.
      ensureServantGunGoal(mob, toGive);

      summoned.setItemSlot(EquipmentSlot.MAINHAND, toGive);
      summoned.dropEquipment(EquipmentSlot.MAINHAND, old);
      summoned.setGuaranteedDrop(EquipmentSlot.MAINHAND);
      summoned.playSound(SoundEvents.ARMOR_EQUIP_GENERIC.value(), 1.0F, 1.0F);
      if (mob.level() instanceof ServerLevel serverLevel) {
         serverLevel.sendParticles(
            ParticleTypes.HAPPY_VILLAGER,
            mob.getX(), mob.getY() + mob.getBbHeight() * 0.6D, mob.getZ(),
            7, 0.35D, 0.45D, 0.35D, 0.02D
         );
      }
      if (!player.getAbilities().instabuild) {
         stack.shrink(1);
      }
      event.setCanceled(true);
      event.setCancellationResult(InteractionResult.SUCCESS);
   }

   /**
    * Repairs the servant gun goal after chunk reloads and after another mod/command puts a gun in
    * the hand. It also replaces the generic Scorched Guns GunAttackGoal if that one was added before
    * we got to see the equipment change.
    */
   @SubscribeEvent(priority = EventPriority.LOWEST)
   public static void onEntityJoin(EntityJoinLevelEvent event) {
      if (!event.getLevel().isClientSide() && event.getEntity() instanceof PathfinderMob mob) {
         upgradeGunGoalIfNeeded(mob);
      }
   }

   @SubscribeEvent(priority = EventPriority.LOWEST)
   public static void onEquipmentChange(LivingEquipmentChangeEvent event) {
      if (event.getSlot() == EquipmentSlot.MAINHAND
         && !event.getEntity().level().isClientSide()
         && event.getEntity() instanceof PathfinderMob mob) {
         upgradeGunGoalIfNeeded(mob);
      }
   }

   /**
    * Scorched Guns' {@code GunnerMobSpawner.onLivingUpdate} re-checks gun-holding mobs during their
    * first ticks and its {@code hasGunAttackGoal()} only knows its own GunAttackGoal subclasses. Our
    * goal is deliberately not one, so that listener can add the generic raider AI again. Running at
    * LOWEST priority after it lets us remove the generic goal again in the same tick, before the
    * next goal-selection tick. This is the only reason a tick hook is needed.
    */
   @SubscribeEvent(priority = EventPriority.LOWEST)
   public static void onEntityTick(EntityTickEvent.Post event) {
      Entity ticked = event.getEntity();
      if (ticked.level().isClientSide() || !(ticked instanceof IServant)
         || !(ticked instanceof PathfinderMob mob)) {
         return;
      }
      clearStaleTargetLock(mob);
      if (!isEligibleServant(mob)) {
         return;
      }
      ItemStack held = mob.getMainHandItem();
      // The per-tick hook is only a repair pass for Scorched Guns' GunnerMobSpawner, which may add
      // its generic gun goal during a mob's first ticks. Scanning every goal for every Goety
      // servant every tick was measurable overhead (especially for a large training team).
      // Equipment changes still call upgradeGunGoalIfNeeded immediately; the first 40 ticks are
      // checked every tick and afterwards every 10 ticks.
      boolean repairWindow = mob.tickCount < 40 || mob.tickCount % 10 == 0;
      if (!isSupportedGunFor(mob, held)) {
         // Also covers an Osborne gun put in the hand by a command: remove any gun goal so the servo
         // does not keep trying to fire a disabled gun (and never leaves the scguns generic goal).
         if (repairWindow) {
            removeGunGoals(mob, true);
         }
         return;
      }
      if (!repairWindow) {
         return;
      }
      boolean hasOurs = false;
      boolean hasGeneric = false;
      for (WrappedGoal wrapped : mob.goalSelector.getAvailableGoals()) {
         if (wrapped.getGoal() instanceof ServantGunAttackGoal) {
            hasOurs = true;
         } else if (wrapped.getGoal() instanceof GunAttackGoal) {
            hasGeneric = true;
         }
      }
      if (!hasOurs) {
         ensureServantGunGoal(mob, mob.getMainHandItem());
      } else if (hasGeneric) {
         // Remove only the stray Scorched Guns goal; our running goal (and its cooldown/reload state)
         // must survive ammo-count equipment-change events.
         removeGunGoals(mob, false);
      }
   }

   private static void upgradeGunGoalIfNeeded(PathfinderMob mob) {
      if (!isEligibleServant(mob)) {
         return;
      }
      ItemStack held = mob.getMainHandItem();
      if (!isSupportedGunFor(mob, held)) {
         removeGunGoals(mob, true);
      } else {
         boolean hasOurs = false;
         boolean hasGeneric = false;
         for (WrappedGoal wrapped : mob.goalSelector.getAvailableGoals()) {
            if (wrapped.getGoal() instanceof ServantGunAttackGoal) {
               hasOurs = true;
            } else if (wrapped.getGoal() instanceof GunAttackGoal) {
               hasGeneric = true;
            }
         }
         if (!hasOurs) {
            ensureServantGunGoal(mob, held);
         } else if (hasGeneric) {
            removeGunGoals(mob, false);
         }
      }
   }

   /**
    * Remove gun goals safely. Never use {@code goalSelector.removeAllGoals()} for a running goal:
    * it removes the WrappedGoal without calling stop(), so the selector's lockedFlags keep pointing at
    * the removed wrapper whose isRunning is still true. A same-priority new goal (0 &lt; 0 false) then
    * cannot replace it and every MOVE/LOOK goal stays frozen forever. This was the real reason the
    * servant fired once (ammo count changes trigger LivingEquipmentChangeEvent and our old handler
    * rebuilt the goal) and then lost its AI.
    */
   private static void removeGunGoals(PathfinderMob mob, boolean includeOurs) {
      List<Goal> stale = new ArrayList<>();
      for (WrappedGoal wrapped : mob.goalSelector.getAvailableGoals()) {
         Goal goal = wrapped.getGoal();
         if (goal instanceof GunAttackGoal || (includeOurs && goal instanceof ServantGunAttackGoal)) {
            stale.add(goal);
         }
      }
      for (Goal goal : stale) {
         // GoalSelector.removeGoal(Goal) calls WrappedGoal.stop() for a running goal before removing it.
         mob.goalSelector.removeGoal(goal);
      }
   }

   static void ensureServantGunGoal(PathfinderMob mob, ItemStack gunStack) {
      if (mob.level().isClientSide() || !isSupportedGunFor(mob, gunStack) || !isEligibleServant(mob)) {
         return;
      }
      // Remove the previous gun goal (our old one with another gun's range, or the generic raider goal
      // Scorched Guns may have installed first) so two gun goals cannot fire the same servant twice.
      if (mob instanceof net.minecraft.world.entity.monster.CrossbowAttackMob crossbow) {
         // removeAllGoals() does not run Goal.stop(); do not leave a synced charge flag behind.
         crossbow.setChargingCrossbow(false);
      }
      removeGunGoals(mob, true);

      // Mirror the original Goety ranged goal for this servant type: same radius, same rhythm.
      ServantGunAttackGoal.Style style;
      float radius;
      if (isMeleeGunServant(mob)) {
         // Melee servants have no bow/crossbow goal to mirror. Use the generic bow movement
         // (approach to 15 blocks, strafe, keep looking) and the crossbow-hold/charge arm pose
         // added for them; the firing/reload loop itself is shared by every gun servant.
         style = ServantGunAttackGoal.Style.BOW;
         radius = 15.0F;
      } else if (mob instanceof PillagerServant) {
         style = ServantGunAttackGoal.Style.BACKAWAY_CROSSBOW;
         radius = 8.0F;
      } else if (mob instanceof SunkenSkeletonServant) {
         style = ServantGunAttackGoal.Style.CROSSBOW;
         radius = 13.0F;
      } else if (mob instanceof AbstractSkeletonPillager) {
         style = ServantGunAttackGoal.Style.CROSSBOW;
         radius = 8.0F;
      } else {
         style = ServantGunAttackGoal.Style.BOW;
         radius = 15.0F;
      }
      mob.goalSelector.addGoal(0, new ServantGunAttackGoal<>(mob, style, radius));
      // Scorched Guns extends any gun-holding PathfinderMob's follow range to 64. Keep Goety's own
      // (shorter) follow range for servants: their target goals and owner-follow behavior rely on it,
      // and the gun goal itself already approaches to the gun's ideal attack range.
      GunnerMobSpawner.resetFollowRange(mob);
   }

   /** Energy guns need FE and air guns need a player-held air source; Scorched Guns' mob firing path supports neither. */
   static boolean isSupportedGun(ItemStack stack) {
      return stack.getItem() instanceof GunItem
         && !(stack.getItem() instanceof IEnergyGun)
         && !(stack.getItem() instanceof IAirGun)
         && !MobGunFire.isOsborneRound(stack);
   }

   static boolean isGunServantType(Entity entity) {
      return entity != null
         && (entity.getType().is(GUN_SERVANTS) || entity.getType().is(MELEE_GUN_SERVANTS));
   }

   static boolean isMeleeGunServant(Entity entity) {
      return entity != null && entity.getType().is(MELEE_GUN_SERVANTS);
   }

   /**
    * Supported gun for a particular servant. Ranged servants keep the old full support; melee
    * servants may only use the configured standard weapon types (and not entity-blacklisted or
    * heavy guns). The base energy/air/Osborne refusals apply to all servants.
    */
   static boolean isSupportedGunFor(Entity entity, ItemStack stack) {
      if (!isSupportedGun(stack)) {
         return false;
      }
      // The #scguns:entity_blacklisted_gun tag is the mob gun blacklist: it now applies to every
      // gun-using servant, not only the melee roster (the config key keeps its historical name).
      if (Config.MELEE_SERVANTS_RESPECT_ENTITY_GUN_BLACKLIST.get()
         && stack.is(ModTags.Items.ENTITY_BLACKLISTED_GUN)) {
         return false;
      }
      if (!isMeleeGunServant(entity)) {
         return true;
      }
      if (!Config.MELEE_SERVANT_GUNS_ENABLED.get()) {
         return false;
      }
      if (stack.is(ModTags.Items.HEAVY_WEAPON)) {
         return false;
      }
      if (stack.getItem() instanceof GunItem gunItem) {
         Gun gun = gunItem.getModifiedGun(stack);
         if (gun != null && gun.getGeneral() != null && gun.getGeneral().getWeaponType() != null) {
            String type = gun.getGeneral().getWeaponType().name().toLowerCase(Locale.ROOT);
            for (Object allowed : Config.MELEE_SERVANT_WEAPON_TYPES.get()) {
               if (allowed instanceof String name && name.equalsIgnoreCase(type)) {
                  return true;
               }
            }
         }
      }
      return false;
   }

   /**
    * Set by SummonedPriorityTargetMixin around Goety's Summoned#setPriorityTarget call. An owner
    * command (attack that mob / clear target) must be allowed to change the target even though our
    * target-lock listener normally cancels changes away from a valid gun target.
    */
   public static final ThreadLocal<Boolean> OWNER_TARGET_COMMAND = new ThreadLocal<>();

   /**
    * Should a target change be blocked for a gun servant?
    *
    * <p>Testing showed gun servants still swapping mid-fight even with ServantHurtByTargetGoal
    * locked. The target changed without our ServantGunAttackGoal stopping (no stop/start log) and
    * while the old target was still alive. Every shot changes the gun's AmmoCount, which fires
    * LivingEquipmentChangeEvent and makes the Scorched Guns / Goety target machinery re-evaluate
    * targets (including reacquiring the nearest hostile), so a newly-arrived closer mob could steal
    * the target mid-burst. Instead of guessing the caller, lock the target at the event boundary:
    * while a gun servant holds a supported gun, its current target is alive & non-protected, and is
    * still within lock range, cancel any change to another target or to null.</p>
    *
    * <p>Allowed changes: getting attacked (newTarget == lastHurtByMob — Goety's hurt-retaliation is
    * deliberately retained); old target dead/removed/protected or out of lock range; owner command
    * (flag set around Summoned.setPriorityTarget); guard-mode target clearing; non-gun servants; a
    * gun that is no longer supported. When the target dies or leaves range the next normal Goety
    * target selection picks a new target and the lock applies to that one.</p>
    */
   static boolean shouldBlockTargetChange(PathfinderMob mob, @Nullable LivingEntity newTarget) {
      if (!isEligibleServant(mob) || !isSupportedGunFor(mob, mob.getMainHandItem())
         || mob.isDeadOrDying() || mob.isRemoved() || mob.level().isClientSide()) {
         return false;
      }
      if (OWNER_TARGET_COMMAND.get() != null) {
         return false;
      }
      LivingEntity old = mob.getTarget();
      if (old == null || newTarget == old) {
         return false;
      }
      // Keep Goety's normal retaliation: if the servant is hurt by a living attacker, HurtByTargetGoal
      // may switch to that attacker even while the old target is still alive. The lock only blocks
      // target churn that is NOT caused by being attacked (e.g. nearest-hostile re-evaluation after
      // a gun/equipment change or LoS/follow-range refresh).
      if (newTarget != null && newTarget == mob.getLastHurtByMob()) {
         return false;
      }
      if (!old.isAlive() || old.isRemoved() || old.level() != mob.level() || isProtectedTarget(mob, old)) {
         return false;
      }
      // Goety's guard-mode servantTick deliberately clears targets far outside its guard area.
      if (newTarget == null && mob instanceof IServant servant && servant.isGuardingArea()) {
         return false;
      }
      double lockRange = 32.0D;
      if (mob.getMainHandItem().getItem() instanceof GunItem gunItem) {
         Gun gun = gunItem.getModifiedGun(mob.getMainHandItem());
         if (gun != null) {
            lockRange = Math.max(lockRange, gun.getIdealAttackRange() + 8.0D);
         }
      }
      return mob.distanceToSqr(old) <= lockRange * lockRange;
   }

   // ---------------------------------------------------------------------------------------------
   // Owner / ally protection
   // ---------------------------------------------------------------------------------------------

   @SubscribeEvent(priority = EventPriority.HIGHEST)
   public static void onIncomingDamage(LivingIncomingDamageEvent event) {
      if (!Config.PROTECT_OWNER_AND_ALLIES.get()) {
         return;
      }
      LivingEntity victim = event.getEntity();
      // Reverse direction: owner / own pets hitting a player-owned Goety servant is friendly fire.
      // Goety's ServantHurtByTargetGoal would then set the owner (or an ally) as the servant's target;
      // our gun goal refuses to shoot a protected target, so that target could stay set forever and
      // the servant would stop fighting/following. Cancel the damage before LivingEntity.hurt() sets
      // lastHurtByMob, which prevents the hurt-target goal from ever starting.
      if (victim instanceof PathfinderMob victimMob && victimMob instanceof IServant) {
         Player victimOwner = getPlayerOwner(victimMob);
         if (victimOwner != null) {
            Entity sourceEntity = event.getSource().getEntity();
            if (sourceEntity != null && (sourceEntity == victimOwner || getPlayerOwner(sourceEntity) == victimOwner)) {
               aiLog("cancelReverseFriendlyFire victim=" + victim.getType().getDescriptionId() + "#" + victim.getId()
                  + " source=" + sourceEntity.getType().getDescriptionId() + "#" + sourceEntity.getId());
               event.setCanceled(true);
               return;
            }
         }
      }
      Entity attacker = event.getSource().getEntity();
      if (!(attacker instanceof PathfinderMob shooter) || !isEligibleServant(shooter)
         || !isSupportedGunFor(shooter, shooter.getMainHandItem())) {
         return;
      }
      Player owner = getPlayerOwner(shooter);
      if (owner == null) {
         return;
      }
      if (victim == owner || getPlayerOwner(victim) == owner) {
         // A stray bullet/beam from a servant must not hurt the player who owns it or that player's
         // other pets/servants. The target filter in ServantGunAttackGoal already avoids aiming at them.
         aiLog("cancelFriendlyFire shooter=" + shooter.getType().getDescriptionId() + "#" + shooter.getId()
            + " victim=" + victim.getType().getDescriptionId() + "#" + victim.getId());
         event.setCanceled(true);
      }
   }

   /**
    * Defensive cleanup for player-owned Goety servants: if a dead target or the owner / a same-owner
    * ally is left in the target slot, clear it and the stale hurt record so normal target goals can run.
    * Deliberately does NOT remove/re-add target goals: earlier versions did that, and it broke target
    * reacquisition after the first kill (one shot then AI stuck with a full-ish magazine).
    */
   private static void clearStaleTargetLock(PathfinderMob mob) {
      if (!(mob instanceof IServant) || getPlayerOwner(mob) == null) {
         return;
      }
      LivingEntity target = mob.getTarget();
      if (target == null || (target.isAlive() && !isProtectedTarget(mob, target))) {
         return;
      }
      mob.setTarget(null);
      mob.setLastHurtByMob(null);
      aiLog("clearStaleTarget " + mob.getType().getDescriptionId() + "#" + mob.getId()
         + " oldTarget=" + target.getType().getDescriptionId() + "#" + target.getId()
         + " alive=" + target.isAlive() + " protected=" + isProtectedTarget(mob, target));
   }

   /**
    * Reject target changes to the owner or a same-owner ally. In particular this makes Goety's
    * ServantHurtByTargetGoal abort immediately if a hurt still slipped through by some non-damage
    * path: its start() calls setTarget(), this event cancels that call, so targetMob stays null and
    * TargetGoal.canContinueToUse() returns false next tick.
    */
   @SubscribeEvent(priority = EventPriority.HIGHEST)
   public static void onLivingChangeTarget(LivingChangeTargetEvent event) {
      if (!Config.PROTECT_OWNER_AND_ALLIES.get()) {
         return;
      }
      if (!(event.getEntity() instanceof PathfinderMob mob) || !(mob instanceof IServant) || getPlayerOwner(mob) == null) {
         return;
      }
      LivingEntity newTarget = event.getNewAboutToBeSetTarget();
      if (newTarget != null && isProtectedTarget(mob, newTarget)) {
         aiLog("rejectProtectedTarget " + mob.getType().getDescriptionId() + "#" + mob.getId()
            + " newTarget=" + newTarget.getType().getDescriptionId() + "#" + newTarget.getId());
         mob.setLastHurtByMob(null);
         event.setCanceled(true);
      }
   }

   /**
    * Target lock for gun servants: block any non-owner target change away from a live target that is
    * still inside lock range (see shouldBlockTargetChange). This is independent of the owner/ally
    * protection config on purpose; it fixes a gun-servant focus bug.
    */
   @SubscribeEvent(priority = EventPriority.HIGHEST)
   public static void onLivingChangeTargetLock(LivingChangeTargetEvent event) {
      if (!(event.getEntity() instanceof PathfinderMob mob) || mob.level().isClientSide()) {
         return;
      }
      LivingEntity newTarget = event.getNewAboutToBeSetTarget();
      // Leave protected-target changes to the existing owner/ally handler above.
      if (newTarget != null && isProtectedTarget(mob, newTarget)) {
         return;
      }
      if (!shouldBlockTargetChange(mob, newTarget)) {
         return;
      }
      LivingEntity old = mob.getTarget();
      aiLog("lockTarget " + mob.getType().getDescriptionId() + "#" + mob.getId()
         + " old=" + (old == null ? "null" : old.getType().getDescriptionId() + "#" + old.getId() + "(" + old.isAlive() + ")")
         + " blockedNew=" + (newTarget == null ? "null" : newTarget.getType().getDescriptionId() + "#" + newTarget.getId()));
      event.setCanceled(true);
   }

   static boolean isProtectedTarget(Entity shooter, @Nullable LivingEntity target) {
      if (target == null || target == shooter) {
         return true;
      }
      // Fast path for the overwhelmingly common case: an ordinary hostile mob target has no
      // player owner. Previously every tick of every gun servant resolved the shooter's owner
      // chain twice just to discover that a zombie is not owned by that player.
      if (target instanceof Player) {
         return target == getPlayerOwner(shooter);
      }
      if (!(target instanceof OwnableEntity)) {
         return false;
      }
      Player owner = getPlayerOwner(shooter);
      return owner != null && getPlayerOwner(target) == owner;
   }

   /**
    * Should a projectile fired by this gun servant pass through this target without colliding?
    *
    * <p>The damage guard already prevents friendly fire, but that happens after the round has
    * already collided: the projectile disappears/plays its hit and never reaches the enemy behind,
    * and the player still sees friendly servants being hit for 0 damage. Filtering the target here
    * (ProjectileEntity.getHitResult / onHit mixin) lets the round fly straight through the owner,
    * same-owner pets/servants and itself, and hit the real target behind them.</p>
    */
   public static boolean isFriendlyProjectileTarget(@Nullable Entity shooter, @Nullable Entity target) {
      if (shooter == null || target == null || !(target instanceof LivingEntity living)) {
         return false;
      }
      if (!(shooter instanceof PathfinderMob mob) || !isEligibleServant(mob) || !isSupportedGunFor(mob, mob.getMainHandItem())) {
         return false;
      }
      return isProtectedTarget(mob, living);
   }

   static boolean isEligibleServant(Entity entity) {
      if (!(entity instanceof PathfinderMob mob) || !(mob instanceof Summoned)
         || !isGunServantType(mob)) {
         return false;
      }
      if (mob instanceof IServant servant && !servant.canHaveWeapon()) {
         return false;
      }
      return getPlayerOwner(mob) != null;
   }

   @Nullable
   static Player getPlayerOwner(Entity entity) {
      Entity current = entity;
      for (int depth = 0; depth < 8; depth++) {
         if (current instanceof Player player) {
            return player;
         }
         if (!(current instanceof OwnableEntity owned)) {
            return null;
         }
         LivingEntity next = owned.getOwner();
         if (next == null || next == current) {
            return null;
         }
         current = next;
      }
      return null;
   }
}
