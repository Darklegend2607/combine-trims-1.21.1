package com.trimcombine.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import com.trimcombine.ArmorTrimLayers;
import com.trimcombine.TrimCombine;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.layers.HumanoidArmorLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.Holder;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.armortrim.ArmorTrim;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(HumanoidArmorLayer.class)
public abstract class HumanoidArmorLayerMixin<T extends LivingEntity, A extends HumanoidModel<T>> {
    @Unique
    private ItemStack trimcombine$stack = ItemStack.EMPTY;

    @Inject(method = "renderArmorPiece", at = @At("HEAD"))
    private void trimcombine$remember(PoseStack pose, MultiBufferSource buffers, T entity, EquipmentSlot slot,
                                      int light, A model, CallbackInfo ci) {
        trimcombine$stack = entity.getItemBySlot(slot);
    }

    // With several trims, draw one joined layer instead of the vanilla one
    @Inject(method = "renderTrim", at = @At("HEAD"), cancellable = true)
    private void trimcombine$joined(Holder<ArmorMaterial> material, PoseStack pose, MultiBufferSource buffers,
                                    int light, ArmorTrim trim, A model, boolean inner, CallbackInfo ci) {
        List<ArmorTrim> extras = trimcombine$stack.getOrDefault(TrimCombine.EXTRA_TRIMS, List.<ArmorTrim>of());
        if (extras.isEmpty()) return;
        List<ArmorTrim> trims = new ArrayList<>();
        trims.add(trim);
        trims.addAll(extras);
        List<ResourceLocation> sprites = new ArrayList<>();
        for (ArmorTrim t : trims) {
            sprites.add(inner ? t.innerTexture(material) : t.outerTexture(material));
        }
        model.renderToBuffer(pose, buffers.getBuffer(RenderType.armorCutoutNoCull(ArmorTrimLayers.get(sprites))),
                light, OverlayTexture.NO_OVERLAY);
        ci.cancel();
    }
}
