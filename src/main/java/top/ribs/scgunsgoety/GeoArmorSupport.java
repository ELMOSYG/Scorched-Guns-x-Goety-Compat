package top.ribs.scgunsgoety;

import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.Equipable;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import software.bernie.geckolib.animatable.GeoItem;

/**
 * Client-side test: is this a GeckoLib armor item for this slot?
 *
 * <p>Do not require a non-default GeoRenderProvider here: older GeckoLib armor (for example Scorched
 * Guns Extra's GeoArmorSetPartItem) still exposes its GeoArmorRenderer through
 * IClientItemExtensions#getHumanoidArmorModel instead of GeoItem#createGeoRenderer. Those items are
 * GeoItem too and the hierarchical layer mixin has a legacy IClientItemExtensions path for them.</p>
 */
public final class GeoArmorSupport {
   private GeoArmorSupport() {
   }

   public static boolean isGeoArmor(ItemStack stack, EquipmentSlot slot) {
      if (stack.isEmpty()) {
         return false;
      }
      Item item = stack.getItem();
      if (!(item instanceof Equipable equipable) || equipable.getEquipmentSlot() != slot) {
         return false;
      }
      if (!(item instanceof GeoItem)) {
         return false;
      }
      return true;
   }
}
