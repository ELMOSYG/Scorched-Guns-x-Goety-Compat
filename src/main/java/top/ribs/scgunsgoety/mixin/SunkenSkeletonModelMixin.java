package top.ribs.scgunsgoety.mixin;

import com.Polarice3.Goety.client.render.model.SunkenSkeletonModel;
import com.Polarice3.Goety.common.entities.neutral.Owned;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import top.ribs.scgunsgoety.GunPoseSupport;

/**
 * SunkenSkeletonModel selects BOW_AND_ARROW / CROSSBOW_HOLD / CROSSBOW_CHARGE from the main-hand
 * item type. Make a gun look like a crossbow to this model, so the existing crossbow hold/charge
 * pose (and its no-melee-swing branch in setupAnim) is used. Charging is the synced
 * isChargingCrossbow flag that our goal sets while reloading.
 */
@Mixin(SunkenSkeletonModel.class)
public abstract class SunkenSkeletonModelMixin {
   @ModifyExpressionValue(
      method = {"prepareMobModel", "setupAnim"},
      at = @At(value = "INVOKE", target = "Lnet/minecraft/world/item/ItemStack;getItem()Lnet/minecraft/world/item/Item;")
   )
   private Item scguns$gunAsCrossbow(Item original, @Local(argsOnly = true) Owned entity) {
      return GunPoseSupport.isGunServantHoldingGun(entity) ? Items.CROSSBOW : original;
   }

   /**
    * The Goety model only enters CROSSBOW_HOLD/CHARGE while isAggressive() is true. Keep the
    * crossbow gun-holding pose for as long as a gun is held; otherwise any state change that clears
    * the aggressive flag (goal/melee-goal stop, target change, etc.) snaps the arms to idle.
    */
   @Inject(method = "prepareMobModel", at = @At("TAIL"))
   private void scguns$gunPoseAlways(Owned entity, float limbSwing, float limbSwingAmount, float partialTick, CallbackInfo ci) {
      if (!GunPoseSupport.isGunServantHoldingGun(entity)) {
         return;
      }
      // Only while fighting/reloading; an idle servant must keep Goety's normal idle pose.
      if (!entity.isAggressive() && !entity.isUsingItem()) {
         return;
      }
      HumanoidModel<?> model = (HumanoidModel<?>) (Object) this;
      HumanoidModel.ArmPose pose = entity.isUsingItem()
         ? HumanoidModel.ArmPose.CROSSBOW_CHARGE
         : HumanoidModel.ArmPose.CROSSBOW_HOLD;
      if (entity.getMainArm() == HumanoidArm.RIGHT) {
         model.rightArmPose = pose;
      } else {
         model.leftArmPose = pose;
      }
   }
}
