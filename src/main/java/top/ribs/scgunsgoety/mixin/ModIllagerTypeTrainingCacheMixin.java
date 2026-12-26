package top.ribs.scgunsgoety.mixin;

import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import com.Polarice3.Goety.common.entities.ally.illager.train.ModIllagerType;

/**
 * Caches the two expensive ModIllagerType calls still left under Ominous Pyre training after 1.1.2:
 * getIllager -> RitualChecker.checkBlocks (multiblock pattern scan) and mobCanTrainTo (per-trainee
 * eligibility, which calls getIllager for research checks). Both are pure for a short window.
 *
 * <p>18:15 Spark profile: 2,687 ticks, trainingRequirements reaches ModIllagerType.getIllager for
 * 3,248 ms and mobCanTrainTo for 2,920 ms while 8 servants are training. Short 20-tick caches per
 * enum constant remove the repeated identical multiblock scans while keeping training responsive
 * (a broken structure or changed trainee is noticed within 1 s).</p>
 */
@Mixin(ModIllagerType.class)
public abstract class ModIllagerTypeTrainingCacheMixin {
    @Unique
    private boolean scgunsGoety$illagerCacheValid;
    @Unique
    private Level scgunsGoety$illagerCacheLevel;
    @Unique
    private BlockPos scgunsGoety$illagerCachePos;
    @Unique
    private int scgunsGoety$illagerCacheRange;
    @Unique
    private long scgunsGoety$illagerCacheUntil;
    @Unique
    private EntityType<? extends Mob> scgunsGoety$illagerCacheValue;
    @Unique
    private boolean scgunsGoety$illagerServedFromCache;

    @Unique
    private Map<UUID, Boolean> scgunsGoety$eligibilityValues;
    @Unique
    private Map<UUID, Long> scgunsGoety$eligibilityExpiry;
    @Unique
    private boolean scgunsGoety$eligibilityServedFromCache;

    @Inject(method = {"getIllager"}, at = {@At("HEAD")}, cancellable = true)
    private void scgunsGoety$useCachedIllager(Level level, BlockPos pos, int range,
                                               CallbackInfoReturnable<EntityType<? extends Mob>> cir) {
        this.scgunsGoety$illagerServedFromCache = false;
        if (this.scgunsGoety$illagerCacheValid
            && level.getGameTime() < this.scgunsGoety$illagerCacheUntil
            && this.scgunsGoety$illagerCacheLevel == level
            && this.scgunsGoety$illagerCacheRange == range
            && Objects.equals(this.scgunsGoety$illagerCachePos, pos)) {
            this.scgunsGoety$illagerServedFromCache = true;
            cir.setReturnValue(this.scgunsGoety$illagerCacheValue);
        }
    }

    @Inject(method = {"getIllager"}, at = {@At("RETURN")}, cancellable = true)
    private void scgunsGoety$storeIllager(Level level, BlockPos pos, int range,
                                           CallbackInfoReturnable<EntityType<? extends Mob>> cir) {
        if (this.scgunsGoety$illagerServedFromCache) {
            return;
        }
        this.scgunsGoety$illagerCacheValue = cir.getReturnValue();
        this.scgunsGoety$illagerCacheLevel = level;
        this.scgunsGoety$illagerCachePos = pos == null ? null : pos.immutable();
        this.scgunsGoety$illagerCacheRange = range;
        this.scgunsGoety$illagerCacheUntil = level.getGameTime() + 20L;
        this.scgunsGoety$illagerCacheValid = true;
    }

    @Inject(method = {"mobCanTrainTo"}, at = {@At("HEAD")}, cancellable = true)
    private void scgunsGoety$useCachedMobCanTrainTo(Mob mob, Level level, BlockPos pos, int range,
                                                    CallbackInfoReturnable<Boolean> cir) {
        this.scgunsGoety$eligibilityServedFromCache = false;
        if (mob == null) {
            return;
        }
        UUID id = mob.getUUID();
        if (this.scgunsGoety$eligibilityValues == null || this.scgunsGoety$eligibilityExpiry == null) {
            this.scgunsGoety$eligibilityValues = new HashMap<>();
            this.scgunsGoety$eligibilityExpiry = new HashMap<>();
        }
        Long until = this.scgunsGoety$eligibilityExpiry.get(id);
        Boolean value = this.scgunsGoety$eligibilityValues.get(id);
        if (value != null && until != null && level.getGameTime() < until) {
            this.scgunsGoety$eligibilityServedFromCache = true;
            cir.setReturnValue(value);
        }
    }

    @Inject(method = {"mobCanTrainTo"}, at = {@At("RETURN")}, cancellable = true)
    private void scgunsGoety$storeMobCanTrainTo(Mob mob, Level level, BlockPos pos, int range,
                                                CallbackInfoReturnable<Boolean> cir) {
        if (this.scgunsGoety$eligibilityServedFromCache || mob == null) {
            return;
        }
        if (this.scgunsGoety$eligibilityValues == null || this.scgunsGoety$eligibilityExpiry == null) {
            this.scgunsGoety$eligibilityValues = new HashMap<>();
            this.scgunsGoety$eligibilityExpiry = new HashMap<>();
        }
        if (this.scgunsGoety$eligibilityValues.size() >= 128) {
            this.scgunsGoety$eligibilityValues.clear();
            this.scgunsGoety$eligibilityExpiry.clear();
        }
        UUID id = mob.getUUID();
        this.scgunsGoety$eligibilityValues.put(id, cir.getReturnValue());
        this.scgunsGoety$eligibilityExpiry.put(id, level.getGameTime() + 20L);
    }
}
