package top.ribs.scgunsgoety.mixin;

import com.Polarice3.Goety.client.render.model.ZombieServantModel;
import com.Polarice3.Goety.common.entities.ally.Summoned;
import net.minecraft.client.model.HumanoidModel;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import top.ribs.scgunsgoety.GunPoseSupport;

/** ZombieServantModel (zombie/husk/frayed servants) re-applies zombie arms after super; fix gun aim pose at TAIL. */
@Mixin(ZombieServantModel.class)
public abstract class ZombieGunServantArmPoseMixin {
    @Inject(method = "setupAnim(Lcom/Polarice3/Goety/common/entities/ally/Summoned;FFFFF)V", at = {@At("TAIL")})
    private void scgunsGoety$zombieGunArmPose(
        Summoned entity, float limbSwing, float limbSwingAmount, float ageInTicks,
        float netHeadYaw, float headPitch, CallbackInfo ci) {
        GunPoseSupport.applyHumanoidGunPose(entity, (HumanoidModel<?>) (Object) this);
    }
}
