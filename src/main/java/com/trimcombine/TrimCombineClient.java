package com.trimcombine;

import java.util.List;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.blockrenderlayer.v1.BlockRenderLayerMap;
import net.fabricmc.fabric.api.client.render.fluid.v1.FluidRenderHandlerRegistry;
import net.fabricmc.fabric.api.client.render.fluid.v1.SimpleFluidRenderHandler;
import net.minecraft.client.renderer.RenderType;
import net.fabricmc.fabric.api.client.item.v1.ItemTooltipCallback;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.armortrim.ArmorTrim;

public class TrimCombineClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        ColorWater.ALL.forEach((name, w) -> {
            FluidRenderHandlerRegistry.INSTANCE.register(w.still, w.flowing, new SimpleFluidRenderHandler(
                    SimpleFluidRenderHandler.WATER_STILL, SimpleFluidRenderHandler.WATER_FLOWING,
                    SimpleFluidRenderHandler.WATER_OVERLAY, ColorWater.COLORS.get(name)));
            BlockRenderLayerMap.INSTANCE.putFluids(RenderType.translucent(), w.still, w.flowing);
        });
        ItemTooltipCallback.EVENT.register((stack, context, type, lines) -> {
            for (ArmorTrim trim : stack.getOrDefault(TrimCombine.EXTRA_TRIMS, List.<ArmorTrim>of())) {
                lines.add(Component.literal("+ ")
                        .append(trim.pattern().value().copyWithStyle(trim.material()))
                        .append(" / ")
                        .append(trim.material().value().description()));
            }
        });
    }
}
