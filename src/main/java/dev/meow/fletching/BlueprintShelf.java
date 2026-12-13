package dev.meow.fletching;

import com.mojang.serialization.Codec;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentSyncPredicate;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerChunkEvents;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.server.level.ServerLevel;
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
    /** Table plans, as bits of {@link #upgrades}. Saved with the world: never renumber. */
    public static final int STORAGE = 1, INLAYS = 2, QUIVERS = 4;
    private static final int[] UPGRADES = {STORAGE, INLAYS, QUIVERS};
    private static final Codec<BlueprintShelf> LEGACY_SHELF = ItemContainerContents.CODEC.xmap(contents -> {
        var shelf = new BlueprintShelf();
        contents.copyInto(shelf.getItems());
        shelf.grantLegacyStorage();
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
            ItemContainerContents.CODEC.fieldOf("holder").forGetter(s -> ItemContainerContents.fromItems(s.holder.getItems())),
            Codec.INT.optionalFieldOf("upgrades").forGetter(s -> java.util.Optional.of(s.upgrades))
        ).apply(instance, BlueprintShelf::new)), LEGACY_SHELF);

    private BlueprintShelf(ItemContainerContents patterns, ItemContainerContents work, ItemContainerContents quiver,
                           java.util.Optional<Integer> upgrades) {
        this();
        patterns.copyInto(getItems());
        work.copyInto(inputs.getItems());
        quiver.copyInto(holder.getItems());
        if (upgrades.isPresent()) this.upgrades = upgrades.get();
        else grantLegacyStorage();
    }

    // Tables from before the plans kept patterns and supplies for free. Keep that stock reachable.
    private void grantLegacyStorage() {
        boolean stocked = !isEmpty();
        for (int i = FletchingMenu.SUPPLY_INPUT; i < FletchingMenu.SUPPLY_END; i++) stocked |= !inputs.getItem(i).isEmpty();
        if (stocked) upgrades |= STORAGE;
    }

    private int upgrades;

    public int upgrades() { return upgrades; }
    public boolean has(int upgrade) { return (upgrades & upgrade) != 0; }

    public void install(int upgrade) {
        upgrades |= upgrade;
        setChanged();
    }

    public static Item plan(int upgrade) {
        return switch (upgrade) {
            case STORAGE -> MeowFletching.STORAGE_PLAN;
            case INLAYS -> MeowFletching.INLAY_PLAN;
            case QUIVERS -> MeowFletching.QUIVER_PLAN;
            default -> throw new IllegalArgumentException("Unknown table plan " + upgrade);
        };
    }

    /** The upgrade a plan installs, or 0. */
    public static int upgradeOf(ItemStack stack) {
        for (int upgrade : UPGRADES) if (stack.is(plan(upgrade))) return upgrade;
        return 0;
    }

    private static final AttachmentType<Map<String, BlueprintShelf>> SHELVES = AttachmentRegistry.create(
        Identifier.fromNamespaceAndPath(MeowFletching.ID, "blueprint_shelves"),
        builder -> builder.persistent(Codec.unboundedMap(Codec.STRING, CODEC)));

    // A learned scroll was consumed by older versions. Give it back once for physical storage.
    private static final AttachmentType<Integer> LEGACY = AttachmentRegistry.create(
        Identifier.fromNamespaceAndPath(MeowFletching.ID, "learned_heads"), builder -> builder.persistent(Codec.INT).copyOnDeath());

    /**
     * A summary for Jade and WTHIT: per table (block position), installed patterns in bits 0-7 and plans from bit 8.
     * Only these numbers go to players who see the chunk; the shelf itself stays on the server. Rebuilt on chunk load.
     */
    public static final AttachmentType<Map<Long, Integer>> LOOKS = AttachmentRegistry.create(
        Identifier.fromNamespaceAndPath(MeowFletching.ID, "table_looks"),
        builder -> builder.syncWith(ByteBufCodecs.<io.netty.buffer.ByteBuf, Long, Integer, HashMap<Long, Integer>>map(
            HashMap::new, ByteBufCodecs.VAR_LONG, ByteBufCodecs.VAR_INT).map(Map::copyOf, HashMap::new), AttachmentSyncPredicate.all()));
    public static final int PLAN_SHIFT = 8;

    static void initialize() {
        ServerChunkEvents.CHUNK_LOAD.register((level, chunk, generated) -> {
            var shelves = chunk.getAttached(SHELVES);
            if (shelves == null) return;
            var looks = new HashMap<Long, Integer>();
            shelves.forEach((key, shelf) -> {
                int look = shelf.look();
                if (look != 0) looks.put(Long.parseLong(key), look);
            });
            if (!looks.isEmpty()) chunk.setAttached(LOOKS, Map.copyOf(looks));
        });
    }

    /** Installed patterns as bits, plans above {@link #PLAN_SHIFT}. */
    public int look() {
        int look = upgrades << PLAN_SHIFT;
        for (int slot = 0; slot < SIZE; slot++) if (installed(slot)) look |= 1 << slot;
        return look;
    }

    private void refreshLook() {
        if (chunk == null || removed || !(chunk.getLevel() instanceof ServerLevel)) return;
        var looks = chunk.getAttachedOrElse(LOOKS, Map.of());
        int look = look();
        Integer old = looks.get(pos);
        if (old == null ? look == 0 : old == look) return;
        var updated = new HashMap<>(looks);
        if (look == 0) updated.remove(pos);
        else updated.put(pos, look);
        if (updated.isEmpty()) chunk.removeAttached(LOOKS);
        else chunk.setAttached(LOOKS, Map.copyOf(updated));
    }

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
    private long pos;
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
        shelf.pos = pos.asLong();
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
        var looks = chunk.getAttached(LOOKS);
        if (looks != null && looks.containsKey(pos.asLong())) {
            var updated = new HashMap<>(looks);
            updated.remove(pos.asLong());
            if (updated.isEmpty()) chunk.removeAttached(LOOKS);
            else chunk.setAttached(LOOKS, Map.copyOf(updated));
        }
        shelf.removed = true;
        Containers.dropContents(chunk.getLevel(), pos, shelf);
        Containers.dropContents(chunk.getLevel(), pos, shelf.inputs);
        Containers.dropContents(chunk.getLevel(), pos, shelf.holder);
        for (int upgrade : UPGRADES) {
            if (shelf.has(upgrade)) Containers.dropItemStack(chunk.getLevel(), pos.getX(), pos.getY(), pos.getZ(), new ItemStack(plan(upgrade)));
        }
        shelf.upgrades = 0;
        shelf.clearContent();
        shelf.inputs.clearContent();
        shelf.holder.clearContent();
        shelf.chunk = null;
    }

    @Override public void setChanged() {
        super.setChanged();
        if (chunk != null) chunk.markUnsaved();
        refreshLook();
    }

    public static Item pattern(int slot) {
        return PATTERNS.get(slot);
    }

    public static boolean isPattern(ItemStack stack) { return PATTERNS.contains(stack.getItem()); }

    public boolean installed(int slot) { return getItem(slot).is(pattern(slot)); }

    public static int slotOf(Item pattern) { return PATTERNS.indexOf(pattern); }

    public static boolean isHeadPattern(Item item) { return item == MeowFletching.BARBED_PATTERN || item == MeowFletching.PIERCING_PATTERN; }
}
