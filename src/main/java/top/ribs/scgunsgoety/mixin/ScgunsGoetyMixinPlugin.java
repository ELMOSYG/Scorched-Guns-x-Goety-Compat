package top.ribs.scgunsgoety.mixin;

import java.util.List;
import java.util.Set;

import net.neoforged.fml.loading.LoadingModList;
import org.objectweb.asm.tree.ClassNode;
import org.spongepowered.asm.mixin.extensibility.IMixinConfigPlugin;
import org.spongepowered.asm.mixin.extensibility.IMixinInfo;

/**
 * Optional-mod mixins must not be applied when their target mod is absent. Goety is optional for
 * everything else; the Better Combat empty-attributes dual-wield fix is gated on Better Combat.
 */
public class ScgunsGoetyMixinPlugin implements IMixinConfigPlugin {
   private boolean goetyLoaded;
   private boolean geckolibLoaded;
   private boolean betterCombatLoaded;

   @Override
   public void onLoad(String mixinPackage) {
      this.goetyLoaded = LoadingModList.get().getModFileById("goety") != null;
      this.geckolibLoaded = LoadingModList.get().getModFileById("geckolib") != null;
      this.betterCombatLoaded = LoadingModList.get().getModFileById("bettercombat") != null;
   }

   @Override
   public String getRefMapperConfig() {
      return null;
   }

   @Override
   public boolean shouldApplyMixin(String targetClassName, String mixinClassName) {
      if (mixinClassName.endsWith(".BetterCombatEmptyWeaponDualWieldMixin")) {
         return this.betterCombatLoaded;
      }
      if (mixinClassName.endsWith(".GoetyTwoHandedOffhandVisibilityMixin")) {
         return this.goetyLoaded && this.betterCombatLoaded;
      }
      if (!this.goetyLoaded) {
         return false;
      }
      if (mixinClassName.endsWith(".HierarchicalArmorLayerMixin")) {
         return this.geckolibLoaded;
      }
      return true;
   }

   @Override
   public void acceptTargets(Set<String> myTargets, Set<String> otherTargets) {
   }

   @Override
   public List<String> getMixins() {
      return null;
   }

   @Override
   public void preApply(String targetClassName, ClassNode targetClass, String mixinClassName, IMixinInfo mixinInfo) {
   }

   @Override
   public void postApply(String targetClassName, ClassNode targetClass, String mixinClassName, IMixinInfo mixinInfo) {
   }
}
