package com.trimcombine;

import java.util.List;
import net.fabricmc.api.ModInitializer;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.armortrim.ArmorTrim;

public class TrimCombine implements ModInitializer {
    public static final DataComponentType<List<ArmorTrim>> EXTRA_TRIMS = Registry.register(
            BuiltInRegistries.DATA_COMPONENT_TYPE,
            ResourceLocation.fromNamespaceAndPath("trimcombine", "extra_trims"),
            DataComponentType.<List<ArmorTrim>>builder()
                    .persistent(ArmorTrim.CODEC.listOf())
                    .networkSynchronized(ArmorTrim.STREAM_CODEC.apply(ByteBufCodecs.list()))
                    .build());

    @Override
    public void onInitialize() {
        ColorWater.register();
        Registry.register(BuiltInRegistries.RECIPE_SERIALIZER,
                ResourceLocation.fromNamespaceAndPath("trimcombine", "wash"), WashRecipe.SERIALIZER);
    }
}
