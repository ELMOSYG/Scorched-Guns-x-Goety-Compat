package top.ribs.scgunsgoety.mixin;

import java.util.List;
import java.util.Set;

import net.neoforged.fml.loading.LoadingModList;
import org.objectweb.asm.tree.ClassNode;
import org.spongepowered.asm.mixin.extensibility.IMixinConfigPlugin;
import org.spongepowered.asm.mixin.extensibility.IMixinInfo;

/** Goety-targeting client mixins must not be applied when Goety is absent (it is an optional dependency). */
public class ScgunsGoetyMixinPlugin implements IMixinConfigPlugin {
   private boolean goetyLoaded;
   private boolean geckolibLoaded;

   @Override
   public void onLoad(String mixinPackage) {
      this.goetyLoaded = LoadingModList.get().getModFileById("goety") != null;
      this.geckolibLoaded = LoadingModList.get().getModFileById("geckolib") != null;
   }

   @Override
   public String getRefMapperConfig() {
      return null;
   }

   @Override
   public boolean shouldApplyMixin(String targetClassName, String mixinClassName) {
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
