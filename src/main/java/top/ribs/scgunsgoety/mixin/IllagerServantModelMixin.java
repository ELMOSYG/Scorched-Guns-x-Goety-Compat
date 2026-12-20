package top.ribs.scgunsgoety.mixin;

import com.Polarice3.Goety.client.render.model.IllagerServantModel;
import com.Polarice3.Goety.common.entities.ally.illager.PillagerServant;
import net.minecraft.client.model.AnimationUtils;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import top.ribs.scgunsgoety.GunPoseSupport;

/**
 * Goety's IllagerServantModel always applies its CROSSBOW_HOLD / CROSSBOW_CHARGE arm animation with
 * rightHanded=true, even for a left-handed servant (Mob#finalizeSpawn gives every mob a 5% chance of
 * setLeftHanded(true)). A left-handed PillagerServant therefore draws its main-hand gun on the LEFT
 * arm, while Goety poses the RIGHT arm as the aiming arm -> the gun looks like it is held sideways.
 *
 * <p>Vanilla HumanoidModel mirrors its crossbow poses for leftArmPose; Goety's custom model does not.
 * After the original setupAnim has posed the arms right-handed, re-apply the same Goety crossbow
 * pose with rightHanded=false for our left-handed gun servants. Right-handed servants, idle poses,
 * and non-gun items are untouched.</p>
 */
@Mixin(IllagerServantModel.class)
public abstract class IllagerServantModelMixin {
   @Shadow
   @Final
   public ModelPart RightArm;

   @Shadow
   @Final
   public ModelPart LeftArm;

   @Shadow
   @Final
   public ModelPart head;

   @Inject(method = "setupAnim", at = @At("TAIL"))
   private void scguns$leftHandedGunPose(
      LivingEntity entity,
      float limbSwing,
      float limbSwingAmount,
      float ageInTicks,
      float netHeadYaw,
      float headPitch,
      CallbackInfo ci
   ) {
      if (entity.getMainArm() != HumanoidArm.LEFT || !GunPoseSupport.isGunServantHoldingGun(entity)) {
         return;
      }
      boolean charging = entity.isUsingItem()
         || (entity instanceof PillagerServant pillager && pillager.isChargingCrossbow());
      if (charging) {
         // Goety's original call used the right-handed orientation; false mirrors it for the left hand.
         AnimationUtils.animateCrossbowCharge(this.RightArm, this.LeftArm, entity, false);
      } else if (entity instanceof Mob mob && mob.isAggressive()) {
         AnimationUtils.animateCrossbowHold(this.RightArm, this.LeftArm, this.head, false);
      }
   }
}
