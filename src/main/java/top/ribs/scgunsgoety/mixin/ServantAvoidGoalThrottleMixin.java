package top.ribs.scgunsgoety.mixin;

import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.goal.AvoidEntityGoal;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import com.Polarice3.Goety.api.entities.ally.IServant;

/**
 * Throttles AvoidEntityGoal scans for Goety servants (e.g. skeleton servants' wolf avoidance).
 *
 * <p>18:15 profile: AvoidEntityGoal.canUse 2,248 ms inclusive. Vanilla AvoidEntityGoal scans
 * getEntitiesOfClass every tick; unlike target goals it has no randomInterval. Cache a "no avoid
 * entity found" result for 10 ticks (0.5 s) for IServant mobs.</p>
 */
@Mixin(AvoidEntityGoal.class)
public abstract class ServantAvoidGoalThrottleMixin {
    @Shadow
    @Final
    protected PathfinderMob mob;

    @Unique
    private long scgunsGoety$nextAvoidScanTick;
    @Unique
    private boolean scgunsGoety$avoidScanServedFromCache;

    @Inject(method = {"canUse"}, at = {@At("HEAD")}, cancellable = true)
    private void scgunsGoety$useAvoidScanCooldown(CallbackInfoReturnable<Boolean> cir) {
        this.scgunsGoety$avoidScanServedFromCache = false;
        if (this.mob instanceof IServant
            && this.mob.level().getGameTime() < this.scgunsGoety$nextAvoidScanTick) {
            this.scgunsGoety$avoidScanServedFromCache = true;
            cir.setReturnValue(false);
        }
    }

    @Inject(method = {"canUse"}, at = {@At("RETURN")}, cancellable = true)
    private void scgunsGoety$storeAvoidScanResult(CallbackInfoReturnable<Boolean> cir) {
        if (this.scgunsGoety$avoidScanServedFromCache || !(this.mob instanceof IServant)) {
            return;
        }
        if (Boolean.TRUE.equals(cir.getReturnValue())) {
            this.scgunsGoety$nextAvoidScanTick = 0L;
        } else {
            this.scgunsGoety$nextAvoidScanTick = this.mob.level().getGameTime() + 10L;
        }
    }
}
