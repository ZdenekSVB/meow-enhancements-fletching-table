package dev.meow.fletching;

import com.mojang.serialization.Codec;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Prediction;
import net.minecraft.world.entity.player.Player;
import net.minecraft.resources.Identifier;
import net.minecraft.world.Containers;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemContainerContents;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.chunk.LevelChunk;

public final class BlueprintShelf extends SimpleContainer {
    // Slot indices are saved with the world. Append new patterns to keep existing shelves intact.
    private static final List<Item> PATTERNS = List.of(MeowFletching.BARBED_PATTERN, MeowFletching.PIERCING_PATTERN,
        MeowFletching.EMBER_PATTERN, MeowFletching.RIFT_PATTERN, MeowFletching.CROSSWIND_PATTERN, MeowFletching.PULSE_PATTERN);
    public static final int SIZE = PATTERNS.size();
    private static final Codec<BlueprintShelf> LEGACY_SHELF = ItemContainerContents.CODEC.xmap(contents -> {
        var shelf = new BlueprintShelf();
        contents.copyInto(shelf.getItems());
        return shelf;
    }, shelf -> ItemContainerContents.fromItems(shelf.getItems()));
    final java.util.Set<Runnable> viewers = new java.util.HashSet<>();
    final SimpleContainer inputs = new SimpleContainer(FletchingMenu.STORED_INPUTS) {
        @Override public void setChanged() {
            super.setChanged();
            BlueprintShelf.this.setChanged();
            viewers.forEach(Runnable::run);
        }
    };
    final SimpleContainer holder = new SimpleContainer(1) {
        @Override public void setChanged() {
            super.setChanged();
            BlueprintShelf.this.setChanged();
        }
    };
    static final Codec<BlueprintShelf> CODEC = Codec.withAlternative(
        com.mojang.serialization.codecs.RecordCodecBuilder.create(instance -> instance.group(
            ItemContainerContents.CODEC.fieldOf("patterns").forGetter(s -> ItemContainerContents.fromItems(s.getItems())),
            ItemContainerContents.CODEC.fieldOf("inputs").forGetter(s -> ItemContainerContents.fromItems(s.inputs.getItems())),
            ItemContainerContents.CODEC.fieldOf("holder").forGetter(s -> ItemContainerContents.fromItems(s.holder.getItems()))
        ).apply(instance, BlueprintShelf::new)), LEGACY_SHELF);

    private BlueprintShelf(ItemContainerContents patterns, ItemContainerContents work, ItemContainerContents quiver) {
        this();
        patterns.copyInto(getItems());
        work.copyInto(inputs.getItems());
        quiver.copyInto(holder.getItems());
    }

    private static final AttachmentType<Map<String, BlueprintShelf>> SHELVES = AttachmentRegistry.create(
        Identifier.fromNamespaceAndPath(MeowFletching.ID, "blueprint_shelves"),
        builder -> builder.persistent(Codec.unboundedMap(Codec.STRING, CODEC)));

    // A learned scroll was consumed by older versions. Give it back once for physical storage.
    private static final AttachmentType<Integer> LEGACY = AttachmentRegistry.create(
        Identifier.fromNamespaceAndPath(MeowFletching.ID, "learned_heads"), builder -> builder.persistent(Codec.INT).copyOnDeath());

    static void initialize() {}

    public static void refundLegacyPatterns(Player player) {
        var learned = player.getAttached(LEGACY);
        if (learned == null) return;
        player.removeAttached(LEGACY);
        for (var shape : new HeadShape[]{HeadShape.BARBED, HeadShape.PIERCING}) {
            if ((learned & (1 << shape.ordinal())) != 0)
                player.getInventory().placeItemBackInInventory(new ItemStack(pattern(shape == HeadShape.BARBED ? 0 : 1)), Prediction.PREDICTED);
        }
    }

    private LevelChunk chunk;
    private boolean removed;

    public boolean removed() { return removed; }

    public BlueprintShelf() { super(SIZE); }

    public static BlueprintShelf at(Level world, BlockPos pos) {
        return at(world.getChunkAt(pos), pos);
    }

    static BlueprintShelf at(LevelChunk chunk, BlockPos pos) {
        var existing = chunk.getAttachedOrElse(SHELVES, Map.of());
        String key = Long.toString(pos.asLong());
        var shelf = existing.get(key);
        if (shelf == null) {
            shelf = new BlueprintShelf();
            var shelves = new HashMap<>(existing);
            shelves.put(key, shelf);
            chunk.setAttached(SHELVES, Map.copyOf(shelves));
        }
        shelf.chunk = chunk;
        return shelf;
    }

    public static void remove(LevelChunk chunk, BlockPos pos) {
        var existing = chunk.getAttached(SHELVES);
        if (existing == null) return;
        String key = Long.toString(pos.asLong());
        var shelf = existing.get(key);
        if (shelf == null) return;
        var shelves = new HashMap<>(existing);
        shelves.remove(key);
        if (shelves.isEmpty()) chunk.removeAttached(SHELVES);
        else chunk.setAttached(SHELVES, Map.copyOf(shelves));
        shelf.removed = true;
        Containers.dropContents(chunk.getLevel(), pos, shelf);
        Containers.dropContents(chunk.getLevel(), pos, shelf.inputs);
        Containers.dropContents(chunk.getLevel(), pos, shelf.holder);
        shelf.clearContent();
        shelf.inputs.clearContent();
        shelf.holder.clearContent();
        shelf.chunk = null;
    }

    @Override public void setChanged() {
        super.setChanged();
        if (chunk != null) chunk.markUnsaved();
    }

    public static Item pattern(int slot) {
        return PATTERNS.get(slot);
    }

    public static boolean isPattern(ItemStack stack) { return PATTERNS.contains(stack.getItem()); }

    public boolean installed(int slot) { return getItem(slot).is(pattern(slot)); }
}
