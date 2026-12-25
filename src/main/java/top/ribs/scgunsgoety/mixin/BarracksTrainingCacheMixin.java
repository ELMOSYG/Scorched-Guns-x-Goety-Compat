package top.ribs.scgunsgoety.mixin;

import java.util.Objects;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import com.Polarice3.Goety.common.blocks.entities.BarracksBlockEntity;

/**
 * Caches BarracksBlockEntity#getTrainedMob, which Goety calls many times per tick while training.
 *
 * <p>Goety 3.2.x implements getTrainedMob by calling {@code EntityType.create(level)} <b>twice</b>
 * just to confirm the training target is a Mob (to support dynamic entity factories). During
 * training the barracks serverTick calls getTrainedMob once at the top, once per training mob in
 * trainMobs, and once more for the POWERED blockstate update: a full team of 8 training mobs
 * therefore constructs 20+ Mob instances every tick. Observable shows the Ominous Pyre at
 * ~3.9 ms/t while a team is training. The answer only depends on {@code entityTrainTo} and the
 * level, so cache it and invalidate when the training target NBT changes.</p>
 */
@Mixin(BarracksBlockEntity.class)
public abstract class BarracksTrainingCacheMixin {
    @Shadow
    public CompoundTag entityTrainTo;

    @Unique
    private CompoundTag scgunsGoety$cachedTrainTo;
    @Unique
    private EntityType<? extends Mob> scgunsGoety$cachedTrainType;
    @Unique
    private Level scgunsGoety$cachedTrainLevel;
    @Unique
    private boolean scgunsGoety$cachedTrainResolved;

    @Inject(method = {"getTrainedMob"}, at = {@At("HEAD")}, cancellable = true)
    private void scgunsGoety$useCachedTrainedMob(Level level, BlockPos pos,
                                                  CallbackInfoReturnable<EntityType<? extends Mob>> cir) {
        if (this.scgunsGoety$cachedTrainResolved
            && this.scgunsGoety$cachedTrainLevel == level
            && Objects.equals(this.scgunsGoety$cachedTrainTo, this.entityTrainTo)) {
            cir.setReturnValue(this.scgunsGoety$cachedTrainType);
        }
    }

    @Inject(method = {"getTrainedMob"}, at = {@At("RETURN")}, cancellable = true)
    private void scgunsGoety$storeCachedTrainedMob(Level level, BlockPos pos,
                                                    CallbackInfoReturnable<EntityType<? extends Mob>> cir) {
        this.scgunsGoety$cachedTrainResolved = true;
        this.scgunsGoety$cachedTrainLevel = level;
        this.scgunsGoety$cachedTrainTo = this.entityTrainTo == null ? null : this.entityTrainTo.copy();
        this.scgunsGoety$cachedTrainType = cir.getReturnValue();
    }
}
