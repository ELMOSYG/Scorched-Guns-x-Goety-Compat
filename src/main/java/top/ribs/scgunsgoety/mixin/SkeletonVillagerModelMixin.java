package top.ribs.scgunsgoety.mixin;

import com.Polarice3.Goety.client.render.model.SkeletonVillagerModel;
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

/** SkeletonPillagerServant's SkeletonVillagerModel: same gun-as-crossbow pose treatment as Sunken. */
@Mixin(SkeletonVillagerModel.class)
public abstract class SkeletonVillagerModelMixin {
   @ModifyExpressionValue(
      method = {"prepareMobModel", "setupAnim"},
      at = @At(value = "INVOKE", target = "Lnet/minecraft/world/item/ItemStack;getItem()Lnet/minecraft/world/item/Item;")
   )
   private Item scguns$gunAsCrossbow(Item original, @Local(argsOnly = true) Owned entity) {
      return GunPoseSupport.isGunServantHoldingGun(entity) ? Items.CROSSBOW : original;
   }

   /** Same persistent gun-holding crossbow pose as SunkenSkeletonModel. */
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
