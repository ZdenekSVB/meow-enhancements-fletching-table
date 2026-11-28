package dev.meow.fletching;

import java.util.List;
import net.minecraft.core.NonNullList;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.inventory.tooltip.TooltipComponent;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemContainerContents;

public final class Quiver {
    public static final int SINGLE = -1;
    public static final int POCKETS = 4;
    public static final List<Integer> LAYOUTS = List.of(1, 2, 4);
    private Quiver() {}

    public static boolean isQuiver(ItemStack stack) { return stack.getItem() == MeowFletching.QUIVER; }
    public static boolean isArrow(ItemStack stack) { return stack.is(ItemTags.ARROWS); }
    public static int slots(ItemStack stack) {
        // In 1.3 the selection doubled as the layout: -1 meant single, 0..2 meant divided.
        int legacy = stack.getOrDefault(MeowFletching.POCKET, SINGLE) == SINGLE ? 1 : 3;
        int saved = stack.getOrDefault(MeowFletching.COMPARTMENTS, legacy);
        // The former three-pocket layout gains an empty fourth pocket in place.
        return saved == 3 ? POCKETS : Math.clamp(saved, 1, POCKETS);
    }

    private static int manualPocket(ItemStack stack) {
        return Math.clamp(stack.getOrDefault(MeowFletching.POCKET, 0), 0, slots(stack) - 1);
    }

    public static PocketOrder order(ItemStack stack) { return stack.getOrDefault(MeowFletching.POCKET_ORDER, PocketOrder.MANUAL); }
    public static boolean canCycle(ItemStack stack) { return isQuiver(stack) && slots(stack) > 1 && order(stack) == PocketOrder.MANUAL; }

    public static int selection(ItemStack stack) {
        return order(stack) == PocketOrder.MANUAL ? manualPocket(stack) : selection(stack, contents(stack));
    }

    private static int selection(ItemStack quiver, List<ItemStack> items) {
        PocketOrder order = order(quiver);
        if (order == PocketOrder.MANUAL) return manualPocket(quiver);
        int best = 0, largest = 0;
        int count = slots(quiver);
        for (int i = 0; i < count; i++) {
            ItemStack ammo = items.get(i);
            if (isArrow(ammo) && ammo.getCount() > largest) {
                if (order == PocketOrder.FIRST) return i;
                best = i;
                largest = ammo.getCount();
            }
        }
        return best;
    }

    public static int capacity(int slots) { return 64 / slots; }
    public static int capacity(ItemStack stack) { return capacity(slots(stack)); }

    public record Preview(List<ItemStack> pockets, int selected) implements TooltipComponent {
        public static Preview of(ItemStack quiver) {
            var items = contents(quiver).subList(0, slots(quiver));
            return new Preview(List.copyOf(items), selection(quiver, items));
        }
    }

    public static NonNullList<ItemStack> contents(ItemStack stack) {
        var items = NonNullList.withSize(POCKETS, ItemStack.EMPTY);
        stack.getOrDefault(DataComponents.CONTAINER, ItemContainerContents.EMPTY).copyInto(items);
        return items;
    }

    public static void store(ItemStack stack, List<ItemStack> items) {
        stack.set(DataComponents.CONTAINER, ItemContainerContents.fromItems(items));
    }

    // A rejected layout never mutates the quiver or its ammunition.
    public static NonNullList<ItemStack> repack(ItemStack quiver, int size) {
        if (!LAYOUTS.contains(size)) return null;
        var packed = NonNullList.withSize(POCKETS, ItemStack.EMPTY);
        for (ItemStack stack : contents(quiver)) {
            int left = stack.getCount();
            int limit = Math.min(stack.getMaxStackSize(), capacity(size));
            for (int i = 0; left > 0 && i < size; i++) {
                ItemStack existing = packed.get(i);
                if (!existing.isEmpty() && !ItemStack.isSameItemSameComponents(existing, stack)) continue;
                int moved = Math.min(left, limit - existing.getCount());
                if (moved > 0) packed.set(i, stack.copyWithCount(existing.getCount() + moved));
                left -= moved;
            }
            if (left > 0) return null;
        }
        return packed;
    }

    public static boolean changeLayout(ItemStack quiver, int size) {
        if (!isQuiver(quiver) || slots(quiver) == size) return false;
        var packed = repack(quiver, size);
        if (packed == null) return false;
        var current = contents(quiver).get(selection(quiver));
        int next = 0;
        for (int i = 0; i < size; i++) {
            if (ItemStack.isSameItemSameComponents(current, packed.get(i))) {
                next = i;
                break;
            }
        }
        store(quiver, packed);
        quiver.set(MeowFletching.COMPARTMENTS, size);
        quiver.set(MeowFletching.POCKET, next);
        return true;
    }

    public static int heldSlot(Inventory inventory) {
        if (isQuiver(inventory.getSelectedItem())) return inventory.getSelectedSlot();
        if (isQuiver(inventory.getItem(Inventory.SLOT_OFFHAND))) return Inventory.SLOT_OFFHAND;
        return Inventory.NOT_FOUND_INDEX;
    }

    public static ItemStack find(Player player) {
        return find(player, false);
    }

    private static int score(ItemStack quiver, boolean shooting, boolean fullest) {
        if (!isQuiver(quiver)) return -1;
        if (!shooting && !fullest) return 0;
        var items = contents(quiver).subList(0, slots(quiver));
        if (shooting && !isArrow(items.get(selection(quiver, items)))) return -1;
        if (!fullest) return 0;
        int total = 0;
        for (var stack : items) if (isArrow(stack)) total += stack.getCount();
        return total;
    }

    private static ItemStack find(Player player, boolean shooting) {
        Inventory inventory = player.getInventory();
        if (score(player.getMainHandItem(), shooting, false) >= 0) return player.getMainHandItem();
        if (score(player.getOffhandItem(), shooting, false) >= 0) return player.getOffhandItem();
        var priority = player.getAttachedOrElse(QuiverPriority.PREFERENCE, QuiverPriority.HOTBAR);
        boolean fullest = priority == QuiverPriority.FULLEST;
        var items = inventory.getNonEquipmentItems();
        int start = priority == QuiverPriority.BACKPACK ? Inventory.getSelectionSize() : 0;
        int bestScore = -1;
        ItemStack best = ItemStack.EMPTY;
        for (int i = 0; i < items.size(); i++) {
            var stack = items.get((start + i) % items.size());
            int score = score(stack, shooting, fullest);
            if (score > bestScore) {
                if (!fullest) return stack;
                best = stack;
                bestScore = score;
            }
        }
        return best;
    }

    public static ItemStack projectile(Player player) {
        ItemStack quiver = find(player, true);
        if (quiver.isEmpty()) return ItemStack.EMPTY;
        var items = contents(quiver);
        int index = selection(quiver, items);
        ItemStack ammo = items.get(index);
        ((QuiverAmmo) (Object) ammo).meow$setSupply(new Supply(quiver, index));
        return ammo;
    }

    public static void cycle(Player player) {
        cycle(find(player), true);
    }

    public static boolean cycle(ItemStack quiver, boolean forward) {
        if (!canCycle(quiver)) return false;
        int next = Math.floorMod(selection(quiver) + (forward ? 1 : -1), slots(quiver));
        quiver.set(MeowFletching.POCKET, next);
        return true;
    }

    public record Supply(ItemStack quiver, int pocket) {
        public ItemStack take(Player player, ItemStack displayed, int amount) {
            if (find(player, true) != quiver || selection(quiver) != pocket) return ItemStack.EMPTY;
            var items = contents(quiver);
            ItemStack current = items.get(pocket);
            if (current.getCount() < amount || !ItemStack.isSameItemSameComponents(current, displayed)) return ItemStack.EMPTY;
            current.shrink(amount);
            store(quiver, items);
            return displayed.split(amount);
        }
    }
}
