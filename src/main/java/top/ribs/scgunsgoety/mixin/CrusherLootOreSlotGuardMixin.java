package top.ribs.scgunsgoety.mixin;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;
import com.Polarice3.Goety.common.entities.ai.IllagerChestGoal;
import com.Polarice3.Goety.common.entities.ally.illager.CrusherServant;
import top.ribs.scgunsgoety.CrusherLootFilters;
import top.ribs.scgunsgoety.CrusherStoreSmeltedGoal;

/**
 * Backports the 1.20.1 LootOreGoal free-slot guard to 1.21.1.
 *
 * <p>1.21.1 LootOreGoal.chestInteract takes every matching stack whenever canAddItem is true;
 * ingots/gems count as crafting ingredients, so after StoreSmeltedGoal frees one slot the Loot
 * goal would take the smelted minerals straight back out of the chest. 1.20.1 only takes
 * non-smeltable crafting ingredients while at least 4 inventory slots are empty; raw smeltables
 * are always allowed. This guard applies that rule in chestInteract.</p>
 */
@Mixin(targets = "com.Polarice3.Goety.common.entities.ally.illager.CrusherServant$LootOreGoal")
public abstract class CrusherLootOreSlotGuardMixin {
    @Redirect(
        method = {"chestInteract"},
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/world/SimpleContainer;canAddItem(Lnet/minecraft/world/item/ItemStack;)Z"
        )
    )
    private boolean scgunsGoety$respectIngredientFreeSlots(SimpleContainer inventory, ItemStack stack) {
        if (!inventory.canAddItem(stack)) {
            return false;
        }
        if ((Object) this instanceof IllagerChestGoal<?> goal
            && goal.illager.level() instanceof ServerLevel serverLevel
            && !CrusherServant.canBeSmelted(stack, serverLevel)) {
            if (CrusherStoreSmeltedGoal.emptySlots(inventory)
                < CrusherStoreSmeltedGoal.minFreeSlotsForIngredients()) {
                return false;
            }
            // Finished equipment (bows for heavy crossbow recipes, etc.) is not stockpiled:
            // at most one existing stack of that exact item type is allowed.
            if (CrusherLootFilters.isFinishedEquipment(stack)
                && inventory.countItem(stack.getItem()) > 0) {
                return false;
            }
        }
        return true;
    }
}
