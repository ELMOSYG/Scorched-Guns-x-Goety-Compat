package top.ribs.scgunsgoety;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;

/** Shared client-pose test: is this entity one of our gun-armed Goety ranged or melee servants? */
public final class GunPoseSupport {
   private GunPoseSupport() {
   }

   public static boolean isGunServantHoldingGun(Entity entity) {
      if (entity == null || !GoetyServantGuns.isGunServantType(entity)) {
         return false;
      }
      return entity instanceof LivingEntity living && GoetyServantGuns.isSupportedGunFor(living, living.getMainHandItem());
   }
}
