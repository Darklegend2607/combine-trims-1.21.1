package com.trimcombine;

import com.mojang.serialization.MapCodec;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.armortrim.ArmorTrim;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.SmithingRecipe;
import net.minecraft.world.item.crafting.SmithingRecipeInput;
import net.minecraft.world.level.Level;

/** Empty template + trimmed item + water bucket = clean item. */
public class WashRecipe implements SmithingRecipe {
    public static final WashRecipe INSTANCE = new WashRecipe();
    public static final RecipeSerializer<WashRecipe> SERIALIZER = new RecipeSerializer<>() {
        @Override
        public MapCodec<WashRecipe> codec() { return MapCodec.unit(INSTANCE); }
        @Override
        public StreamCodec<RegistryFriendlyByteBuf, WashRecipe> streamCodec() { return StreamCodec.unit(INSTANCE); }
    };

    public static List<ArmorTrim> trimsOf(ItemStack stack) {
        List<ArmorTrim> trims = new ArrayList<>();
        ArmorTrim first = stack.get(DataComponents.TRIM);
        if (first != null) {
            trims.add(first);
            trims.addAll(stack.getOrDefault(TrimCombine.EXTRA_TRIMS, List.<ArmorTrim>of()));
        }
        return trims;
    }

    @Override
    public boolean isTemplateIngredient(ItemStack stack) { return false; }
    @Override
    public boolean isBaseIngredient(ItemStack stack) { return stack.has(DataComponents.TRIM); }
    @Override
    public boolean isAdditionIngredient(ItemStack stack) {
        return stack.is(Items.WATER_BUCKET) && !stack.has(TrimCombine.EXTRA_TRIMS);
    }

    @Override
    public boolean matches(SmithingRecipeInput input, Level level) {
        return input.template().isEmpty() && isBaseIngredient(input.base()) && isAdditionIngredient(input.addition());
    }

    @Override
    public ItemStack assemble(SmithingRecipeInput input, HolderLookup.Provider registries) {
        ItemStack clean = input.base().copyWithCount(1);
        clean.remove(DataComponents.TRIM);
        clean.remove(TrimCombine.EXTRA_TRIMS);
        return clean;
    }

    @Override
    public ItemStack getResultItem(HolderLookup.Provider registries) { return ItemStack.EMPTY; }
    @Override
    public RecipeSerializer<?> getSerializer() { return SERIALIZER; }
    @Override
    public boolean isSpecial() { return true; }
}
