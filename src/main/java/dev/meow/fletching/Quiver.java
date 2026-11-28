package dev.meow.fletching;

import java.util.List;
import net.minecraft.core.NonNullList;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemContainerContents;

public final class Quiver {
    public static final int SINGLE = -1;
    public static final int POCKETS = 3;
    private Quiver() {}

    public static boolean isQuiver(ItemStack stack) { return stack.getItem() == MeowFletching.QUIVER; }
    public static boolean isArrow(ItemStack stack) { return stack.is(ItemTags.ARROWS); }
    public static int selection(ItemStack stack) {
        int selected = stack.getOrDefault(MeowFletching.POCKET, SINGLE);
        return selected >= 0 && selected < POCKETS ? selected : SINGLE;
    }
    public static int slots(ItemStack stack) { return selection(stack) == SINGLE ? 1 : POCKETS; }
    public static int capacity(ItemStack stack) { return selection(stack) == SINGLE ? 64 : 16; }

    public static NonNullList<ItemStack> contents(ItemStack stack) {
        var items = NonNullList.withSize(POCKETS, ItemStack.EMPTY);
        stack.getOrDefault(DataComponents.CONTAINER, ItemContainerContents.EMPTY).copyInto(items);
        return items;
    }

    public static void store(ItemStack stack, List<ItemStack> items) {
        stack.set(DataComponents.CONTAINER, ItemContainerContents.fromItems(items));
    }

    // Return null when the other layout cannot hold all the original stacks and their components.
    public static NonNullList<ItemStack> repack(ItemStack quiver) {
        int size = slots(quiver) == 1 ? POCKETS : 1;
        var packed = NonNullList.withSize(POCKETS, ItemStack.EMPTY);
        for (ItemStack stack : contents(quiver)) {
            int left = stack.getCount();
            int limit = Math.min(stack.getMaxStackSize(), size == 1 ? 64 : 16);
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
        int index = Math.max(0, selection(quiver));
        ItemStack ammo = contents(quiver).get(index);
        if (ammo.isEmpty() || !isArrow(ammo)) return ItemStack.EMPTY;
        ((QuiverAmmo) (Object) ammo).meow$setSupply(new Supply(quiver, index));
        return ammo;
    }

    public static void cycle(Player player) {
        ItemStack quiver = find(player);
        if (quiver.isEmpty()) return;
        int selected = selection(quiver);
        if (selected != SINGLE) {
            selected = (selected + 1) % POCKETS;
            quiver.set(MeowFletching.POCKET, selected);
        }
        int index = Math.max(0, selected);
        ItemStack ammo = contents(quiver).get(index);
        Component name = ammo.isEmpty() ? Component.translatable("meow_fletching.quiver.empty") : ammo.getHoverName();
        player.sendOverlayMessage(Component.translatable("meow_fletching.quiver.selected", index + 1, slots(quiver), name, ammo.getCount()));
    }

    public record Supply(ItemStack quiver, int pocket) {
        public ItemStack take(Player player, ItemStack displayed, int amount) {
            if (find(player) != quiver || Math.max(0, selection(quiver)) != pocket) return ItemStack.EMPTY;
            var items = contents(quiver);
            ItemStack current = items.get(pocket);
            if (current.getCount() < amount || !ItemStack.isSameItemSameComponents(current, displayed)) return ItemStack.EMPTY;
            current.shrink(amount);
            store(quiver, items);
            return displayed.split(amount);
        }
    }
}
