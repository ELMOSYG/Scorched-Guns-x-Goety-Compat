package top.ribs.scgunsgoety;

import java.util.EnumSet;

import net.minecraft.core.Direction;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.monster.CrossbowAttackMob;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.SupportType;
import top.ribs.scguns.common.Gun;
import top.ribs.scguns.common.FireMode;
import top.ribs.scguns.entity.ai.MobGunFire;
import top.ribs.scguns.init.ModSounds;
import top.ribs.scguns.item.GunItem;
import top.ribs.scguns.util.GunAmmo;

/**
 * Goety's ranged-servant movement/positioning, with its bow/crossbow attack state machine replaced
 * by a self-contained magazine / fire-rate / reload loop.
 *
 * <p>The movement half mirrors the three original Goety goals, because the request was to keep the
 * servants' familiar behavior (approach, stop, strafe, back away) and only replace how they attack:
 * {@link Style#BOW} = {@code CreatureBowAttackGoal}; {@link Style#CROSSBOW} =
 * {@code CreatureCrossbowAttackGoal}; {@link Style#BACKAWAY_CROSSBOW} =
 * {@code BackawayCrossbowGoal}. It does <b>not</b> use Scorched Guns' {@code GunAttackGoal} raider AI
 * (no burst profile, cover seeking, gun ideal/min range retreat or +64 follow range).</p>
 *
 * <p>The attack half is our own, not Goety's charge/delay and not a silent refill:</p>
 * <ul>
 *   <li>a short aim gate (10 visible ticks in the goal's normal engagement radius);</li>
 *   <li>once aimed, fires in bursts at the gun's own rate: after every shot it waits
 *       {@link MobGunFire#fireInterval(ItemStack, Gun)} ticks. Full-auto / semi / beam modes fire a
 *       random 3-8 shot burst then pause a random 10-20 ticks (mean 15); BURST-mode guns use the
 *       gun's own {@code burstAmount} and {@code burstCooldown} plus a random 10-20 tick extra pause
 *       so existing burst weapons stay compatible and do not fire in a perfectly metronomic
 *       rhythm;</li>
 *   <li>when the magazine runs dry it starts a real reload for
 *       {@code gun.getReloads().getReloadTimer()} ticks, pauses firing, then fills the magazine to
 *       {@link MobGunFire#magazineSize(ItemStack, Gun)}, resets the aim gate and resumes. Reload is
 *       handled by this goal; no Goety crossbow charge state is used.</li>
 * </ul>
 *
 * <p>While reloading, the original crossbow-pose channel is set on crossbow-capable servants
 * ({@code SunkenSkeletonServant}, {@code AbstractSkeletonPillager}, {@code PillagerServant}) so the
 * client can show the existing Goety/vanilla crossbow charge pose. Bow skeletons use the existing
 * bow-and-arrow pose. See the client mixins in {@code top.ribs.scgunsgoety.mixin}.</p>
 */
public class ServantGunAttackGoal<T extends PathfinderMob> extends Goal {
   public enum Style {
      BOW,
      CROSSBOW,
      BACKAWAY_CROSSBOW
   }

   private static final float GUN_ACCURACY = 2.0F;
   private static final int AIM_TICKS = 10;
   private static final int BURST_MIN = 3;
   private static final int BURST_MAX = 8;
   /** Random pause between ordinary (non-BURST-mode) bursts, inclusive; mean stays 15 ticks. */
   private static final int BURST_PAUSE_MIN = 10;
   private static final int BURST_PAUSE_MAX = 20;
   /** Extra pause added on top of a BURST gun's authored burstCooldown, random inclusive. */
   private static final int BURST_EXTRA_MIN = 10;
   private static final int BURST_EXTRA_MAX = 20;

   private final T mob;
   private final Style style;
   private final double speedModifier = 1.0D;
   private final float attackRadiusSqr;

   // Goety movement state (bow strafing / crossbow path delay / backaway)
   private int seeTime;
   private boolean strafingClockwise;
   private boolean strafingBackwards;
   private int strafingTime = -1;
   private int updatePathDelay;

   // Our own gun attack / reload state
   private int aimTicks;
   private int fireCooldown;
   private int burstRemaining;
   private int reloadTicks;
   private boolean reloading;
   private double fireRangeSqr;
   private int stateLogTick = -100;
   // updateFireRange used to call GunItem#getModifiedGun every tick for every active servant.
   // That hashes/deserializes the gun NBT and was a measurable part of each servant's tick cost.
   // Recompute when the main-hand item changes and otherwise only every 40 ticks.
   private Item fireRangeItem;
   private int fireRangeRefresh;

   public ServantGunAttackGoal(T mob, Style style, float attackRadius) {
      this.mob = mob;
      this.style = style;
      this.attackRadiusSqr = attackRadius * attackRadius;
      this.fireRangeSqr = this.attackRadiusSqr;
      this.setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
   }

   private boolean holdingGun() {
      return GoetyServantGuns.isSupportedGunFor(this.mob, this.mob.getMainHandItem());
   }

   @Override
   public boolean canUse() {
      LivingEntity target = this.mob.getTarget();
      return target != null && target.isAlive() && !GoetyServantGuns.isProtectedTarget(this.mob, target) && this.holdingGun();
   }

   @Override
   public boolean canContinueToUse() {
      // Do not keep the goal alive just because an old navigation path is unfinished. Doing that
      // left a servant stuck in this MOVE/LOOK goal with a dead/null target (and possibly a freeze in
      // the reload/charge pose), blocking its follow-target and follow-owner goals.
      return this.canUse();
   }

   @Override
   public void start() {
      this.mob.setAggressive(true);
      this.aimTicks = 0;
      this.fireCooldown = 0;
      this.burstRemaining = 0;
      this.fireRangeRefresh = 0;
      this.setCrossbowCharging(false);
      GoetyServantGuns.aiLog("start " + this.mob.getType().getDescriptionId() + "#" + this.mob.getId()
         + " style=" + this.style + " target=" + targetLog(this.mob.getTarget())
         + " ammo=" + GunAmmo.get(this.mob.getMainHandItem()));
   }

   @Override
   public void stop() {
      GoetyServantGuns.aiLog("stop " + this.mob.getType().getDescriptionId() + "#" + this.mob.getId()
         + " style=" + this.style + " target=" + targetLog(this.mob.getTarget())
         + " ammo=" + GunAmmo.get(this.mob.getMainHandItem()) + " aim=" + this.aimTicks
         + " cd=" + this.fireCooldown + " burstLeft=" + this.burstRemaining
         + " reloadTicks=" + this.reloadTicks + " reloading=" + this.reloading);
      this.mob.setAggressive(false);
      this.seeTime = 0;
      this.strafingTime = -1;
      this.strafingClockwise = false;
      this.strafingBackwards = false;
      this.updatePathDelay = 0;
      this.aimTicks = 0;
      this.fireCooldown = 0;
      this.burstRemaining = 0;
      this.reloading = false;
      this.reloadTicks = 0;
      this.mob.stopUsingItem();
      this.setCrossbowCharging(false);
      // CreatureCrossbowAttackGoal and BackawayCrossbowGoal both clear the target on stop; the
      // skeleton bow goal does not. Keep that difference so a gun servant's target behavior matches
      // the bow/crossbow servant it replaces.
      if (this.style != Style.BOW) {
         this.mob.setTarget(null);
      } else {
         // The original bow goal leaves its target alone on stop; our goal deliberately clears an
         // invalid (dead/protected) target so Goety's SummonTargetGoal can pick the next enemy.
         LivingEntity target = this.mob.getTarget();
         if (target != null && (!target.isAlive() || GoetyServantGuns.isProtectedTarget(this.mob, target))) {
            this.mob.setTarget(null);
            this.mob.setLastHurtByMob(null);
         }
      }
   }

   @Override
   public boolean requiresUpdateEveryTick() {
      return true;
   }

   @Override
   public void tick() {
      // Goety's melee goal (and other goals) may call setAggressive(false) in their stop() even
      // though our gun goal is the one that owns the servant's current combat state. Re-assert it
      // every active tick so the client arm pose (which is gated on isAggressive while in combat)
      // does not fall back to idle on a state change. stop() clears it again when the fight ends.
      this.mob.setAggressive(true);
      LivingEntity target = this.mob.getTarget();
      if (target == null) {
         this.resetAttackState();
         return;
      }
      if (!target.isAlive() || GoetyServantGuns.isProtectedTarget(this.mob, target)) {
         GoetyServantGuns.aiLog("dropInvalidTarget " + this.mob.getType().getDescriptionId() + "#" + this.mob.getId()
            + " target=" + targetLog(target) + " alive=" + target.isAlive()
            + " protected=" + GoetyServantGuns.isProtectedTarget(this.mob, target)
            + " ammo=" + GunAmmo.get(this.mob.getMainHandItem()));
         this.mob.setTarget(null);
         this.mob.setLastHurtByMob(null);
         this.resetAttackState();
         return;
      }
      this.updateFireRange();
      switch (this.style) {
         case BOW -> this.tickBowMovement(target);
         case CROSSBOW -> this.tickCrossbowMovement(target);
         case BACKAWAY_CROSSBOW -> this.tickBackawayMovement(target);
      }
   }

   // ---------------------------------------------------------------------------------------------
   // Movement half: mirrors the original Goety goals
   // ---------------------------------------------------------------------------------------------

   private void tickBowMovement(LivingEntity target) {
      double distanceSqr = this.mob.distanceToSqr(target.getX(), target.getY(), target.getZ());
      boolean canSee = this.mob.getSensing().hasLineOfSight(target);
      boolean sawBefore = this.seeTime > 0;
      if (canSee != sawBefore) {
         this.seeTime = 0;
      }
      this.seeTime = canSee ? ++this.seeTime : --this.seeTime;

      // Position purely by distance. Do NOT require seeTime>=20 / getSensing().hasLineOfSight to
      // hold position: when LoS flickers against a target (e.g. a dummy or a target in cover) the old
      // Goety condition made the servant walk all the way into melee range ("rushed to the face").
      // Goety's own bow/crossbow goals tolerate losing sight; our firing loop does too now.
      if (distanceSqr <= (double) this.attackRadiusSqr) {
         this.mob.getNavigation().stop();
         ++this.strafingTime;
      } else {
         this.mob.getNavigation().moveTo(target, this.speedModifier);
         this.strafingTime = -1;
      }

      if (this.strafingTime >= 20) {
         if ((double) this.mob.getRandom().nextFloat() < 0.3D) {
            this.strafingClockwise = !this.strafingClockwise;
         }
         if ((double) this.mob.getRandom().nextFloat() < 0.3D) {
            this.strafingBackwards = !this.strafingBackwards;
         }
         this.strafingTime = 0;
      }

      if (this.strafingTime > -1) {
         if (distanceSqr > (double) (this.attackRadiusSqr * 0.75F)) {
            this.strafingBackwards = false;
         } else if (distanceSqr < (double) (this.attackRadiusSqr * 0.25F)) {
            this.strafingBackwards = true;
         }
         this.mob.getMoveControl().strafe(
            this.strafingBackwards ? -0.5F : 0.5F,
            this.strafingClockwise ? 0.5F : -0.5F
         );
         if (this.mob.getControlledVehicle() instanceof Mob vehicle) {
            vehicle.lookAt(target, 30.0F, 30.0F);
         }
         this.mob.lookAt(target, 30.0F, 30.0F);
      } else {
         this.mob.getLookControl().setLookAt(target, 30.0F, 30.0F);
      }
      this.tickGunAttack(target, canSee, distanceSqr);
   }

   private void tickCrossbowMovement(LivingEntity target) {
      boolean canSee = this.mob.getSensing().hasLineOfSight(target);
      boolean sawBefore = this.seeTime > 0;
      if (canSee != sawBefore) {
         this.seeTime = 0;
      }
      this.seeTime = canSee ? ++this.seeTime : --this.seeTime;
      double distanceSqr = this.mob.distanceToSqr(target);
      boolean shouldMoveTowards = distanceSqr > (double) this.attackRadiusSqr;
      if (shouldMoveTowards) {
         --this.updatePathDelay;
         if (this.updatePathDelay <= 0) {
            this.mob.getNavigation().moveTo(target, this.reloading ? this.speedModifier * 0.5D : this.speedModifier);
            this.updatePathDelay = 20 + this.mob.getRandom().nextInt(21);
         }
      } else {
         this.updatePathDelay = 0;
         this.mob.getNavigation().stop();
      }
      this.mob.getLookControl().setLookAt(target, 30.0F, 30.0F);
      this.tickGunAttack(target, canSee, distanceSqr);
   }

   private void tickBackawayMovement(LivingEntity target) {
      boolean canSee = this.mob.getSensing().hasLineOfSight(target);
      this.seeTime = canSee ? ++this.seeTime : 0;
      double distanceSqr = this.mob.distanceToSqr(target);
      double distance = Math.sqrt(distanceSqr);
      if (distance <= 14.0D
         && this.mob.getBlockStateOn().isFaceSturdy(this.mob.level(), this.mob.blockPosition(), Direction.UP, SupportType.CENTER)) {
         // Same back-away as BackawayCrossbowGoal; reloading stands in for its "using the crossbow"
         // slower back-step (-0.5 vs -3.0).
         this.mob.getMoveControl().strafe(this.reloading ? -0.5F : -3.0F, 0.0F);
      }
      boolean farAway = distanceSqr > (double) this.attackRadiusSqr;
      boolean shouldMoveTowards = farAway;
      if (shouldMoveTowards) {
         this.mob.getNavigation().moveTo(target, this.reloading ? this.speedModifier * 0.5D : this.speedModifier);
      } else {
         this.mob.getNavigation().stop();
      }
      this.mob.getLookControl().setLookAt(target, 30.0F, 30.0F);
      this.tickGunAttack(target, canSee, distanceSqr);
   }

   // ---------------------------------------------------------------------------------------------
   // Attack half: own aim gate, gun-rate continuous fire, timed magazine reload
   // ---------------------------------------------------------------------------------------------

   private void updateFireRange() {
      Item handItem = this.mob.getMainHandItem().getItem();
      if (handItem == this.fireRangeItem && --this.fireRangeRefresh > 0) {
         return;
      }
      this.fireRangeItem = handItem;
      this.fireRangeRefresh = 40;
      this.fireRangeSqr = this.attackRadiusSqr;
      if (handItem instanceof GunItem gunItem) {
         Gun gun = gunItem.getModifiedGun(this.mob.getMainHandItem());
         if (gun != null) {
            double ideal = Math.max(1.0D, gun.getIdealAttackRange());
            this.fireRangeSqr = Math.max(this.attackRadiusSqr, ideal * ideal);
         }
      }
   }

   private void tickGunAttack(LivingEntity target, boolean canSee, double distanceSqr) {
      if (this.fireCooldown > 0) {
         --this.fireCooldown;
      }

      if (this.reloading) {
         if (!(this.mob.getMainHandItem().getItem() instanceof GunItem)) {
            this.reloading = false;
            this.reloadTicks = 0;
            this.mob.stopUsingItem();
            this.setCrossbowCharging(false);
            return;
         }
         // Using-item ticks drive the vanilla/Goety crossbow charge animation; a short gun
         // getUseDuration() (rate * 4) can auto-release it before our reload timer, so restart it.
         if (!this.mob.isUsingItem()) {
            this.mob.startUsingItem(InteractionHand.MAIN_HAND);
         }
         if (--this.reloadTicks <= 0) {
            this.finishReload();
         }
         return;
      }

      // Goety's bow goal keeps aiming/firing while it can still see the target recently; the
      // crossbow/backaway goals do not gate firing on sight at all. Requiring a fresh LoS every
      // single tick here caused the "one shot then rush to the target's face" bug: a single
      // unseen tick reset the 10-tick aim gate, seeTime fell to 0, the old movement then walked
      // into melee range, and no further shot ever happened. Only range/target validity matters now.
      if (distanceSqr > this.fireRangeSqr) {
         this.aimTicks = 0;
         this.setCrossbowCharging(false);
         return;
      }

      if (GoetyServantGuns.isAiDebugEnabled() && this.mob.tickCount - this.stateLogTick >= 20) {
         this.stateLogTick = this.mob.tickCount;
         GoetyServantGuns.aiLog("state " + this.mob.getType().getDescriptionId() + "#" + this.mob.getId()
            + " target=" + targetLog(target) + " canSee=" + canSee + " seeTime=" + this.seeTime
            + " distSq=" + (int) distanceSqr + " rangeSq=" + (int) this.fireRangeSqr
            + " aim=" + this.aimTicks + " cd=" + this.fireCooldown + " reloading=" + this.reloading
            + " burstLeft=" + this.burstRemaining
            + " ammo=" + GunAmmo.get(this.mob.getMainHandItem()));
      }

      if (this.aimTicks < AIM_TICKS) {
         ++this.aimTicks;
         // Restore the "hold" pose in case a previous target left us mid-reload.
         this.setCrossbowCharging(false);
         return;
      }

      if (this.fireCooldown > 0) {
         return;
      }
      ItemStack stack = this.mob.getMainHandItem();
      if (!(stack.getItem() instanceof GunItem gunItem)) {
         return;
      }
      Gun gun = gunItem.getModifiedGun(stack);
      if (gun == null) {
         return;
      }
      if (!Gun.hasAmmo(stack)) {
         this.startReload(gun);
         return;
      }
      if (this.burstRemaining <= 0) {
         this.burstRemaining = burstSizeFor(stack, gun);
         GoetyServantGuns.aiLog("burstStart " + this.mob.getType().getDescriptionId() + "#" + this.mob.getId()
            + " size=" + this.burstRemaining + " burstGun=" + isBurstGun(gun));
      }
      if (MobGunFire.fire(this.mob, target, stack, GUN_ACCURACY)) {
         int interval = Math.max(1, MobGunFire.fireInterval(stack, gun));
         --this.burstRemaining;
         if (this.burstRemaining <= 0) {
            this.burstRemaining = 0;
            // The burst pause starts only after this last shot's normal fire cooldown has elapsed.
            // Counting both from the shot tick made the pause disappear on slow semi-auto guns.
            interval += burstPauseFor(stack, gun);
         }
         this.fireCooldown = interval;
         GoetyServantGuns.aiLog("shot " + this.mob.getType().getDescriptionId() + "#" + this.mob.getId()
            + " target=" + targetLog(target) + " ammoAfter=" + GunAmmo.get(stack)
            + " cd=" + this.fireCooldown + " mag=" + MobGunFire.magazineSize(stack, gun)
            + " burstLeft=" + this.burstRemaining
            + " burstGun=" + isBurstGun(gun));
      }
   }

   /**
     * Full-auto (and the other repeat-fire modes) fire a short burst instead of holding the trigger
     * forever: 3-8 shots at the gun's own fire interval, then a random 10-20 tick pause (mean 15)
     * counted AFTER the last shot's fire cooldown. Total gap = fireInterval + pause.
    * Guns whose fire mode is BURST / BEAM_BURST keep their authored burstAmount and burstCooldown,
    * with a random 10-20 tick pause added on top of burstCooldown so the rhythm is not identical
    * every burst. Change only the pause; the per-shot interval remains the gun's fireInterval.
    */
   private int burstSizeFor(ItemStack stack, Gun gun) {
      if (isBurstGun(gun)) {
         int configured = gun.getGeneral().getBurstAmount();
         if (configured > 0) {
            return configured;
         }
      }
      return BURST_MIN + this.mob.getRandom().nextInt(BURST_MAX - BURST_MIN + 1);
   }

   private int burstPauseFor(ItemStack stack, Gun gun) {
      if (isBurstGun(gun)) {
         int configured = gun.getGeneral().getBurstCooldown();
         if (configured > 0) {
            // Keep the authored burstCooldown as the base, then add a random 10-20 tick extra pause:
            // BURST guns (e.g. inquisitor 3/15, super_shotgun 2/6) get at least +10 ticks between
            // bursts instead of the old small 0..25% jitter.
            int extra = BURST_EXTRA_MIN
               + this.mob.getRandom().nextInt(BURST_EXTRA_MAX - BURST_EXTRA_MIN + 1);
            return configured + extra;
         }
      }
      return BURST_PAUSE_MIN + this.mob.getRandom().nextInt(BURST_PAUSE_MAX - BURST_PAUSE_MIN + 1);
   }

   private static boolean isBurstGun(Gun gun) {
      return gun != null && gun.getGeneral() != null && gun.getGeneral().getFireMode() != null
         && gun.getGeneral().getFireMode().id().equals(FireMode.BURST.id());
   }

   private void startReload(Gun gun) {
      this.reloading = true;
      this.reloadTicks = Math.max(1, gun.getReloads().getReloadTimer());
      this.aimTicks = 0;
      this.fireCooldown = 0;
      this.setCrossbowCharging(true);
      this.mob.startUsingItem(InteractionHand.MAIN_HAND);
      GoetyServantGuns.aiLog("startReload " + this.mob.getType().getDescriptionId() + "#" + this.mob.getId()
         + " ammo=" + GunAmmo.get(this.mob.getMainHandItem()) + " reloadTicks=" + this.reloadTicks);
      if (this.mob.level() instanceof net.minecraft.server.level.ServerLevel) {
         this.mob.level().playSound(
            null, this.mob.getX(), this.mob.getY(), this.mob.getZ(),
            ModSounds.ITEM_PISTOL_RELOAD.get(), SoundSource.NEUTRAL, 1.0F, 1.0F
         );
      }
   }

   private void finishReload() {
      this.reloading = false;
      this.reloadTicks = 0;
      this.aimTicks = 0;
      this.fireCooldown = 0;
      this.setCrossbowCharging(false);
      this.mob.stopUsingItem();
      ItemStack stack = this.mob.getMainHandItem();
      if (stack.getItem() instanceof GunItem gunItem) {
         Gun gun = gunItem.getModifiedGun(stack);
         if (gun != null) {
            GunAmmo.setOrCreate(stack, Math.max(1, MobGunFire.magazineSize(stack, gun)));
         }
      }
      GoetyServantGuns.aiLog("finishReload " + this.mob.getType().getDescriptionId() + "#" + this.mob.getId()
         + " ammo=" + GunAmmo.get(this.mob.getMainHandItem()));
      if (this.mob.level() instanceof net.minecraft.server.level.ServerLevel) {
         this.mob.level().playSound(
            null, this.mob.getX(), this.mob.getY(), this.mob.getZ(),
            ModSounds.ITEM_PISTOL_COCK.get(), SoundSource.NEUTRAL, 1.0F, 1.0F
         );
      }
   }

   private void setCrossbowCharging(boolean charging) {
      if (this.mob instanceof CrossbowAttackMob crossbow) {
         crossbow.setChargingCrossbow(charging);
      }
   }

   private void resetAttackState() {
      this.aimTicks = 0;
      this.fireCooldown = 0;
      this.burstRemaining = 0;
      this.reloading = false;
      this.reloadTicks = 0;
      this.mob.stopUsingItem();
      this.setCrossbowCharging(false);
   }

   private static String targetLog(LivingEntity target) {
      return target == null ? "null" : target.getType().getDescriptionId() + "#" + target.getId()
         + "(alive=" + target.isAlive() + ")";
   }
}
