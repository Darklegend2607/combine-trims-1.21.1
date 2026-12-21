package com.trimcombine.mixin;

import com.trimcombine.ColorWater;
import com.trimcombine.TrimCombine;
import com.trimcombine.WashRecipe;
import java.util.List;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.SmithingMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.armortrim.ArmorTrim;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(SmithingMenu.class)
public class SmithingMenuMixin {
    @Unique
    private ItemStack trimcombine$bucket = ItemStack.EMPTY;

    @Inject(method = "onTake", at = @At("HEAD"))
    private void trimcombine$before(Player player, ItemStack result, CallbackInfo ci) {
        Container in = ((ItemCombinerAccessor) this).trimcombine$inputs();
        trimcombine$bucket = ItemStack.EMPTY;
        List<ArmorTrim> trims = WashRecipe.trimsOf(in.getItem(1));
        if (in.getItem(0).isEmpty() && !trims.isEmpty() && WashRecipe.INSTANCE.isAdditionIngredient(in.getItem(2))) {
            if (trims.stream().map(t -> t.material().value().assetName()).distinct().count() == 1) {
                var water = ColorWater.ALL.get(trims.get(0).material().value().assetName());
                if (water != null) {
                    trimcombine$bucket = new ItemStack(water.bucket);
                    return;
                }
            }
            trimcombine$bucket = new ItemStack(Items.WATER_BUCKET);
            trimcombine$bucket.set(TrimCombine.EXTRA_TRIMS, List.copyOf(trims));
        }
    }

    // Give the player back the coloured water bucket
    @Inject(method = "onTake", at = @At("TAIL"))
    private void trimcombine$after(Player player, ItemStack result, CallbackInfo ci) {
        if (trimcombine$bucket.isEmpty()) return;
        ((ItemCombinerAccessor) this).trimcombine$inputs().setItem(2, trimcombine$bucket);
        trimcombine$bucket = ItemStack.EMPTY;
    }
}
