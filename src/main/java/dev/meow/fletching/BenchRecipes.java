package dev.meow.fletching;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/**
 * The work of the fletching table and the grindstone written out as example recipes, for recipe viewers
 * such as JEI. Nothing here runs in play: each entry mirrors {@link FletchingBatch}, {@link ShaftUpgrade},
 * {@link ArrowInlays} or {@link ArrowGrindstone#salvage}, and a game test checks every entry against them.
 * Build the list after tags load: the table tools come from item tags.
 */
public final class BenchRecipes {
    private BenchRecipes() {}

    /** One recipe page per kind of work. */
    public enum Page {
        PARTS, AMMO, TUNING, INLAYS, GRINDSTONE;
        public String id() { return name().toLowerCase(Locale.ROOT); }
    }

    /** Where a stack sits in a recipe. Tools and patterns stay on the table; the rest is used up or made. */
    public enum Role {
        PICK, AXE, BLADE, PATTERN, TIP, BASE, FLIGHT, INGREDIENT, OUTPUT, OUTPUT_TIP, OUTPUT_FLIGHT;
        public boolean output() { return this == OUTPUT || this == OUTPUT_TIP || this == OUTPUT_FLIGHT; }
        public boolean kept() { return this == PICK || this == AXE || this == BLADE || this == PATTERN; }
    }

    /** Stacks for one slot. Linked slots step through their lists together; the others cycle on their own. */
    public record Slot(List<ItemStack> stacks, boolean linked) {
        static Slot of(ItemStack stack) { return new Slot(List.of(stack), false); }
        static Slot any(List<ItemStack> stacks) { return new Slot(List.copyOf(stacks), false); }
        static Slot linked(List<ItemStack> stacks) { return new Slot(List.copyOf(stacks), true); }
    }

    public record View(Page page, String name, Map<Role, Slot> slots, int levels) {
        public Slot slot(Role role) { return slots.get(role); }

        /** How many variants the linked slots walk through together; 1 when nothing is linked. */
        public int variants() {
            int count = 1;
            for (var slot : slots.values()) if (slot.linked()) count = Math.max(count, slot.stacks().size());
            return count;
        }

        /** The stack a slot shows for one variant: its linked entry, or else its first option. */
        public ItemStack at(Role role, int variant) {
            var slot = slots.get(role);
            if (slot == null) return ItemStack.EMPTY;
            return slot.linked() ? slot.stacks().get(variant) : slot.stacks().getFirst();
        }
    }

    public static List<View> all() {
        var views = new ArrayList<View>();
        views.addAll(parts());
        views.addAll(ammo());
        views.addAll(tuning());
        views.addAll(inlays());
        views.addAll(grindstone());
        return views;
    }

    public static List<View> parts() {
        var views = new ArrayList<View>();
        for (var material : HeadMaterial.values()) {
            for (var shape : HeadShape.values()) {
                var slots = slots();
                slots.put(Role.PICK, Slot.any(picks(material)));
                pattern(slots, shape);
                slots.put(Role.BASE, Slot.of(new ItemStack(material.raw)));
                slots.put(Role.OUTPUT, Slot.of(new ItemStack(material.point(shape), FletchingBatch.PIECES)));
                views.add(new View(Page.PARTS, "point/" + key(material) + "_" + key(shape), slots, 0));
            }
        }
        for (var body : ArrowParts.Body.values()) {
            var slots = slots();
            slots.put(Role.AXE, Slot.any(tools(BenchTool.AXE)));
            slots.put(Role.BASE, Slot.any(rods(body)));
            slots.put(Role.OUTPUT, Slot.of(new ItemStack(shaft(body), FletchingBatch.PIECES)));
            views.add(new View(Page.PARTS, "shaft/" + key(body), slots, 0));
        }
        var feather = slots();
        feather.put(Role.BLADE, Slot.any(tools(BenchTool.BLADE)));
        feather.put(Role.BASE, Slot.of(new ItemStack(Items.FEATHER)));
        feather.put(Role.OUTPUT, Slot.of(new ItemStack(MeowFletching.FLETCHING, FletchingBatch.PIECES)));
        views.add(new View(Page.PARTS, "vane/plain", feather, 0));
        for (var vane : FlightVane.values()) {
            if (vane.feather() == null) continue;
            var slots = slots();
            slots.put(Role.BLADE, Slot.any(tools(BenchTool.BLADE)));
            slots.put(Role.BASE, Slot.of(new ItemStack(vane.feather())));
            slots.put(Role.OUTPUT, Slot.of(new ItemStack(vane.vane(), FletchingBatch.PIECES)));
            views.add(new View(Page.PARTS, "vane/" + key(vane), slots, 0));
        }
        return views;
    }

    public static List<View> ammo() {
        var views = new ArrayList<View>();
        var fletching = new ItemStack(MeowFletching.FLETCHING);
        for (var body : ArrowParts.Body.values()) {
            var points = new ArrayList<ItemStack>();
            var unfletched = new ArrayList<ItemStack>();
            var complete = new ArrayList<ItemStack>();
            for (var material : HeadMaterial.values()) {
                for (var shape : HeadShape.values()) {
                    var point = material.point(shape);
                    points.add(new ItemStack(point));
                    unfletched.add(new ItemStack(ArrowParts.of(body, point, false).item));
                    complete.add(new ItemStack(ArrowParts.of(body, point, true).item));
                }
            }
            var shaft = new ItemStack(shaft(body));
            var fletched = new ItemStack(ArrowParts.of(body, Items.AIR, true).item);
            String prefix = key(body) + "/";

            var whole = slots();
            whole.put(Role.TIP, Slot.linked(points));
            whole.put(Role.BASE, Slot.of(shaft));
            whole.put(Role.FLIGHT, Slot.of(fletching));
            whole.put(Role.OUTPUT, Slot.linked(complete));
            views.add(new View(Page.AMMO, prefix + "parts", whole, 0));

            var head = slots();
            head.put(Role.TIP, Slot.linked(points));
            head.put(Role.BASE, Slot.of(shaft));
            head.put(Role.OUTPUT, Slot.linked(unfletched));
            views.add(new View(Page.AMMO, prefix + "unfletched", head, 0));

            var flight = slots();
            flight.put(Role.BASE, Slot.of(shaft));
            flight.put(Role.FLIGHT, Slot.of(fletching));
            flight.put(Role.OUTPUT, Slot.of(fletched));
            views.add(new View(Page.AMMO, prefix + "fletched_shaft", flight, 0));

            var addFlight = slots();
            addFlight.put(Role.BASE, Slot.linked(unfletched));
            addFlight.put(Role.FLIGHT, Slot.of(fletching));
            addFlight.put(Role.OUTPUT, Slot.linked(complete));
            views.add(new View(Page.AMMO, prefix + "add_flight", addFlight, 0));

            var addTip = slots();
            addTip.put(Role.TIP, Slot.linked(points));
            addTip.put(Role.BASE, Slot.of(fletched));
            addTip.put(Role.OUTPUT, Slot.linked(complete));
            views.add(new View(Page.AMMO, prefix + "add_tip", addTip, 0));

            // Whole materials: one rod, one raw head and one feather make six arrows.
            for (var shape : HeadShape.values()) {
                var raw = new ArrayList<ItemStack>();
                var picks = new ArrayList<ItemStack>();
                var made = new ArrayList<ItemStack>();
                for (var material : HeadMaterial.values()) {
                    raw.add(new ItemStack(material.raw));
                    picks.add(weakestPick(material));
                    made.add(new ItemStack(ArrowParts.of(body, material.point(shape), true).item, 6));
                }
                var slots = slots();
                slots.put(Role.PICK, Slot.linked(picks));
                slots.put(Role.AXE, Slot.any(tools(BenchTool.AXE)));
                slots.put(Role.BLADE, Slot.any(tools(BenchTool.BLADE)));
                pattern(slots, shape);
                slots.put(Role.TIP, Slot.linked(raw));
                slots.put(Role.BASE, Slot.any(rods(body)));
                slots.put(Role.FLIGHT, Slot.of(new ItemStack(Items.FEATHER)));
                slots.put(Role.OUTPUT, Slot.linked(made));
                views.add(new View(Page.AMMO, prefix + "raw_" + key(shape), slots, 0));
            }
        }
        // A special vane goes on any finished arrow and replaces the one it had.
        var finished = finishedArrows();
        for (var vane : FlightVane.values()) {
            var one = new ArrayList<ItemStack>();
            var upgraded = new ArrayList<ItemStack>();
            for (var arrow : finished) {
                one.add(arrow.copy());
                var out = arrow.copy();
                vane.apply(out);
                upgraded.add(out);
            }
            var slots = slots();
            slots.put(Role.BASE, Slot.linked(one));
            slots.put(Role.FLIGHT, Slot.of(new ItemStack(vane.vane())));
            slots.put(Role.OUTPUT, Slot.linked(upgraded));
            views.add(new View(Page.AMMO, "vane/" + key(vane), slots, 0));
            if (vane.feather() == null) continue;
            var feather = slots();
            feather.put(Role.BLADE, Slot.any(tools(BenchTool.BLADE)));
            feather.put(Role.BASE, Slot.linked(one.stream().map(s -> s.copyWithCount(FletchingBatch.PIECES)).toList()));
            feather.put(Role.FLIGHT, Slot.of(new ItemStack(vane.feather())));
            feather.put(Role.OUTPUT, Slot.linked(upgraded.stream().map(s -> s.copyWithCount(FletchingBatch.PIECES)).toList()));
            views.add(new View(Page.AMMO, "vane/" + key(vane) + "_feather", feather, 0));
        }
        return views;
    }

    public static List<View> tuning() {
        var views = new ArrayList<View>();
        for (var upgrade : ShaftUpgrade.values()) {
            var pattern = Slot.of(new ItemStack(BlueprintShelf.pattern(upgrade.shelfSlot)));
            var ingredient = Slot.of(new ItemStack(upgrade.ingredient, ShaftUpgrade.INGREDIENT_COUNT));
            var rods = rods(upgrade.body);
            var raw = slots();
            raw.put(Role.AXE, Slot.any(tools(BenchTool.AXE)));
            raw.put(Role.PATTERN, pattern);
            raw.put(Role.BASE, Slot.any(rods));
            raw.put(Role.INGREDIENT, ingredient);
            raw.put(Role.OUTPUT, Slot.of(upgrade.upgrade(rods.getFirst()).result()));
            views.add(new View(Page.TUNING, key(upgrade) + "/raw", raw, ShaftUpgrade.LEVELS));

            var bases = new ArrayList<ItemStack>();
            var tuned = new ArrayList<ItemStack>();
            for (var parts : ArrowParts.values()) {
                if (parts.body != upgrade.body) continue;
                var base = new ItemStack(parts.item, FletchingBatch.PIECES);
                bases.add(base);
                tuned.add(upgrade.upgrade(base).result());
            }
            var arrows = slots();
            arrows.put(Role.PATTERN, pattern);
            arrows.put(Role.BASE, Slot.linked(bases));
            arrows.put(Role.INGREDIENT, ingredient);
            arrows.put(Role.OUTPUT, Slot.linked(tuned));
            views.add(new View(Page.TUNING, key(upgrade) + "/arrows", arrows, ShaftUpgrade.LEVELS));
        }
        return views;
    }

    public static List<View> inlays() {
        var views = new ArrayList<View>();
        var finished = finishedArrows();
        for (var material : FletchingMenu.SUPPLIES) {
            var stack = new ItemStack(material);
            var bases = new ArrayList<ItemStack>();
            var made = new ArrayList<ItemStack>();
            for (var arrow : finished) {
                var base = arrow.copyWithCount(FletchingBatch.PIECES);
                var batch = ArrowInlays.apply(base, stack);
                if (batch == null) continue;
                bases.add(base);
                made.add(batch.result());
            }
            var slots = slots();
            slots.put(Role.BASE, Slot.linked(bases));
            slots.put(Role.INGREDIENT, Slot.of(stack));
            slots.put(Role.OUTPUT, Slot.linked(made));
            views.add(new View(Page.INLAYS, BuiltInRegistries.ITEM.getKey(material).getPath(), slots, 0));
        }
        return views;
    }

    public static List<View> grindstone() {
        var views = new ArrayList<View>();
        for (var body : ArrowParts.Body.values()) {
            var shaft = Slot.of(new ItemStack(shaft(body)));
            var fletching = Slot.of(new ItemStack(MeowFletching.FLETCHING));
            var points = new ArrayList<ItemStack>();
            var unfletched = new ArrayList<ItemStack>();
            var complete = new ArrayList<ItemStack>();
            for (var material : HeadMaterial.values()) {
                for (var shape : HeadShape.values()) {
                    var point = material.point(shape);
                    points.add(new ItemStack(point));
                    unfletched.add(new ItemStack(ArrowParts.of(body, point, false).item));
                    complete.add(new ItemStack(ArrowParts.of(body, point, true).item));
                }
            }
            String prefix = key(body) + "/";
            var whole = slots();
            whole.put(Role.BASE, Slot.linked(complete));
            whole.put(Role.OUTPUT, shaft);
            whole.put(Role.OUTPUT_TIP, Slot.linked(points));
            whole.put(Role.OUTPUT_FLIGHT, fletching);
            views.add(new View(Page.GRINDSTONE, prefix + "arrow", whole, 0));

            var bare = slots();
            bare.put(Role.BASE, Slot.linked(unfletched));
            bare.put(Role.OUTPUT, shaft);
            bare.put(Role.OUTPUT_TIP, Slot.linked(points));
            views.add(new View(Page.GRINDSTONE, prefix + "unfletched", bare, 0));

            var fletched = slots();
            fletched.put(Role.BASE, Slot.of(new ItemStack(ArrowParts.of(body, Items.AIR, true).item)));
            fletched.put(Role.OUTPUT, shaft);
            fletched.put(Role.OUTPUT_FLIGHT, fletching);
            views.add(new View(Page.GRINDSTONE, prefix + "fletched_shaft", fletched, 0));
        }
        return views;
    }

    /** Every arrow with both a head and a flight, in the order the table lists them. */
    public static List<ItemStack> finishedArrows() {
        var list = new ArrayList<ItemStack>();
        for (var parts : ArrowParts.values()) if (parts.tipped && parts.feathered) list.add(new ItemStack(parts.item));
        return list;
    }

    /** Items the table accepts as the shaft material of one body, such as every lightning rod for copper. */
    public static List<ItemStack> rods(ArrowParts.Body body) {
        return BuiltInRegistries.ITEM.stream().filter(item -> ArrowParts.Body.fromRaw(item) == body)
            .map(ItemStack::new).toList();
    }

    public static List<ItemStack> tools(BenchTool tool) {
        return BuiltInRegistries.ITEM.stream().map(ItemStack::new).filter(tool::accepts).toList();
    }

    /** Pickaxes good enough to shape this head material. */
    public static List<ItemStack> picks(HeadMaterial material) {
        return tools(BenchTool.PICK).stream().filter(pick -> BenchTool.canShape(pick, material)).toList();
    }

    /** The lowest vanilla pickaxe tier that shapes this material, for recipes that show one tool per head. */
    public static ItemStack weakestPick(HeadMaterial material) {
        for (Item pick : List.of(Items.WOODEN_PICKAXE, Items.STONE_PICKAXE, Items.IRON_PICKAXE,
                Items.DIAMOND_PICKAXE, Items.NETHERITE_PICKAXE)) {
            var stack = new ItemStack(pick);
            if (BenchTool.canShape(stack, material)) return stack;
        }
        var picks = picks(material);
        // Before tags load no pickaxe qualifies; show the strongest one rather than nothing.
        return picks.isEmpty() ? new ItemStack(Items.NETHERITE_PICKAXE) : picks.getFirst();
    }

    private static Item shaft(ArrowParts.Body body) { return ArrowParts.of(body, Items.AIR, false).item; }

    private static void pattern(Map<Role, Slot> slots, HeadShape shape) {
        if (shape == HeadShape.BARBED) slots.put(Role.PATTERN, Slot.of(new ItemStack(MeowFletching.BARBED_PATTERN)));
        if (shape == HeadShape.PIERCING) slots.put(Role.PATTERN, Slot.of(new ItemStack(MeowFletching.PIERCING_PATTERN)));
    }

    private static Map<Role, Slot> slots() { return new EnumMap<>(Role.class); }

    private static String key(Enum<?> value) { return value.name().toLowerCase(Locale.ROOT); }
}
