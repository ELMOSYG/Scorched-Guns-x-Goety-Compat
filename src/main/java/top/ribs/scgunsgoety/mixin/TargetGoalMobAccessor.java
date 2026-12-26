package top.ribs.scgunsgoety.mixin;

import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.goal.target.TargetGoal;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/**
 * TargetGoal declares {@code protected final Mob mob}; NearestAttackableTargetGoal inherits it.
 * Mixin's @Shadow only resolves fields declared directly in the target class, so expose the
 * inherited field through an accessor on TargetGoal itself.
 */
@Mixin(TargetGoal.class)
public interface TargetGoalMobAccessor {
    @Accessor("mob")
    Mob scgunsGoety$targetGoalMob();
}
