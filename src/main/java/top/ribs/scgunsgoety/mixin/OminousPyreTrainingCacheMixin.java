package top.ribs.scgunsgoety.mixin;

import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.function.Predicate;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import com.Polarice3.Goety.common.blocks.entities.BarracksBlockEntity;
import com.Polarice3.Goety.common.blocks.entities.OminousPyreBlockEntity;

/**
 * Caches the expensive Ominous Pyre training-requirements predicate.
 *
 * <p>After the getTrainedMob cache in 1.1.1, the remaining Ominous Pyre tick cost (Observable
 * ~1.5 ms/t with 8 trainees) is in the per-tick trainingMobs.removeIf eligibility check:
 * BarracksBlockEntity.serverTick calls checkEligibility for every training mob every tick,
 * which builds OminousPyreBlockEntity.trainingRequirements each time. That calls
 * IllagerType.getIllagerFromType -> ModIllagerType.getIllager -> RitualChecker.checkBlocks
 * (multiblock pattern scan, ~0.6 ms/t), and then ITrainIllager.mobCanTrainTo for every mob
 * (~0.6 ms/t more).</p>
 *
 * <p>Cache the predicate and its per-mob boolean results for 20 ticks (1 s); training takes
 * 1200 s, so this is imperceptible. The cache invalidates immediately when entityTrainTo,
 * level or pos changes, and expires so breaking a ritual block / changing mob state still
 * stops training within a second.</p>
 */
@Mixin(OminousPyreBlockEntity.class)
public abstract class OminousPyreTrainingCacheMixin {
    @Unique
    private Predicate<Mob> scgunsGoety$cachedTrainingPredicate;
    @Unique
    private long scgunsGoety$trainingCacheExpiresAt;
    @Unique
    private Level scgunsGoety$trainingCacheLevel;
    @Unique
    private BlockPos scgunsGoety$trainingCachePos;
    @Unique
    private CompoundTag scgunsGoety$trainingCacheTrainTo;
    @Unique
    private boolean scgunsGoety$servedTrainingPredicateFromCache;
    @Unique
    private Map<UUID, Boolean> scgunsGoety$trainingEligibilityCache;

    @Inject(method = {"trainingRequirements"}, at = {@At("HEAD")}, cancellable = true)
    private void scgunsGoety$useCachedTrainingPredicate(Level level, BlockPos pos,
                                                        CallbackInfoReturnable<Predicate<Mob>> cir) {
        this.scgunsGoety$servedTrainingPredicateFromCache = false;
        if (this.scgunsGoety$cachedTrainingPredicate != null
            && level.getGameTime() < this.scgunsGoety$trainingCacheExpiresAt
            && this.scgunsGoety$trainingCacheLevel == level
            && Objects.equals(this.scgunsGoety$trainingCachePos, pos)
            && Objects.equals(this.scgunsGoety$trainingCacheTrainTo, this.scgunsGoety$currentTrainTo())) {
            this.scgunsGoety$servedTrainingPredicateFromCache = true;
            cir.setReturnValue(this.scgunsGoety$cachedTrainingPredicate);
        }
    }

    @Inject(method = {"trainingRequirements"}, at = {@At("RETURN")}, cancellable = true)
    private void scgunsGoety$storeTrainingPredicate(Level level, BlockPos pos,
                                                    CallbackInfoReturnable<Predicate<Mob>> cir) {
        if (this.scgunsGoety$servedTrainingPredicateFromCache) {
            return;
        }
        Predicate<Mob> original = cir.getReturnValue();
        if (original == null) {
            return;
        }
        long expiresAt = level.getGameTime() + 20L;
        Map<UUID, Boolean> memo = new HashMap<>();
        Predicate<Mob> memoized = mob -> {
            if (mob == null) {
                return original.test(null);
            }
            UUID id = mob.getUUID();
            long now = level.getGameTime();
            if (now >= expiresAt) {
                memo.clear();
            }
            Boolean cached = memo.get(id);
            if (cached != null) {
                return cached;
            }
            boolean result = original.test(mob);
            memo.put(id, result);
            return result;
        };
        this.scgunsGoety$cachedTrainingPredicate = memoized;
        this.scgunsGoety$trainingCacheExpiresAt = expiresAt;
        this.scgunsGoety$trainingCacheLevel = level;
        this.scgunsGoety$trainingCachePos = pos;
        CompoundTag trainTo = this.scgunsGoety$currentTrainTo();
        this.scgunsGoety$trainingCacheTrainTo = trainTo == null ? null : trainTo.copy();
        this.scgunsGoety$trainingEligibilityCache = memo;
    }

    @Unique
    private CompoundTag scgunsGoety$currentTrainTo() {
        return ((BarracksBlockEntity) (Object) this).getEntityTrainTo();
    }
}
