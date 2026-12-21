package com.trimcombine;

import com.mojang.blaze3d.platform.NativeImage;
import com.trimcombine.mixin.SpriteContentsAccessor;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.Sheets;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.ResourceLocation;

/** Joins several armor trim sprites into one texture. Overlapping pixels take turns, no blending. */
public class ArmorTrimLayers {
    private static final Map<List<ResourceLocation>, ResourceLocation> CACHE = new HashMap<>();

    public static ResourceLocation get(List<ResourceLocation> sprites) {
        return CACHE.computeIfAbsent(sprites, ArmorTrimLayers::build);
    }

    private static ResourceLocation build(List<ResourceLocation> sprites) {
        var client = Minecraft.getInstance();
        var atlas = client.getModelManager().getAtlas(Sheets.ARMOR_TRIMS_SHEET);
        List<NativeImage> images = new ArrayList<>();
        for (ResourceLocation id : sprites) {
            images.add(((SpriteContentsAccessor) atlas.getSprite(id).contents()).trimcombine$image());
        }
        int w = images.get(0).getWidth(), h = images.get(0).getHeight();
        NativeImage out = new NativeImage(w, h, true);
        List<Integer> here = new ArrayList<>();
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                here.clear();
                for (NativeImage image : images) {
                    int p = image.getPixelRGBA(x * image.getWidth() / w, y * image.getHeight() / h);
                    if ((p >>> 24) > 25) here.add(p);
                }
                out.setPixelRGBA(x, y, here.isEmpty() ? 0 : here.get((x + y) % here.size()));
            }
        }
        return client.getTextureManager().register("trimcombine_armor", new DynamicTexture(out));
    }
}
