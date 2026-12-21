package com.trimcombine.mixin;

import com.trimcombine.TrimCombine;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.armortrim.ArmorTrim;
import net.minecraft.world.item.crafting.SmithingRecipeInput;
import net.minecraft.world.item.crafting.SmithingTrimRecipe;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(SmithingTrimRecipe.class)
public class SmithingTrimRecipeMixin {
    // Keep the old trim and store each new one on top of it
    @Inject(method = "assemble(Lnet/minecraft/world/item/crafting/SmithingRecipeInput;Lnet/minecraft/core/HolderLookup$Provider;)Lnet/minecraft/world/item/ItemStack;",
            at = @At("RETURN"), cancellable = true)
    private void trimcombine$stack(SmithingRecipeInput input, HolderLookup.Provider registries,
                                   CallbackInfoReturnable<ItemStack> cir) {
        ItemStack result = cir.getReturnValue();
        ArmorTrim old = input.base().get(DataComponents.TRIM);
        if (result.isEmpty() || old == null) return;

        ArmorTrim added = result.get(DataComponents.TRIM);
        List<ArmorTrim> extras = new ArrayList<>(result.getOrDefault(TrimCombine.EXTRA_TRIMS, List.<ArmorTrim>of()));
        // Same pattern again only changes its colour, so the limit is all 18 patterns
        if (added.pattern().equals(old.pattern())) return;
        if (extras.contains(added)) {
            cir.setReturnValue(ItemStack.EMPTY);
            return;
        }
        extras.removeIf(t -> t.pattern().equals(added.pattern()));
        extras.add(added);
        result.set(DataComponents.TRIM, old);
        result.set(TrimCombine.EXTRA_TRIMS, List.copyOf(extras));
    }
}
