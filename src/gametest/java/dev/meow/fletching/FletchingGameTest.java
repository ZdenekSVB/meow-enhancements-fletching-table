package dev.meow.fletching;

import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LayeredCauldronBlock;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.npc.villager.VillagerProfession;
import net.minecraft.world.item.trading.MerchantOffers;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.cow.Cow;
import net.minecraft.world.entity.projectile.arrow.Arrow;
import net.minecraft.world.item.Item;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.CrossbowItem;
import net.minecraft.network.chat.Component;
import java.util.List;
import static dev.meow.fletching.FletchingMenu.*;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.BundleContents;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.level.storage.TagValueOutput;
import net.minecraft.world.item.ProjectileWeaponItem;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;

public final class FletchingGameTest {
    @GameTest
    public void leatherQuiverRecipe(GameTestHelper context) {
        var level = context.getLevel();
        var recipes = level.getServer().getRecipeManager();
        var leather = new ItemStack(Items.LEATHER);
        var string = new ItemStack(Items.STRING);
        var bundle = new ItemStack(Items.BUNDLE);
        var empty = ItemStack.EMPTY;
        var grid = CraftingInput.of(3, 3, List.of(
            empty, leather, empty, string, bundle, string, leather, leather, leather));
        var recipe = recipes.getRecipeFor(RecipeType.CRAFTING, grid, level).orElseThrow().value();
        var result = recipe.assemble(grid);
        context.assertTrue(result.is(MeowFletching.QUIVER) && result.getCount() == 1, "The shaped recipe yields one quiver");

        context.assertFalse(result.has(MeowFletching.QUIVER_PAINT), "An uncolored bundle leaves both leather panels natural");
        for (var color : net.minecraft.world.item.DyeColor.VALUES) {
            var dyed = new ItemStack(Items.DYED_BUNDLE.pick(color));
            var dyedGrid = CraftingInput.of(3, 3, List.of(empty, leather, empty, string, dyed, string, leather, leather, leather));
            context.assertTrue(recipe.matches(dyedGrid, level), "The quiver recipe accepts an empty " + color + " bundle");
            var actual = recipes.getRecipeFor(RecipeType.CRAFTING, dyedGrid, level).orElseThrow().value().assemble(dyedGrid);
            int rgb = net.minecraft.util.CommonColors.TEXTURE_TINT_COLORS.pick(color) & 0xffffff;
            var panels = new QuiverPaint(java.util.Map.of(QuiverPaint.Part.UPPER, rgb, QuiverPaint.Part.LOWER, rgb));
            context.assertTrue(actual.is(MeowFletching.QUIVER) && panels.equals(actual.get(MeowFletching.QUIVER_PAINT)), "Both leather panels inherit " + color);
            dyed.set(DataComponents.BUNDLE_CONTENTS, BundleContents.EMPTY.copyWithContents(List.of(leather.copy()).stream()));
            var filledColor = CraftingInput.of(3, 3, List.of(empty, leather, empty, string, dyed, string, leather, leather, leather));
            context.assertFalse(recipes.getRecipeFor(RecipeType.CRAFTING, filledColor, level).isPresent(), "Filled " + color + " bundle is protected");
        }

        var filled = bundle.copy();
        filled.set(DataComponents.BUNDLE_CONTENTS, BundleContents.EMPTY.copyWithContents(List.of(leather.copy()).stream()));
        var filledGrid = CraftingInput.of(3, 3, List.of(
            empty, leather, empty, string, filled, string, leather, leather, leather));
        context.assertFalse(recipe.matches(filledGrid, level), "Crafting cannot consume a player's stored items");

        var oldGrid = CraftingInput.of(3, 3, List.of(
            empty, leather, string, leather, empty, leather, empty, leather, empty));
        context.assertFalse(recipes.getRecipeFor(RecipeType.CRAFTING, oldGrid, level).isPresent(), "The old quiver recipe is retired");
        context.succeed();
    }

    static void stockTools(net.minecraft.world.inventory.AbstractContainerMenu menu) {
        menu.getSlot(FIRST_TOOL).set(new ItemStack(Items.NETHERITE_PICKAXE));
        menu.getSlot(FIRST_TOOL + 1).set(new ItemStack(Items.WOODEN_SWORD));
        menu.getSlot(FIRST_TOOL + 2).set(new ItemStack(Items.WOODEN_AXE));
    }

    static void plans(net.minecraft.server.level.ServerLevel level, BlockPos pos) {
        var shelf = BlueprintShelf.at(level, pos);
        shelf.install(BlueprintShelf.STORAGE);
        shelf.install(BlueprintShelf.INLAYS);
        shelf.install(BlueprintShelf.QUIVERS);
    }

    static FletchingMenu equipped(GameTestHelper test, net.minecraft.world.entity.player.Player player) {
        var level = test.getLevel();
        var pos = test.absolutePos(new BlockPos(1, 3, 1));
        level.setBlockAndUpdate(pos, Blocks.FLETCHING_TABLE.defaultBlockState());
        plans(level, pos);
        var menu = new FletchingMenu(1, player.getInventory(), net.minecraft.world.inventory.ContainerLevelAccess.create(level, pos));
        stockTools(menu);
        return menu;
    }

    @GameTest
    public void workshopPlansAndToolWear(GameTestHelper test) {
        var level = test.getLevel();
        var pos = test.absolutePos(new BlockPos(2, 8, 2));
        level.setBlockAndUpdate(pos, Blocks.FLETCHING_TABLE.defaultBlockState());
        var player = test.makeMockPlayer(GameType.SURVIVAL);
        var access = net.minecraft.world.inventory.ContainerLevelAccess.create(level, pos);
        var a = new FletchingMenu(1, player.getInventory(), access);
        var b = new FletchingMenu(2, player.getInventory(), access);
        level.setBlockAndUpdate(pos.east(), Blocks.BARREL.defaultBlockState());
        level.setBlockAndUpdate(pos.west(), Blocks.SMITHING_TABLE.defaultBlockState());
        b.broadcastChanges();
        for (int page : new int[]{BLUEPRINTS_TAB, INLAYS_TAB, QUIVERS_TAB}) {
            test.assertTrue(b.clickMenuButton(player, page), "A locked page can still be opened to show its plan");
            test.assertTrue(b.lockedUpgrade() != 0 && b.getSlot(INSTALL_SLOT).isActive(), "A locked page offers only the plan slot");
        }
        test.assertFalse(b.getSlot(HOLDER).isActive() || b.getSlot(INLAY_ARROW).isActive(), "Neighboring blocks no longer unlock pages");
        b.clickMenuButton(player, BLUEPRINTS_TAB);
        test.assertFalse(b.getSlot(FIRST_SUPPLY).isActive() || b.getSlot(FIRST_PATTERN_SLOT).isActive(), "Storage stays shut without its plan");
        test.assertFalse(b.getSlot(INSTALL_SLOT).mayPlace(new ItemStack(MeowFletching.QUIVER_PLAN)), "Each page takes only its own plan");
        b.setCarried(new ItemStack(MeowFletching.STORAGE_PLAN, 2));
        b.clicked(INSTALL_SLOT, 0, ContainerInput.PICKUP, player);
        test.assertTrue(b.getCarried().getCount() == 1 && !b.getSlot(INSTALL_SLOT).hasItem(), "Installing consumes exactly one plan");
        test.assertTrue(BlueprintShelf.at(level, pos).has(BlueprintShelf.STORAGE) && b.lockedUpgrade() == 0
            && b.getSlot(FIRST_SUPPLY).isActive(), "The storage plan opens the drawer at once");
        b.setCarried(ItemStack.EMPTY);
        a.clickMenuButton(player, PARTS_TAB);
        a.getSlot(CUT_SLOT).set(new ItemStack(Items.DIAMOND));
        a.getSlot(FIRST_TOOL).set(new ItemStack(Items.IRON_PICKAXE));
        test.assertFalse(a.getSlot(OUTPUT).hasItem(), "Iron cannot cut diamond heads");
        b.getSlot(FIRST_TOOL).set(new ItemStack(Items.DIAMOND_PICKAXE));
        b.getSlot(FIRST_SUPPLY).set(new ItemStack(Items.RESIN_CLUMP, 11));
        test.assertValueEqual(a.getSlot(OUTPUT).getItem().getCount(), 4, "Both viewers share their tool");
        test.assertValueEqual(b.getSlot(FIRST_TOOL).getItem().getDamageValue(), 0, "Preview has no wear");
        a.clicked(OUTPUT, 0, ContainerInput.PICKUP, player);
        test.assertValueEqual(b.getSlot(FIRST_TOOL).getItem().getDamageValue(), 1, "One wear for four cut heads");
        a.setCarried(ItemStack.EMPTY);
        a.clickMenuButton(player, ARROWS_TAB);
        a.getSlot(SHAFT).set(new ItemStack(Items.STICK));
        a.getSlot(TIP).set(new ItemStack(Items.DIAMOND));
        a.getSlot(FEATHER).set(new ItemStack(MeowFletching.WIND_FEATHER));
        test.assertFalse(a.getSlot(OUTPUT).hasItem(), "Raw wood and feather need their tools too");
        b.getSlot(FIRST_TOOL + 1).set(new ItemStack(Items.WOODEN_SWORD));
        b.getSlot(FIRST_TOOL + 2).set(new ItemStack(Items.WOODEN_AXE));
        a.clicked(OUTPUT, 0, ContainerInput.PICKUP, player);
        test.assertTrue(a.getCarried().getCount() == 6 && a.getCarried().has(MeowFletching.BOOSTED_FLIGHT), "A full set of wind arrows is paid once");
        test.assertValueEqual(b.getSlot(FIRST_TOOL).getItem().getDamageValue(), 2, "Assembly wears the same pickaxe");
        test.assertValueEqual(b.getSlot(FIRST_TOOL + 1).getItem().getDamageValue(), 1, "One cut for the whole feather");
        test.assertValueEqual(b.getSlot(FIRST_TOOL + 2).getItem().getDamageValue(), 1, "One cut for the raw stick");
        a.setCarried(ItemStack.EMPTY);
        b.clickMenuButton(player, INLAYS_TAB);
        test.assertTrue(b.quickMoveStack(player, inventorySlot(b, player, new ItemStack(MeowFletching.INLAY_PLAN))).isEmpty() == false
            && b.lockedUpgrade() == 0 && b.getSlot(INLAY_ARROW).isActive(), "Shift-click installs the open page's plan");
        b.clickMenuButton(player, QUIVERS_TAB);
        b.getSlot(INSTALL_SLOT).set(new ItemStack(MeowFletching.QUIVER_PLAN));
        test.assertTrue(b.getSlot(HOLDER).isActive() && !b.getSlot(INSTALL_SLOT).hasItem(), "The quiver plan opens the quiver page");
        test.assertValueEqual(player.getInventory().countItem(MeowFletching.INLAY_PLAN), 0, "The installed plan left the inventory");
        level.setBlockAndUpdate(pos, Blocks.AIR.defaultBlockState());
        var box = new net.minecraft.world.phys.AABB(pos).inflate(1);
        for (var plan : new Item[]{MeowFletching.STORAGE_PLAN, MeowFletching.INLAY_PLAN, MeowFletching.QUIVER_PLAN}) {
            int dropped = level.getEntitiesOfClass(ItemEntity.class, box, e -> e.getItem().is(plan)).stream().mapToInt(e -> e.getItem().getCount()).sum();
            test.assertValueEqual(dropped, 1, "Breaking the table drops its plan " + plan);
        }
        level.setBlockAndUpdate(pos, Blocks.FLETCHING_TABLE.defaultBlockState());
        test.assertValueEqual(BlueprintShelf.at(level, pos).upgrades(), 0, "A replacement table starts without plans");
        test.succeed();
    }

    /** Puts the stack in an empty inventory slot of the menu and returns that menu slot. */
    static int inventorySlot(FletchingMenu menu, net.minecraft.world.entity.player.Player player, ItemStack stack) {
        for (int i = 4; i < HOLDER; i++) {
            if (!menu.getSlot(i).hasItem()) {
                menu.getSlot(i).set(stack);
                return i;
            }
        }
        throw new IllegalStateException("No free inventory slot");
    }

    @GameTest
    public void tablePlanRecipes(GameTestHelper test) {
        var level = test.getLevel();
        var recipes = level.getServer().getRecipeManager();
        ItemStack e = ItemStack.EMPTY, s = new ItemStack(Items.STRING), p = new ItemStack(Items.PAPER), l = new ItemStack(Items.LEATHER),
            i = new ItemStack(Items.IRON_INGOT), a = new ItemStack(Items.AMETHYST_SHARD), slab = new ItemStack(Items.SPRUCE_SLAB);
        var grids = java.util.Map.of(
            MeowFletching.STORAGE_PLAN, CraftingInput.of(3, 3, List.of(s, s, s, p, new ItemStack(Items.BARREL), p, slab, slab, slab)),
            MeowFletching.INLAY_PLAN, CraftingInput.of(3, 2, List.of(i, i, i, a, new ItemStack(Items.SMITHING_TABLE), a)),
            MeowFletching.QUIVER_PLAN, CraftingInput.of(3, 3, List.of(s, l, s, l, new ItemStack(Items.ARMOR_STAND), l, e, l, e)));
        grids.forEach((plan, grid) -> {
            var found = recipes.getRecipeFor(RecipeType.CRAFTING, grid, level);
            test.assertTrue(found.isPresent() && found.get().value().assemble(grid).is(plan), "Recipe crafts " + plan);
        });
        test.succeed();
    }

    @GameTest
    public void legacyTablesKeepTheirStorage(GameTestHelper test) {
        var stocked = new BlueprintShelf();
        stocked.setItem(1, new ItemStack(MeowFletching.PIERCING_PATTERN));
        var plain = new BlueprintShelf();
        plain.inputs.setItem(SHAFT, new ItemStack(Items.STICK));
        var ops = net.minecraft.nbt.NbtOps.INSTANCE;
        for (var shelf : new BlueprintShelf[]{stocked, plain}) {
            var tag = (net.minecraft.nbt.CompoundTag) BlueprintShelf.CODEC.encodeStart(test.getLevel().registryAccess().createSerializationContext(ops), shelf).getOrThrow();
            tag.remove("upgrades");
            var decoded = BlueprintShelf.CODEC.parse(test.getLevel().registryAccess().createSerializationContext(ops), tag).getOrThrow();
            test.assertValueEqual(decoded.has(BlueprintShelf.STORAGE), shelf == stocked,
                "An old table gets storage only if it already kept patterns or supplies");
        }
        test.succeed();
    }

    @GameTest
    public void materialEconomy(GameTestHelper context) {
        var player = context.makeMockPlayer(GameType.SURVIVAL);
        var menu = equipped(context, player);
        checkCraft(context, menu, player, Items.STICK, 1, Items.FLINT, 1, Items.FEATHER, 1, Items.ARROW, 6);
        checkCraft(context, menu, player, Items.STICK, 1, null, 0, null, 0, MeowFletching.WOODEN, 4);
        checkCraft(context, menu, player, null, 0, Items.FLINT, 1, null, 0, MeowFletching.FLINT_POINT, 4);
        checkCraft(context, menu, player, null, 0, null, 0, Items.FEATHER, 1, MeowFletching.FLETCHING, 4);
        checkCraft(context, menu, player, Items.STICK, 1, null, 0, Items.FEATHER, 1, MeowFletching.FEATHERED, 4);
        checkCraft(context, menu, player, Items.STICK, 1, Items.FLINT, 1, null, 0, MeowFletching.FLINT, 4);
        checkCraft(context, menu, player, MeowFletching.FEATHERED, 4, Items.FLINT, 1, null, 0, Items.ARROW, 4);
        checkCraft(context, menu, player, MeowFletching.FLINT, 4, null, 0, Items.FEATHER, 1, Items.ARROW, 4);
        checkCraft(context, menu, player, MeowFletching.FEATHERED, 1, MeowFletching.FLINT_POINT, 1, null, 0, Items.ARROW, 1);
        checkCraft(context, menu, player, MeowFletching.WOODEN, 1, MeowFletching.FLINT_POINT, 1,
            MeowFletching.FLETCHING, 1, Items.ARROW, 1);
        checkCraft(context, menu, player, MeowFletching.WOODEN, 4, Items.FLINT, 1, MeowFletching.FLETCHING, 4, Items.ARROW, 4);
        menu.getSlot(SHAFT).set(new ItemStack(MeowFletching.FEATHERED, 3));
        menu.getSlot(TIP).set(new ItemStack(Items.FLINT));
        context.assertFalse(menu.getSlot(OUTPUT).hasItem(), "Three arrows cannot use one whole flint");
        menu.getSlot(SHAFT).set(new ItemStack(MeowFletching.FEATHERED, 4));
        menu.setCarried(new ItemStack(Items.ARROW, 61));
        menu.clicked(OUTPUT, 0, ContainerInput.PICKUP, player);
        context.assertValueEqual(menu.getCarried().getCount(), 61, "An oversized batch cannot fit on the cursor");
        context.assertValueEqual(menu.getSlot(TIP).getItem().getCount(), 1, "A failed pickup keeps the flint");
        menu.setCarried(ItemStack.EMPTY);
        menu.clicked(OUTPUT, 1, ContainerInput.PICKUP, player);
        context.assertValueEqual(menu.getCarried().getCount(), 4, "Right click takes the full batch");
        menu.setCarried(ItemStack.EMPTY);
        menu.clickMenuButton(player, PARTS_TAB);
        menu.getSlot(CUT_SLOT).set(new ItemStack(Items.STICK, 3));
        menu.clicked(OUTPUT, 0, ContainerInput.QUICK_MOVE, player);
        context.assertValueEqual(player.getInventory().countItem(MeowFletching.WOODEN), 12, "Shift-click crafts repeat batches");
        context.assertFalse(menu.getSlot(OUTPUT).hasItem(), "Shift-click clears exhausted preview");
        menu.getSlot(CUT_SLOT).set(new ItemStack(Items.STICK));
        for (int i = 4; i < 40; i++) menu.getSlot(i).set(new ItemStack(Items.STONE, 64));
        menu.clicked(OUTPUT, 0, ContainerInput.QUICK_MOVE, player);
        context.assertValueEqual(menu.getSlot(CUT_SLOT).getItem().getCount(), 1, "Full inventory keeps ingredients");
        context.succeed();
    }

    @GameTest
    public void specializedArrows(GameTestHelper context) {
        var player = context.makeMockPlayer(GameType.SURVIVAL);
        var menu = equipped(context, player);
        menu.getSlot(TIP).set(new ItemStack(Items.FLINT));
        context.assertTrue(menu.getSlot(TIP).mayPlace(new ItemStack(Items.IRON_INGOT)), "Iron is a head material");
        context.assertFalse(menu.getSlot(TIP).mayPlace(new ItemStack(Items.GOLD_INGOT)), "Gold is not a head material");
        for (var shape : new HeadShape[]{HeadShape.PIERCING, HeadShape.BARBED}) {
            int id = FIRST_SHAPE + shape.ordinal();
            context.assertFalse(menu.clickMenuButton(player, id), "Unknown shape is locked on server");
            var pattern = shape == HeadShape.BARBED ? MeowFletching.BARBED_PATTERN : MeowFletching.PIERCING_PATTERN;
            menu.clickMenuButton(player, BLUEPRINTS_TAB);
            menu.setCarried(new ItemStack(pattern, 2));
            menu.clicked(FIRST_PATTERN_SLOT + (shape == HeadShape.BARBED ? 0 : 1), 0, ContainerInput.PICKUP, player);
            context.assertValueEqual(menu.getCarried().getCount(), 1, "Only one scroll is filed");
            menu.setCarried(ItemStack.EMPTY);
            menu.clickMenuButton(player, ARROWS_TAB);
            context.assertTrue(choose(menu, player, pattern), "Stored scroll can be picked in the pattern slot");
            menu.getSlot(TIP).set(ItemStack.EMPTY);
            menu.clickMenuButton(player, PARTS_TAB);
            menu.getSlot(CUT_SLOT).set(new ItemStack(Items.FLINT));
            context.assertTrue(menu.clickMenuButton(player, id), "Stored scroll unlocks the head shape");
            menu.clicked(OUTPUT, 0, ContainerInput.PICKUP, player);
            context.assertTrue(menu.getCarried().is(shape.point()) && menu.getCarried().getCount() == 4, "Cutting shapes four heads");
            menu.setCarried(ItemStack.EMPTY);
            menu.clickMenuButton(player, ARROWS_TAB);
            for (var rod : new Item[]{Items.STICK, Items.BLAZE_ROD, Items.END_ROD, Items.BREEZE_ROD,
                    Items.LIGHTNING_ROD.weathering().unaffected(), Items.LIGHTNING_ROD.waxed().oxidized()}) {
                var body = ArrowParts.Body.fromRaw(rod);
                var full = ArrowParts.of(body, shape.point(), true);
                checkCraft(context, menu, player, rod, 1, Items.FLINT, 1, Items.FEATHER, 1, full.item, 6);
                var shaft = ArrowParts.of(body, Items.AIR, false);
                var bare = ArrowParts.of(body, shape.point(), false);
                checkCraft(context, menu, player, rod, 1, null, 0, null, 0, shaft.item, 4);
                checkCraft(context, menu, player, shaft.item, 1, shape.point(), 1, null, 0, bare.item, 1);
                checkCraft(context, menu, player, bare.item, 4, null, 0, Items.FEATHER, 1, full.item, 4);
            }
            menu.getSlot(TIP).set(new ItemStack(Items.FLINT));
        }
        for (var parts : new ArrowParts[]{ArrowParts.PIERCING, ArrowParts.BARBED}) {
            var bare = ArrowParts.of(parts.tip, false);
            checkCraft(context, menu, player, Items.STICK, 1, parts.tip, 4, null, 0, bare.item, 4);
            checkCraft(context, menu, player, bare.item, 4, null, 0, Items.FEATHER, 1, parts.item, 4);
            checkCraft(context, menu, player, MeowFletching.FEATHERED, 1, parts.tip, 1, null, 0, parts.item, 1);
            context.assertTrue(Quiver.isArrow(new ItemStack(parts.item)), "Quiver accepts " + parts.item);
        }
        context.succeed();
    }

    /** Cycles the stored patterns with the arrows until the page works with the given one. */
    static boolean choose(FletchingMenu menu, net.minecraft.world.entity.player.Player player, Item pattern) {
        for (int i = 0; i <= BlueprintShelf.SIZE && menu.selectedPattern() != pattern; i++) menu.clickMenuButton(player, NEXT_PATTERN);
        return menu.selectedPattern() == pattern;
    }

    private static void checkCraft(GameTestHelper context, FletchingMenu menu, net.minecraft.world.entity.player.Player player,
                                   Item base, int bases, Item tip, int tips, Item feather, int feathers,
                                   Item product, int count) {
        if (base == null || tip == null && feather == null) {
            menu.getSlot(TIP).set(ItemStack.EMPTY);
            menu.clickMenuButton(player, PARTS_TAB);
            var cut = menu.getSlot(CUT_SLOT);
            cut.set(new ItemStack(base != null ? base : tip != null ? tip : feather));
            menu.clicked(OUTPUT, 0, ContainerInput.PICKUP, player);
            context.assertTrue(menu.getCarried().is(product) && menu.getCarried().getCount() == count && !cut.hasItem(), "Cutting yields the expected four parts");
            menu.setCarried(ItemStack.EMPTY);
            menu.clickMenuButton(player, ARROWS_TAB);
            return;
        }
        menu.getSlot(TIP).set(ItemStack.EMPTY);
        menu.getSlot(FEATHER).set(ItemStack.EMPTY);
        context.assertTrue(menu.getSlot(SHAFT).mayPlace(new ItemStack(base)), "Starter slot accepts " + base);
        menu.getSlot(SHAFT).set(new ItemStack(base, bases));
        if (tip != null) context.assertTrue(menu.getSlot(TIP).mayPlace(new ItemStack(tip)), "Tip slot accepts " + tip);
        if (feather != null) context.assertTrue(menu.getSlot(FEATHER).mayPlace(new ItemStack(feather)), "Feather slot accepts " + feather);
        menu.getSlot(TIP).set(tip == null ? ItemStack.EMPTY : new ItemStack(tip, tips));
        menu.getSlot(FEATHER).set(feather == null ? ItemStack.EMPTY : new ItemStack(feather, feathers));
        ItemStack preview = menu.getSlot(OUTPUT).getItem();
        context.assertTrue(preview.getItem() == product && preview.getCount() == count, "Wrong preview for " + product);
        context.assertValueEqual(menu.getSlot(SHAFT).getItem().getCount(), bases, "Preview preserves shafts");
        context.assertValueEqual(menu.getSlot(TIP).getItem().getCount(), tips, "Preview preserves tips");
        context.assertValueEqual(menu.getSlot(FEATHER).getItem().getCount(), feathers, "Preview preserves feathers");
        menu.clicked(OUTPUT, 0, ContainerInput.PICKUP, player);
        context.assertTrue(menu.getCarried().getItem() == product && menu.getCarried().getCount() == count, "Wrong crafted output");
        menu.setCarried(ItemStack.EMPTY);
        for (int i = 0; i <= OUTPUT; i++) context.assertFalse(menu.getSlot(i).hasItem(), "Slot should be empty " + i);
        menu.clicked(OUTPUT, 0, ContainerInput.PICKUP, player);
        context.assertTrue(menu.getCarried().isEmpty(), "Repeated pickup cannot duplicate output");
    }

    @GameTest
    public void opensVanillaTable(GameTestHelper context) {
        var pos = new BlockPos(1, 1, 1);
        context.setBlock(pos, Blocks.FLETCHING_TABLE);
        var player = context.makeMockServerPlayerInLevel();
        player.setPos(Vec3.atCenterOf(context.absolutePos(pos)).add(1, 0, 0));
        context.useBlock(pos, player);
        context.assertTrue(player.containerMenu instanceof FletchingMenu, "Use should open the fletching table");
        var menu = (FletchingMenu) player.containerMenu;
        stockTools(menu);
        menu.getSlot(SHAFT).set(new ItemStack(Items.STICK, 2));
        menu.getSlot(FEATHER).set(new ItemStack(Items.FEATHER, 2));
        menu.clicked(OUTPUT, 0, ContainerInput.SWAP, player);
        player.closeContainer();
        context.assertValueEqual(player.getInventory().countItem(MeowFletching.FEATHERED), 4, "Hotbar swap pays for one batch");
        context.assertTrue(player.getInventory().countItem(Items.STICK) == 1 && player.getInventory().countItem(Items.NETHERITE_PICKAXE) == 1,
            "Without storage, closing hands back the stick and the tools");
        BlueprintShelf.at(context.getLevel(), context.absolutePos(pos)).install(BlueprintShelf.STORAGE);
        context.useBlock(pos, player);
        menu = (FletchingMenu) player.containerMenu;
        menu.getSlot(SHAFT).set(player.getInventory().removeItem(player.getInventory().findSlotMatchingItem(new ItemStack(Items.STICK)), 1));
        menu.getSlot(FEATHER).set(new ItemStack(Items.FEATHER));
        stockTools(menu);
        player.closeContainer();
        context.assertValueEqual(player.getInventory().countItem(Items.STICK), 0, "With storage, closing leaves the stick in the table");
        context.useBlock(pos, player);
        var reopened = (FletchingMenu) player.containerMenu;
        context.assertValueEqual(reopened.getSlot(SHAFT).getItem().getCount(), 1, "Opening restores the remaining stick");
        context.assertValueEqual(reopened.getSlot(OUTPUT).getItem().getCount(), 4, "Opening recalculates the preview");
        player.closeContainer();
        context.succeed();
    }

    @GameTest
    public void patternSlot(GameTestHelper context) {
        var pos = new BlockPos(1, 1, 1);
        context.setBlock(pos, Blocks.FLETCHING_TABLE);
        var player = context.makeMockServerPlayerInLevel();
        player.setPos(Vec3.atCenterOf(context.absolutePos(pos)).add(1, 0, 0));
        context.useBlock(pos, player);
        var menu = (FletchingMenu) player.containerMenu;
        var slot = menu.getSlot(PATTERN_SLOT);
        stockTools(menu);
        menu.clickMenuButton(player, PARTS_TAB);
        context.assertTrue(slot.isActive() && slot.mayPlace(new ItemStack(MeowFletching.PIERCING_PATTERN))
            && !slot.mayPlace(new ItemStack(MeowFletching.EMBER_PATTERN)), "Parts take only arrowhead patterns");
        menu.clickMenuButton(player, ARROWS_TAB);
        context.assertTrue(slot.mayPlace(new ItemStack(MeowFletching.EMBER_PATTERN)), "Ammo takes every pattern");
        context.assertFalse(menu.clickMenuButton(player, NEXT_PATTERN), "Nothing to cycle without storage");
        menu.quickMoveStack(player, inventorySlot(menu, player, new ItemStack(MeowFletching.PIERCING_PATTERN)));
        context.assertTrue(slot.getItem().is(MeowFletching.PIERCING_PATTERN), "Shift-click puts the pattern in the slot");
        menu.getSlot(SHAFT).set(new ItemStack(Items.STICK));
        menu.getSlot(TIP).set(new ItemStack(Items.FLINT));
        menu.getSlot(FEATHER).set(new ItemStack(Items.FEATHER));
        context.assertTrue(menu.getSlot(OUTPUT).getItem().is(ArrowParts.of(ArrowParts.Body.fromRaw(Items.STICK), HeadShape.PIERCING.point(), true).item),
            "The slotted pattern shapes the arrowhead");
        menu.getSlot(SHAFT).set(ItemStack.EMPTY);
        menu.getSlot(TIP).set(ItemStack.EMPTY);
        menu.getSlot(FEATHER).set(ItemStack.EMPTY);
        player.closeContainer();
        context.assertValueEqual(player.getInventory().countItem(MeowFletching.PIERCING_PATTERN), 1, "Without storage the pattern comes back on close");

        var shelf = BlueprintShelf.at(context.getLevel(), context.absolutePos(pos));
        shelf.install(BlueprintShelf.STORAGE);
        shelf.setItem(BlueprintShelf.slotOf(MeowFletching.BARBED_PATTERN), new ItemStack(MeowFletching.BARBED_PATTERN));
        shelf.setItem(BlueprintShelf.slotOf(MeowFletching.EMBER_PATTERN), new ItemStack(MeowFletching.EMBER_PATTERN));
        context.useBlock(pos, player);
        menu = (FletchingMenu) player.containerMenu;
        menu.clickMenuButton(player, ARROWS_TAB);
        context.assertValueEqual(menu.storedPatterns().size(), 2, "Ammo lists every stored pattern");
        context.assertTrue(menu.selectedPattern() == null && choose(menu, player, MeowFletching.EMBER_PATTERN), "Arrows reach a stored pattern");
        menu.getSlot(SHAFT).set(new ItemStack(Items.BLAZE_ROD));
        context.assertTrue(menu.tuning() == ShaftUpgrade.EMBER_TRAIL && menu.getSlot(UPGRADE_SLOT).isActive(), "A shaft pattern switches Ammo to tuning");
        menu.getSlot(TIP).set(new ItemStack(Items.FLINT));
        context.assertTrue(menu.tuning() == null, "A head in the groove leaves tuning");
        menu.getSlot(TIP).set(ItemStack.EMPTY);
        menu.getSlot(SHAFT).set(ItemStack.EMPTY);
        menu.clickMenuButton(player, PARTS_TAB);
        context.assertTrue(menu.storedPatterns().equals(List.of(MeowFletching.BARBED_PATTERN)) && menu.selectedPattern() == null,
            "Parts list only arrowhead patterns");
        menu.clickMenuButton(player, NEXT_PATTERN);
        context.assertTrue(menu.selectedPattern() == MeowFletching.BARBED_PATTERN, "Parts cycle to the stored arrowhead");
        menu.clickMenuButton(player, NEXT_PATTERN);
        context.assertTrue(menu.selectedPattern() == null, "Cycling wraps to no pattern");
        player.closeContainer();
        context.succeed();
    }

    @GameTest
    public void sharedBlueprintShelf(GameTestHelper context) {
        var level = context.getLevel();
        var pos = context.absolutePos(new BlockPos(1, 1, 1));
        level.setBlockAndUpdate(pos, Blocks.FLETCHING_TABLE.defaultBlockState());
        level.setBlockAndUpdate(pos.above(), Blocks.FLETCHING_TABLE.defaultBlockState());
        var a = context.makeMockPlayer(GameType.SURVIVAL);
        var b = context.makeMockPlayer(GameType.SURVIVAL);
        var access = net.minecraft.world.inventory.ContainerLevelAccess.create(level, pos);
        plans(level, pos);
        var storage = new FletchingMenu(1, a.getInventory(), access);
        var work = new FletchingMenu(2, b.getInventory(), access);
        var other = new FletchingMenu(3, b.getInventory(), net.minecraft.world.inventory.ContainerLevelAccess.create(level, pos.above()));
        stockTools(work);
        storage.clickMenuButton(a, BLUEPRINTS_TAB);
        var scroll = new ItemStack(MeowFletching.PIERCING_PATTERN, 2);
        scroll.set(DataComponents.CUSTOM_NAME, Component.literal("Shared scroll"));
        storage.getSlot(4).set(scroll.copy());
        storage.quickMoveStack(a, 4);
        context.assertValueEqual(storage.getSlot(4).getItem().getCount(), 1, "Shift-click files exactly one scroll");
        context.assertTrue(work.supports(HeadShape.PIERCING) && !other.supports(HeadShape.PIERCING), "Only this table shares its pattern");
        work.clickMenuButton(b, PARTS_TAB);
        work.getSlot(CUT_SLOT).set(new ItemStack(Items.FLINT));
        work.clickMenuButton(b, FIRST_SHAPE + HeadShape.PIERCING.ordinal());
        work.clicked(OUTPUT, 0, ContainerInput.PICKUP, b);
        context.assertTrue(work.getCarried().is(MeowFletching.PIERCING_POINT), "Second player can craft from the shelf");
        work.setCarried(ItemStack.EMPTY);
        work.clickMenuButton(b, ARROWS_TAB);
        work.getSlot(TIP).set(new ItemStack(Items.FLINT));
        storage.clicked(FIRST_PATTERN_SLOT + 1, 0, ContainerInput.PICKUP, a);
        work.clicked(OUTPUT, 0, ContainerInput.QUICK_MOVE, b);
        context.assertTrue(work.getSlot(TIP).hasItem() && !work.supports(HeadShape.PIERCING), "Removing the scroll invalidates an open preview");
        storage.clicked(FIRST_PATTERN_SLOT + 1, 0, ContainerInput.PICKUP, a);
        var quiver = new ItemStack(MeowFletching.COPPER_QUIVER);
        Quiver.store(quiver, List.of(new ItemStack(Items.ARROW, 19)));
        work.getSlot(HOLDER).set(quiver.copy());
        work.getSlot(INLAY_MATERIAL).set(new ItemStack(Items.RESIN_CLUMP, 5));
        context.assertTrue(ItemStack.matches(storage.getSlot(HOLDER).getItem(), quiver) && !other.getSlot(HOLDER).hasItem(),
            "Shared work belongs to precisely one table");
        storage.getSlot(FIRST_SUPPLY).set(new ItemStack(Items.RESIN_CLUMP, 13));
        var chunk = level.getChunkAt(pos);
        var saved = net.minecraft.world.level.chunk.storage.SerializableChunkData.copyOf(level, chunk).write();
        var decoded = net.minecraft.world.level.chunk.storage.SerializableChunkData.parse(level, level.palettedContainerFactory(), saved);
        var restored = (net.minecraft.world.level.chunk.ImposterProtoChunk) decoded.read(level, level.getPoiManager(),
            new net.minecraft.world.level.chunk.storage.RegionStorageInfo("test", level.dimension(), "chunk"), chunk.getPos());
        context.assertTrue(ItemStack.isSameItemSameComponents(BlueprintShelf.at(restored.getWrapped(), pos).getItem(1), scroll),
            "Real chunk save and load keep the named scroll");
        var restoredTable = BlueprintShelf.at(restored.getWrapped(), pos);
        context.assertTrue(ItemStack.matches(restoredTable.holder.getItem(0), quiver)
            && restoredTable.inputs.getItem(7).is(Items.NETHERITE_PICKAXE)
            && restoredTable.inputs.getItem(10).getCount() == 13
            && restoredTable.inputs.getItem(TIP).is(Items.FLINT)
            && restoredTable.inputs.getItem(5).getCount() == 5, "Chunk round-trip preserves ingredients and loaded quiver");
        level.setBlockAndUpdate(pos, Blocks.AIR.defaultBlockState());
        var spilled = level.getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class,
            new net.minecraft.world.phys.AABB(pos).inflate(0.5), drop -> drop.getItem().is(MeowFletching.COPPER_QUIVER));
        context.assertTrue(spilled.size() == 1 && ItemStack.matches(spilled.getFirst().getItem(), quiver),
            "Breaking the table returns the stored quiver with its contents once");
        var drops = level.getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class,
            new net.minecraft.world.phys.AABB(pos).inflate(0.5), drop -> ItemStack.isSameItemSameComponents(drop.getItem(), scroll));
        context.assertTrue(drops.size() == 1 && drops.getFirst().getItem().getCount() == 1, "Breaking the table drops its scroll once");
        level.setBlockAndUpdate(pos, Blocks.FLETCHING_TABLE.defaultBlockState());
        context.assertFalse(BlueprintShelf.at(level, pos).installed(1) || storage.stillValid(a), "Replacement table starts empty and old menus are invalid");
        context.succeed();
    }

    @GameTest
    public void shaftWorkbench(GameTestHelper context) {
        var player = context.makeMockPlayer(GameType.SURVIVAL);
        var menu = equipped(context, player);
        var lapis = new ItemStack(Items.LAPIS_LAZULI, 3);
        context.assertFalse(menu.getSlot(TIP).mayPlace(lapis), "Lapis does not fit the arrowhead slot");
        context.assertFalse(menu.getSlot(UPGRADE_SLOT).isActive(), "No material hides the lapis slot");
        menu.getSlot(4).set(lapis);
        menu.quickMoveStack(player, 4);
        context.assertFalse(menu.getSlot(UPGRADE_SLOT).hasItem(), "Shift-click cannot fill the hidden slot");
        menu.getSlot(SHAFT).set(new ItemStack(Items.BREEZE_ROD));
        menu.getSlot(TIP).set(new ItemStack(Items.FLINT));
        menu.getSlot(FEATHER).set(new ItemStack(Items.FEATHER));
        menu.clicked(OUTPUT, 0, ContainerInput.PICKUP, player);
        context.assertTrue(menu.getCarried().is(ArrowParts.BREEZE_COMPLETE.item) && menu.getCarried().getCount() == 6
            && !menu.getCarried().has(MeowFletching.ATTUNED), "Regular arrow assembly without the blueprint");
        menu.setCarried(ItemStack.EMPTY);
        for (var upgrade : ShaftUpgrade.values()) {
            var rod = switch (upgrade) {
                case EMBER_TRAIL -> Items.BLAZE_ROD;
                case RIFT_STRIKE -> Items.END_ROD;
                case CROSSWIND -> Items.BREEZE_ROD;
                case REDSTONE_PULSE -> Items.LIGHTNING_ROD.weathering().unaffected();
            };
            menu.getSlot(PATTERN_SLOT).set(ItemStack.EMPTY);
            menu.getSlot(SHAFT).set(new ItemStack(rod));
            player.giveExperienceLevels(2);
            menu.broadcastChanges();
            context.assertFalse(menu.getSlot(UPGRADE_SLOT).isActive(), "Only the matching blueprint reveals the slot");
            menu.getSlot(PATTERN_SLOT).set(new ItemStack(BlueprintShelf.pattern(upgrade.shelfSlot)));
            context.assertTrue(menu.getSlot(UPGRADE_SLOT).isActive(), "Material and blueprint reveal the slot");
            var wrong = upgrade.ingredient == Items.REDSTONE ? Items.LAPIS_LAZULI : Items.REDSTONE;
            context.assertFalse(menu.getSlot(UPGRADE_SLOT).mayPlace(new ItemStack(wrong)), "Slot rejects the other catalyst");
            menu.getSlot(4).set(new ItemStack(upgrade.ingredient, 3));
            menu.quickMoveStack(player, 4);
            context.assertValueEqual(menu.getSlot(UPGRADE_SLOT).getItem().getCount(), 3, "Shift-click moves catalyst above the arrow");
            int beforeRefund = player.getInventory().countItem(upgrade.ingredient);
            menu.getSlot(PATTERN_SLOT).set(ItemStack.EMPTY);
            menu.broadcastChanges();
            context.assertTrue(menu.getSlot(UPGRADE_SLOT).isActive() && menu.getSlot(UPGRADE_SLOT).getItem().getCount() == 3, "Unused catalyst stays accessible");
            context.assertValueEqual(player.getInventory().countItem(upgrade.ingredient), beforeRefund, "A viewer cannot receive another player's catalyst");
            menu.getSlot(PATTERN_SLOT).set(new ItemStack(BlueprintShelf.pattern(upgrade.shelfSlot)));
            menu.getSlot(UPGRADE_SLOT).set(new ItemStack(upgrade.ingredient, 3));
            player.giveExperienceLevels(-2);
            menu.broadcastChanges();
            context.assertFalse(menu.getSlot(OUTPUT).hasItem(), "Levels are required");
            player.giveExperienceLevels(2);
            menu.getSlot(UPGRADE_SLOT).set(new ItemStack(upgrade.ingredient, 2));
            context.assertFalse(menu.getSlot(OUTPUT).hasItem(), "Three catalyst are required");
            menu.getSlot(UPGRADE_SLOT).set(new ItemStack(upgrade.ingredient, 3));
            menu.clicked(OUTPUT, 0, ContainerInput.PICKUP, player);
            var enchanted = menu.getCarried().copy();
            context.assertTrue(enchanted.getCount() == 4 && enchanted.hasFoil() && upgrade.active(enchanted), "One rod gives four attuned shafts");
            context.assertTrue(player.experienceLevel == 0 && !menu.getSlot(UPGRADE_SLOT).hasItem() && !menu.getSlot(SHAFT).hasItem(), "A completed batch takes payment once");
            menu.setCarried(ItemStack.EMPTY);
            menu.getSlot(SHAFT).set(enchanted);
            menu.getSlot(TIP).set(new ItemStack(Items.FLINT));
            menu.getSlot(FEATHER).set(new ItemStack(Items.FEATHER));
            menu.clicked(OUTPUT, 0, ContainerInput.PICKUP, player);
            var full = menu.getCarried();
            context.assertTrue(full.getCount() == 4 && full.hasFoil() && upgrade.active(full), "Finishing an arrow preserves its upgrade");
            menu.setCarried(ItemStack.EMPTY);
            menu.getSlot(SHAFT).set(full);
            context.assertFalse(menu.getSlot(UPGRADE_SLOT).isActive(), "An attuned arrow hides the lapis slot");
            context.assertFalse(menu.getSlot(OUTPUT).hasItem(), "Cannot pay twice for the same upgrade");
        }
        context.succeed();
    }

    @GameTest
    public void riftStrikeAndRecovery(GameTestHelper context) {
        var level = context.getLevel();
        var from = Vec3.atCenterOf(context.absolutePos(new BlockPos(1, 12, 1)));
        var cow = new Cow(EntityTypes.COW, level);
        cow.setPos(from.add(4, -0.5, 0));
        level.addFreshEntity(cow);
        var basic = new ItemStack(ArrowParts.END_COMPLETE.item);
        var plain = new TestShot(level, basic, Items.BOW);
        plain.setPos(from);
        plain.sample(3, 0);
        plain.applyOnProjectileSpawned(level, new ItemStack(Items.BOW));
        float health = cow.getHealth();
        context.assertTrue(health == cow.getMaxHealth() && !plain.isRemoved(), "Base End ammunition takes ordinary flight");
        var enhanced = ArrowInlays.apply(ShaftUpgrade.RIFT_STRIKE.upgrade(basic).result(), new ItemStack(Items.RESIN_CLUMP)).result();
        var wall = BlockPos.containing(from.add(2, 0, 0));
        level.setBlockAndUpdate(wall, Blocks.STONE.defaultBlockState());
        var blocked = new TestShot(level, enhanced.copy(), Items.CROSSBOW);
        blocked.setPos(from);
        blocked.sample(3, 0);
        blocked.applyOnProjectileSpawned(level, new ItemStack(Items.CROSSBOW));
        context.assertValueEqual(cow.getHealth(), health, "Rift strike cannot cross a wall");
        level.setBlockAndUpdate(wall, Blocks.AIR.defaultBlockState());
        cow.discard();
        for (var weapon : new Item[]{Items.BOW, Items.CROSSBOW}) {
            var shot = new TestShot(level, enhanced.copy(), weapon);
            shot.setPos(from);
            shot.pickup = Arrow.Pickup.ALLOWED;
            cow = new Cow(EntityTypes.COW, level);
            cow.setPos(from.add(4, -0.5, 0));
            level.addFreshEntity(cow);
            net.minecraft.world.entity.projectile.Projectile.spawnProjectileUsingShoot(shot, level, new ItemStack(weapon), 1, 0, 0, 2, 0);
            context.assertTrue(shot.isRemoved() && cow.getHealth() < health, "Rift hits upon launch with " + weapon);
            context.assertValueEqual(cow.getAttachedOrElse(EmbeddedArrows.MARKS, List.of()).size(), 1, "Rift arrow lodges in the target");
            cow.kill(level);
            var drops = level.getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, cow.getBoundingBox().inflate(1),
                drop -> drop.getItem().is(ArrowParts.END_COMPLETE.item));
            context.assertTrue(drops.size() == 1 && ItemStack.matches(drops.getFirst().getItem(), enhanced), "One identical enchanted arrow can be fired again");
            enhanced = drops.getFirst().getItem().copy();
            drops.getFirst().discard();
            cow.discard();
        }
        context.succeed();
    }

    @GameTest
    public void quiverWorkbench(GameTestHelper context) {
        var player = context.makeMockPlayer(GameType.SURVIVAL);
        var menu = equipped(context, player);
        menu.getSlot(SHAFT).set(new ItemStack(Items.STICK));
        menu.getSlot(TIP).set(new ItemStack(Items.FLINT));
        menu.clickMenuButton(player, QUIVERS_TAB);
        menu.clicked(OUTPUT, 0, ContainerInput.PICKUP, player);
        context.assertTrue(menu.getCarried().isEmpty(), "The hidden crafting preview is inaccessible");
        var filled = new ItemStack(MeowFletching.QUIVER);
        Quiver.store(filled, List.of(new ItemStack(Items.ARROW, 49)));
        menu.setCarried(filled);
        menu.clicked(HOLDER, 0, ContainerInput.PICKUP, player);
        menu.getSlot(4).set(new ItemStack(Items.ARROW, 8));
        menu.clicked(4, 0, ContainerInput.QUICK_MOVE, player);
        context.assertTrue(menu.slots.stream().filter(slot -> slot.index >= HOLDER && slot.isActive()).count() == 1, "Only the quiver holder is editable on its tab");
        context.assertFalse(menu.clickMenuButton(player, FIRST_LAYOUT + 2), "The retired three-pocket layout cannot be requested");
        context.assertValueEqual(Quiver.contents(menu.quiver()).getFirst().getCount(), 49, "Table shift-click leaves ammunition in inventory");
        context.assertTrue(menu.clickMenuButton(player, FIRST_LAYOUT + 3), "The table can reconfigure a filled quiver");
        context.assertValueEqual(Quiver.contents(menu.quiver()).get(3).getCount(), 1, "49 arrows reach the fourth compartment");
        context.assertTrue(menu.clickMenuButton(player, FIRST_LAYOUT), "Compatible pockets can merge");
        menu.clicked(HOLDER, 0, ContainerInput.PICKUP, player);
        context.assertValueEqual(Quiver.contents(menu.getCarried()).getFirst().getCount(), 49, "Removing a quiver preserves its contents");
        menu.setCarried(ItemStack.EMPTY);
        menu.clickMenuButton(player, ARROWS_TAB);
        context.assertValueEqual(menu.getSlot(OUTPUT).getItem().getCount(), 4, "Switching tabs preserves unfinished crafting");
        context.succeed();
    }

    @GameTest
    public void portableQuiver(GameTestHelper context) {
        var player = context.makeMockPlayer(GameType.SURVIVAL);
        var inventory = player.getInventory();
        for (int count : Quiver.layouts(new ItemStack(MeowFletching.QUIVER))) {
            var quiver = new ItemStack(MeowFletching.QUIVER);
            Quiver.changeLayout(quiver, count);
            int slot = count == 2 ? net.minecraft.world.entity.player.Inventory.SLOT_OFFHAND : inventory.getSelectedSlot();
            inventory.setItem(slot, quiver);
            var menu = new QuiverMenu(1, inventory, new QuiverMenu.OpeningData(slot, count, 64));
            context.assertValueEqual(menu.slots.size(), count + 36, "Only configured pockets are exposed");
            menu.setCarried(new ItemStack(Items.STICK));
            menu.clicked(0, 0, ContainerInput.PICKUP, player);
            context.assertTrue(menu.getSlot(0).getItem().isEmpty(), "Pockets accept only ammunition");
            var named = new ItemStack(Items.TIPPED_ARROW, 64);
            named.set(DataComponents.CUSTOM_NAME, Component.literal("Test arrows"));
            menu.setCarried(named.copy());
            menu.clicked(count - 1, 0, ContainerInput.PICKUP, player);
            int limit = 64 / count;
            context.assertTrue(ItemStack.matches(Quiver.contents(quiver).get(count - 1), named.copyWithCount(limit)), "Insertion preserves components and enforces capacity");
            context.assertValueEqual(menu.getCarried().getCount(), 64 - limit, "Overflow stays on the cursor");
            menu.setCarried(ItemStack.EMPTY);
            menu.clicked(count, slot, ContainerInput.SWAP, player);
            context.assertTrue(inventory.getItem(slot) == quiver, "The open quiver cannot be swapped away");
            menu.clicked(count - 1, 1, ContainerInput.PICKUP, player);
            context.assertValueEqual(menu.getCarried().getCount(), limit / 2, "Right-click withdraws half");
            menu.setCarried(ItemStack.EMPTY);
            var reopened = new QuiverMenu(2, inventory, new QuiverMenu.OpeningData(slot, count, 64));
            context.assertValueEqual(reopened.getSlot(count - 1).getItem().getCount(), limit / 2, "Edits survive reopening");
            reopened.clicked(count - 1, 0, ContainerInput.QUICK_MOVE, player);
            context.assertTrue(Quiver.contents(quiver).get(count - 1).isEmpty(), "Shift-click withdraws ammunition");
            inventory.setItem(slot, quiver.copy());
            context.assertFalse(reopened.stillValid(player), "Replacing the open quiver invalidates the menu");
            reopened.setCarried(new ItemStack(Items.ARROW));
            reopened.clicked(0, 0, ContainerInput.PICKUP, player);
            context.assertTrue(Quiver.contents(inventory.getItem(slot)).getFirst().isEmpty(), "A stale menu cannot modify another quiver");
        }
        context.succeed();
    }

    @GameTest
    public void masterFletcherPatternAndClasp(GameTestHelper context) {
        var level = context.getLevel();
        var bonuses = java.util.Set.of(MeowFletching.BARBED_PATTERN, MeowFletching.PIERCING_PATTERN, MeowFletching.ANCIENT_QUIVER_CLASP);
        var rolled = new java.util.HashSet<Item>();
        for (int i = 0; i < 3; i++) {
            var fletcher = EntityTypes.VILLAGER.create(level, EntitySpawnReason.COMMAND);
            fletcher.setUUID(new java.util.UUID(51L, i));
            fletcher.setVillagerData(fletcher.getVillagerData().withProfession(level.registryAccess(), VillagerProfession.FLETCHER).withLevel(4));
            var offers = fletcher.getOffers();
            context.assertTrue(offers.stream().noneMatch(o -> bonuses.contains(o.getResult().getItem())), "No specialty at expert");
            int previousCount = offers.size();
            fletcher.setVillagerXp(net.minecraft.world.entity.npc.villager.VillagerData.getMaxXpPerLevel(4) - 1);
            fletcher.notifyTrade(offers.getFirst());
            context.assertValueEqual(fletcher.getVillagerData().level(), 5, "A trade promotes the expert");
            context.assertValueEqual(offers.size(), previousCount + 3, "Two ordinary master trades plus one bonus");
            context.assertValueEqual(offers.stream().filter(o -> bonuses.contains(o.getResult().getItem())).count(), 1L, "Exactly one bonus");
            var bonus = offers.getLast();
            var item = bonus.getResult().getItem();
            rolled.add(item);
            int price = item == MeowFletching.ANCIENT_QUIVER_CLASP ? 24 : 12;
            context.assertTrue(ItemStack.matches(bonus.getBaseCostA(), new ItemStack(Items.EMERALD, price)), "Base emerald price");
            bonus.increaseUses();
            var saved = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, level.registryAccess());
            fletcher.saveWithoutId(saved);
            var loaded = EntityTypes.VILLAGER.create(level, EntitySpawnReason.COMMAND);
            loaded.load(TagValueInput.create(ProblemReporter.DISCARDING, level.registryAccess(), saved.buildResult()));
            context.assertValueEqual(loaded.getOffers().size(), offers.size(), "Reload never adds another offer");
            context.assertTrue(loaded.getOffers().getLast().getResult().is(item) && loaded.getOffers().getLast().getUses() == 1,
                "Reload keeps specialty and stock");
        }
        context.assertValueEqual(rolled, bonuses, "All three and only the three specialties are available");
        var masterSet = level.registryAccess().lookupOrThrow(net.minecraft.core.registries.Registries.TRADE_SET)
            .getOptional(level.registryAccess().lookupOrThrow(net.minecraft.core.registries.Registries.VILLAGER_PROFESSION)
                .getValueOrThrow(VillagerProfession.FLETCHER).getTrades(5)).orElseThrow();
        context.assertValueEqual(masterSet.trades().stream().map(net.minecraft.core.Holder::getRegisteredName)
                .filter(name -> name.contains("/master_")).toList(),
            List.of("meow_fletching:fletcher/master_barbed_pattern", "meow_fletching:fletcher/master_piercing_pattern",
                "meow_fletching:fletcher/master_quiver_clasp"),
            "Specialties sit in the master trade set, where JEI Trades reads them");
        context.assertValueEqual(dev.meow.fletching.MasterFletcherTrade.specialties(level, net.minecraft.resources.ResourceKey.create(
                net.minecraft.core.registries.Registries.TRADE_SET, net.minecraft.resources.Identifier.withDefaultNamespace("fletcher/level_5"))).size(), 3,
            "The data marks all three as specialties");
        var veteran = EntityTypes.VILLAGER.create(level, EntitySpawnReason.COMMAND);
        veteran.setVillagerData(veteran.getVillagerData().withProfession(level.registryAccess(), VillagerProfession.FLETCHER).withLevel(5));
        veteran.setUUID(new java.util.UUID(34L, 0L));
        var previous = new MerchantOffers();
        for (var item : List.of(Items.BOW, MeowFletching.BARBED, MeowFletching.PULSE_PATTERN, MeowFletching.BARBED_PATTERN,
            MeowFletching.ANCIENT_QUIVER_CLASP)) {
            previous.add(new net.minecraft.world.item.trading.MerchantOffer(new net.minecraft.world.item.trading.ItemCost(Items.EMERALD, 12),
                new ItemStack(item), 4, 10, 0.05F));
        }
        previous.getFirst().increaseUses();
        previous.get(3).increaseUses();
        veteran.setOffers(previous);
        var migrated = veteran.getOffers();
        context.assertValueEqual(migrated.size(), 4, "Old bow, two distinct regular arrow offers and one specialty");
        context.assertValueEqual(migrated.getFirst().getUses(), 1, "Old regular stock stays spent");
        context.assertTrue(migrated.stream().anyMatch(o -> o.getResult().is(MeowFletching.BARBED_PATTERN) && o.getUses() == 1)
            && migrated.stream().noneMatch(o -> o.getResult().is(MeowFletching.ANCIENT_QUIVER_CLASP) || o.getResult().is(MeowFletching.PULSE_PATTERN)),
            "Keep stock on the matching bonus and remove retired offers");
        context.assertValueEqual(migrated.stream().map(o -> o.getResult().getItem()).distinct().count(), 4L, "The restored trade is distinct");
        var expert = EntityTypes.VILLAGER.create(level, EntitySpawnReason.COMMAND);
        expert.setVillagerData(expert.getVillagerData().withProfession(level.registryAccess(), VillagerProfession.FLETCHER).withLevel(4));
        expert.getOffers().addAll(migrated);
        var saved = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, level.registryAccess());
        expert.saveWithoutId(saved);
        expert.load(TagValueInput.create(ProblemReporter.DISCARDING, level.registryAccess(), saved.buildResult()));
        context.assertTrue(expert.getOffers().stream().noneMatch(o -> bonuses.contains(o.getResult().getItem()) || BlueprintShelf.isPattern(o.getResult())),
            "Lower ranks lose obsolete bonuses on load");
        var farmer = EntityTypes.VILLAGER.create(level, EntitySpawnReason.COMMAND);
        farmer.setVillagerData(farmer.getVillagerData().withProfession(level.registryAccess(), VillagerProfession.FARMER).withLevel(5));
        context.assertTrue(farmer.getOffers().stream().noneMatch(o -> o.getResult().is(MeowFletching.ANCIENT_QUIVER_CLASP)),
            "Other master professions do not sell the clasp");
        context.succeed();
    }

    @GameTest
    public void upgradeLoadedQuivers(GameTestHelper context) {
        var level = context.getLevel();
        var recipes = level.getServer().getRecipeManager();
        var left = new ItemStack(MeowFletching.QUIVER);
        var right = left.copy();
        var named = new ItemStack(Items.TIPPED_ARROW, 64);
        named.set(DataComponents.CUSTOM_NAME, Component.literal("Keepsake arrows"));
        left.set(DataComponents.CUSTOM_NAME, Component.literal("Trail quiver"));
        left.set(MeowFletching.POCKET_ORDER, PocketOrder.FULLEST);
        Quiver.store(left, List.of(named));
        Quiver.store(right, List.of(new ItemStack(Items.SPECTRAL_ARROW, 64)));
        var tiers = List.of(MeowFletching.COPPER_QUIVER, MeowFletching.GOLD_QUIVER, MeowFletching.EMERALD_QUIVER, MeowFletching.ECHO_QUIVER);
        Item[] tops = {Items.COPPER_INGOT, Items.GOLD_INGOT, Items.EMERALD, Items.ECHO_SHARD};
        Item[] sides = {Items.COPPER_CHAIN.weathering().unaffected(), Items.ENDER_PEARL, Items.ENDER_PEARL, Items.ENDER_EYE};
        Item[] bases = {Items.LEATHER, Items.GOLD_INGOT, Items.ENDER_EYE, MeowFletching.ANCIENT_QUIVER_CLASP};
        for (int i = 0; i < tiers.size(); i++) {
            var top = new ItemStack(tops[i]);
            var side = new ItemStack(sides[i]);
            var base = new ItemStack(bases[i]);
            var corner = new ItemStack(i >= 2 ? Items.PHANTOM_MEMBRANE : Items.LEATHER);
            var grid = new java.util.ArrayList<>(List.of(top, top, top, i == 0 ? left : side,
                i == 0 ? side : left, i == 0 ? right : side, corner, base, corner));
            var input = CraftingInput.of(3, 3, grid);
            var recipe = recipes.getRecipeFor(RecipeType.CRAFTING, input, level).orElseThrow().value();
            if (i == 0) {
                var chainGrid = new java.util.ArrayList<>(grid);
                for (Item chain : Items.COPPER_CHAIN.asList()) {
                    chainGrid.set(4, new ItemStack(chain));
                    var chainInput = CraftingInput.of(3, 3, chainGrid);
                    var copperRecipe = recipes.getRecipeFor(RecipeType.CRAFTING, chainInput, level).orElseThrow().value();
                    context.assertTrue(copperRecipe.assemble(chainInput).is(MeowFletching.COPPER_QUIVER), "Copper quiver accepts " + chain);
                }
                chainGrid.set(4, new ItemStack(Items.IRON_CHAIN));
                context.assertFalse(recipe.matches(CraftingInput.of(3, 3, chainGrid), level), "The central chain must be copper");
            }
            var next = recipe.assemble(input);
            context.assertTrue(next.is(tiers.get(i)), "Craft the next tier in a crafting table");
            context.assertValueEqual(Quiver.slots(next), 2, "Distinct arrows keep their own pockets");
            context.assertValueEqual(Quiver.order(next), PocketOrder.FULLEST, "Keep the draw rule");
            context.assertValueEqual(next.getHoverName().getString(), "Trail quiver", "Keep the custom name");
            context.assertTrue(ItemStack.matches(Quiver.contents(next).get(0), named), "Keep named ammunition");
            context.assertValueEqual(Quiver.contents(next).get(1).getCount(), 64, "Keep the second pocket across storage strides");
            if (i >= 2) {
                int obsoleteSlot = i == 2 ? 6 : 7;
                var oldGrid = new java.util.ArrayList<>(grid);
                oldGrid.set(obsoleteSlot, new ItemStack(i == 2 ? Items.LEATHER : Items.ECHO_SHARD));
                context.assertFalse(recipe.matches(CraftingInput.of(3, 3, oldGrid), level), "Membrane corners and the master clasp are mandatory");
            }
            grid.set(i == 0 ? 3 : 4, new ItemStack(tiers.get(i)));
            context.assertFalse(recipe.matches(CraftingInput.of(3, 3, grid), level), "Require exactly the previous tier");
            left = next;
        }
        var a = new ItemStack(MeowFletching.QUIVER);
        var b = new ItemStack(MeowFletching.QUIVER);
        Quiver.changeLayout(a, 4);
        Quiver.changeLayout(b, 4);
        var copper = new ItemStack(Items.COPPER_INGOT);
        var leather = new ItemStack(Items.LEATHER);
        var testStack = new ItemStack(Items.ARROW, 4);
        Quiver.store(a, java.util.Collections.nCopies(4, testStack));
        Quiver.store(b, List.of(named.copyWithCount(7), new ItemStack(Items.SPECTRAL_ARROW, 8), new ItemStack(MeowFletching.WOODEN, 9)));
        var chain = new ItemStack(Items.COPPER_CHAIN.weathering().unaffected());
        var grid = CraftingInput.of(3, 3, List.of(copper, copper, copper, a, chain, b, leather, leather, leather));
        var copperRecipe = recipes.getRecipeFor(RecipeType.CRAFTING, grid, level).orElseThrow().value();
        var merged = copperRecipe.assemble(grid);
        context.assertValueEqual(Quiver.contents(merged).getFirst().getCount(), 16, "Merge partial stacks to give each variant a pocket");
        Quiver.store(b, List.of(named.copyWithCount(7), new ItemStack(Items.SPECTRAL_ARROW, 8),
            new ItemStack(MeowFletching.WOODEN, 9), new ItemStack(MeowFletching.FEATHERED, 3)));
        var crowded = CraftingInput.of(3, 3, List.of(copper, copper, copper, a, chain, b, leather, leather, leather));
        context.assertFalse(copperRecipe.matches(crowded, level), "Five distinct arrow types cannot fit in four pockets");
        context.assertValueEqual(Quiver.contents(b).get(3).getCount(), 3, "A failed recipe never changes its ingredients");
        context.succeed();
    }

    @GameTest
    public void tierPocketCapacities(GameTestHelper context) {
        var player = context.makeMockPlayer(GameType.SURVIVAL);
        var inventory = player.getInventory();
        var tiers = List.of(MeowFletching.QUIVER, MeowFletching.COPPER_QUIVER, MeowFletching.GOLD_QUIVER, MeowFletching.EMERALD_QUIVER, MeowFletching.ECHO_QUIVER);
        int[] limits = {64, 128, 192, 256, 512};
        for (int tier = 0; tier < tiers.size(); tier++) {
            var quiver = new ItemStack(tiers.get(tier));
            int cap = limits[tier];
            context.assertValueEqual(Quiver.totalCapacity(quiver), cap, "Correct total tier capacity");
            inventory.setItem(8, quiver);
            if (tier < 3) context.assertFalse(Quiver.changeLayout(quiver, 8), "Eight pockets require emerald or echo");
            for (int layout : Quiver.layouts(quiver)) {
                Quiver.changeLayout(quiver, layout);
                var menu = new QuiverMenu(1, inventory, new QuiverMenu.OpeningData(8, layout, cap));
                int perPocket = cap / layout;
                context.assertValueEqual(menu.slots.size(), 36 + layout, "One interactive slot per configured pocket");
                for (int i = 0; i < layout; i++) {
                    for (int placed = 0; placed < perPocket; placed += 64) {
                        menu.setCarried(new ItemStack(Items.ARROW, Math.min(64, perPocket - placed)));
                        menu.clicked(i, 0, ContainerInput.PICKUP, player);
                        context.assertTrue(menu.getCarried().isEmpty(), "Each deposit fits");
                    }
                    context.assertValueEqual(menu.getSlot(i).getItem().getCount(), perPocket, "Display the whole pocket in one slot");
                    context.assertValueEqual(Quiver.contents(quiver).get(i).getCount(), perPocket, "Save the whole pocket");
                }
                context.assertTrue(Quiver.cells(quiver).stream().allMatch(s -> s.getCount() <= 64), "Saved stacks fit the native slot size");
                if (perPocket > 64) {
                    menu.setCarried(new ItemStack(Items.SPECTRAL_ARROW));
                    menu.clicked(0, 0, ContainerInput.PICKUP, player);
                    context.assertTrue(menu.getCarried().is(Items.SPECTRAL_ARROW) && menu.getSlot(0).getItem().getCount() == perPocket,
                        "Cannot swap a different arrow for an oversized pocket");
                    inventory.setItem(0, ItemStack.EMPTY);
                    menu.clicked(0, 0, ContainerInput.SWAP, player);
                    context.assertValueEqual(inventory.getItem(0).getCount(), 64, "Hotbar withdrawal stays within stack size");
                    menu.setCarried(inventory.removeItemNoUpdate(0));
                    menu.clicked(0, 0, ContainerInput.PICKUP, player);
                }
                menu.setCarried(ItemStack.EMPTY);
                menu.clicked(0, 0, ContainerInput.PICKUP, player);
                context.assertValueEqual(menu.getCarried().getCount(), Math.min(64, perPocket), "Cursor takes at most one stack");
                menu.clicked(0, 0, ContainerInput.PICKUP, player);
                context.assertValueEqual(menu.getSlot(0).getItem().getCount(), perPocket, "Deposit back into the same slot");
                for (int n = 9; n < 36; n++) inventory.setItem(n, ItemStack.EMPTY);
                menu.clicked(0, 0, ContainerInput.QUICK_MOVE, player);
                context.assertTrue(menu.getSlot(0).getItem().isEmpty(), "Shift-click transfers a full pocket when inventory has room");
                context.assertTrue(inventory.getNonEquipmentItems().stream().allMatch(s -> s.getCount() <= s.getMaxStackSize()), "Player stacks stay legal");
                Quiver.store(quiver, List.of());
            }
        }
        var echo = inventory.getItem(8);
        Quiver.changeLayout(echo, 1);
        var ammo = new ItemStack(Items.ARROW, 512);
        Quiver.store(echo, List.of(ammo));
        var saved = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, context.getLevel().registryAccess());
        saved.store("quiver", ItemStack.CODEC, echo);
        var restored = TagValueInput.create(ProblemReporter.DISCARDING, context.getLevel().registryAccess(), saved.buildResult())
            .read("quiver", ItemStack.CODEC).orElseThrow();
        inventory.clearContent();
        inventory.setItem(8, restored);
        context.assertValueEqual(Quiver.contents(restored).getFirst().getCount(), 512, "All eight stacks survive saving and loading");
        var bow = new ItemStack(Items.BOW);
        player.setItemInHand(InteractionHand.MAIN_HAND, bow);
        bow.getItem().releaseUsing(bow, context.getLevel(), player, bow.getUseDuration(player) - 20);
        context.assertValueEqual(Quiver.contents(restored).getFirst().getCount(), 511, "A shot draws one arrow from the 512-arrow pocket");
        context.succeed();
    }

    @GameTest
    public void directionalQuiverDyes(GameTestHelper context) {
        var level = context.getLevel();
        var recipes = level.getServer().getRecipeManager();
        var quiver = new ItemStack(MeowFletching.EMERALD_QUIVER);
        Quiver.changeLayout(quiver, 8);
        quiver.set(MeowFletching.POCKET, 7);
        quiver.set(DataComponents.CUSTOM_NAME, Component.literal("Meadow quiver"));
        var contents = Quiver.contents(quiver);
        contents.set(7, new ItemStack(Items.SPECTRAL_ARROW, 32));
        Quiver.store(quiver, contents);
        var empty = ItemStack.EMPTY;
        var red = new ItemStack(Items.DYE.red());
        var green = new ItemStack(Items.DYE.green());
        var blue = new ItemStack(Items.DYE.blue());
        var yellow = new ItemStack(Items.DYE.yellow());
        var grid = CraftingInput.of(3, 3, List.of(empty, green, empty, yellow, quiver, red, empty, blue, empty));
        var recipe = recipes.getRecipeFor(RecipeType.CRAFTING, grid, level).orElseThrow().value();
        var result = recipe.assemble(grid);
        var paint = result.get(MeowFletching.QUIVER_PAINT);
        var expected = QuiverPaint.EMPTY.apply(QuiverPaint.Part.UPPER, net.minecraft.world.item.DyeColor.GREEN)
            .apply(QuiverPaint.Part.LOWER, net.minecraft.world.item.DyeColor.BLUE)
            .apply(QuiverPaint.Part.STRAP, net.minecraft.world.item.DyeColor.YELLOW)
            .apply(QuiverPaint.Part.BANDS, net.minecraft.world.item.DyeColor.RED);
        context.assertValueEqual(paint, expected, "All four cardinal directions dye the intended parts");
        context.assertTrue(!quiver.has(MeowFletching.QUIVER_PAINT) && result.getHoverName().equals(quiver.getHoverName()), "Preview preserves input and custom name");
        context.assertValueEqual(Quiver.selection(result), 7, "Painting keeps the eighth pocket selected");
        context.assertValueEqual(Quiver.contents(result).get(7).getCount(), 32, "Painting keeps the arrows");
        var coat = CraftingInput.of(2, 1, List.of(result, red));
        var twice = recipe.assemble(coat).get(MeowFletching.QUIVER_PAINT);
        context.assertTrue(!twice.equals(paint), "Another coat of red deepens the color");
        for (var part : List.of(QuiverPaint.Part.UPPER, QuiverPaint.Part.LOWER, QuiverPaint.Part.STRAP))
            context.assertValueEqual(twice.colors().get(part), paint.colors().get(part), "Other parts retain their exact colors");
        context.assertFalse(recipe.matches(CraftingInput.of(2, 2, List.of(result, empty, empty, blue)), level), "Ignore diagonal dye recipes");
        context.assertFalse(recipe.matches(CraftingInput.of(2, 2, List.of(result, red, blue, new ItemStack(Items.STICK))), level), "Do not consume unrelated items");
        context.assertFalse(recipe.matches(CraftingInput.of(2, 1, List.of(result, quiver)), level), "Two quivers cannot share a dye recipe");
        var shard = new ItemStack(Items.ECHO_SHARD);
        var eye = new ItemStack(Items.ENDER_EYE);
        var membrane = new ItemStack(Items.PHANTOM_MEMBRANE);
        var upgrade = CraftingInput.of(3, 3, List.of(shard, shard, shard, eye, result, eye, membrane,
            new ItemStack(MeowFletching.ANCIENT_QUIVER_CLASP), membrane));
        var echo = recipes.getRecipeFor(RecipeType.CRAFTING, upgrade, level).orElseThrow().value().assemble(upgrade);
        var saved = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, level.registryAccess());
        saved.store("dyed", ItemStack.CODEC, echo);
        var restored = TagValueInput.create(ProblemReporter.DISCARDING, level.registryAccess(), saved.buildResult()).read("dyed", ItemStack.CODEC).orElseThrow();
        context.assertTrue(restored.is(MeowFletching.ECHO_QUIVER) && paint.equals(restored.get(MeowFletching.QUIVER_PAINT)), "Colors survive upgrading and saving");
        context.assertValueEqual(Quiver.capacity(restored), 64, "The echo tier retains eight pockets");
        var player = context.makeMockPlayer(GameType.SURVIVAL);
        player.getInventory().setItem(8, restored);
        var bow = new ItemStack(Items.BOW);
        player.setItemInHand(InteractionHand.MAIN_HAND, bow);
        bow.getItem().releaseUsing(bow, level, player, bow.getUseDuration(player) - 20);
        context.assertValueEqual(Quiver.contents(restored).get(7).getCount(), 31, "Fire from pocket eight");
        Quiver.cycle(restored, true);
        context.assertValueEqual(Quiver.selection(restored), 0, "Cycling from pocket eight reaches pocket one");
        context.succeed();
    }

    @GameTest(maxTicks = 40)
    public void washQuiverInWaterCauldron(GameTestHelper context) {
        var level = context.getLevel();
        var pos = context.absolutePos(new BlockPos(1, 3, 1));
        var original = new ItemStack(MeowFletching.EMERALD_QUIVER);
        Quiver.changeLayout(original, 8);
        original.set(MeowFletching.POCKET_ORDER, PocketOrder.FULLEST);
        original.set(DataComponents.CUSTOM_NAME, Component.literal("River quiver"));
        Quiver.store(original, List.of(new ItemStack(Items.SPECTRAL_ARROW, 13)));
        var dyed = original.copy();
        var paint = QuiverPaint.EMPTY;
        for (var part : QuiverPaint.Part.values()) paint = paint.apply(part, net.minecraft.world.item.DyeColor.RED);
        dyed.set(MeowFletching.QUIVER_PAINT, paint);
        var player = context.makeMockServerPlayerInLevel();
        player.setGameMode(GameType.SURVIVAL);
        var hand = InteractionHand.MAIN_HAND;
        player.setItemInHand(hand, dyed.copy());
        var hit = new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false);
        level.setBlockAndUpdate(pos, Blocks.POWDER_SNOW_CAULDRON.defaultBlockState());
        player.gameMode.useItemOn(player, level, player.getItemInHand(hand), hand, hit);
        context.assertTrue(ItemStack.matches(dyed, player.getItemInHand(hand)), "Powder snow does not wash a quiver");
        level.setBlockAndUpdate(pos, Blocks.WATER_CAULDRON.defaultBlockState().setValue(LayeredCauldronBlock.LEVEL, 2));
        player.gameMode.useItemOn(player, level, player.getItemInHand(hand), hand, hit);
        context.assertTrue(ItemStack.matches(original, player.getItemInHand(hand)), "Using the cauldron removes only the four dyes");
        context.assertValueEqual(level.getBlockState(pos).getValue(LayeredCauldronBlock.LEVEL), 1, "One level of water per wash");
        player.gameMode.useItemOn(player, level, player.getItemInHand(hand), hand, hit);
        context.assertValueEqual(level.getBlockState(pos).getValue(LayeredCauldronBlock.LEVEL), 1, "Clean leather uses no water");
        var dropped = new ItemEntity(level, pos.getX() + .5, pos.getY() + 1.5, pos.getZ() + .5, dyed.copy());
        dropped.setDeltaMovement(Vec3.ZERO);
        dropped.setNeverPickUp();
        level.addFreshEntity(dropped);
        context.runAfterDelay(24, () -> {
            context.assertTrue(dropped.isAlive() && ItemStack.matches(original, dropped.getItem()), "A thrown quiver keeps its contents and settings");
            context.assertTrue(level.getBlockState(pos).is(Blocks.CAULDRON), "The final water level was used");
            dropped.discard();
            context.succeed();
        });
    }

    @GameTest
    public void quiverLayoutsAndLegacyItems(GameTestHelper context) {
        var quiver = new ItemStack(MeowFletching.QUIVER);
        var named = new ItemStack(Items.TIPPED_ARROW, 8);
        named.set(DataComponents.CUSTOM_NAME, Component.literal("Saved arrow"));
        quiver.set(MeowFletching.POCKET, 2);
        Quiver.store(quiver, List.of(new ItemStack(Items.ARROW, 16), ItemStack.EMPTY, named));
        context.assertValueEqual(Quiver.slots(quiver), 4, "Old divided quivers gain a fourth compartment");
        quiver.set(MeowFletching.COMPARTMENTS, 3);
        var preview = (Quiver.Preview) quiver.getTooltipImage().orElseThrow();
        context.assertValueEqual(preview.pockets().size(), 4, "Stored three-pocket layouts also gain a fourth compartment");
        context.assertValueEqual(preview.selected(), 2, "The selected pocket stays in place");
        context.assertTrue(ItemStack.matches(preview.pockets().get(2), named), "Custom ammunition survives migration");
        context.assertTrue(preview.pockets().get(1).isEmpty() && preview.pockets().get(3).isEmpty(), "Empty compartments stay empty");
        context.assertValueEqual(preview.pockets().getFirst().getCount(), 16, "The first stack stays in place");
        context.assertTrue(Quiver.changeLayout(quiver, 2), "Fits into two compartments");
        context.assertValueEqual(Quiver.capacity(quiver), 32, "Two-pocket capacity");
        context.assertFalse(Quiver.changeLayout(quiver, 1), "Incompatible arrow stacks cannot merge");

        var oldFour = new ItemStack(MeowFletching.QUIVER);
        oldFour.set(MeowFletching.COMPARTMENTS, 4);
        oldFour.set(MeowFletching.POCKET, 3);
        Quiver.store(oldFour, List.of(ItemStack.EMPTY, ItemStack.EMPTY, ItemStack.EMPTY, named));
        context.assertValueEqual(Quiver.capacity(oldFour), 16, "Existing four-pocket quivers gain space in each pocket");
        context.assertValueEqual(Quiver.selection(oldFour), 3, "Fourth pocket stays selected");
        context.assertTrue(ItemStack.matches(Quiver.contents(oldFour).get(3), named), "Fourth pocket keeps its stack");

        var single = new ItemStack(MeowFletching.QUIVER);
        Quiver.store(single, List.of(new ItemStack(Items.ARROW, 64)));
        context.assertValueEqual(Quiver.slots(single), 1, "An old single quiver stays single");
        context.assertTrue(Quiver.changeLayout(single, 2), "64 arrows fit in two compartments");
        context.assertValueEqual(Quiver.contents(single).get(1).getCount(), 32, "Exactly two full stacks");
        context.assertFalse(Quiver.changeLayout(single, 3), "Three compartments are no longer selectable");
        context.assertTrue(Quiver.changeLayout(single, 4), "64 arrows fit in four compartments");
        for (ItemStack pocket : Quiver.contents(single))
            context.assertValueEqual(pocket.getCount(), 16, "Each of the four compartments holds sixteen");
        context.assertTrue(Quiver.changeLayout(single, 1), "Can combine four full compartments");
        context.assertValueEqual(Quiver.contents(single).getFirst().getCount(), 64, "All arrows returned to one pocket");
        context.succeed();
    }

    @GameTest
    public void quiverPriorities(GameTestHelper context) {
        var player = context.makeMockPlayer(GameType.SURVIVAL);
        var inventory = player.getInventory();
        var bow = new ItemStack(Items.BOW);
        player.setItemInHand(InteractionHand.MAIN_HAND, bow);
        var belt = new ItemStack(MeowFletching.QUIVER);
        var pack = new ItemStack(MeowFletching.QUIVER);
        Quiver.changeLayout(pack, 4);
        Quiver.store(belt, List.of(new ItemStack(Items.ARROW, 4)));
        Quiver.store(pack, List.of(ItemStack.EMPTY, new ItemStack(Items.SPECTRAL_ARROW, 2),
            new ItemStack(MeowFletching.FEATHERED, 3)));
        pack.set(MeowFletching.POCKET_ORDER, PocketOrder.FIRST);
        inventory.setItem(3, belt);
        inventory.setItem(9, pack);
        context.assertTrue(player.getProjectile(bow).is(Items.ARROW), "Default order prefers the hotbar");
        player.setAttached(QuiverPriority.PREFERENCE, QuiverPriority.BACKPACK);
        context.assertTrue(player.getProjectile(bow).is(Items.SPECTRAL_ARROW), "Backpack first skips empty pocket zero");
        player.setAttached(QuiverPriority.PREFERENCE, QuiverPriority.FULLEST);
        context.assertTrue(player.getProjectile(bow).is(Items.SPECTRAL_ARROW), "Fullest quiver counts all pockets");
        pack.set(MeowFletching.POCKET_ORDER, PocketOrder.FULLEST);
        context.assertTrue(player.getProjectile(bow).is(MeowFletching.FEATHERED), "Fullest pocket can differ from first pocket");
        context.assertFalse(Quiver.cycle(pack, true), "An automatic quiver keeps its draw rule");
        bow.getItem().releaseUsing(bow, context.getLevel(), player, bow.getUseDuration(player) - 20);
        context.assertValueEqual(Quiver.contents(pack).get(2).getCount(), 2, "The shot spends only the chosen pocket");
        context.assertTrue(player.getProjectile(bow).is(Items.ARROW), "A tied total goes to the earlier inventory slot");
        player.setAttached(QuiverPriority.PREFERENCE, QuiverPriority.BACKPACK);
        context.assertTrue(player.getProjectile(bow).is(Items.SPECTRAL_ARROW), "Tied pockets choose the leftmost stack");
        inventory.setItem(3, ItemStack.EMPTY);
        player.setItemInHand(InteractionHand.OFF_HAND, belt);
        context.assertTrue(player.getProjectile(bow).is(Items.ARROW), "A usable held quiver takes priority");
        Quiver.store(belt, List.of());
        var crossbow = new ItemStack(Items.CROSSBOW);
        player.setItemInHand(InteractionHand.MAIN_HAND, crossbow);
        crossbow.getItem().use(context.getLevel(), player, InteractionHand.MAIN_HAND);
        crossbow.getItem().onUseTick(context.getLevel(), player, crossbow,
            crossbow.getUseDuration(player) - CrossbowItem.getChargeDuration(crossbow, player) - 1);
        context.assertTrue(crossbow.get(DataComponents.CHARGED_PROJECTILES).contains(Items.SPECTRAL_ARROW), "Crossbow skips the empty held quiver");
        context.assertValueEqual(Quiver.contents(pack).get(1).getCount(), 1, "Crossbow spends the correct pocket");
        context.assertValueEqual(Quiver.Preview.of(pack).selected(), 2, "Preview follows the new largest pocket");
        pack.set(MeowFletching.POCKET_ORDER, PocketOrder.FIRST);
        player.setItemInHand(InteractionHand.MAIN_HAND, bow);
        bow.getItem().releaseUsing(bow, context.getLevel(), player, bow.getUseDuration(player) - 20);
        context.assertValueEqual(Quiver.selection(pack), 2, "Sequential draw moves right after emptying a pocket");
        inventory.setItem(3, new ItemStack(MeowFletching.QUIVER));
        var other = inventory.getItem(3);
        Quiver.store(other, List.of(new ItemStack(Items.ARROW)));
        pack.set(MeowFletching.POCKET_ORDER, PocketOrder.MANUAL);
        context.assertTrue(player.getProjectile(bow).is(Items.ARROW), "An empty manually selected pocket falls back to another quiver");
        var secondPlayer = context.makeMockPlayer(GameType.SURVIVAL);
        context.assertTrue(secondPlayer.getAttachedOrElse(QuiverPriority.PREFERENCE, QuiverPriority.HOTBAR) == QuiverPriority.HOTBAR,
            "Priority belongs to the individual player");
        context.succeed();
    }

    @GameTest
    public void quiverSuppliesWeapons(GameTestHelper context) {
        var player = context.makeMockPlayer(GameType.SURVIVAL);
        var quiver = new ItemStack(MeowFletching.QUIVER);
        quiver.set(MeowFletching.POCKET, 0);
        var named = new ItemStack(Items.TIPPED_ARROW, 2);
        named.set(DataComponents.CUSTOM_NAME, Component.literal("Selected payload"));
        Quiver.store(quiver, List.of(new ItemStack(MeowFletching.FEATHERED, 3), named, ItemStack.EMPTY));
        player.getInventory().setItem(5, quiver);
        player.getInventory().setItem(1, new ItemStack(Items.ARROW, 4));
        var bow = new ItemStack(Items.BOW);
        player.setItemInHand(InteractionHand.MAIN_HAND, bow);
        context.assertTrue(player.getProjectile(bow).getItem() == MeowFletching.FEATHERED, "Selected quiver beats loose arrows");
        bow.getItem().releaseUsing(bow, context.getLevel(), player, bow.getUseDuration(player) - 1);
        context.assertValueEqual(Quiver.contents(quiver).get(0).getCount(), 3, "Cancelled short draw costs no ammo");
        bow.getItem().releaseUsing(bow, context.getLevel(), player, bow.getUseDuration(player) - 20);
        context.assertValueEqual(Quiver.contents(quiver).get(0).getCount(), 2, "Bow consumes exactly one selected arrow");
        Quiver.cycle(player);
        var crossbow = new ItemStack(Items.CROSSBOW);
        player.setItemInHand(InteractionHand.MAIN_HAND, crossbow);
        crossbow.getItem().use(context.getLevel(), player, InteractionHand.MAIN_HAND);
        crossbow.getItem().onUseTick(context.getLevel(), player, crossbow, crossbow.getUseDuration(player) - CrossbowItem.getChargeDuration(crossbow, player) - 1);
        Quiver.cycle(player);
        var charge = crossbow.get(DataComponents.CHARGED_PROJECTILES);
        context.assertTrue(charge != null && charge.contains(Items.TIPPED_ARROW), "Switching quiver pockets keeps the loaded bolt");
        context.assertTrue(ItemStack.isSameItemSameComponents(named, charge.items().getFirst().create()), "The charge preserves the arrow's components");
        context.assertValueEqual(Quiver.contents(quiver).get(1).getCount(), 1, "Crossbow loads exactly once");
        context.assertTrue(player.getProjectile(bow).getItem() == Items.ARROW, "An empty pocket falls back to loose arrows");
        context.succeed();
    }

    @GameTest
    public void flightAndImpact(GameTestHelper context) {
        Level world = context.getLevel();
        for (Item weapon : new Item[]{Items.BOW, Items.CROSSBOW}) {
            float speed = weapon == Items.BOW ? 3.0f : 3.15f;
            for (ArrowParts parts : ArrowParts.values()) {
                context.assertTrue(((ProjectileWeaponItem) weapon).getAllSupportedProjectiles().test(new ItemStack(parts.item)),
                    "Weapon must accept " + parts.item);
                var shot = new TestShot(world, parts.item, weapon);
                var vanilla = new TestShot(world, Items.ARROW, weapon);
                Vec3 expected = vanilla.sample(speed, parts.feathered ? 1 : 2);
                if (!parts.feathered) expected = expected.scale(0.75);
                context.assertTrue(expected.distanceToSqr(shot.sample(speed, 1)) < 0.000000001,
                    "Wrong speed or spread for " + parts.item);
                for (boolean crit : new boolean[]{false, true}) {
                    float baseline = vanilla.hit(world, speed, crit);
                    float damage = shot.hit(world, speed, crit);
                    float expectedMultiplier = !parts.tipped ? 0.5f : parts.material.damage * switch (parts.shape) {
                        case BASIC -> 1.0f;
                        case BARBED -> 2.0f;
                        case PIERCING -> 0.55f;
                    };
                    context.assertTrue(Math.abs(damage - baseline * expectedMultiplier) < 0.0001f,
                        "Wrong damage for " + parts.item + " with " + weapon);
                }
            }
        }
        context.succeed();
    }

    @GameTest
    public void projectileAppearanceSurvivesReload(GameTestHelper context) {
        for (ArrowParts part : ArrowParts.values()) {
            Arrow arrow = new TestShot(context.getLevel(), part.item, Items.BOW);
            context.assertTrue(((ArrowAppearance) arrow).meow$visibleArrow() == part, "New arrow " + part);
            var saved = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, context.getLevel().registryAccess());
            arrow.saveWithoutId(saved);
            var restored = new Arrow(EntityTypes.ARROW, context.getLevel());
            restored.load(TagValueInput.create(ProblemReporter.DISCARDING, context.getLevel().registryAccess(), saved.buildResult()));
            context.assertTrue(((ArrowAppearance) restored).meow$visibleArrow() == part, "Restored arrow " + part);
        }
        context.succeed();
    }

    @GameTest
    public void findPatterns(GameTestHelper context) {
        var level = context.getLevel();
        var loot = level.getServer().reloadableRegistries().getLootTable(net.minecraft.world.level.storage.loot.BuiltInLootTables.PILLAGER_OUTPOST);
        var params = new net.minecraft.world.level.storage.loot.LootParams.Builder(level)
            .withParameter(net.minecraft.world.level.storage.loot.parameters.LootContextParams.ORIGIN, Vec3.ZERO)
            .create(net.minecraft.world.level.storage.loot.parameters.LootContextParamSets.CHEST);
        var ops = level.registryAccess().createSerializationContext(com.mojang.serialization.JsonOps.INSTANCE);
        var definition = net.minecraft.world.level.storage.loot.LootTable.DIRECT_CODEC.encodeStart(ops, loot).getOrThrow();
        context.assertTrue(definition.toString().contains("meow_fletching:piercing_pattern"), "Outpost loot is missing its pattern: " + definition);
        int drops = 0;
        for (long seed = 1; seed <= 48; seed++) {
            if (loot.getRandomItems(params, seed * 0x9E3779B97F4A7C15L).stream().anyMatch(stack -> stack.is(MeowFletching.PIERCING_PATTERN))) drops++;
        }
        context.assertTrue(drops > 0 && drops < 48, "Outpost chest pattern rolls: " + drops + "/48");
        for (var upgrade : List.of(ShaftUpgrade.EMBER_TRAIL, ShaftUpgrade.RIFT_STRIKE, ShaftUpgrade.CROSSWIND)) {
            var key = switch (upgrade) {
                case EMBER_TRAIL -> net.minecraft.world.level.storage.loot.BuiltInLootTables.NETHER_BRIDGE;
                case RIFT_STRIKE -> net.minecraft.world.level.storage.loot.BuiltInLootTables.END_CITY_TREASURE;
                case CROSSWIND -> net.minecraft.world.level.storage.loot.BuiltInLootTables.TRIAL_CHAMBERS_ENTRANCE;
                default -> throw new AssertionError(upgrade);
            };
            var table = level.getServer().reloadableRegistries().getLootTable(key);
            int found = 0;
            for (long seed = 1; seed <= 48; seed++)
                if (table.getRandomItems(params, seed * 0x9E3779B97F4A7C15L).stream().anyMatch(stack -> stack.is(BlueprintShelf.pattern(upgrade.shelfSlot)))) found++;
            context.assertTrue(found > 0 && found < 48, "Shaft scroll obtainable in " + key);
        }
        context.succeed();
    }

    @GameTest(maxTicks = 40)
    public void embersFallFromFlight(GameTestHelper context) {
        var level = context.getLevel();
        var floor = context.absolutePos(new BlockPos(1, 1, 1));
        for (int i = 0; i < 4; i++) {
            var pos = floor.offset(i, 0, 0);
            level.setBlockAndUpdate(pos, Blocks.OAK_PLANKS.defaultBlockState());
            level.setBlockAndUpdate(pos.above(), Blocks.AIR.defaultBlockState());
            level.setBlockAndUpdate(pos.above(2), Blocks.AIR.defaultBlockState());
        }
        for (int seed = 0; seed < 16; seed++) {
            var shot = new TestShot(level, ArrowParts.BLAZE_COMPLETE.item, Items.BOW);
            shot.setPos(Vec3.atCenterOf(floor.above(2)));
            shot.setDeltaMovement(3, 0, 0);
            shot.getRandom().setSeed(seed);
            shot.tick();
        }
        context.runAfterDelay(12, () -> {
            for (int i = 0; i < 4; i++)
                context.assertFalse(level.getBlockState(floor.offset(i, 1, 0)).is(Blocks.FIRE), "Base Blaze shots cannot shed embers");
            fireAttunedShots(level, floor);
        });
        context.runAfterDelay(24, () -> {
            boolean fire = false;
            for (int i = 0; i < 4; i++) fire |= level.getBlockState(floor.offset(i, 1, 0)).is(Blocks.FIRE);
            context.assertTrue(fire, "An ember from actual horizontal flight must reach the floor");
            context.succeed();
        });
    }

    private static void fireAttunedShots(Level level, BlockPos floor) {
        for (int seed = 0; seed < 16; seed++) {
            var shot = new TestShot(level, ShaftUpgrade.EMBER_TRAIL.upgrade(new ItemStack(ArrowParts.BLAZE_COMPLETE.item)).result(), Items.BOW);
            shot.setPos(Vec3.atCenterOf(floor.above(2)));
            shot.setDeltaMovement(3, 0, 0);
            shot.getRandom().setSeed(seed);
            shot.tick();
        }

    }

    @GameTest
    public void shootElementalArrowsFromQuiver(GameTestHelper context) {
        var level = context.getLevel();
        var player = context.makeMockPlayer(GameType.SURVIVAL);
        player.setPos(Vec3.atCenterOf(context.absolutePos(new BlockPos(1, 2, 1))));
        var quiver = new ItemStack(MeowFletching.QUIVER);
        player.getInventory().setItem(5, quiver);
        for (var weapon : new Item[]{Items.BOW, Items.CROSSBOW}) {
            for (var parts : new ArrowParts[]{ArrowParts.END_PIERCING, ArrowParts.BLAZE_BARBED, ArrowParts.BREEZE_COMPLETE, ArrowParts.COPPER_COMPLETE}) {
                var ammo = new ItemStack(parts.item, 4);
                if (parts == ArrowParts.BREEZE_COMPLETE) ammo = ShaftUpgrade.CROSSWIND.upgrade(ammo).result();
                Quiver.store(quiver, List.of(ammo));
                var stack = new ItemStack(weapon);
                player.setItemInHand(InteractionHand.MAIN_HAND, stack);
                weapon.use(level, player, InteractionHand.MAIN_HAND);
                if (weapon instanceof CrossbowItem crossbow) {
                    weapon.onUseTick(level, player, stack, stack.getUseDuration(player) - CrossbowItem.getChargeDuration(stack, player) - 1);
                    crossbow.performShooting(level, player, InteractionHand.MAIN_HAND, stack, 3.15f, 1, null);
                } else weapon.releaseUsing(stack, level, player, stack.getUseDuration(player) - 20);
                var arrows = level.getEntitiesOfClass(Arrow.class, player.getBoundingBox().inflate(3),
                    shot -> shot.getOwner() == player && shot.getPickupItemStackOrigin().is(parts.item));
                context.assertValueEqual(arrows.size(), 1, "Weapon spawns the selected elemental arrow");
                if (parts == ArrowParts.BREEZE_COMPLETE) {
                    var shot = arrows.getFirst();
                    context.assertTrue(ShaftUpgrade.CROSSWIND.active(shot.getPickupItemStackOrigin())
                        && Math.abs(shot.getGravity() - 0.025) < 0.000001, "Crosswind survives drawing from a quiver with " + weapon);
                }
                context.assertValueEqual(Quiver.contents(quiver).getFirst().getCount(), 3, "Consumes one arrow");
                arrows.getFirst().discard();
                player.stopUsingItem();
            }
        }
        context.succeed();
    }

    @GameTest
    public void elementalShafts(GameTestHelper context) {
        var level = context.getLevel();
        for (var weapon : new Item[]{Items.BOW, Items.CROSSBOW}) {
            var ordinary = new TestShot(level, Items.ARROW, weapon);
            var end = new TestShot(level, ArrowParts.END_COMPLETE.item, weapon);
            context.assertTrue(end.isNoGravity() && !ordinary.isNoGravity(), "Gravity depends on shaft");
            var enderman = new net.minecraft.world.entity.monster.Enderman(EntityTypes.ENDERMAN, level);
            float health = enderman.getHealth();
            ordinary.strike(enderman);
            context.assertValueEqual(enderman.getHealth(), health, "Ordinary arrow is dodged");
            end.strike(enderman);
            context.assertTrue(enderman.getHealth() < health, "End arrow damages Enderman");
            var blaze = new TestShot(level, ArrowParts.BLAZE_COMPLETE.item, weapon);
            var cow = new Cow(EntityTypes.COW, level);
            blaze.strike(cow);
            context.assertTrue(cow.isOnFire(), "Blaze arrow ignites its target");
            var floor = context.absolutePos(new BlockPos(1, 1, 1));
            level.setBlockAndUpdate(floor, Blocks.OAK_PLANKS.defaultBlockState());
            level.setBlockAndUpdate(floor.above(), Blocks.AIR.defaultBlockState());
            new TestShot(level, ArrowParts.BLAZE_COMPLETE.item, weapon).strikeBlock(
                new net.minecraft.world.phys.BlockHitResult(Vec3.atCenterOf(floor).add(0, 0.5, 0), net.minecraft.core.Direction.UP, floor, false));
            context.assertTrue(level.getBlockState(floor.above()).is(Blocks.FIRE), "Blaze arrow ignites impact face");
        }
        context.succeed();
    }

    @GameTest
    public void slowEndArrowBecomesOneItem(GameTestHelper context) {
        var level = context.getLevel();
        var pos = Vec3.atCenterOf(context.absolutePos(new BlockPos(1, 2, 1)));
        var bounds = net.minecraft.world.phys.AABB.ofSize(pos, 4, 4, 4);
        var ammo = new ItemStack(ArrowParts.END_PIERCING.item);
        ammo = ShaftUpgrade.RIFT_STRIKE.upgrade(ammo).result();
        ammo.set(DataComponents.CUSTOM_NAME, Component.literal("Recovered arrow"));
        var shot = new Arrow(level, pos.x, pos.y, pos.z, ammo, new ItemStack(Items.BOW));
        shot.pickup = Arrow.Pickup.ALLOWED;
        shot.setDeltaMovement(0.203, 0, 0);
        level.addFreshEntity(shot);
        shot.tick();
        context.assertFalse(shot.isRemoved(), "Above the threshold an end arrow continues flying");
        shot.tick();
        context.assertTrue(shot.isRemoved(), "Air drag carries the end arrow below the drop speed");
        var drops = level.getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, bounds);
        context.assertValueEqual(drops.size(), 1, "One dropped item");
        var recovered = drops.getFirst().getItem();
        context.assertTrue(recovered.getCount() == 1 && ItemStack.isSameItemSameComponents(ammo, recovered),
            "The item keeps the head, end shaft and custom name");
        drops.getFirst().discard();
        for (var mode : new Arrow.Pickup[]{Arrow.Pickup.CREATIVE_ONLY, Arrow.Pickup.DISALLOWED}) {
            var extra = new Arrow(level, pos.x, pos.y, pos.z, ammo, new ItemStack(Items.CROSSBOW));
            extra.pickup = mode;
            extra.setDeltaMovement(0.1, 0, 0);
            level.addFreshEntity(extra);
            extra.tick();
            context.assertTrue(extra.isRemoved(), "Unrecoverable slow shot expires");
        }
        context.assertTrue(level.getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, bounds).isEmpty(),
            "Unrecoverable arrows cannot create ammunition");
        var floor = context.absolutePos(new BlockPos(1, 1, 1));
        level.setBlockAndUpdate(floor, Blocks.STONE.defaultBlockState());
        var embedded = new TestShot(level, ArrowInlays.apply(new ItemStack(ArrowParts.END_COMPLETE.item), new ItemStack(Items.RESIN_CLUMP)).result(), Items.BOW);
        embedded.setPos(pos);
        embedded.setDeltaMovement(0, -1, 0);
        level.addFreshEntity(embedded);
        embedded.tick();
        embedded.tick();
        context.assertTrue(!embedded.isRemoved() && embedded.embedded(), "An embedded arrow keeps ordinary pickup");
        context.succeed();
    }

    private static final class TestShot extends Arrow {
        boolean embedded() { return isInGround(); }
        void strike(LivingEntity target) {
            sample(3, 0);
            onHitEntity(new EntityHitResult(target));
        }

        void strikeBlock(net.minecraft.world.phys.BlockHitResult hit) { onHitBlock(hit); }

        TestShot(Level world, Item arrow, Item weapon) {
            this(world, new ItemStack(arrow), weapon);
        }

        TestShot(Level world, ItemStack ammo, Item weapon) {
            super(world, 0, 64, 0, ammo, new ItemStack(weapon));
        }

        Vec3 sample(float speed, float spread) {
            random.setSeed(42);
            shoot(1, 0, 0, speed, spread);
            return getDeltaMovement();
        }

        float hit(Level world, float speed, boolean critical) {
            sample(speed, 0);
            setCritArrow(critical);
            LivingEntity target = new Cow(EntityTypes.COW, world);
            target.getAttribute(Attributes.MAX_HEALTH).setBaseValue(100);
            target.setHealth(100);
            float health = target.getHealth();
            onHitEntity(new EntityHitResult(target));
            return health - target.getHealth();
        }
    }
}
