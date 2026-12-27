package top.ribs.scgunsgoety.mixin;

import com.Polarice3.Goety.client.render.model.VillagerServantModel;
import com.Polarice3.Goety.common.entities.neutral.Owned;
import net.minecraft.client.model.HumanoidModel;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import top.ribs.scgunsgoety.GunPoseSupport;

/** ZombieVindicatorRenderer uses VillagerServantModel (a HumanoidModel); apply the gun aim pose after its arm setup. */
@Mixin(VillagerServantModel.class)
public abstract class ZombieVindicatorGunArmPoseMixin {
    @Inject(method = "setupAnim(Lcom/Polarice3/Goety/common/entities/neutral/Owned;FFFFF)V", at = {@At("TAIL")})
    private void scgunsGoety$zombieVindicatorGunArmPose(
        Owned entity, float limbSwing, float limbSwingAmount, float ageInTicks,
        float netHeadYaw, float headPitch, CallbackInfo ci) {
        GunPoseSupport.applyHumanoidGunPose(entity, (HumanoidModel<?>) (Object) this);
    }
}
