package com.trimcombine.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import com.trimcombine.ToolTrimRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ItemRenderer.class)
public class ItemRendererMixin {
    @Inject(method = "render", at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/vertex/PoseStack;popPose()V"))
    private void trimcombine$tool(ItemStack stack, ItemDisplayContext context, boolean left, PoseStack pose,
                                  MultiBufferSource buffers, int light, int overlay, BakedModel model, CallbackInfo ci) {
        ToolTrimRenderer.render(stack, pose, buffers, light, overlay, model);
    }
}
