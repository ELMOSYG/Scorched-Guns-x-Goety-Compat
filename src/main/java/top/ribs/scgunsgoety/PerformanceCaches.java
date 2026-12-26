package top.ribs.scgunsgoety;

import java.util.HashMap;
import java.util.Map;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;

/**
 * Short-lived caches shared by the Goety performance mixins.
 *
 * <p>CrusherServant.isCraftingIngredient / canBeSmelted are pure recipe lookups, but Goety calls
 * them for every chest stack from LootOreGoal.canUse on every tick (18:15 Spark profile: 8.4 s /
 * 2,687 ticks). Cache the result per ServerLevel and item stack for 600 ticks (30 s). Recipes and
 * item components do not change during that window; a datapack reload is picked up after expiry.</p>
 */
public final class PerformanceCaches {
    private static final long RECIPE_CACHE_TTL_TICKS = 600L;
    private static final int RECIPE_CACHE_MAX_ENTRIES = 4096;
    private static final Map<ServerLevel, RecipeCache> RECIPE_CACHES = new java.util.WeakHashMap<>();

    private PerformanceCaches() {
    }

    /** Returns null on a cache miss, otherwise the cached result of isCraftingIngredient. */
    public static Boolean getCraftingIngredient(ItemStack stack, ServerLevel level) {
        return getRecipeResult(stack, level, false);
    }

    public static void putCraftingIngredient(ItemStack stack, ServerLevel level, boolean value) {
        putRecipeResult(stack, level, false, value);
    }

    /** Returns null on a cache miss, otherwise the cached result of canBeSmelted. */
    public static Boolean getCanBeSmelted(ItemStack stack, ServerLevel level) {
        return getRecipeResult(stack, level, true);
    }

    public static void putCanBeSmelted(ItemStack stack, ServerLevel level, boolean value) {
        putRecipeResult(stack, level, true, value);
    }

    private static Boolean getRecipeResult(ItemStack stack, ServerLevel level, boolean smelt) {
        if (stack == null || stack.isEmpty() || level == null) {
            return null;
        }
        RecipeCache cache = recipeCache(level);
        return (smelt ? cache.smelting : cache.crafting).get(new StackKey(stack));
    }

    private static void putRecipeResult(ItemStack stack, ServerLevel level, boolean smelt, boolean value) {
        if (stack == null || stack.isEmpty() || level == null) {
            return;
        }
        RecipeCache cache = recipeCache(level);
        Map<StackKey, Boolean> map = smelt ? cache.smelting : cache.crafting;
        if (map.size() >= RECIPE_CACHE_MAX_ENTRIES) {
            map.clear();
        }
        map.putIfAbsent(new StackKey(stack), value);
    }

    private static RecipeCache recipeCache(ServerLevel level) {
        long now = level.getGameTime();
        RecipeCache cache = RECIPE_CACHES.get(level);
        if (cache == null || now >= cache.expiresAt) {
            cache = new RecipeCache(now + RECIPE_CACHE_TTL_TICKS);
            RECIPE_CACHES.put(level, cache);
        }
        return cache;
    }

    private static final class RecipeCache {
        final long expiresAt;
        final Map<StackKey, Boolean> crafting = new HashMap<>();
        final Map<StackKey, Boolean> smelting = new HashMap<>();

        RecipeCache(long expiresAt) {
            this.expiresAt = expiresAt;
        }
    }

    private static final class StackKey {
        final ItemStack stack;
        final int hash;

        StackKey(ItemStack stack) {
            this.stack = stack.copyWithCount(1);
            this.hash = ItemStack.hashItemAndComponents(this.stack);
        }

        @Override
        public int hashCode() {
            return this.hash;
        }

        @Override
        public boolean equals(Object obj) {
            return obj instanceof StackKey other
                && ItemStack.isSameItemSameComponents(this.stack, other.stack);
        }
    }
}
