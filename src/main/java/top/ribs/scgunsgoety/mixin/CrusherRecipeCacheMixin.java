package top.ribs.scgunsgoety.mixin;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import com.Polarice3.Goety.common.entities.ally.illager.CrusherServant;
import top.ribs.scgunsgoety.PerformanceCaches;

/**
 * Caches CrusherServant's static recipe checks used by LootOreGoal.canUse -> isChestRaidable.
 *
 * <p>The 18:15 Spark profile shows CrusherServant$LootOreGoal.canUse at 8,480 ms / 2,687 ticks
 * (8,476 ms in isChestRaidable), with isCraftingIngredient 7,572 ms and canBeSmelted 896 ms.
 * Goety re-runs both pure recipe scans for every item stack in nearby chests on every tick.
 * Cache the pure result per ServerLevel + component-aware item key for 30 s.</p>
 */
@Mixin(CrusherServant.class)
public abstract class CrusherRecipeCacheMixin {
    @Inject(
        method = {"isCraftingIngredient(Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/server/level/ServerLevel;)Z"},
        at = {@At("HEAD")},
        cancellable = true
    )
    private static void scgunsGoety$useCachedCraftingIngredient(ItemStack stack, ServerLevel level,
                                                                 CallbackInfoReturnable<Boolean> cir) {
        Boolean cached = PerformanceCaches.getCraftingIngredient(stack, level);
        if (cached != null) {
            cir.setReturnValue(cached);
        }
    }

    @Inject(
        method = {"isCraftingIngredient(Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/server/level/ServerLevel;)Z"},
        at = {@At("RETURN")},
        cancellable = true
    )
    private static void scgunsGoety$storeCraftingIngredient(ItemStack stack, ServerLevel level,
                                                             CallbackInfoReturnable<Boolean> cir) {
        PerformanceCaches.putCraftingIngredient(stack, level, cir.getReturnValue());
    }

    @Inject(
        method = {"canBeSmelted(Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/server/level/ServerLevel;)Z"},
        at = {@At("HEAD")},
        cancellable = true
    )
    private static void scgunsGoety$useCachedCanBeSmelted(ItemStack stack, ServerLevel level,
                                                           CallbackInfoReturnable<Boolean> cir) {
        Boolean cached = PerformanceCaches.getCanBeSmelted(stack, level);
        if (cached != null) {
            cir.setReturnValue(cached);
        }
    }

    @Inject(
        method = {"canBeSmelted(Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/server/level/ServerLevel;)Z"},
        at = {@At("RETURN")},
        cancellable = true
    )
    private static void scgunsGoety$storeCanBeSmelted(ItemStack stack, ServerLevel level,
                                                       CallbackInfoReturnable<Boolean> cir) {
        PerformanceCaches.putCanBeSmelted(stack, level, cir.getReturnValue());
    }
}
