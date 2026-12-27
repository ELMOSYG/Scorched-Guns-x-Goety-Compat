package top.ribs.scgunsgoety.mixin;

import com.Polarice3.Goety.common.entities.ally.illager.AbstractIllagerServant;
import com.Polarice3.Goety.common.entities.ally.illager.MountaineerServant;
import com.Polarice3.Goety.common.entities.ally.illager.VindicatorServant;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import top.ribs.scgunsgoety.GunPoseSupport;

/**
 * Melee illager servants normally return ATTACKING while aggressive, which makes Goety's
 * IllagerServantModel play the melee arm-swing pose even when the servant is holding a gun.
 * While a gun is held, borrow the same CROSSBOW_HOLD / CROSSBOW_CHARGE poses PillagerServant uses
 * for guns; all three models extend IllagerServantModel and already animate those poses.
 *
 * <p>Reload uses startUsingItem on the main hand, so isUsingItem() is true for these non-crossbow
 * mobs during reload; the charge pose follows that flag. Outside combat (no target) the goal stops
 * clearing isAggressive, so the servant returns to its normal idle/crossed or neutral pose.</p>
 */
@Mixin({VindicatorServant.class, MountaineerServant.class})
public abstract class MeleeGunServantArmPoseMixin {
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
