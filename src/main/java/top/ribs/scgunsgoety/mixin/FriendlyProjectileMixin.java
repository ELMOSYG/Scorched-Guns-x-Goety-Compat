package top.ribs.scgunsgoety.mixin;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import top.ribs.scguns.entity.projectile.ProjectileEntity;
import top.ribs.scguns.util.math.ExtendedEntityRayTraceResult;
import top.ribs.scgunsgoety.GoetyServantGuns;

/**
 * Make Scorched Guns projectiles fired by our gun servants pass through the owner and friendly
 * (same-owner) pets/servants instead of colliding for 0 damage and disappearing.
 *
 * <p>getHitResult is the common per-entity ray/clip used by findEntityOnPath and
 * findEntitiesOnPath, so returning null here stops the round from even selecting a friendly target
 * (ordinary bullets and piercing rounds both keep flying). onHit is a safety net for any projectile
 * subclass that builds its own entity hit: an ExtendedEntityRayTraceResult for a friendly target is
 * ignored before any damage, effects, shield handling or removal runs.</p>
 */
@Mixin(ProjectileEntity.class)
public abstract class FriendlyProjectileMixin {
   @Inject(method = "getHitResult", at = @At("HEAD"), cancellable = true)
   private void scguns$skipFriendlyTarget(Entity entity, Vec3 startVec, Vec3 endVec, CallbackInfoReturnable<ProjectileEntity.EntityResult> cir) {
      ProjectileEntity self = (ProjectileEntity) (Object) this;
      if (GoetyServantGuns.isFriendlyProjectileTarget(self.getShooter(), entity)) {
         cir.setReturnValue(null);
      }
   }

   @Inject(method = "onHit", at = @At("HEAD"), cancellable = true)
   private void scguns$skipFriendlyImpact(HitResult result, Vec3 startVec, Vec3 endVec, CallbackInfo ci) {
      if (result instanceof ExtendedEntityRayTraceResult entityHit) {
         ProjectileEntity self = (ProjectileEntity) (Object) this;
         if (GoetyServantGuns.isFriendlyProjectileTarget(self.getShooter(), entityHit.getEntity())) {
            ci.cancel();
         }
      }
   }
}
