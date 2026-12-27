package top.ribs.scgunsgoety.mixin;

import com.Polarice3.Goety.common.entities.ally.illager.AbstractIllagerServant;
import com.Polarice3.Goety.common.entities.ally.illager.VindicatorChefServant;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import top.ribs.scgunsgoety.GunPoseSupport;

/** VindicatorChefServant overrides getArmPose, so it needs its own copy of the melee-gun pose mixin. */
@Mixin(VindicatorChefServant.class)
public abstract class VindicatorChefGunArmPoseMixin {
    @Inject(method = {"getArmPose"}, at = {@At("HEAD")}, cancellable = true)
    private void scgunsGoety$meleeGunArmPose(
        CallbackInfoReturnable<AbstractIllagerServant.IllagerServantArmPose> cir) {
        AbstractIllagerServant self = (AbstractIllagerServant) (Object) this;
        if (!GunPoseSupport.isGunServantHoldingGun(self)) {
            return;
        }
        if (self.isUsingItem()) {
            cir.setReturnValue(AbstractIllagerServant.IllagerServantArmPose.CROSSBOW_CHARGE);
        } else if (self.isAggressive()) {
            cir.setReturnValue(AbstractIllagerServant.IllagerServantArmPose.CROSSBOW_HOLD);
        } else {
            cir.setReturnValue(AbstractIllagerServant.IllagerServantArmPose.NEUTRAL);
        }
    }
}
