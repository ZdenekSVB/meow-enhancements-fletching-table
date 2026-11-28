package dev.meow.fletching;

import java.util.List;
import net.minecraft.core.NonNullList;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.inventory.tooltip.TooltipComponent;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemContainerContents;

public final class Quiver {
    public static final int SINGLE = -1;
    public static final int POCKETS = 4;
    private Quiver() {}

    public static boolean isQuiver(ItemStack stack) { return stack.getItem() == MeowFletching.QUIVER; }
    public static boolean isArrow(ItemStack stack) { return stack.is(ItemTags.ARROWS); }
    public static int slots(ItemStack stack) {
        // In 1.3 the selection doubled as the layout: -1 meant single, 0..2 meant divided.
        int legacy = stack.getOrDefault(MeowFletching.POCKET, SINGLE) == SINGLE ? 1 : 3;
        return Math.clamp(stack.getOrDefault(MeowFletching.COMPARTMENTS, legacy), 1, POCKETS);
    }

    public static int selection(ItemStack stack) {
        return Math.clamp(stack.getOrDefault(MeowFletching.POCKET, 0), 0, slots(stack) - 1);
    }

    public static int capacity(int slots) { return 64 >> (slots - 1); }
    public static int capacity(ItemStack stack) { return capacity(slots(stack)); }

    public record Preview(List<ItemStack> pockets, int selected) implements TooltipComponent {
        public static Preview of(ItemStack quiver) {
            return new Preview(List.copyOf(contents(quiver).subList(0, slots(quiver))), selection(quiver));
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
        if (size < 1 || size > POCKETS) return null;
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

    public static ItemStack find(Player player) {
        if (isQuiver(player.getMainHandItem())) return player.getMainHandItem();
        if (isQuiver(player.getOffhandItem())) return player.getOffhandItem();
        for (ItemStack stack : player.getInventory().getNonEquipmentItems()) {
            if (isQuiver(stack)) return stack;
        }
        return ItemStack.EMPTY;
    }

    public static ItemStack projectile(Player player) {
        ItemStack quiver = find(player);
        if (quiver.isEmpty()) return ItemStack.EMPTY;
        int index = selection(quiver);
        ItemStack ammo = contents(quiver).get(index);
        if (ammo.isEmpty() || !isArrow(ammo)) return ItemStack.EMPTY;
        ((QuiverAmmo) (Object) ammo).meow$setSupply(new Supply(quiver, index));
        return ammo;
    }

    public static void cycle(Player player) {
        ItemStack quiver = find(player);
        if (quiver.isEmpty()) return;
        if (slots(quiver) > 1)
            quiver.set(MeowFletching.POCKET, (selection(quiver) + 1) % slots(quiver));
    }

    public record Supply(ItemStack quiver, int pocket) {
        public ItemStack take(Player player, ItemStack displayed, int amount) {
            if (find(player) != quiver || selection(quiver) != pocket) return ItemStack.EMPTY;
            var items = contents(quiver);
            ItemStack current = items.get(pocket);
            if (current.getCount() < amount || !ItemStack.isSameItemSameComponents(current, displayed)) return ItemStack.EMPTY;
            current.shrink(amount);
            store(quiver, items);
            return displayed.split(amount);
        }
    }
}
