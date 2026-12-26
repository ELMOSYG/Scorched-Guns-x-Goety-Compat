package top.ribs.scgunsgoety;

import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.TagKey;
import net.minecraft.world.Container;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.LevelReader;
import net.neoforged.neoforge.common.Tags;
import com.Polarice3.Goety.common.entities.ai.IllagerStoreChestGoal;
import com.Polarice3.Goety.common.entities.ally.illager.CrusherServant;

/**
 * Backport of 1.20.1 Goety 2.5.62.x StoreSmeltedGoal for the 1.21.1 CrusherServant.
 *
 * <p>1.21.1 Goety has no goal that frees space when a Crusher's inventory is full of smelted
 * ingots/gems/nuggets or excess crafting ingredients (sticks, string, tripwire hooks, planks...).
 * SmeltingGoal then cannot add its outputs (in 1.21.1 onSmelt even silently drops them) and the
 * Crusher stops working because its inventory never has a free slot for raw ore. The 1.20.1 branch
 * added StoreSmeltedGoal specifically for this; port and extend its behavior here: when the
 * inventory has no empty slot, walk to the bound dump/regular chest and deposit:
 * - excess smelted mineral stacks (keep one stack per item type),
 * - excess non-smeltable crafting ingredients (keep one stack per item type),
 * - duplicate bows (keep the first bow),
 * - raw smeltable ores are never deposited (they are for smelting).</p>
 */
public class CrusherStoreSmeltedGoal<T extends CrusherServant> extends IllagerStoreChestGoal<T> {
    private static final int MIN_FREE_SLOTS_FOR_INGREDIENTS = 4;

    public CrusherStoreSmeltedGoal(T illager) {
        super(illager);
        this.predicate = itemStack -> {
            if (!(illager.level() instanceof ServerLevel serverLevel)) {
                return false;
            }
            if (CrusherLootFilters.isExcessBow(itemStack)) {
                return !this.isKeptBow(itemStack);
            }
            if (CrusherLootFilters.isFinishedEquipment(itemStack)) {
                return false;
            }
            if (isSmeltedMineral(itemStack, serverLevel)) {
                return !this.isKeptStack(itemStack);
            }
            if (!CrusherServant.canBeSmelted(itemStack, serverLevel)
                && CrusherServant.isCraftingIngredient(itemStack, serverLevel)) {
                // Unlike smelted minerals, keep one stack of a crafting ingredient even when
                // it is a full stack: depositing the only stack of planks/sticks/tripwire hooks
                // would take crafting materials away from ForgeArmorGoal/ForgeWeaponGoal.
                return !this.isKeptIngredientStack(itemStack);
            }
            return false;
        };
        this.chestPredicate = itemStack -> true;
    }

    @Override
    public boolean canUse() {
        if (emptySlots(this.illager.getInventory()) > 0) {
            return false;
        }
        return super.canUse();
    }

    @Override
    protected boolean isValidTarget(LevelReader worldIn, BlockPos pos) {
        return pos != null && this.getChest(worldIn, pos) != null;
    }

    @Override
    public void chestInteract(Container container) {
        for (ItemStack itemStack : this.illager.itemsInInv(this.predicate)) {
            insert(container, itemStack);
        }
        this.illager.getInventory().setChanged();
        container.setChanged();
    }

    public boolean isKeptStack(ItemStack itemStack) {
        if (itemStack.getCount() >= itemStack.getMaxStackSize()) {
            return false;
        }
        Container inventory = this.illager.getInventory();
        for (int i = 0; i < inventory.getContainerSize(); ++i) {
            ItemStack other = inventory.getItem(i);
            if (other != itemStack && ItemStack.isSameItemSameComponents(other, itemStack)) {
                if (other.getCount() < itemStack.getCount()) {
                    return false;
                }
                if (other.getCount() == itemStack.getCount()
                    && indexOf(inventory, other) < indexOf(inventory, itemStack)) {
                    return false;
                }
            }
        }
        return true;
    }

    private static int indexOf(Container inventory, ItemStack stack) {
        for (int i = 0; i < inventory.getContainerSize(); ++i) {
            if (inventory.getItem(i) == stack) {
                return i;
            }
        }
        return -1;
    }

    private boolean isKeptBow(ItemStack itemStack) {
        Container inventory = this.illager.getInventory();
        int selfIndex = indexOf(inventory, itemStack);
        for (int i = 0; i < inventory.getContainerSize(); ++i) {
            ItemStack other = inventory.getItem(i);
            if (other != itemStack && ItemStack.isSameItemSameComponents(other, itemStack)
                && indexOf(inventory, other) < selfIndex) {
                return true;
            }
        }
        return false;
    }

    /** Keep the largest (earliest on ties) stack of each non-smeltable crafting ingredient. */
    private boolean isKeptIngredientStack(ItemStack itemStack) {
        Container inventory = this.illager.getInventory();
        int selfIndex = indexOf(inventory, itemStack);
        for (int i = 0; i < inventory.getContainerSize(); ++i) {
            ItemStack other = inventory.getItem(i);
            if (other == itemStack || !ItemStack.isSameItemSameComponents(other, itemStack)) {
                continue;
            }
            if (other.getCount() > itemStack.getCount()) {
                return false;
            }
            if (other.getCount() == itemStack.getCount()
                && indexOf(inventory, other) < selfIndex) {
                return false;
            }
        }
        return true;
    }

    public static boolean isSmeltedMineral(ItemStack itemStack, ServerLevel serverLevel) {
        if (itemStack.isEmpty() || CrusherServant.canBeSmelted(itemStack, serverLevel)) {
            return false;
        }
        return itemStack.is(Tags.Items.INGOTS) || itemStack.is(Tags.Items.GEMS)
            || itemStack.is(Tags.Items.NUGGETS);
    }

    public static int emptySlots(Container container) {
        int empty = 0;
        for (int i = 0; i < container.getContainerSize(); ++i) {
            if (container.getItem(i).isEmpty()) {
                ++empty;
            }
        }
        return empty;
    }

    public static int minFreeSlotsForIngredients() {
        return MIN_FREE_SLOTS_FOR_INGREDIENTS;
    }

    private static void insert(Container container, ItemStack itemStack) {
        for (int i = 0; i < container.getContainerSize() && !itemStack.isEmpty(); ++i) {
            ItemStack containerItem = container.getItem(i);
            if (!containerItem.isEmpty() && ItemStack.isSameItemSameComponents(containerItem, itemStack)) {
                int max = Math.min(container.getMaxStackSize(), containerItem.getMaxStackSize());
                int k = Math.min(itemStack.getCount(), max - containerItem.getCount());
                if (k > 0) {
                    containerItem.grow(k);
                    itemStack.shrink(k);
                }
            }
        }
        for (int i = 0; i < container.getContainerSize() && !itemStack.isEmpty(); ++i) {
            if (container.getItem(i).isEmpty() && container.canPlaceItem(i, itemStack)) {
                int k = Math.min(itemStack.getCount(),
                    Math.min(container.getMaxStackSize(), itemStack.getMaxStackSize()));
                container.setItem(i, itemStack.split(k));
            }
        }
    }
}
