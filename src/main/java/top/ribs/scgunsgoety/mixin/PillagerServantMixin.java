package top.ribs.scgunsgoety.mixin;

import com.Polarice3.Goety.common.entities.ally.illager.AbstractIllagerServant;
import com.Polarice3.Goety.common.entities.ally.illager.PillagerServant;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import top.ribs.scgunsgoety.GunPoseSupport;

/**
 * PillagerServant.getArmPose only picks CROSSBOW_HOLD/CHARGE when isMainWeapon() matches a crossbow.
 * With a gun, return the same crossbow poses; our goal sets isChargingCrossbow while reloading.
 */
@Mixin(PillagerServant.class)
public abstract class PillagerServantMixin {
   @Inject(method = "getArmPose", at = @At("HEAD"), cancellable = true)
   private void scguns$gunArmPose(CallbackInfoReturnable<AbstractIllagerServant.IllagerServantArmPose> cir) {
      PillagerServant self = (PillagerServant) (Object) this;
      if (!GunPoseSupport.isGunServantHoldingGun(self)) {
         return;
      }
      if (self.isChargingCrossbow()) {
         cir.setReturnValue(AbstractIllagerServant.IllagerServantArmPose.CROSSBOW_CHARGE);
      } else if (self.isAggressive()) {
         cir.setReturnValue(AbstractIllagerServant.IllagerServantArmPose.CROSSBOW_HOLD);
      } else {
         // Idle: no gun-holding animation. ServantGunAttackGoal re-asserts isAggressive(true) every
         // active tick, so combat state changes no longer drop the pose; stop() clears it when the
         // fight ends.
         cir.setReturnValue(AbstractIllagerServant.IllagerServantArmPose.NEUTRAL);
      }
   }
}
