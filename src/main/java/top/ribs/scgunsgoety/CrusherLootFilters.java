package top.ribs.scgunsgoety;

import net.minecraft.tags.ItemTags;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ProjectileWeaponItem;
import net.minecraft.world.item.ShieldItem;
import net.minecraft.world.item.TridentItem;
import net.neoforged.neoforge.common.Tags;
import com.Polarice3.Goety.common.entities.ally.illager.CrusherServant;

/**
 * Loot filters for CrusherServant's LootOreGoal.
 *
 * <p>Spartan Weaponry's heavy crossbow recipes use {@code minecraft:bow} as a crafting ingredient
 * (in addition to ingots/handle/planks/tripwire hook). Consequently
 * CrusherServant.isCraftingIngredient(bow) is true and LootOreGoal treated every bow in the bound
 * chest as a crafting material, filling the Crusher's inventory with bows; with no room left the
 * Crusher could not craft new armor/weapons and no StoreSmeltedGoal cleanup covered bows.
 *
 * <p>Only one stack of any finished equipment type is now taken as a crafting ingredient, and
 * duplicate bows are deposited to the bound chest by CrusherStoreSmeltedGoal when the inventory is
 * full (one bow is kept). This keeps one bow available for a possible heavy-crossbow recipe while
 * preventing bow hoarding from blocking forging.</p>
 */
public final class CrusherLootFilters {
    private CrusherLootFilters() {
    }

    /** Finished armor / weapons / tools / bows, which should not be stockpiled as ingredients. */
    public static boolean isFinishedEquipment(ItemStack stack) {
        if (stack.isEmpty()) {
            return false;
        }
        Item item = stack.getItem();
        return item instanceof ArmorItem
            || item instanceof ProjectileWeaponItem
            || item instanceof TridentItem
            || item instanceof ShieldItem
            || CrusherServant.validWeapon(stack)
            || stack.is(ItemTags.SWORDS)
            || stack.is(ItemTags.PICKAXES)
            || stack.is(ItemTags.SHOVELS)
            || stack.is(ItemTags.HOES)
            || stack.is(Tags.Items.ARMORS);
    }

    /** A bow-like weapon that Crusher does not classify as a valid weapon (e.g. vanilla/modded bows). */
    public static boolean isExcessBow(ItemStack stack) {
        return !stack.isEmpty()
            && stack.getItem() instanceof ProjectileWeaponItem
            && !CrusherServant.validWeapon(stack);
    }
}
