package top.ribs.scgunsgoety;

import net.minecraft.client.model.AnimationUtils;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;

/** Shared client-pose test: is this entity one of our gun-armed Goety ranged or melee servants? */
public final class GunPoseSupport {
   private GunPoseSupport() {
   }

   public static boolean isGunServantHoldingGun(Entity entity) {
      if (entity == null || !GoetyServantGuns.isGunServantType(entity)) {
         return false;
      }
      return entity instanceof LivingEntity living && GoetyServantGuns.isSupportedGunFor(living, living.getMainHandItem());
   }

   /**
    * Humanoid zombie-style models call animateZombieArms after HumanoidModel.setupAnim; re-apply a
    * crossbow gun hold/charge pose after that so zombie gun servants aim their gun instead of
    * flailing both arms. Mirrors the right/left hand from getMainArm(); reload is isUsingItem().
    */
   public static void applyHumanoidGunPose(Mob entity, HumanoidModel<?> model) {
      if (!isGunServantHoldingGun(entity)) {
         return;
      }
      boolean rightHanded = entity.getMainArm() == HumanoidArm.RIGHT;
      if (entity.isUsingItem()) {
         AnimationUtils.animateCrossbowCharge(model.rightArm, model.leftArm, entity, rightHanded);
      } else if (entity.isAggressive()) {
         AnimationUtils.animateCrossbowHold(model.rightArm, model.leftArm, model.head, rightHanded);
      }
   }
}
