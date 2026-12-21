package com.trimcombine;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.trimcombine.mixin.SpriteContentsAccessor;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.TridentModel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.core.component.DataComponents;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.armortrim.ArmorTrim;

/** Paints trims onto the tool's own texture pixels, so they always line up with it. */
public class ToolTrimRenderer {
    private static final ResourceLocation WHITE = ResourceLocation.withDefaultNamespace("textures/misc/white.png");
    private static final Map<String, Integer> COLORS = Map.of(
            "quartz", 0xE3D4C4, "iron", 0xCECACA, "netherite", 0x625859, "redstone", 0x971607,
            "copper", 0xB4684D, "gold", 0xDEB12D, "emerald", 0x11A036, "diamond", 0x6EECD2,
            "lapis", 0x416E97, "amethyst", 0x9A5CC6);

    private static final Map<String, ResourceLocation> TRIDENTS = new HashMap<>();

    /** Held trident uses a 3D model, so build a trim layer for its texture once per trim combo. */
    public static ResourceLocation tridentLayer(ItemStack stack) {
        ArmorTrim first = stack.get(DataComponents.TRIM);
        if (first == null) return null;
        List<ArmorTrim> trims = new ArrayList<>();
        trims.add(first);
        trims.addAll(stack.getOrDefault(TrimCombine.EXTRA_TRIMS, List.<ArmorTrim>of()));
        StringBuilder key = new StringBuilder();
        for (ArmorTrim t : trims) {
            key.append(t.pattern().value().assetId()).append(t.material().value().assetName()).append(';');
        }
        return TRIDENTS.computeIfAbsent(key.toString(), k -> build(trims));
    }

    private static ResourceLocation build(List<ArmorTrim> trims) {
        var client = Minecraft.getInstance();
        try (var in = client.getResourceManager().open(TridentModel.TEXTURE);
             NativeImage base = NativeImage.read(in)) {
            int w = base.getWidth(), h = base.getHeight();
            NativeImage layer = new NativeImage(w, h, true);
            for (int y = 0; y < h; y++) {
                for (int x = 0; x < w; x++) {
                    int result = 0;
                    if (solid(base, x, y, w, h)) {
                        boolean edge = !solid(base, x - 1, y, w, h) || !solid(base, x + 1, y, w, h)
                                || !solid(base, x, y - 1, w, h) || !solid(base, x, y + 1, w, h);
                        int p = base.getPixelRGBA(x, y);
                        float shade = 0.55f + 0.6f * Math.max(p & 255, Math.max(p >> 8 & 255, p >> 16 & 255)) / 255f;
                        List<ArmorTrim> here = new ArrayList<>();
                        for (ArmorTrim t : trims) {
                            if (covers(t.pattern().value().assetId().getPath(), x % 16, y % 16, edge)) here.add(t);
                        }
                        if (!here.isEmpty()) {
                            ArmorTrim t = here.get((x + y) % here.size());
                            int c = COLORS.getOrDefault(t.material().value().assetName(), 0xFFFFFF);
                            int r = Math.min(255, (int) ((c >> 16 & 255) * shade));
                            int g = Math.min(255, (int) ((c >> 8 & 255) * shade));
                            int b = Math.min(255, (int) ((c & 255) * shade));
                            result = 0xFF000000 | b << 16 | g << 8 | r; // ABGR
                        }
                    }
                    layer.setPixelRGBA(x, y, result);
                }
            }
            return client.getTextureManager().register("trimcombine_trident", new DynamicTexture(layer));
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    public static void render(ItemStack stack, PoseStack pose, MultiBufferSource buffers,
                              int light, int overlay, BakedModel model) {
        for (var e : ColorWater.ALL.entrySet()) {
            if (stack.is(e.getValue().bucket)) {
                paintWater(ColorWater.COLORS.get(e.getKey()), pose, buffers, light, overlay, model);
                return;
            }
        }
        ArmorTrim first = stack.get(DataComponents.TRIM);
        boolean bucket = stack.is(Items.WATER_BUCKET) && stack.has(TrimCombine.EXTRA_TRIMS);
        if (!bucket && (first == null || stack.getItem() instanceof ArmorItem || model.isCustomRenderer())) return;
        List<ArmorTrim> trims = new ArrayList<>();
        if (first != null) trims.add(first);
        trims.addAll(stack.getOrDefault(TrimCombine.EXTRA_TRIMS, List.<ArmorTrim>of()));

        var contents = model.getParticleIcon().contents();
        NativeImage image = ((SpriteContentsAccessor) contents).trimcombine$image();
        int w = contents.width(), h = contents.height();
        VertexConsumer out = buffers.getBuffer(RenderType.entityCutoutNoCull(WHITE));

        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                if (!solid(image, x, y, w, h)) continue;
                boolean edge = !solid(image, x - 1, y, w, h) || !solid(image, x + 1, y, w, h)
                        || !solid(image, x, y - 1, w, h) || !solid(image, x, y + 1, w, h);
                List<ArmorTrim> here = new ArrayList<>();
                for (ArmorTrim t : trims) {
                    // A wash bucket colours only its blue water pixels
                    if (bucket ? isWater(image.getPixelRGBA(x, y))
                            : covers(t.pattern().value().assetId().getPath(), x * 16 / w, y * 16 / h, edge)) here.add(t);
                }
                if (here.isEmpty()) continue;
                ArmorTrim top = here.get((x + y) % here.size());

                int p = image.getPixelRGBA(x, y);
                float shade = 0.55f + 0.6f * Math.max(p & 255, Math.max(p >> 8 & 255, p >> 16 & 255)) / 255f;
                int c = COLORS.getOrDefault(top.material().value().assetName(), 0xFFFFFF);
                int r = Math.min(255, (int) ((c >> 16 & 255) * shade));
                int g = Math.min(255, (int) ((c >> 8 & 255) * shade));
                int b = Math.min(255, (int) ((c & 255) * shade));

                float x0 = x / (float) w, x1 = (x + 1) / (float) w;
                float y0 = 1 - (y + 1) / (float) h, y1 = 1 - y / (float) h;
                for (float z : new float[] {8.52f / 16, 7.48f / 16}) {
                    vertex(out, pose, x0, y0, z, r, g, b, light, overlay);
                    vertex(out, pose, x1, y0, z, r, g, b, light, overlay);
                    vertex(out, pose, x1, y1, z, r, g, b, light, overlay);
                    vertex(out, pose, x0, y1, z, r, g, b, light, overlay);
                }
            }
        }
    }

    private static void paintWater(int c, PoseStack pose, MultiBufferSource buffers,
                                   int light, int overlay, BakedModel model) {
        var contents = model.getParticleIcon().contents();
        NativeImage image = ((SpriteContentsAccessor) contents).trimcombine$image();
        int w = contents.width(), h = contents.height();
        VertexConsumer out = buffers.getBuffer(RenderType.entityCutoutNoCull(WHITE));
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                if (!solid(image, x, y, w, h) || !isWater(image.getPixelRGBA(x, y))) continue;
                float x0 = x / (float) w, x1 = (x + 1) / (float) w;
                float y0 = 1 - (y + 1) / (float) h, y1 = 1 - y / (float) h;
                for (float z : new float[] {8.52f / 16, 7.48f / 16}) {
                    int r = c >> 16 & 255, g = c >> 8 & 255, b = c & 255;
                    vertex(out, pose, x0, y0, z, r, g, b, light, overlay);
                    vertex(out, pose, x1, y0, z, r, g, b, light, overlay);
                    vertex(out, pose, x1, y1, z, r, g, b, light, overlay);
                    vertex(out, pose, x0, y1, z, r, g, b, light, overlay);
                }
            }
        }
    }

    private static void vertex(VertexConsumer out, PoseStack pose, float x, float y, float z,
                               int r, int g, int b, int light, int overlay) {
        out.addVertex(pose.last(), x, y, z).setColor(r, g, b, 255).setUv(0.5f, 0.5f)
                .setOverlay(overlay).setLight(light).setNormal(pose.last(), 0, 1, 0);
    }

    private static boolean isWater(int abgr) {
        return (abgr >> 16 & 255) > (abgr & 255) + 40;
    }

    private static boolean solid(NativeImage image, int x, int y, int w, int h) {
        return x >= 0 && y >= 0 && x < w && y < h && (image.getPixelRGBA(x, y) >>> 24) > 25;
    }

    // Tools point from bottom-left to top-right: s runs across the blade, d runs along it
    private static boolean covers(String pattern, int x, int y, boolean edge) {
        int s = x + y, d = x - y + 15;
        return switch (pattern) {
            case "sentry" -> !edge && d % 6 == 0;
            case "dune" -> edge && y < 8;
            case "coast" -> edge && d % 4 < 2;
            case "wild" -> (x * 7 + y * 3) % 11 == 0;
            case "ward" -> !edge && s >= 14 && s <= 16;
            case "eye" -> x >= 9 && x <= 11 && y >= 4 && y <= 6;
            case "vex" -> d % 7 == 2 && s % 2 == 0;
            case "tide" -> s == 14 + (d / 2 % 2);
            case "snout" -> x >= 11 && y <= 4 && !edge;
            case "rib" -> d % 4 == 1 && d > 12;
            case "spire" -> !edge && s == 15 && d > 14;
            case "wayfinder" -> d % 8 == 4 && !edge;
            case "shaper" -> (x / 2 + y / 2) % 4 == 0 && edge;
            case "silence" -> d >= 8 && d <= 9;
            case "raiser" -> y >= 9 && y <= 10;
            case "host" -> x % 4 == 1 && y % 4 == 1;
            case "flow" -> (x + y * y) % 9 == 4;
            case "bolt" -> !edge && (d + (s % 4 < 2 ? 0 : 1)) % 9 == 5;
            default -> false;
        };
    }
}
