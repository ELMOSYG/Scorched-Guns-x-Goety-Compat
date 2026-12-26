package top.ribs.scgunsgoety.mixin;

import java.util.Optional;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Container;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingRecipe;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import com.Polarice3.Goety.common.entities.ally.illager.VindicatorChefServant;
import top.ribs.scgunsgoety.ChefRecipeCache;

/**
 * Caches VindicatorChefServant recipe/container checks used by the food take/put cycle.
 *
 * <p>LootUncookedFoodGoal's chest predicate calls validCook || isCraftingIngredient for every
 * chest stack and again for inventory stacks on every tick; CraftingGoal.findCraftableStack calls
 * canCraft/craftIngredientCount -> findSatisfiableRecipe (recipe list + container matching) for
 * every inventory stack on every canUse/canContinueToUse check. All four are pure for a given
 * item stack + container contents. Cache them with a container content signature so taking or
 * putting items invalidates the relevant entry immediately.</p>
 */
@Mixin(VindicatorChefServant.class)
public abstract class ChefRecipeCacheMixin {
    @Inject(
        method = {"canCook(Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/server/level/ServerLevel;)Lnet/minecraft/world/item/ItemStack;"},
        at = {@At("HEAD")},
        cancellable = true
    )
    private static void scgunsGoety$useCachedCanCook(ItemStack stack, ServerLevel level,
                                                      CallbackInfoReturnable<ItemStack> cir) {
        ItemStack cached = ChefRecipeCache.getCanCook(stack, level);
        if (cached != null) {
            cir.setReturnValue(cached);
        }
    }

    @Inject(
        method = {"canCook(Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/server/level/ServerLevel;)Lnet/minecraft/world/item/ItemStack;"},
        at = {@At("RETURN")},
        cancellable = true
    )
    private static void scgunsGoety$storeCanCook(ItemStack stack, ServerLevel level,
                                                  CallbackInfoReturnable<ItemStack> cir) {
        ChefRecipeCache.putCanCook(stack, level, cir.getReturnValue());
    }

    @Inject(
        method = {"validCook(Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/server/level/ServerLevel;)Z"},
        at = {@At("HEAD")},
        cancellable = true
    )
    private static void scgunsGoety$useCachedValidCook(ItemStack stack, ServerLevel level,
                                                        CallbackInfoReturnable<Boolean> cir) {
        Boolean cached = ChefRecipeCache.getValidCook(stack, level);
        if (cached != null) {
            cir.setReturnValue(cached);
        }
    }

    @Inject(
        method = {"validCook(Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/server/level/ServerLevel;)Z"},
        at = {@At("RETURN")},
        cancellable = true
    )
    private static void scgunsGoety$storeValidCook(ItemStack stack, ServerLevel level,
                                                    CallbackInfoReturnable<Boolean> cir) {
        ChefRecipeCache.putValidCook(stack, level, cir.getReturnValue());
    }

    @Inject(
        method = {"isCraftingIngredient(Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/server/level/ServerLevel;)Z"},
        at = {@At("HEAD")},
        cancellable = true
    )
    private static void scgunsGoety$useCachedChefCraftingIngredient(ItemStack stack, ServerLevel level,
                                                                     CallbackInfoReturnable<Boolean> cir) {
        Boolean cached = ChefRecipeCache.getCraftingIngredient(stack, level);
        if (cached != null) {
            cir.setReturnValue(cached);
        }
    }

    @Inject(
        method = {"isCraftingIngredient(Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/server/level/ServerLevel;)Z"},
        at = {@At("RETURN")},
        cancellable = true
    )
    private static void scgunsGoety$storeChefCraftingIngredient(ItemStack stack, ServerLevel level,
                                                                 CallbackInfoReturnable<Boolean> cir) {
        ChefRecipeCache.putCraftingIngredient(stack, level, cir.getReturnValue());
    }

    @Inject(
        method = {"findSatisfiableRecipe(Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/world/Container;)Lnet/minecraft/world/item/crafting/CraftingRecipe;"},
        at = {@At("HEAD")},
        cancellable = true
    )
    private static void scgunsGoety$useCachedSatisfiableRecipe(ItemStack target, ServerLevel level,
                                                                 Container container,
                                                                 CallbackInfoReturnable<CraftingRecipe> cir) {
        Optional<CraftingRecipe> cached = ChefRecipeCache.getSatisfiableRecipe(target, level, container);
        if (cached != null) {
            cir.setReturnValue(cached.orElse(null));
        }
    }

    @Inject(
        method = {"findSatisfiableRecipe(Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/world/Container;)Lnet/minecraft/world/item/crafting/CraftingRecipe;"},
        at = {@At("RETURN")},
        cancellable = true
    )
    private static void scgunsGoety$storeSatisfiableRecipe(ItemStack target, ServerLevel level,
                                                             Container container,
                                                             CallbackInfoReturnable<CraftingRecipe> cir) {
        ChefRecipeCache.putSatisfiableRecipe(target, level, container, cir.getReturnValue());
    }
}
