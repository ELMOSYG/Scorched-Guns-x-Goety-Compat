package top.ribs.scgunsgoety.mixin;

import java.util.function.Predicate;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import com.Polarice3.Goety.common.entities.ai.IllagerChestGoal;
import com.Polarice3.Goety.common.entities.ai.IllagerPutFoodChestGoal;
import com.Polarice3.Goety.common.entities.ally.illager.VindicatorChefServant;

/**
 * Stops the Vindicator Chef's raw food take/put loop.
 *
 * <p>Goety's IllagerPutFoodChestGoal treats any food stack that is over half a stack (or >24) as
 * excess and puts it back into the chest. VindicatorChefServant.LootUncookedFoodGoal takes
 * cookable / crafting-ingredient food out of that same chest whenever fewer than 24 matching
 * stacks are in the inventory. Raw food (raw meat, potato, etc.) matches both predicates, so the
 * two goals move the same stack back and forth forever, each move re-running the full chest
 * predicate + recipe checks.</p>
 *
 * <p>For a chef only, exclude cookable items and crafting ingredients from PutFood's "excess food"
 * predicate. They stay in the inventory for CookingGoal/CraftingGoal to consume; cooked food and
 * non-ingredient food are still put away as before.</p>
 */
@Mixin(IllagerPutFoodChestGoal.class)
public abstract class ChefPutFoodFilterMixin {
    @Inject(method = "<init>", at = {@At("RETURN")})
    private void scgunsGoety$excludeChefIngredientsFromPutFood(CallbackInfo ci) {
        IllagerChestGoal<?> goal = (IllagerChestGoal<?>) (Object) this;
        if (!(goal.illager instanceof VindicatorChefServant chef)) {
            return;
        }
        Predicate<ItemStack> original = goal.predicate;
        goal.predicate = stack -> {
            if (!original.test(stack)) {
                return false;
            }
            if (chef.level() instanceof ServerLevel level) {
                return !VindicatorChefServant.validCook(stack, level)
                    && !VindicatorChefServant.isCraftingIngredient(stack, level);
            }
            return true;
        };
    }
}
