package top.ribs.scgunsgoety.mixin;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import com.Polarice3.Goety.common.entities.ally.illager.AbstractIllagerServant;

/**
 * Tames Goety's illager servant MakeLove (breeding) goal tick cost.
 *
 * <p>18:15 Spark profile (2,687 ticks): MakeLove.canUse 3,864 ms, tick 3,016 ms,
 * hasVacantBed 2,532 ms, getFreePartner 2,128 ms, canReach 1,500 ms and canContinueToUse 880 ms.
 * canUse runs for every adult servant every tick and scans a 16-block AABB for a partner
 * (getFreePartner: entity scan, sort, per-candidate canBreed + line-of-sight) and then asks the POI
 * manager for a free bed (hasVacantBed) and runs a full PathNavigation.createPath for canReach.
 * tick calls getNavigation().moveTo(partner, 0.5) again every tick, rebuilding the path.</p>
 *
 * <p>Cache the two expensive helpers on the goal instance for 20 ticks (partner) / 10 ticks (bed),
 * and only rebuild the love path every 10 ticks or when the current path is done. This keeps the
 * work/breeding switch and all breeding results, while removing repeated identical scans and
 * path builds. A servant can still fail canUse; it simply retries after the short cache expires.</p>
 */
@Mixin(AbstractIllagerServant.MakeLove.class)
public abstract class IllagerMakeLoveCacheMixin {
    @Shadow
    @Final
    private AbstractIllagerServant illager;

    @Unique
    private boolean scgunsGoety$partnerCacheValid;
    @Unique
    private AbstractIllagerServant scgunsGoety$cachedPartner;
    @Unique
    private long scgunsGoety$partnerCacheUntil;
    @Unique
    private boolean scgunsGoety$partnerServedFromCache;

    @Unique
    private boolean scgunsGoety$bedCacheValid;
    @Unique
    private boolean scgunsGoety$cachedBed;
    @Unique
    private long scgunsGoety$bedCacheUntil;
    @Unique
    private boolean scgunsGoety$bedServedFromCache;

    @Unique
    private long scgunsGoety$nextLovePathTick;

    @Inject(method = {"getFreePartner"}, at = {@At("HEAD")}, cancellable = true)
    private void scgunsGoety$useCachedFreePartner(CallbackInfoReturnable<AbstractIllagerServant> cir) {
        this.scgunsGoety$partnerServedFromCache = false;
        long now = this.illager.level().getGameTime();
        if (this.scgunsGoety$partnerCacheValid && now < this.scgunsGoety$partnerCacheUntil) {
            this.scgunsGoety$partnerServedFromCache = true;
            cir.setReturnValue(this.scgunsGoety$cachedPartner);
        }
    }

    @Inject(method = {"getFreePartner"}, at = {@At("RETURN")}, cancellable = true)
    private void scgunsGoety$storeFreePartner(CallbackInfoReturnable<AbstractIllagerServant> cir) {
        if (this.scgunsGoety$partnerServedFromCache) {
            return;
        }
        this.scgunsGoety$cachedPartner = cir.getReturnValue();
        this.scgunsGoety$partnerCacheUntil = this.illager.level().getGameTime() + 20L;
        this.scgunsGoety$partnerCacheValid = true;
    }

    @Inject(method = {"hasVacantBed"}, at = {@At("HEAD")}, cancellable = true)
    private void scgunsGoety$useCachedVacantBed(CallbackInfoReturnable<Boolean> cir) {
        this.scgunsGoety$bedServedFromCache = false;
        long now = this.illager.level().getGameTime();
        if (this.scgunsGoety$bedCacheValid && now < this.scgunsGoety$bedCacheUntil) {
            this.scgunsGoety$bedServedFromCache = true;
            cir.setReturnValue(this.scgunsGoety$cachedBed);
        }
    }

    @Inject(method = {"hasVacantBed"}, at = {@At("RETURN")}, cancellable = true)
    private void scgunsGoety$storeVacantBed(CallbackInfoReturnable<Boolean> cir) {
        if (this.scgunsGoety$bedServedFromCache) {
            return;
        }
        this.scgunsGoety$cachedBed = cir.getReturnValue();
        this.scgunsGoety$bedCacheUntil = this.illager.level().getGameTime() + 10L;
        this.scgunsGoety$bedCacheValid = true;
    }

    @Redirect(
        method = {"tick"},
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/world/entity/ai/navigation/PathNavigation;moveTo(Lnet/minecraft/world/entity/Entity;D)Z"
        )
    )
    private boolean scgunsGoety$throttleLoveMoveTo(PathNavigation navigation, Entity partner, double speed) {
        long now = this.illager.level().getGameTime();
        if (navigation.isDone() || now >= this.scgunsGoety$nextLovePathTick) {
            this.scgunsGoety$nextLovePathTick = now + 10L;
            return navigation.moveTo(partner, speed);
        }
        return false;
    }
}
