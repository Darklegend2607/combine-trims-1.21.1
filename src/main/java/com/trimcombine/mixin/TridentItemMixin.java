package com.trimcombine.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import com.trimcombine.ToolTrimRenderer;
import net.minecraft.client.model.TridentModel;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(BlockEntityWithoutLevelRenderer.class)
public class TridentItemMixin {
    @Shadow
    private TridentModel tridentModel;

    @Inject(method = "renderByItem", at = @At("TAIL"))
    private void trimcombine$trident(ItemStack stack, ItemDisplayContext context, PoseStack pose,
                                     MultiBufferSource buffers, int light, int overlay, CallbackInfo ci) {
        if (!stack.is(Items.TRIDENT)) return;
        ResourceLocation layer = ToolTrimRenderer.tridentLayer(stack);
        if (layer == null) return;
        pose.pushPose();
        pose.scale(1.0F, -1.0F, -1.0F);
        tridentModel.renderToBuffer(pose, buffers.getBuffer(RenderType.armorCutoutNoCull(layer)), light, overlay);
        pose.popPose();
    }
}
