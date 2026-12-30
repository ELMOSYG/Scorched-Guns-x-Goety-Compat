package top.ribs.scgunsgoety.mixin;

import com.Polarice3.Goety.common.items.equipment.BladeOfEnderItem;
import com.Polarice3.Goety.common.items.equipment.DarkScytheItem;
import com.Polarice3.Goety.common.items.equipment.HammerItem;
import net.bettercombat.api.WeaponAttributes;
import net.bettercombat.logic.WeaponRegistry;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Better Combat's PlayerEntityMixin.getItemBySlot hides the offhand item as EMPTY while the main
 * hand holds a two_handed weapon. Goety's ItemEvents.PlayerTick checks player.getOffhandItem()
 * (which goes through getItemBySlot) to decide whether the Two Handed Scythe / Two Handed Hammer
 * +25% attack speed modifier applies, and also checks for an offhand Dark Staff proficiency buff.
 * With a Better Combat two_handed Goety hammer/scythe the hidden offhand makes
 * getOffhandItem().isEmpty() always true: the offhand-empty attack speed bonus is applied even
 * when something is in the offhand, and offhand staff checks never see the staff.
 *
 * <p>Restore the real offhand stack from getOffhandItem() for a player whose main hand is a Goety
 * two-handed weapon. Only Goety items with Better Combat two_handed attributes are affected
 * (Goety's hammers, scythes and blade of ender); Better Combat still treats the main hand as
 * two_handed, so its dual-wield/offhand attack logic stays off. This mixin sits on the
 * getOffhandItem() virtual method (not getItemBySlot) so there is no callback-order race with
 * Better Combat's own mixin.</p>
 */
@Mixin(LivingEntity.class)
public abstract class GoetyTwoHandedOffhandVisibilityMixin {
    @Inject(method = "getOffhandItem()Lnet/minecraft/world/item/ItemStack;", at = @At("HEAD"), cancellable = true)
    private void scgunsGoety$restoreGoetyTwoHandedOffhand(CallbackInfoReturnable<ItemStack> cir) {
        if (!((Object) this instanceof Player player)) {
            return;
        }
        ItemStack mainHand = player.getInventory().getSelected();
        if (!(mainHand.getItem() instanceof HammerItem)
            && !(mainHand.getItem() instanceof DarkScytheItem)
            && !(mainHand.getItem() instanceof BladeOfEnderItem)) {
            return;
        }
        WeaponAttributes attributes = WeaponRegistry.getAttributes(mainHand);
        if (attributes == null || !attributes.isTwoHanded()) {
            return;
        }
        cir.setReturnValue(player.getInventory().offhand.get(0));
        cir.cancel();
    }
}
