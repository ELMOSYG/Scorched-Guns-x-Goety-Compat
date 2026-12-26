package top.ribs.scgunsgoety.mixin;

import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import com.Polarice3.Goety.api.entities.ally.IServant;

/**
 * Adds a short minimum interval between failed target scans for Goety servants.
 *
 * <p>18:15 factor: NearestAttackableTargetGoal.canUse 3,640 ms inclusive (includes
 * SummonTargetGoal.canUse 1,412 ms); the target goals already use randomInterval 5/10, but with a
 * large servant team even those scans add up (Level.getEntitiesOfClass is ~0.7 s just under this
 * goal). After a scan that found no target, suppress further canUse scans for 10 ticks (0.5 s).
 * A successful scan starts the goal immediately as before and clears the cooldown.</p>
 */
@Mixin(NearestAttackableTargetGoal.class)
public abstract class ServantTargetGoalThrottleMixin {
    @Unique
    private long scgunsGoety$nextTargetScanTick;
    @Unique
    private boolean scgunsGoety$targetScanServedFromCache;

    @Unique
    private Mob scgunsGoety$mob() {
        return ((TargetGoalMobAccessor) (Object) this).scgunsGoety$targetGoalMob();
    }

    @Inject(method = {"canUse"}, at = {@At("HEAD")}, cancellable = true)
    private void scgunsGoety$useTargetScanCooldown(CallbackInfoReturnable<Boolean> cir) {
        this.scgunsGoety$targetScanServedFromCache = false;
        Mob mob = this.scgunsGoety$mob();
        if (mob instanceof IServant
            && mob.level().getGameTime() < this.scgunsGoety$nextTargetScanTick) {
            this.scgunsGoety$targetScanServedFromCache = true;
            cir.setReturnValue(false);
        }
    }

    @Inject(method = {"canUse"}, at = {@At("RETURN")}, cancellable = true)
    private void scgunsGoety$storeTargetScanResult(CallbackInfoReturnable<Boolean> cir) {
        Mob mob = this.scgunsGoety$mob();
        if (this.scgunsGoety$targetScanServedFromCache || !(mob instanceof IServant)) {
            return;
        }
        if (Boolean.TRUE.equals(cir.getReturnValue())) {
            this.scgunsGoety$nextTargetScanTick = 0L;
        } else {
            this.scgunsGoety$nextTargetScanTick = mob.level().getGameTime() + 10L;
        }
    }
}
