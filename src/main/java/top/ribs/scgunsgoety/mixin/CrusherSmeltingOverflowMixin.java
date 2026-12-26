package top.ribs.scgunsgoety.mixin;

import java.util.Optional;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import com.Polarice3.Goety.common.entities.ai.MobFurnaceGoal;
import com.Polarice3.Goety.common.entities.ally.illager.CrusherServant;

/**
 * Backports the 1.20.1 2.5.62.x SmeltingGoal full-inventory behavior to 1.21.1.
 *
 * <p>1.21.1 onSmelt smelts and then silently discards the output when the inventory cannot accept
 * it; it also starts smelting even when the output will not fit. 1.20.1 added canSmeltStack
 * (requires room for the result when count > 1) and spawnAtLocation for the final overflow.
 * Together with CrusherStoreSmeltedGoal this prevents items vanishing and lets the Crusher clear
 * smelted output into its chest so raw ore can be taken again.</p>
 */
@Mixin(targets = "com.Polarice3.Goety.common.entities.ally.illager.CrusherServant$SmeltingGoal")
public abstract class CrusherSmeltingOverflowMixin {
    @Unique
    private CrusherServant scgunsGoety$crusher() {
        Mob mob = ((MobFurnaceGoal<?>) (Object) this).mob;
        return (CrusherServant) mob;
    }

    @Unique
    private boolean scgunsGoety$canSmeltStack(ItemStack itemStack, ServerLevel serverLevel) {
        if (!CrusherServant.canBeSmelted(itemStack, serverLevel)) {
            return false;
        }
        if (itemStack.getCount() <= 1) {
            return true;
        }
        return this.scgunsGoety$crusher().getInventory().canAddItem(
            CrusherServant.SmeltingGoal.smelt(itemStack.copyWithCount(1), serverLevel));
    }

    @Inject(method = {"canStartFurnaceUsing"}, at = {@At("HEAD")}, cancellable = true)
    private void scgunsGoety$checkOutputRoomBeforeSmelting(CallbackInfoReturnable<Boolean> cir) {
        CrusherServant mob = this.scgunsGoety$crusher();
        if (mob.level() instanceof ServerLevel serverLevel) {
            cir.setReturnValue(!mob.itemsInInv(stack -> this.scgunsGoety$canSmeltStack(stack, serverLevel)).isEmpty());
        } else {
            cir.setReturnValue(false);
        }
    }

    @Inject(method = {"onSmelt"}, at = {@At("HEAD")}, cancellable = true)
    private void scgunsGoety$dropOverflowInsteadOfVoiding(ServerLevel serverLevel, CallbackInfo ci) {
        CrusherServant mob = this.scgunsGoety$crusher();
        Optional<ItemStack> optional = mob.itemsInInv(
            itemStack -> this.scgunsGoety$canSmeltStack(itemStack, serverLevel)).stream().findFirst();
        if (optional.isPresent()) {
            ItemStack result = CrusherServant.SmeltingGoal.smelt(optional.get().split(1), serverLevel);
            if (mob.getInventory().canAddItem(result)) {
                result = mob.getInventory().addItem(result);
            }
            if (!result.isEmpty()) {
                mob.spawnAtLocation(result);
            }
        }
        ci.cancel();
    }
}
