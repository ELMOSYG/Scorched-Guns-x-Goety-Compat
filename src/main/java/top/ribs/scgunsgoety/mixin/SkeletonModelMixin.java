package top.ribs.scgunsgoety.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.SkeletonModel;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.HumanoidArm;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import top.ribs.scgunsgoety.GunPoseSupport;

/**
 * Goety's skeleton servants use the vanilla SkeletonModel. Its bow-and-arrow arm pose is selected by
 * {@code itemstack.is(Items.BOW)} in prepareMobModel/setupAnim. Treat our gun the same way while the
 * servant is aggressive, so it uses the existing skeleton bow pose instead of the melee arm swing.
 */
@Mixin(SkeletonModel.class)
public abstract class SkeletonModelMixin {
   @ModifyExpressionValue(
      method = "prepareMobModel",
      at = @At(value = "INVOKE", target = "Lnet/minecraft/world/item/ItemStack;is(Lnet/minecraft/world/item/Item;)Z")
   )
   private boolean scguns$gunAsBowPrepare(boolean original, @Local(argsOnly = true) Mob entity) {
      return original || GunPoseSupport.isGunServantHoldingGun(entity);
   }

   @ModifyExpressionValue(
      method = "setupAnim",
      at = @At(value = "INVOKE", target = "Lnet/minecraft/world/item/ItemStack;is(Lnet/minecraft/world/item/Item;)Z")
   )
   private boolean scguns$gunAsBowAnim(boolean original, @Local(argsOnly = true) Mob entity) {
      return original || GunPoseSupport.isGunServantHoldingGun(entity);
   }

   /**
    * Keep the gun-holding pose while the servant holds a gun, regardless of Mob#isAggressive(). The
    * old version relied on isAggressive(), so any state change that cleared the flag (goal stop /
    * Goety melee goal stop / target change) snapped the arms back to idle. During reload we borrow
    * the crossbow charge animation; otherwise the skeleton always uses its bow-and-arrow pose.
    */
   @Inject(method = "prepareMobModel", at = @At("TAIL"))
   private void scguns$gunPoseAlways(Mob entity, float limbSwing, float limbSwingAmount, float partialTick, CallbackInfo ci) {
      if (!GunPoseSupport.isGunServantHoldingGun(entity)) {
         return;
      }
      // Idle servants should use the normal idle pose; the (previously always-on) hold pose is only
      // for an active gun goal (isAggressive, re-asserted by ServantGunAttackGoal every tick) or an
      // in-progress reload (isUsingItem).
      if (!entity.isAggressive() && !entity.isUsingItem()) {
         return;
      }
      HumanoidModel<?> model = (HumanoidModel<?>) (Object) this;
      HumanoidModel.ArmPose pose = entity.isUsingItem()
         ? HumanoidModel.ArmPose.CROSSBOW_CHARGE
         : HumanoidModel.ArmPose.BOW_AND_ARROW;
      if (entity.getMainArm() == HumanoidArm.RIGHT) {
         model.rightArmPose = pose;
      } else {
         model.leftArmPose = pose;
      }
   }
}
