package com.trimcombine;

import java.util.HashMap;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.BucketItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.material.*;

/** One water fluid, block and bucket for each trim material. */
public class ColorWater {
    public static final Map<String, Integer> COLORS = Map.of(
            "quartz", 0xE3D4C4, "iron", 0xCECACA, "netherite", 0x625859, "redstone", 0x971607,
            "copper", 0xB4684D, "gold", 0xDEB12D, "emerald", 0x11A036, "diamond", 0x6EECD2,
            "lapis", 0x416E97, "amethyst", 0x9A5CC6);
    public static final Map<String, Water> ALL = new HashMap<>();

    public static class Water {
        public FlowingFluid still, flowing;
        public Block block;
        public Item bucket;
    }

    private static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath("trimcombine", path);
    }

    public static void register() {
        for (String name : COLORS.keySet()) {
            Water w = new Water();
            w.still = Registry.register(BuiltInRegistries.FLUID, id(name + "_water"), new Source(w));
            w.flowing = Registry.register(BuiltInRegistries.FLUID, id("flowing_" + name + "_water"), new Flowing(w));
            w.block = Registry.register(BuiltInRegistries.BLOCK, id(name + "_water"),
                    new LiquidBlock(w.still, BlockBehaviour.Properties.ofFullCopy(Blocks.WATER)) {});
            w.bucket = Registry.register(BuiltInRegistries.ITEM, id(name + "_water_bucket"),
                    new BucketItem(w.still, new Item.Properties().craftRemainder(Items.BUCKET).stacksTo(1)));
            ALL.put(name, w);
        }
    }

    abstract static class Base extends FlowingFluid {
        final Water w;
        Base(Water w) { this.w = w; }
        @Override public Fluid getFlowing() { return w.flowing; }
        @Override public Fluid getSource() { return w.still; }
        @Override public boolean isSame(Fluid f) { return f == w.still || f == w.flowing; }
        @Override public Item getBucket() { return w.bucket; }
        @Override protected boolean canConvertToSource(Level level) { return true; }
        @Override protected void beforeDestroyingBlock(LevelAccessor level, BlockPos pos, BlockState state) {
            BlockEntity entity = state.hasBlockEntity() ? level.getBlockEntity(pos) : null;
            Block.dropResources(state, level, pos, entity);
        }
        @Override protected int getSlopeFindDistance(LevelReader level) { return 4; }
        @Override protected int getDropOff(LevelReader level) { return 1; }
        @Override public int getTickDelay(LevelReader level) { return 5; }
        @Override protected float getExplosionResistance() { return 100; }
        @Override protected boolean canBeReplacedWith(FluidState state, BlockGetter level, BlockPos pos,
                                                      Fluid fluid, Direction direction) {
            return direction == Direction.DOWN && !isSame(fluid);
        }
        @Override protected BlockState createLegacyBlock(FluidState state) {
            return w.block.defaultBlockState().setValue(LiquidBlock.LEVEL, getLegacyLevel(state));
        }
    }

    static class Source extends Base {
        Source(Water w) { super(w); }
        @Override public int getAmount(FluidState state) { return 8; }
        @Override public boolean isSource(FluidState state) { return true; }
    }

    static class Flowing extends Base {
        Flowing(Water w) { super(w); }
        @Override protected void createFluidStateDefinition(StateDefinition.Builder<Fluid, FluidState> builder) {
            super.createFluidStateDefinition(builder);
            builder.add(LEVEL);
        }
        @Override public int getAmount(FluidState state) { return state.getValue(LEVEL); }
        @Override public boolean isSource(FluidState state) { return false; }
    }
}
