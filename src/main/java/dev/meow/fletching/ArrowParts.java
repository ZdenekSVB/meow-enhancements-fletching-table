package dev.meow.fletching;

import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.level.block.LightningRodBlock;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

public final class ArrowParts {
    private static final java.util.List<ArrowParts> VARIANTS = new java.util.ArrayList<>();
    private static final java.util.Map<Item, ArrowParts> ITEMS = new java.util.IdentityHashMap<>();
    // Register the original combinations in their published order to preserve their visual IDs.
    static {
        for (var body : Body.values()) {
            registerPair(body, null, null);
            registerPair(body, HeadMaterial.FLINT, HeadShape.BASIC);
            registerPair(body, HeadMaterial.FLINT, HeadShape.PIERCING);
            registerPair(body, HeadMaterial.FLINT, HeadShape.BARBED);
        }
        for (var material : HeadMaterial.values()) {
            if (material == HeadMaterial.FLINT) continue;
            for (var body : Body.values())
                for (var shape : HeadShape.values()) registerPair(body, material, shape);
        }
    }

    private static void registerPair(Body body, HeadMaterial material, HeadShape shape) {
        for (boolean feathered : new boolean[]{false, true}) {
            Item item;
            if (body == Body.WOOD && (material == null || material == HeadMaterial.FLINT)) {
                if (shape == null) item = feathered ? MeowFletching.FEATHERED : MeowFletching.WOODEN;
                else item = switch (shape) {
                    case BASIC -> feathered ? Items.ARROW : MeowFletching.FLINT;
                    case BARBED -> feathered ? MeowFletching.BARBED : MeowFletching.UNFLETCHED_BARBED;
                    case PIERCING -> feathered ? MeowFletching.PIERCING : MeowFletching.UNFLETCHED_PIERCING;
                };
            } else {
                String prefix = body.name().toLowerCase(java.util.Locale.ROOT) + "_";
                if (material != null && material != HeadMaterial.FLINT)
                    prefix += material.name().toLowerCase(java.util.Locale.ROOT) + "_";
                String suffix = shape == null ? (feathered ? "fletched_shaft" : "shaft")
                    : (feathered ? "" : "unfletched_") + shape.prefix() + "arrow";
                item = MeowFletching.arrow(prefix + suffix);
            }
            var parts = new ArrowParts(body, material, shape, feathered, item);
            VARIANTS.add(parts);
            ITEMS.put(item, parts);
        }
    }

    public static final ArrowParts PIERCING = of(Body.WOOD, MeowFletching.PIERCING_POINT, true);
    public static final ArrowParts BARBED = of(Body.WOOD, MeowFletching.BARBED_POINT, true);
    public static final ArrowParts BLAZE_COMPLETE = of(Body.BLAZE, MeowFletching.FLINT_POINT, true);
    public static final ArrowParts BLAZE_BARBED = of(Body.BLAZE, MeowFletching.BARBED_POINT, true);
    public static final ArrowParts END_COMPLETE = of(Body.END, MeowFletching.FLINT_POINT, true);
    public static final ArrowParts END_PIERCING = of(Body.END, MeowFletching.PIERCING_POINT, true);
    public static final ArrowParts BREEZE_WOOD = of(Body.BREEZE, Items.AIR, false);
    public static final ArrowParts BREEZE_COMPLETE = of(Body.BREEZE, MeowFletching.FLINT_POINT, true);
    public static final ArrowParts BREEZE_PIERCING = of(Body.BREEZE, MeowFletching.PIERCING_POINT, true);
    public static final ArrowParts COPPER_COMPLETE = of(Body.COPPER, MeowFletching.FLINT_POINT, true);
    public static final ArrowParts COPPER_BARBED = of(Body.COPPER, MeowFletching.BARBED_POINT, true);

    public enum Body {
        WOOD(20), BLAZE(35), END(80), BREEZE(35), COPPER(70), BONE(50), BAMBOO(40);
        public final int recovery;
        Body(int recovery) { this.recovery = recovery; }

        public static Body fromRaw(Item item) {
            if (item == Items.BONE) return BONE;
            if (item == Items.BAMBOO) return BAMBOO;
            if (item == Items.STICK) return WOOD;
            if (item == Items.BLAZE_ROD) return BLAZE;
            if (item == Items.END_ROD) return END;
            if (item == Items.BREEZE_ROD) return BREEZE;
            if (item instanceof BlockItem rod && rod.getBlock() instanceof LightningRodBlock) return COPPER;
            return null;
        }
    }

    public static final float UNFLETCHED_SPEED = 0.75f;
    public static final double END_DROP_SPEED = 0.20;
    private final byte visualId;
    public final Item tip;
    public final boolean tipped;
    public final boolean feathered;
    public final Item item;
    public final Body body;
    public final HeadMaterial material;
    public final HeadShape shape;

    private ArrowParts(Body body, HeadMaterial material, HeadShape shape, boolean feathered, Item item) {
        this.body = body;
        this.material = material;
        this.shape = shape;
        this.tip = shape == null ? Items.AIR : material.point(shape);
        this.tipped = shape != null;
        this.feathered = feathered;
        this.item = item;
        if (VARIANTS.size() >= 255) throw new IllegalStateException("Arrow visual ID exceeds one byte");
        this.visualId = (byte) (VARIANTS.size() + 1);
    }

    @Override public String toString() { return item.toString(); }

    public static ArrowParts[] values() { return VARIANTS.toArray(ArrowParts[]::new); }

    public boolean survivesImpact(AbstractArrow arrow, ServerLevel level, Vec3 point) {
        int recovery = ArrowInlays.of(arrow.getPickupItemStackOrigin()).recovery(this);
        if (arrow.getRandom().nextInt(100) < recovery) return true;
        scatterChips(level, point, 5);
        return false;
    }

    void scatterChips(ServerLevel level, Vec3 point, int count) {
        var material = switch (body) {
            case WOOD -> Blocks.OAK_PLANKS;
            case BONE -> Blocks.BONE_BLOCK;
            case BAMBOO -> Blocks.BAMBOO_BLOCK;
            case COPPER -> Blocks.COPPER_BLOCK.weathering().unaffected();
            case BLAZE -> Blocks.SHROOMLIGHT;
            case BREEZE -> Blocks.BLUE_ICE;
            case END -> Blocks.QUARTZ_PILLAR;
        };
        level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, material.defaultBlockState()),
            point.x, point.y, point.z, count, 0.055, 0.045, 0.055, 0.035);
    }

    public static ArrowParts incomplete(ItemStack stack) {
        ArrowParts parts = appearance(stack.getItem());
        return parts != null && !(parts.tipped && parts.feathered) ? parts : null;
    }

    public static ArrowParts of(Item tip, boolean feathered) {
        return of(Body.WOOD, tip, feathered);
    }

    public static ArrowParts of(Body body, Item tip, boolean feathered) {
        for (ArrowParts parts : VARIANTS)
            if (parts.body == body && parts.tip == tip && parts.feathered == feathered) return parts;
        throw new IllegalArgumentException("Unknown arrow tip: " + tip);
    }

    public static ArrowParts appearance(Item item) {
        return ITEMS.get(item);
    }

    public static byte visualId(ItemStack stack) {
        ArrowParts parts = appearance(stack.getItem());
        return parts == null ? 0 : parts.visualId;
    }

    public static ArrowParts fromVisualId(byte id) {
        int index = Byte.toUnsignedInt(id) - 1;
        return index >= 0 && index < VARIANTS.size() ? VARIANTS.get(index) : null;
    }
}
