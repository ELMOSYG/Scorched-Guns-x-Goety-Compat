package top.ribs.scgunsgoety;

import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.ModList;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;

/**
 * Tiny compatibility addon between Scorched Guns (scguns) and Goety.
 *
 * <p>Scorched Guns already exposes the {@code scguns:bullet_resistance} attribute (a damage multiplier,
 * default 1.0, on every living entity). This addon gives player-owned Goety servants an attribute
 * modifier on that attribute so elite gun mobs cannot burst boss-tier summons down instantly.</p>
 */
@Mod(ScgunsGoetyCompat.MOD_ID)
public final class ScgunsGoetyCompat {
   public static final String MOD_ID = "scguns_goety_compat";

   public ScgunsGoetyCompat(IEventBus modEventBus, ModContainer modContainer) {
      modContainer.registerConfig(ModConfig.Type.COMMON, Config.SPEC);
      // GoetyServantGuns references Goety classes, so only touch it when Goety is installed.
      if (ModList.get().isLoaded("goety")) {
         GoetyServantGuns.register();
      }
   }
}
