package uncraft;

import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.EnchantmentTags;
import net.minecraft.util.context.ContextMap;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.BundleContents;
import net.minecraft.world.item.component.ItemContainerContents;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.display.RecipeDisplay;
import net.minecraft.world.item.crafting.display.ShapedCraftingRecipeDisplay;
import net.minecraft.world.item.crafting.display.ShapelessCraftingRecipeDisplay;
import net.minecraft.world.item.crafting.display.SlotDisplay;
import net.minecraft.world.item.crafting.display.SlotDisplayContext;

/** What one uncraft gives: how many inputs it takes, 9 result stacks and the enchantment cost for experience. */
public record Uncrafting(int cost, ItemStack[] result, int enchantmentCost) {

    public static Uncrafting find(ServerLevel level, ItemStack input) {
        if (input.isEmpty() || input.isDamaged()) return null;
        // never destroy things stored inside shulker boxes or bundles
        if (!input.getOrDefault(DataComponents.CONTAINER, ItemContainerContents.EMPTY).equals(ItemContainerContents.EMPTY)) return null;
        if (!input.getOrDefault(DataComponents.BUNDLE_CONTENTS, BundleContents.EMPTY).equals(BundleContents.EMPTY)) return null;

        ContextMap context = SlotDisplayContext.fromLevel(level);
        List<RecipeHolder<?>> recipes = level.recipeAccess().getRecipes().stream()
                .filter(holder -> holder.value().getType() == RecipeType.CRAFTING)
                // keep only recipes for this item, so that only those few get sorted
                .filter(holder -> makes(holder, input, context))
                .sorted(Comparator.comparingInt((RecipeHolder<?> holder) -> priority(holder, input))
                        .thenComparing(holder -> holder.id().identifier().toString()))
                .toList();

        for (RecipeHolder<?> holder : recipes) {
            for (RecipeDisplay display : holder.value().display()) {
                SlotDisplay resultDisplay;
                List<SlotDisplay> ingredients;
                int width = 3;
                if (display instanceof ShapedCraftingRecipeDisplay shaped) {
                    resultDisplay = shaped.result();
                    ingredients = shaped.ingredients();
                    width = shaped.width();
                } else if (display instanceof ShapelessCraftingRecipeDisplay shapeless) {
                    resultDisplay = shapeless.result();
                    ingredients = shapeless.ingredients();
                } else {
                    continue;
                }

                ItemStack result = resultDisplay.resolveForFirstStack(context);
                if (result.isEmpty() || !result.is(input.getItem()) || input.getCount() < result.getCount()) continue;

                ItemStack[] grid = new ItemStack[9];
                Arrays.fill(grid, ItemStack.EMPTY);
                for (int i = 0; i < ingredients.size(); i++) {
                    ItemStack ingredient = ingredients.get(i).resolveForFirstStack(context);
                    // the empty bucket or bottle was already given back when crafting, so this part is lost
                    if (ingredient.is(Items.MILK_BUCKET) || ingredient.is(Items.HONEY_BOTTLE)) continue;
                    int slot = i / width * 3 + i % width;
                    if (!ingredient.isEmpty()) grid[slot] = ingredient.copyWithCount(1);
                }
                // nothing left to give back: try another recipe
                if (Arrays.stream(grid).allMatch(ItemStack::isEmpty)) continue;

                int enchantmentCost = 0;
                for (var entry : input.getEnchantments().entrySet()) {
                    if (!entry.getKey().is(EnchantmentTags.CURSE)) {
                        enchantmentCost += entry.getKey().value().getMinCost(entry.getIntValue());
                    }
                }
                return new Uncrafting(result.getCount(), grid, enchantmentCost);
            }
        }
        return null;
    }

    private static boolean makes(RecipeHolder<?> holder, ItemStack input, ContextMap context) {
        for (RecipeDisplay display : holder.value().display()) {
            SlotDisplay result = null;
            if (display instanceof ShapedCraftingRecipeDisplay shaped) result = shaped.result();
            else if (display instanceof ShapelessCraftingRecipeDisplay shapeless) result = shapeless.result();
            if (result != null && result.resolveForFirstStack(context).is(input.getItem())) return true;
        }
        return false;
    }

    // original recipe first, then other vanilla ones (dyeing last), then Let Me Craft, then everything else
    private static int priority(RecipeHolder<?> holder, ItemStack input) {
        Identifier id = holder.id().identifier();
        if (id.getNamespace().equals("minecraft")) {
            if (id.getPath().equals(BuiltInRegistries.ITEM.getKey(input.getItem()).getPath())) return 0;
            return id.getPath().startsWith("dye_") ? 2 : 1;
        }
        return id.getNamespace().equals("uncraftables") ? 3 : 4;
    }
}
