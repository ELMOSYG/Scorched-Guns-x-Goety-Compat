package top.ribs.scgunsgoety.mixin;

import com.Polarice3.Goety.client.render.model.PlayerZombieModel;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.world.entity.Mob;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import top.ribs.scgunsgoety.GunPoseSupport;

/** JungleZombieRenderer uses PlayerZombieModel (HumanoidModel); apply the gun aim pose after zombie arms. */
@Mixin(PlayerZombieModel.class)
public abstract class PlayerZombieGunArmPoseMixin {
    @Inject(method = "setupAnim(Lnet/minecraft/world/entity/Mob;FFFFF)V", at = {@At("TAIL")})
    private void scgunsGoety$playerZombieGunArmPose(
        Mob entity, float limbSwing, float limbSwingAmount, float ageInTicks,
        float netHeadYaw, float headPitch, CallbackInfo ci) {
        GunPoseSupport.applyHumanoidGunPose(entity, (HumanoidModel<?>) (Object) this);
    }
}
