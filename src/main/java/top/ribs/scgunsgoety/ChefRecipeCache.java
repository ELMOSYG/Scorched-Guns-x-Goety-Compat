package top.ribs.scgunsgoety;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Container;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingRecipe;

/**
 * Short-lived caches for VindicatorChefServant's repeated recipe/container queries.
 *
 * <p>Chef's LootUncookedFoodGoal / chest predicates test every chest and inventory stack with
 * validCook || isCraftingIngredient, and CraftingGoal.findCraftableStack calls canCraft /
 * craftIngredientCount -> findSatisfiableRecipe for every inventory stack every tick. Those
 * recipe scans can be very expensive with a large modpack recipe list. Results are pure for a
 * given item stack + container content, so cache them for 600 ticks (30 s) behind a container
 * content signature; container changes (taking/putting/crafting) immediately get a new key.</p>
 */
public final class ChefRecipeCache {
    private static final long CACHE_TTL_TICKS = 600L;
    private static final int MAX_ENTRIES = 4096;
    private static final Map<ServerLevel, LevelCache> CACHES = new java.util.WeakHashMap<>();

    private ChefRecipeCache() {
    }

    public static Boolean getValidCook(ItemStack stack, ServerLevel level) {
        if (stack == null || stack.isEmpty() || level == null) {
            return null;
        }
        return levelCache(level).validCook.get(new PerformanceCaches.StackKey(stack));
    }

    public static void putValidCook(ItemStack stack, ServerLevel level, boolean value) {
        if (stack == null || stack.isEmpty() || level == null) {
            return;
        }
        Map<PerformanceCaches.StackKey, Boolean> map = levelCache(level).validCook;
        if (map.size() >= MAX_ENTRIES) {
            map.clear();
        }
        map.putIfAbsent(new PerformanceCaches.StackKey(stack), value);
    }

    /** Returns null on a cache miss; the returned stack is safe for the caller to mutate. */
    public static ItemStack getCanCook(ItemStack stack, ServerLevel level) {
        if (stack == null || stack.isEmpty() || level == null) {
            return null;
        }
        ItemStack cached = levelCache(level).canCook.get(new PerformanceCaches.StackKey(stack));
        if (cached == null) {
            return null;
        }
        return cached.isEmpty() ? ItemStack.EMPTY : cached.copy();
    }

    public static void putCanCook(ItemStack stack, ServerLevel level, ItemStack value) {
        if (stack == null || stack.isEmpty() || level == null || value == null) {
            return;
        }
        Map<PerformanceCaches.StackKey, ItemStack> map = levelCache(level).canCook;
        if (map.size() >= MAX_ENTRIES) {
            map.clear();
        }
        map.putIfAbsent(new PerformanceCaches.StackKey(stack), value.isEmpty() ? ItemStack.EMPTY : value.copy());
    }

    public static Boolean getCraftingIngredient(ItemStack stack, ServerLevel level) {
        if (stack == null || stack.isEmpty() || level == null) {
            return null;
        }
        return levelCache(level).craftingIngredient.get(new PerformanceCaches.StackKey(stack));
    }

    public static void putCraftingIngredient(ItemStack stack, ServerLevel level, boolean value) {
        if (stack == null || stack.isEmpty() || level == null) {
            return;
        }
        Map<PerformanceCaches.StackKey, Boolean> map = levelCache(level).craftingIngredient;
        if (map.size() >= MAX_ENTRIES) {
            map.clear();
        }
        map.putIfAbsent(new PerformanceCaches.StackKey(stack), value);
    }

    /** Returns null on a cache miss; an Optional.empty() means "no satisfiable recipe". */
    public static Optional<CraftingRecipe> getSatisfiableRecipe(ItemStack target, ServerLevel level,
                                                                Container container) {
        if (target == null || target.isEmpty() || level == null || container == null) {
            return null;
        }
        MatchKey key = new MatchKey(target, container);
        return levelCache(level).matches.get(key);
    }

    public static void putSatisfiableRecipe(ItemStack target, ServerLevel level, Container container,
                                            CraftingRecipe recipe) {
        if (target == null || target.isEmpty() || level == null || container == null) {
            return;
        }
        Map<MatchKey, Optional<CraftingRecipe>> map = levelCache(level).matches;
        if (map.size() >= MAX_ENTRIES) {
            map.clear();
        }
        map.putIfAbsent(new MatchKey(target, container), Optional.ofNullable(recipe));
    }

    private static LevelCache levelCache(ServerLevel level) {
        long now = level.getGameTime();
        LevelCache cache = CACHES.get(level);
        if (cache == null || now >= cache.expiresAt) {
            cache = new LevelCache(now + CACHE_TTL_TICKS);
            CACHES.put(level, cache);
        }
        return cache;
    }

    private static final class LevelCache {
        final long expiresAt;
        final Map<PerformanceCaches.StackKey, Boolean> validCook = new HashMap<>();
        final Map<PerformanceCaches.StackKey, ItemStack> canCook = new HashMap<>();
        final Map<PerformanceCaches.StackKey, Boolean> craftingIngredient = new HashMap<>();
        final Map<MatchKey, Optional<CraftingRecipe>> matches = new HashMap<>();

        LevelCache(long expiresAt) {
            this.expiresAt = expiresAt;
        }
    }

    private static final class MatchKey {
        final PerformanceCaches.StackKey stack;
        final long containerSignature;
        final int containerSize;
        final int hash;

        MatchKey(ItemStack target, Container container) {
            this.stack = new PerformanceCaches.StackKey(target);
            this.containerSize = container.getContainerSize();
            long signature = 1125899906842597L;
            signature = 31L * signature + this.containerSize;
            for (int i = 0; i < this.containerSize; i++) {
                ItemStack slot = container.getItem(i);
                signature = 31L * signature + ItemStack.hashItemAndComponents(slot);
                signature = 31L * signature + slot.getCount();
            }
            this.containerSignature = signature;
            int h = Long.hashCode(signature);
            h = 31 * h + this.containerSize;
            h = 31 * h + this.stack.hashCode();
            this.hash = h;
        }

        @Override
        public int hashCode() {
            return this.hash;
        }

        @Override
        public boolean equals(Object obj) {
            if (!(obj instanceof MatchKey other)) {
                return false;
            }
            return this.containerSignature == other.containerSignature
                && this.containerSize == other.containerSize
                && this.stack.equals(other.stack);
        }
    }
}
