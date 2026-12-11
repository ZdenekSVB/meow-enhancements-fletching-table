package dev.meow.fletching;

import java.util.List;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.util.Unit;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/** A special vane changes how the finished arrow flies. An arrow carries at most one of them. */
public enum FlightVane {
    WIND, TIDE, BLAZE, MAGMA, CHORUS, PHANTOM, SHULKER;

    /** Vanes made from a whole feather ringed by eight Nether or End ingredients. */
    public static final List<FlightVane> DIMENSIONAL = List.of(BLAZE, MAGMA, CHORUS, PHANTOM, SHULKER);

    public DataComponentType<Unit> component() {
        return switch (this) {
            case WIND -> MeowFletching.BOOSTED_FLIGHT;
            case TIDE -> MeowFletching.CURRENT_FLIGHT;
            case BLAZE -> MeowFletching.BLAZE_FLIGHT;
            case MAGMA -> MeowFletching.MAGMA_FLIGHT;
            case CHORUS -> MeowFletching.CHORUS_FLIGHT;
            case PHANTOM -> MeowFletching.PHANTOM_FLIGHT;
            case SHULKER -> MeowFletching.SHULKER_FLIGHT;
        };
    }

    /** The prepared vane that goes on one arrow. */
    public Item vane() {
        return switch (this) {
            case WIND -> MeowFletching.BOOSTED_FLETCHING;
            case TIDE -> MeowFletching.CURRENT_FLETCHING;
            case BLAZE -> MeowFletching.BLAZE_VANE;
            case MAGMA -> MeowFletching.MAGMA_VANE;
            case CHORUS -> MeowFletching.CHORUS_VANE;
            case PHANTOM -> MeowFletching.PHANTOM_VANE;
            case SHULKER -> MeowFletching.SHULKER_VANE;
        };
    }

    /** The whole feather a sword cuts into four vanes; the tide vane has none. */
    public Item feather() {
        return switch (this) {
            case WIND -> MeowFletching.WIND_FEATHER;
            case TIDE -> null;
            case BLAZE -> MeowFletching.BLAZE_FEATHER;
            case MAGMA -> MeowFletching.MAGMA_FEATHER;
            case CHORUS -> MeowFletching.CHORUS_FEATHER;
            case PHANTOM -> MeowFletching.PHANTOM_FEATHER;
            case SHULKER -> MeowFletching.SHULKER_FEATHER;
        };
    }

    /** Whether this vane works under the current gameplay settings. */
    public boolean active() {
        return FletchingConfig.gameplay().enabled(this);
    }

    /** Launch speed multiplier in this level; the bonus never adds damage. */
    public float launchSpeed(Level level) {
        if (!active()) return 1;
        float boost = FletchingConfig.gameplay().speedMultiplier();
        return switch (this) {
            case WIND -> boost;
            case BLAZE -> level.dimension() == Level.NETHER ? boost : 1;
            case CHORUS -> level.dimension() == Level.END ? boost : 1;
            default -> 1;
        };
    }

    public static FlightVane of(ItemStack arrow) {
        for (var vane : values()) if (arrow.has(vane.component())) return vane;
        return null;
    }

    /** The trait a prepared vane or a whole special feather gives. */
    public static FlightVane fromPart(ItemStack stack) {
        for (var vane : values()) if (stack.is(vane.vane()) || vane.feather() != null && stack.is(vane.feather())) return vane;
        return null;
    }

    public static FlightVane fromFeather(ItemStack stack) {
        for (var vane : values()) if (vane.feather() != null && stack.is(vane.feather())) return vane;
        return null;
    }

    public static FlightVane byId(int id) {
        return id <= 0 || id > values().length ? null : values()[id - 1];
    }

    public int id() { return ordinal() + 1; }

    /** Replaces any other special vane on the arrow with this one. */
    public void apply(ItemStack arrow) {
        clear(arrow);
        arrow.set(component(), Unit.INSTANCE);
    }

    public static void clear(ItemStack arrow) {
        for (var vane : values()) arrow.remove(vane.component());
    }
}
