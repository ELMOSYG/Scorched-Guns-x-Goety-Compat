package top.ribs.scgunsgoety.mixin;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import com.Polarice3.Goety.common.entities.ai.IllagerChestGoal;
import com.Polarice3.Goety.common.entities.ally.illager.CrusherServant;
import top.ribs.scgunsgoety.CrusherStoreSmeltedGoal;

/**
 * Backports the 1.20.1 LootOreGoal free-slot guard to 1.21.1.
 *
 * <p>1.21.1 LootOreGoal.chestInteract takes every matching stack whenever canAddItem is true;
 * ingots/gems count as crafting ingredients, so after StoreSmeltedGoal frees one slot the Loot
 * goal would take the smelted minerals straight back out of the chest. 1.20.1 only takes
 * non-smeltable crafting ingredients while at least 4 inventory slots are empty; raw smeltables
 * are always allowed. This guard applies that rule (with 4 reserved slots) and also caps
 * non-smeltable ingredient stacks so sticks/string/tripwire hooks cannot fill the whole inventory.
 * Raw smeltables are always allowed.</p>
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
            // Cap non-smeltable crafting ingredients (finished equipment, sticks, string,
            // tripwire hooks, ...) so they cannot occupy the whole inventory. Unstackable
            // items (bows, weapons, armor) are limited to one; stackable items may be topped
            // up to one full stack, never a second stack.
            int have = inventory.countItem(stack.getItem());
            if (have > 0 && (stack.getMaxStackSize() <= 1 || have >= stack.getMaxStackSize())) {
                return false;
            }
        }
        return true;
    }

    /**
     * 1.20.1 LootOreGoal.canUse calls hasAnythingToTake(serverLevel) before super.canUse().
     * 1.21.1 omitted it, so when chestInteract refuses every item (inventory has fewer than 4
     * free slots or all matching stacks are already at the cap) LootOreGoal.canUse still returns
     * true: the Crusher walks to/stands on the chest forever, repeatedly stopping and restarting
     * at priority 6 and blocking ForgeArmorGoal (7) / ForgeWeaponGoal (8). Apply the same
     * takeability check at the RETURN of canUse.
     */
    @Inject(method = {"canUse"}, at = {@At("RETURN")}, cancellable = true)
    private void scgunsGoety$skipLootWhenNothingTakeable(CallbackInfoReturnable<Boolean> cir) {
        if (!Boolean.TRUE.equals(cir.getReturnValue())) {
            return;
        }
        if (!((Object) this instanceof IllagerChestGoal<?> goal)
            || !(goal.illager.level() instanceof ServerLevel serverLevel)) {
            return;
        }
        if (!this.scgunsGoety$hasAnythingToTake(goal, serverLevel)) {
            cir.setReturnValue(false);
        }
    }

    @Unique
    private boolean scgunsGoety$hasAnythingToTake(IllagerChestGoal<?> goal, ServerLevel serverLevel) {
        if (goal.illager.getChestPos() == null) {
            return false;
        }
        Container container = goal.getChest(serverLevel, goal.illager.getChestPos());
        if (container == null) {
            return false;
        }
        for (ItemStack stack : goal.getItems(container)) {
            if (this.scgunsGoety$wouldTake(goal, stack, serverLevel)) {
                return true;
            }
        }
        return false;
    }

    @Unique
    private boolean scgunsGoety$wouldTake(IllagerChestGoal<?> goal, ItemStack stack,
                                          ServerLevel serverLevel) {
        SimpleContainer inventory = goal.illager.getInventory();
        if (!inventory.canAddItem(stack)) {
            return false;
        }
        if (CrusherServant.canBeSmelted(stack, serverLevel)) {
            return true;
        }
        if (CrusherStoreSmeltedGoal.emptySlots(inventory)
            < CrusherStoreSmeltedGoal.minFreeSlotsForIngredients()) {
            return false;
        }
        int have = inventory.countItem(stack.getItem());
        return have == 0
            || (stack.getMaxStackSize() > 1 && have < stack.getMaxStackSize());
    }
}
