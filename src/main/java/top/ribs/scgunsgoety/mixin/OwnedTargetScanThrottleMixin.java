package top.ribs.scgunsgoety.mixin;

import java.util.List;
import java.util.function.Predicate;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;
import com.Polarice3.Goety.api.entities.IOwned;
import com.Polarice3.Goety.api.entities.ally.IServant;

/**
 * Throttles IOwned.targetingTick's all-nearby-Mobs defence scan for Servants.
 *
 * <p>18:15 Spark profile: IOwned.targetingTick 3,796 ms / 2,687 ticks inclusive, including
 * 1,620 ms in Level.getEntitiesOfClass plus 272 ms in isAllyWith. targetingTick already skips odd
 * ticks via (tickCount + id) % 2, but every remaining tick it queries ALL Mob entities within
 * FOLLOW_RANGE for each servant to look for (a) allies being attacked and (b) owned mobs targeting
 * the owner. With a servant team this is one of the largest recurring entity-query sources.</p>
 *
 * <p>Keep the cheap target invalidation / owner-target copy in targetingTick untouched, but only
 * run the entity query once every 10 ticks (0.5 s) for IServant mobs. Ally-defence reaction is
 * delayed by at most 0.5 s; scanning cost drops ~10x.</p>
 */
@Mixin(IOwned.class)
public interface OwnedTargetScanThrottleMixin {
    @Redirect(
        method = {"targetingTick"},
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/world/level/Level;getEntitiesOfClass(Ljava/lang/Class;Lnet/minecraft/world/phys/AABB;Ljava/util/function/Predicate;)Ljava/util/List;"
        )
    )
    @SuppressWarnings({"unchecked", "rawtypes"})
    private List<Entity> scgunsGoety$throttleTargetingScan(Level level, Class type, AABB box,
                                                            Predicate predicate) {
        if (!level.isClientSide && this instanceof IServant && this instanceof Mob mob) {
            if ((mob.tickCount + mob.getId()) % 10 != 0) {
                return List.of();
            }
        }
        return level.getEntitiesOfClass(type, box, predicate);
    }
}
