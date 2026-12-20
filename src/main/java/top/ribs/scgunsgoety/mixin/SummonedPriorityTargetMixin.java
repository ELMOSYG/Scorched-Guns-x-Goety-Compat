package top.ribs.scgunsgoety.mixin;

import com.Polarice3.Goety.common.entities.ally.Summoned;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import top.ribs.scgunsgoety.GoetyServantGuns;

/**
 * Owner commands (Goety's priorityTarget: "attack that mob" / clear target) call
 * Summoned#setPriorityTarget, which changes mob#target via overrideSetTarget before priorityTarget is
 * assigned. Our gun-servant target lock normally cancels target changes away from a live target, so
 * mark the duration of setPriorityTarget to let the owner command through. This only affects the
 * synchronous target change inside that method; all AI target churn stays locked.
 */
@Mixin(Summoned.class)
public abstract class SummonedPriorityTargetMixin {
   @Inject(method = "setPriorityTarget", at = @At("HEAD"))
   private void scguns$beginOwnerTargetCommand(LivingEntity target, CallbackInfo ci) {
      GoetyServantGuns.OWNER_TARGET_COMMAND.set(Boolean.TRUE);
   }

   @Inject(method = "setPriorityTarget", at = @At("RETURN"))
   private void scguns$endOwnerTargetCommand(LivingEntity target, CallbackInfo ci) {
      GoetyServantGuns.OWNER_TARGET_COMMAND.remove();
   }
}
