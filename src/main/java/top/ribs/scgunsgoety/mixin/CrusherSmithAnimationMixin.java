package top.ribs.scgunsgoety.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;
import com.Polarice3.Goety.common.entities.ally.illager.CrusherServant;

/**
 * Keeps Goety's CrusherServant SMITH animation alive on the client.
 *
 * <p>Goety 3.2.4 CrusherServant.tick() has a client-side cleanup block:
 * {@code if (isAlive() && getCurrentAnimation() != getAnimationState(ATTACK)) setAnimationState(IDLE);}
 * It was written for combat SMASH, but it also resets the SMITH state that ForgeArmorGoal /
 * ForgeWeaponGoal / saddle / putty goals start via playWorkAnimation(). The synced state reaches
 * the client, onSyncedDataUpdated starts smithAnimationState, and on the very next client tick the
 * cleanup block overwrites it with IDLE and stops SMITH. The armor-forging (and other smithing)
 * animation therefore never renders.</p>
 *
 * <p>Treat SMITH as a state that must not be reset to IDLE here; all other transitions (including
 * ATTACK/SMASH and IDLE) keep their original Goety behavior.</p>
 */
@Mixin(CrusherServant.class)
public abstract class CrusherSmithAnimationMixin {
    @Redirect(
        method = {"tick"},
        at = @At(
            value = "INVOKE",
            target = "Lcom/Polarice3/Goety/common/entities/ally/illager/CrusherServant;getCurrentAnimation()I"
        )
    )
    private int scgunsGoety$keepSmithAnimation(CrusherServant self) {
        int current = self.getCurrentAnimation();
        if (current == self.getAnimationState(CrusherServant.SMITH)) {
            // Make the original "current != ATTACK" check false so SMITH is not reset to IDLE.
            return self.getAnimationState(CrusherServant.ATTACK);
        }
        return current;
    }
}
