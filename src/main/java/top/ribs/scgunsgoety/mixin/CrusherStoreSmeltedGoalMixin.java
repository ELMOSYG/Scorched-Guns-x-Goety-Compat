package top.ribs.scgunsgoety.mixin;

import net.minecraft.world.entity.ai.goal.GoalSelector;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import com.Polarice3.Goety.common.entities.ally.illager.CrusherServant;
import top.ribs.scgunsgoety.CrusherStoreSmeltedGoal;

/**
 * Registers the 1.20.1 StoreSmeltedGoal backport on the 1.21.1 CrusherServant's goal selector,
 * at the same priority (5) where 1.20.1 Goety registers it.
 */
@Mixin(CrusherServant.class)
public abstract class CrusherStoreSmeltedGoalMixin {
    @Inject(method = {"chestGoal"}, at = {@At("TAIL")})
    private void scgunsGoety$addStoreSmeltedGoal(CallbackInfo ci) {
        GoalSelector selector = ((MobGoalSelectorAccessor) (Object) this).scgunsGoety$goalSelector();
        selector.addGoal(5, new CrusherStoreSmeltedGoal<>((CrusherServant) (Object) this));
    }
}
