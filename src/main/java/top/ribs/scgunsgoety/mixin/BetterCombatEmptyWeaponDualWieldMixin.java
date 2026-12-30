package top.ribs.scgunsgoety.mixin;

import net.bettercombat.api.WeaponAttributes;
import net.bettercombat.logic.PlayerAttackHelper;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Better Combat's isDualWielding() accepts any non-null WeaponAttributes, even when its attacks
 * array is null. Goety staves are removed from Better Combat attacks with the
 * bettercombat_goety_staves_blacklist datapack override { "attributes": {} }; that leaves them in
 * Better Combat's registry as a non-two-handed offhand "weapon" with no attacks. While holding a
 * Better Combat main-hand weapon this made shouldAttackWithOffHand() alternate every other swing
 * to the offhand staff; getCurrentAttack() then returned null because the staff has no attacks,
 * producing the reported attack pause.
 *
 * <p>Treat attributes with no attacks as not dual-wieldable. This keeps the datapack override
 * (staves are still not attacked by Better Combat) and avoids the tempting two_handed=true
 * workaround: Better Combat hides any offhand item whose attributes are two_handed from
 * Player.getItemBySlot, which would make Goety stop seeing the staff in the offhand and break
 * offhand staff casting.</p>
 */
@Mixin(PlayerAttackHelper.class)
public abstract class BetterCombatEmptyWeaponDualWieldMixin {
    @Inject(
        method = "isDualWielding(Lnet/bettercombat/api/WeaponAttributes;Lnet/bettercombat/api/WeaponAttributes;)Z",
        at = @At("HEAD"),
        cancellable = true
    )
    private static void scgunsGoety$ignoreWeaponsWithoutAttacks(
        WeaponAttributes mainHand, WeaponAttributes offHand,
        CallbackInfoReturnable<Boolean> cir) {
        boolean mainNoAttacks = mainHand != null
            && (mainHand.attacks() == null || mainHand.attacks().length == 0);
        boolean offNoAttacks = offHand != null
            && (offHand.attacks() == null || offHand.attacks().length == 0);
        if (mainNoAttacks || offNoAttacks) {
            cir.setReturnValue(false);
        }
    }
}
