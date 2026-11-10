package org.betterx.betterend.recipe.builders;

import org.betterx.betterend.BetterEnd;

import com.google.gson.JsonObject;
import net.minecraft.core.NonNullList;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.inventory.CraftingContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.PotionItem;
import net.minecraft.world.item.alchemy.PotionUtils;
import net.minecraft.world.item.alchemy.Potions;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.ShapelessRecipe;
import net.minecraftforge.registries.RegisterEvent;

public final class WaterBottleRecipe extends ShapelessRecipe {
    public static final ResourceLocation ID = BetterEnd.makeID("water_bottle_shapeless");
    private static final RecipeSerializer<ShapelessRecipe> SERIALIZER = new ShapelessRecipe.Serializer() {
        @Override
        public ShapelessRecipe fromJson(ResourceLocation id, JsonObject json) {
            return new WaterBottleRecipe(super.fromJson(id, json));
        }

        @Override
        public ShapelessRecipe fromNetwork(ResourceLocation id, FriendlyByteBuf buffer) {
            return new WaterBottleRecipe(super.fromNetwork(id, buffer));
        }
    };

    private WaterBottleRecipe(ShapelessRecipe recipe) {
        super(recipe.getId(), recipe.getGroup(), recipe.category(),
                recipe.getResultItem(RegistryAccess.EMPTY), recipe.getIngredients());
    }

    public static void register(RegisterEvent event) {
        event.register(Registries.RECIPE_SERIALIZER, ID, () -> SERIALIZER);
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return SERIALIZER;
    }

    @Override
    public NonNullList<ItemStack> getRemainingItems(CraftingContainer container) {
        NonNullList<ItemStack> remaining = super.getRemainingItems(container);
        for (int slot = 0; slot < remaining.size(); slot++) {
            ItemStack ingredient = container.getItem(slot);
            if (remaining.get(slot).isEmpty()
                    && ingredient.getItem() instanceof PotionItem
                    && PotionUtils.getPotion(ingredient) == Potions.WATER) {
                remaining.set(slot, new ItemStack(Items.GLASS_BOTTLE));
            }
        }
        return remaining;
    }
}
