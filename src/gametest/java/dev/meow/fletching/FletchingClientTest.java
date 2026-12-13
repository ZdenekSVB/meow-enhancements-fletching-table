package dev.meow.fletching;

import dev.meow.fletching.client.ArrowVisuals;
import dev.meow.fletching.client.CrossbowPayloadRenderer;
import dev.meow.fletching.client.CrossbowUnlockToast;
import dev.meow.fletching.client.FletchingScreen;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.creativetab.v1.FabricCreativeModeInventoryScreen;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.world.level.GameType;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import dev.meow.fletching.test.mixin.TestArrowRendererAccessor;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.entity.TippableArrowRenderer;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.data.AtlasIds;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.projectile.arrow.Arrow;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.item.component.ChargedProjectiles;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.core.Direction;
import org.lwjgl.sdl.SDLVideo;

public final class FletchingClientTest implements FabricClientGameTest {
    public static int woodenBreakBursts;
    @Override
    public void runTest(ClientGameTestContext context) {
        context.runOnClient(client -> {
            if ((SDLVideo.SDL_GetWindowFlags(client.getWindow().handle()) & SDLVideo.SDL_WINDOW_HIDDEN) == 0)
                throw new AssertionError("Test window must be hidden");
            if (!"null".equals(System.getenv("ALSOFT_DRIVERS"))) throw new AssertionError("Expected silent audio");
        });
        choosePriority(context, "Main inventory first");
        try (var world = context.worldBuilder().create()) {
            context.waitFor(client -> client.player != null && client.level != null);
            int markedMob = world.getServer().computeOnServer(server -> {
                var player = server.getPlayerList().getPlayers().getFirst();
                var level = player.level();
                var cow = new net.minecraft.world.entity.animal.cow.Cow(net.minecraft.world.entity.EntityTypes.COW, level);
                var ahead = player.getLookAngle().multiply(1, 0, 1).normalize().scale(3);
                cow.setPos(player.position().add(ahead).add(0, 0.65, 0));
                cow.setYRot(player.getYRot() + 90);
                cow.setYHeadRot(player.getYRot() + 90); // MC 26.4 aims by head rotation, and test players spawn with a random one.
                cow.yBodyRot = cow.getYRot();
                cow.setNoGravity(true);
                cow.setNoAi(true);
                level.addFreshEntity(cow);
                var ammo = ArrowInlays.apply(new ItemStack(ArrowParts.END_COMPLETE.item), new ItemStack(Items.RESIN_CLUMP)).result();
                var point = cow.position().add(ahead.normalize().scale(-0.4)).add(0, 0.8, 0);
                var shot = new Arrow(level, point.x, point.y, point.z, ammo, new ItemStack(Items.BOW)) {
                    void hit() { onHitEntity(new net.minecraft.world.phys.EntityHitResult(cow, point)); }
                };
                shot.pickup = Arrow.Pickup.ALLOWED;
                shot.setDeltaMovement(ahead.normalize().add(0.5, 0.1, 0));
                shot.hit();
                return cow.getId();
            });
            context.waitFor(client -> client.level.getEntity(markedMob) instanceof net.minecraft.world.entity.Mob mob
                && mob.getAttachedOrElse(EmbeddedArrows.MARKS, java.util.List.of()).size() == 1);
            context.waitTicks(12);
            context.takeScreenshot("recoverable-arrow-on-mob");
            context.runOnClient(client -> woodenBreakBursts = 0);
            world.getServer().runOnServer(server -> {
                var level = server.getPlayerList().getPlayers().getFirst().level();
                var cow = (net.minecraft.world.entity.Mob) level.getEntity(markedMob);
                var point = cow.position().add(0, 0.8, -0.4);
                var shot = new Arrow(level, point.x, point.y, point.z, new ItemStack(MeowFletching.WOODEN), new ItemStack(Items.BOW)) {
                    void hit() { onHitEntity(new net.minecraft.world.phys.EntityHitResult(cow, point)); }
                };
                cow.damageCooldownTime = 0;
                shot.pickup = Arrow.Pickup.ALLOWED;
                shot.setDeltaMovement(0, 0, 0.7);
                shot.getRandom().setSeed(42);
                shot.hit();
                if (cow.getAttachedOrElse(EmbeddedArrows.MARKS, java.util.List.of()).size() != 1)
                    throw new AssertionError("Broken wooden arrow must not add a lodged arrow");
            });
            context.waitFor(client -> woodenBreakBursts == 1);
            world.getServer().runOnServer(server -> {
                var level = server.getPlayerList().getPlayers().getFirst().level();
                var cow = level.getEntity(markedMob);
                var pos = cow.blockPosition().relative(Direction.EAST);
                level.setBlockAndUpdate(pos, Blocks.STONE.defaultBlockState());
                var hit = new BlockHitResult(Vec3.atCenterOf(pos).add(-0.5, 0, 0), Direction.WEST, pos, false);
                for (int seed = 0; seed < 64; seed++) {
                    var shot = new Arrow(level, cow.getX(), cow.getY(), cow.getZ(), new ItemStack(MeowFletching.WOODEN), new ItemStack(Items.BOW)) {
                        void hitBlock() { onHitBlock(hit); }
                    };
                    shot.setDeltaMovement(0.7, 0, 0);
                    shot.getRandom().setSeed(seed);
                    shot.hitBlock();
                    if (shot.isRemoved()) return;
                }
                throw new AssertionError("Expected a wooden shaft to break on stone");
            });
            context.waitFor(client -> woodenBreakBursts == 2);
            world.getServer().runOnServer(server -> {
                var level = server.getPlayerList().getPlayers().getFirst().level();
                var cow = level.getEntity(markedMob);
                level.removeBlock(cow.blockPosition().relative(Direction.EAST), false);
                cow.discard();
            });
            int golemId = world.getServer().computeOnServer(server -> {
                var player = server.getPlayerList().getPlayers().getFirst();
                var level = player.level();
                var forward = player.getLookAngle().multiply(1, 0, 1).normalize();
                var golem = new net.minecraft.world.entity.animal.golem.IronGolem(net.minecraft.world.entity.EntityTypes.IRON_GOLEM, level);
                golem.snapTo(player.position().add(forward.scale(3.3)), player.getYRot() + 160, 0);
                golem.setYHeadRot(golem.getYRot());
                golem.setYBodyRot(golem.getYRot());
                golem.setNoAi(true);
                level.addFreshEntity(golem);
                return golem.getId();
            });
            context.waitFor(client -> client.level.getEntity(golemId) != null);
            context.waitTicks(30);
            world.getServer().runOnServer(server -> {
                var player = server.getPlayerList().getPlayers().getFirst();
                var level = player.level();
                var golem = (net.minecraft.world.entity.Mob)level.getEntity(golemId);
                var forward = player.getLookAngle().multiply(1, 0, 1).normalize();
                var side = new Vec3(forward.z, 0, -forward.x);
                var ammo = new ItemStack(ArrowParts.END_COMPLETE.item);
                var shot = new Arrow(level, golem.getX(), golem.getY(), golem.getZ(), ammo, null);
                shot.setDeltaMovement(forward.add(side.scale(-0.9)).add(0, -0.12, 0));
                var marks = new java.util.ArrayList<EmbeddedArrows.Mark>();
                for (var offset : new Vec3[]{new Vec3(0.13, 2.51, -0.64), new Vec3(0.37, 1.74, -0.68), new Vec3(-0.66, 1.47, -0.45)}) {
                    var point = golem.position().add(side.scale(offset.x)).add(forward.scale(offset.z)).add(0, offset.y, 0);
                    marks.add(EmbeddedArrows.Mark.at(shot, golem, point));
                }
                golem.setAttached(EmbeddedArrows.MARKS, java.util.List.copyOf(marks));
            });
            context.waitFor(client -> client.level.getEntity(golemId) instanceof net.minecraft.world.entity.Mob mob
                && mob.getAttachedOrElse(EmbeddedArrows.MARKS, java.util.List.of()).size() == 3);
            context.waitTicks(12);
            context.takeScreenshot("golem-arrow-contacts");
            world.getServer().runOnServer(server -> server.getPlayerList().getPlayers().getFirst().level().getEntity(golemId).discard());
            var testDye = new ItemStack(Items.DYE.red());
            var testTool = new ItemStack(Items.IRON_PICKAXE);
            context.runOnClient(client -> {
                if (CrossbowUnlock.missing(client.player, testDye) != CrossbowUnlock.DYES
                    || CrossbowUnlock.missing(client.player, testTool) != CrossbowUnlock.TOOLS)
                    throw new AssertionError("New players start with both payloads locked");
            });
            world.getServer().runOnServer(server ->
                PayloadTest.setProgress(server.getPlayerList().getPlayers().getFirst(), "whos_the_pillager_now", true));
            context.waitFor(client -> CrossbowUnlock.missing(client.player, testDye) == null
                && CrossbowUnlock.missing(client.player, testTool) == CrossbowUnlock.TOOLS
                && client.gui.toastManager().getToast(CrossbowUnlockToast.class, CrossbowUnlock.DYES) != null);
            world.getServer().runOnServer(server -> {
                var player = server.getPlayerList().getPlayers().getFirst();
                PayloadTest.setProgress(player, "whos_the_pillager_now", false);
                PayloadTest.setProgress(player, "two_birds_one_arrow", true);
            });
            context.waitFor(client -> CrossbowUnlock.missing(client.player, testDye) == CrossbowUnlock.DYES
                && CrossbowUnlock.missing(client.player, testTool) == null
                && client.gui.toastManager().getToast(CrossbowUnlockToast.class, CrossbowUnlock.TOOLS) != null);
            context.waitTicks(18);
            context.takeScreenshot("crossbow-unlocks");
            world.getServer().waitFor(server -> server.getPlayerList().getPlayers().getFirst()
                .getAttached(QuiverPriority.PREFERENCE) == QuiverPriority.BACKPACK);
            choosePriority(context, "Hotbar first");
            world.getServer().waitFor(server -> server.getPlayerList().getPlayers().getFirst()
                .getAttached(QuiverPriority.PREFERENCE) == QuiverPriority.HOTBAR);
            int toolId = world.getServer().computeOnServer(server -> {
                var player = server.getPlayerList().getPlayers().getFirst();
                var axe = new CrossbowPayload(player.level(), player, new ItemStack(Items.IRON_AXE));
                axe.setPos(player.position().add(0, 3, 0));
                axe.setNoGravity(true);
                axe.setDeltaMovement(0.05, 0, 0);
                player.level().addFreshEntity(axe);
                return axe.getId();
            });
            context.waitFor(client -> client.level.getEntity(toolId) instanceof CrossbowPayload shot && shot.getItem().is(Items.IRON_AXE));
            context.runOnClient(client -> {
                var atlas = client.getAtlasManager().getAtlasOrThrow(AtlasIds.ITEMS);
                var axe = (CrossbowPayload) client.level.getEntity(toolId);
                var toolRenderer = (CrossbowPayloadRenderer) client.getEntityRenderDispatcher().getRenderer(axe);
                var toolState = toolRenderer.createRenderState();
                toolRenderer.extractRenderState(axe, toolState, 0);
                var axeSprite = toolState.item.pickParticleMaterial(RandomSource.create(1));
                if (axeSprite == null || !axeSprite.sprite().contents().name().equals(Identifier.parse("minecraft:item/iron_axe")))
                    throw new AssertionError("The flying tool must use the actual loaded item's model");
                checkQuiverSprites(client);
                CreativeModeTabs.tryRebuildTabContents(client.level.enabledFeatures(), false, client.level.registryAccess());
                var tab = BuiltInRegistries.CREATIVE_MODE_TAB.getValue(MeowFletching.CREATIVE_TAB);
                var displayed = tab.getDisplayItems().stream().map(ItemStack::getItem).toList();
                var arrows = BuiltInRegistries.CREATIVE_MODE_TAB.getValue(MeowFletching.ARROWS_TAB).getDisplayItems();
                if (displayed.stream().anyMatch(item -> ArrowParts.appearance(item) != null)
                    || arrows.stream().anyMatch(stack -> ArrowParts.appearance(stack.getItem()) == null))
                    throw new AssertionError("Equipment and arrow tabs overlap");
                for (var parts : ArrowParts.values()) {
                    var stack = new ItemStack(parts.item);
                    var upgrade = ShaftUpgrade.forMaterial(stack);
                    if (arrows.stream().noneMatch(entry -> ItemStack.matches(entry, stack))
                        || (upgrade != null && arrows.stream().noneMatch(entry -> entry.is(parts.item) && upgrade.active(entry))))
                        throw new AssertionError("Arrow tab missing " + parts);
                }
                for (var item : BuiltInRegistries.ITEM) {
                    var itemId = BuiltInRegistries.ITEM.getKey(item);
                    if (!itemId.getNamespace().equals(MeowFletching.ID)) continue;
                    if (ArrowParts.appearance(item) == null && !displayed.contains(item))
                        throw new AssertionError("Missing from equipment tab: " + itemId);
                    if (item != MeowFletching.QUIVER)
                        checkRenderedSprite(client, new ItemStack(item), itemId.withPath(path -> "item/" + path));
                }
                for (ArrowParts parts : ArrowParts.values()) {
                    var crossbow = new ItemStack(Items.CROSSBOW);
                    crossbow.set(DataComponents.CHARGED_PROJECTILES, ChargedProjectiles.of(new ItemStackTemplate(parts.item)));
                    var id = ArrowVisuals.nockedModel(crossbow, null);
                    if (id == null) throw new AssertionError("Missing charged crossbow model for " + parts);
                    checkRenderedSprite(client, crossbow, id);
                    for (String pose : new String[]{"crossbow", "bow_0", "bow_1", "bow_2"}) {
                        var spriteId = id.withPath(id.getPath().replaceFirst("crossbow$", pose));
                        var sprite = atlas.getSprite(spriteId);
                        if (!sprite.contents().name().equals(spriteId)) throw new AssertionError("Missing sprite " + spriteId);
                    }
                    if (client.getResourceManager().getResource(ArrowVisuals.projectile(parts)).isEmpty())
                        throw new AssertionError("Missing projectile texture " + parts);
                }
            });
            for (ArrowParts parts : ArrowParts.values()) {
                int entityId = world.getServer().computeOnServer(server -> {
                    var player = server.getPlayerList().getPlayers().getFirst();
                    var level = player.level();
                    var ammo = new ItemStack(parts.item);
                    boolean crosswind = parts == ArrowParts.BREEZE_COMPLETE;
                    if (crosswind) ammo = ShaftUpgrade.CROSSWIND.upgrade(ammo).result();
                    var arrow = new Arrow(level, player.getX(), player.getY() + 3, player.getZ(), ammo, new ItemStack(Items.BOW));
                    arrow.setNoGravity(!crosswind);
                    if (parts.body == ArrowParts.Body.END) arrow.setDeltaMovement(0.4, 0, 0);
                    level.addFreshEntity(arrow);
                    return arrow.getId();
                });
                context.waitFor(client -> client.level.getEntity(entityId) instanceof Arrow arrow
                    && ((ArrowAppearance) arrow).meow$visibleArrow() == parts
                    && (parts != ArrowParts.BREEZE_COMPLETE || Math.abs(arrow.getGravity() - 0.025) < 0.000001));
                context.runOnClient(client -> {
                    Arrow arrow = (Arrow) client.level.getEntity(entityId);
                    var renderer = (TippableArrowRenderer) client.getEntityRenderDispatcher().getRenderer(arrow);
                    var state = renderer.createRenderState();
                    renderer.extractRenderState(arrow, state, 1);
                    if (!ArrowVisuals.projectile(parts).equals(((TestArrowRendererAccessor) renderer).meow$texture(state)))
                        throw new AssertionError("Incorrect rendered projectile for " + parts);
                    var bow = new ItemStack(Items.BOW);
                    client.player.setItemInHand(InteractionHand.MAIN_HAND, bow);
                    client.player.setItemInHand(InteractionHand.OFF_HAND, new ItemStack(parts.item));
                    client.player.startUsingItem(InteractionHand.MAIN_HAND);
                    var bowId = ArrowVisuals.nockedModel(bow, client.player);
                    if (bowId == null || !bowId.getPath().endsWith("_bow_0"))
                        throw new AssertionError("Missing drawn bow for " + parts);
                    checkRenderedSprite(client, bow, bowId);
                    client.player.stopUsingItem();
                });
            }
            world.getServer().runOnServer(server -> {
                var player = server.getPlayerList().getPlayers().getFirst();
                var level = player.level();
                var pos = player.blockPosition().relative(Direction.NORTH);
                level.setBlockAndUpdate(pos, Blocks.CRAFTING_TABLE.defaultBlockState());
                level.getBlockState(pos).useWithoutItem(level, player, new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false));
                var grid = ((net.minecraft.world.inventory.CraftingMenu) player.containerMenu).getInputGridSlots();
                grid.get(4).set(new ItemStack(MeowFletching.GOLD_QUIVER));
                grid.get(1).set(new ItemStack(Items.DYE.green()));
                grid.get(7).set(new ItemStack(Items.DYE.blue()));
                grid.get(3).set(new ItemStack(Items.DYE.yellow()));
                grid.get(5).set(new ItemStack(Items.DYE.red()));
                player.containerMenu.broadcastChanges();
            });
            context.waitFor(client -> client.player.containerMenu instanceof net.minecraft.world.inventory.CraftingMenu menu
                && menu.getResultSlot().getItem().has(MeowFletching.QUIVER_PAINT));
            context.getInput().setCursorPos(0, 0);
            context.waitTicks(5);
            context.takeScreenshot("quiver-four-dyes");
            world.getServer().runOnServer(server -> {
                var player = server.getPlayerList().getPlayers().getFirst();
                var menu = (net.minecraft.world.inventory.CraftingMenu) player.containerMenu;
                menu.clicked(0, 0, ContainerInput.PICKUP, player);
                if (!menu.getCarried().has(MeowFletching.QUIVER_PAINT) || menu.getInputGridSlots().stream().anyMatch(slot -> slot.hasItem()))
                    throw new AssertionError("Taking the painted quiver consumes each ingredient once");
                menu.setCarried(ItemStack.EMPTY);
            });
            context.runOnClient(client -> client.player.closeContainer());
            world.getServer().waitFor(server -> !(server.getPlayerList().getPlayers().getFirst().containerMenu instanceof net.minecraft.world.inventory.CraftingMenu));
            world.getServer().runOnServer(server -> {
                var player = server.getPlayerList().getPlayers().getFirst();
                var level = player.level();
                var pos = player.blockPosition().relative(Direction.NORTH);
                level.setBlockAndUpdate(pos, Blocks.FLETCHING_TABLE.defaultBlockState());
                // Storage stays locked so the test can install its plan through the page.
                var shelf = BlueprintShelf.at(level, pos);
                shelf.install(BlueprintShelf.INLAYS);
                shelf.install(BlueprintShelf.QUIVERS);
                level.getBlockState(pos).useWithoutItem(level, player, new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false));
            });
            context.waitForScreen(FletchingScreen.class);
            checkTableCenter(context);
            context.runOnClient(client -> {
                var menu = (FletchingMenu) client.player.containerMenu;
                if (!menu.getSlot(FletchingMenu.SHAFT).isActive() || menu.getSlot(FletchingMenu.TIP).isActive()
                    || menu.getSlot(FletchingMenu.FEATHER).isActive() || menu.getSlot(FletchingMenu.OUTPUT).isActive())
                    throw new AssertionError("The empty Ammo tab shows only the base");
                if (!menu.getSlot(FletchingMenu.PATTERN_SLOT).isActive() || !menu.getSlot(FletchingMenu.FIRST_TOOL).isActive())
                    throw new AssertionError("Ammo shows the pattern slot and the tool rack");
            });
            context.takeScreenshot("fletching-empty");
            checkWorkbenchPresentations(context);
            context.clickScreenButton("Storage");
            context.waitFor(client -> ((FletchingMenu) client.player.containerMenu).lockedUpgrade() == BlueprintShelf.STORAGE
                && client.player.containerMenu.getSlot(FletchingMenu.INSTALL_SLOT).isActive()
                && !client.player.containerMenu.getSlot(FletchingMenu.FIRST_PATTERN_SLOT).isActive());
            context.getInput().setCursorPos(0, 0);
            context.takeScreenshot("locked-storage");
            world.getServer().runOnServer(server -> {
                var menu = server.getPlayerList().getPlayers().getFirst().containerMenu;
                menu.setCarried(new ItemStack(MeowFletching.STORAGE_PLAN));
                menu.broadcastChanges();
            });
            context.waitFor(client -> client.player.containerMenu.getCarried().is(MeowFletching.STORAGE_PLAN));
            context.runOnClient(client -> client.gameMode.handleContainerInput(client.player.containerMenu.containerId,
                FletchingMenu.INSTALL_SLOT, 0, ContainerInput.PICKUP, client.player));
            world.getServer().waitFor(server -> {
                var menu = (FletchingMenu) server.getPlayerList().getPlayers().getFirst().containerMenu;
                return menu.hasStorage() && menu.getCarried().isEmpty();
            });
            context.waitFor(client -> ((FletchingMenu) client.player.containerMenu).hasStorage()
                && client.player.containerMenu.getSlot(FletchingMenu.FIRST_PATTERN_SLOT).isActive());
            context.clickScreenButton("Quiver");
            world.getServer().waitFor(server -> ((FletchingMenu) server.getPlayerList().getPlayers().getFirst().containerMenu).quiversTab());
            checkTableCenter(context);
            // A small screen is laid out directly: resizing a window that was never shown loses the GPU device.
            int[] original = context.computeOnClient(client -> new int[]{client.gui.screen().width, client.gui.screen().height});
            context.runOnClient(client -> client.gui.screen().resize(257, 280));
            context.waitFor(client -> client.gui.screen().width == 257);
            checkTableCenter(context);
            context.clickScreenButton("Ammo");
            world.getServer().waitFor(server -> !((FletchingMenu) server.getPlayerList().getPlayers().getFirst().containerMenu).quiversTab());
            checkTableCenter(context);
            context.clickScreenButton("Quiver");
            world.getServer().waitFor(server -> ((FletchingMenu) server.getPlayerList().getPlayers().getFirst().containerMenu).quiversTab());
            checkTableCenter(context);
            context.runOnClient(client -> client.gui.screen().resize(original[0], original[1]));
            context.waitFor(client -> client.gui.screen().width == original[0]);
            checkTableCenter(context);
            world.getServer().runOnServer(server -> {
                var menu = server.getPlayerList().getPlayers().getFirst().containerMenu;
                menu.getSlot(FletchingMenu.HOLDER).set(new ItemStack(MeowFletching.QUIVER));
                menu.broadcastChanges();
            });
            context.waitFor(client -> Quiver.isQuiver(((FletchingMenu) client.player.containerMenu).quiver()));
            world.getServer().runOnServer(server -> {
                var menu = server.getPlayerList().getPlayers().getFirst().containerMenu;
                menu.getSlot(FletchingMenu.HOLDER).set(new ItemStack(MeowFletching.ECHO_QUIVER));
                menu.broadcastChanges();
            });
            context.waitFor(client -> client.gui.screen().children().stream()
                .anyMatch(w -> w instanceof net.minecraft.client.gui.components.Button b && b.isVisible() && b.getMessage().getString().equals("1 × 512")));
            context.clickScreenButton("8 × 64");
            world.getServer().waitFor(server -> Quiver.slots(((FletchingMenu) server.getPlayerList().getPlayers().getFirst().containerMenu).quiver()) == 8);
            context.waitFor(client -> Quiver.slots(((FletchingMenu) client.player.containerMenu).quiver()) == 8);
            context.getInput().setCursorPos(0, 0);
            context.takeScreenshot("quiver-eight-pockets");
            context.clickScreenButton("4 × 128");
            world.getServer().waitFor(server -> Quiver.slots(((FletchingMenu) server.getPlayerList().getPlayers().getFirst().containerMenu).quiver()) == 4);
            world.getServer().runOnServer(server -> {
                var menu = server.getPlayerList().getPlayers().getFirst().containerMenu;
                menu.getSlot(FletchingMenu.HOLDER).set(new ItemStack(MeowFletching.QUIVER));
                menu.broadcastChanges();
            });
            context.waitFor(client -> client.gui.screen().children().stream()
                .anyMatch(w -> w instanceof net.minecraft.client.gui.components.Button b
                    && b.isVisible() && b.active && b.getMessage().getString().equals("4 × 16")));
            context.runOnClient(client -> {
                var layouts = client.gui.screen().children().stream()
                    .filter(w -> w instanceof net.minecraft.client.gui.components.Button b && b.isVisible()
                        && b.getMessage().getString().contains(" × "))
                    .map(w -> (net.minecraft.client.gui.components.Button) w).toList();
                var labels = layouts.stream().map(b -> b.getMessage().getString()).toList();
                if (!labels.equals(java.util.List.of("1 × 64", "2 × 32", "4 × 16", "8 × 8")))
                    throw new AssertionError("Unexpected quiver layouts: " + labels);
                if (layouts.getLast().active) throw new AssertionError("A small quiver cannot take eight pockets");
            });
            context.clickScreenButton("4 × 16");
            world.getServer().waitFor(server -> Quiver.slots(((FletchingMenu) server.getPlayerList().getPlayers().getFirst().containerMenu).quiver()) == 4);
            context.clickScreenButton("Fullest");
            world.getServer().waitFor(server -> Quiver.order(((FletchingMenu) server.getPlayerList().getPlayers().getFirst().containerMenu).quiver()) == PocketOrder.FULLEST);
            context.getInput().setCursorPos(0, 0);
            context.takeScreenshot("quiver-layout");
            context.clickScreenButton("In order");
            world.getServer().waitFor(server -> Quiver.order(((FletchingMenu) server.getPlayerList().getPlayers().getFirst().containerMenu).quiver()) == PocketOrder.FIRST);
            context.clickScreenButton("Manual");
            world.getServer().waitFor(server -> Quiver.order(((FletchingMenu) server.getPlayerList().getPlayers().getFirst().containerMenu).quiver()) == PocketOrder.MANUAL);
            context.getInput().setCursorPos(0, 0);
            context.clickScreenButton("Ammo");
            world.getServer().waitFor(server -> !((FletchingMenu) server.getPlayerList().getPlayers().getFirst().containerMenu).quiversTab());
            world.getServer().runOnServer(server -> {
                var menu = server.getPlayerList().getPlayers().getFirst().containerMenu;
                FletchingGameTest.stockTools(menu);
                menu.getSlot(FletchingMenu.TIP).set(new ItemStack(Items.FLINT));
                menu.getSlot(FletchingMenu.SHAFT).set(new ItemStack(Items.STICK));
                menu.getSlot(FletchingMenu.FEATHER).set(new ItemStack(Items.FEATHER));
                menu.broadcastChanges();
            });
            context.waitFor(client -> client.player.containerMenu.getSlot(FletchingMenu.OUTPUT).getItem().getCount() == 6);
            context.takeScreenshot("fletching-ready");
            context.clickScreenButton("Storage");
            context.waitFor(client -> ((FletchingMenu) client.player.containerMenu).activeTab() == FletchingMenu.BLUEPRINTS_TAB);
            world.getServer().runOnServer(server -> {
                var menu = server.getPlayerList().getPlayers().getFirst().containerMenu;
                menu.getSlot(FletchingMenu.FIRST_PATTERN_SLOT + 1).set(new ItemStack(MeowFletching.PIERCING_PATTERN));
                menu.getSlot(FletchingMenu.FIRST_PATTERN_SLOT + 4).set(new ItemStack(MeowFletching.CROSSWIND_PATTERN));
                menu.getSlot(FletchingMenu.FIRST_PATTERN_SLOT + ShaftUpgrade.REDSTONE_PULSE.shelfSlot).set(new ItemStack(MeowFletching.PULSE_PATTERN));
                menu.getSlot(FletchingMenu.FIRST_PATTERN_SLOT + 2).set(new ItemStack(MeowFletching.EMBER_PATTERN));
                menu.getSlot(FletchingMenu.FIRST_SUPPLY + FletchingMenu.SUPPLIES.indexOf(Items.QUARTZ)).set(new ItemStack(Items.QUARTZ, 3));
                menu.getSlot(FletchingMenu.FIRST_SUPPLY + FletchingMenu.SUPPLIES.indexOf(Items.AMETHYST_SHARD)).set(new ItemStack(Items.AMETHYST_SHARD, 2));
                menu.broadcastChanges();
            });
            context.waitFor(client -> client.player.containerMenu.getSlot(FletchingMenu.FIRST_PATTERN_SLOT + 4).getItem().is(MeowFletching.CROSSWIND_PATTERN)
                && ((FletchingMenu) client.player.containerMenu).storedSupply(FletchingMenu.SUPPLIES.indexOf(Items.AMETHYST_SHARD)) == 2);
            context.takeScreenshot("blueprint-storage");
            context.clickScreenButton("Upgrades");
            context.waitFor(client -> ((FletchingMenu) client.player.containerMenu).activeTab() == FletchingMenu.INLAYS_TAB);
            world.getServer().runOnServer(server -> {
                var menu = server.getPlayerList().getPlayers().getFirst().containerMenu;
                menu.getSlot(FletchingMenu.INLAY_ARROW).set(new ItemStack(Items.ARROW, 4));
                menu.getSlot(FletchingMenu.INLAY_MATERIAL).set(new ItemStack(Items.AMETHYST_SHARD));
            });
            context.waitFor(client -> ArrowInlays.of(client.player.containerMenu.getSlot(FletchingMenu.INLAY_OUTPUT).getItem()).level(ArrowInlays.Kind.AMETHYST) == 1);
            context.takeScreenshot("arrow-upgrades");
            world.getServer().runOnServer(server -> {
                var menu = server.getPlayerList().getPlayers().getFirst().containerMenu;
                var shaft = ShaftUpgrade.RIFT_STRIKE.upgrade(new ItemStack(ArrowParts.END_COMPLETE.item)).result();
                var resin = ArrowInlays.apply(shaft, new ItemStack(Items.RESIN_CLUMP)).result();
                var expanded = ArrowInlays.apply(resin, new ItemStack(Items.ECHO_SHARD)).result();
                expanded.set(MeowFletching.BOOSTED_FLIGHT, net.minecraft.util.Unit.INSTANCE);
                menu.getSlot(FletchingMenu.INLAY_ARROW).set(expanded);
            });
            context.waitFor(client -> ArrowInlays.of(client.player.containerMenu.getSlot(FletchingMenu.INLAY_OUTPUT).getItem()).effects().size() == 2);
            context.runOnClient(client -> {
                var preview = client.player.containerMenu.getSlot(FletchingMenu.INLAY_OUTPUT).getItem();
                var info = arrowInfo(client, preview);
                for (String expected : new String[]{"Break chance 0% · Recovery 100%", "Material upgrades 2/2 · Echo Shard",
                    "Pattern ·", "32 blocks", "+25% launch speed", "Resin", "Amethyst I · +10%"}) {
                    if (!info.contains(expected)) throw new AssertionError("Missing " + expected + " in " + info);
                }
                String plain = arrowInfo(client, new ItemStack(Items.ARROW));
                if (!plain.contains("Break chance 80% · Recovery 20%") || !plain.contains("Material upgrades 0/1")
                    || plain.contains("Pattern") || plain.contains("Echo Shard"))
                    throw new AssertionError("Unmodified arrow stats: " + plain);
                String bare = arrowInfo(client, new ItemStack(MeowFletching.WOODEN));
                if (!bare.contains("Half base damage") || !bare.contains("double spread") || bare.contains("Material upgrades"))
                    throw new AssertionError("Incomplete shaft stats: " + bare);
                var prism = ArrowInlays.apply(new ItemStack(ArrowParts.BREEZE_PIERCING.item), new ItemStack(Items.PRISMARINE_SHARD)).result();
                prism = ArrowInlays.apply(prism, new ItemStack(Items.ECHO_SHARD)).result();
                prism = ArrowInlays.apply(prism, new ItemStack(Items.PRISMARINE_SHARD)).result();
                String water = arrowInfo(client, prism);
                if (!water.contains("Prismarine II · +25%") || water.contains("0.1%") || !water.contains("half a heart")
                    || water.contains("Pattern")) throw new AssertionError("Piercing water arrow stats: " + water);
            });
            hoverSlot(context, FletchingMenu.INLAY_OUTPUT);
            context.waitTicks(5);
            context.takeScreenshot("arrow-tooltip");
            context.getInput().setCursorPos(0, 0);
            // With storage the material comes from the note: the first stocked supply, then the picked one.
            int quartz = FletchingMenu.SUPPLIES.indexOf(Items.QUARTZ), amethyst = FletchingMenu.SUPPLIES.indexOf(Items.AMETHYST_SHARD);
            world.getServer().runOnServer(server -> {
                var menu = server.getPlayerList().getPlayers().getFirst().containerMenu;
                menu.getSlot(FletchingMenu.INLAY_MATERIAL).set(ItemStack.EMPTY);
                menu.getSlot(FletchingMenu.INLAY_ARROW).set(new ItemStack(Items.ARROW, 4));
                menu.broadcastChanges();
            });
            context.waitFor(client -> {
                var menu = (FletchingMenu) client.player.containerMenu;
                return menu.storedInlay() == quartz && !menu.getSlot(FletchingMenu.INLAY_MATERIAL).isActive()
                    && menu.getSlot(FletchingMenu.INLAY_OUTPUT).hasItem();
            });
            String amethystName = context.computeOnClient(client -> new ItemStack(Items.AMETHYST_SHARD).getHoverName().getString());
            context.clickScreenButton(amethystName);
            world.getServer().waitFor(server -> ((FletchingMenu) server.getPlayerList().getPlayers().getFirst().containerMenu).storedInlay() == amethyst);
            context.waitFor(client -> ArrowInlays.of(client.player.containerMenu.getSlot(FletchingMenu.INLAY_OUTPUT).getItem())
                .level(ArrowInlays.Kind.AMETHYST) == 1);
            context.getInput().setCursorPos(0, 0);
            context.takeScreenshot("inlay-note");
            hoverNoteRow(context, amethyst);
            context.getInput().scroll(1);
            world.getServer().waitFor(server -> ((FletchingMenu) server.getPlayerList().getPlayers().getFirst().containerMenu).storedInlay() == quartz);
            context.getInput().setCursorPos(0, 0);
            context.clickScreenButton("Ammo");
            world.getServer().runOnServer(server -> {
                var player = server.getPlayerList().getPlayers().getFirst();
                player.containerMenu.getSlot(FletchingMenu.SHAFT).set(new ItemStack(Items.END_ROD));
                player.containerMenu.broadcastChanges();
            });
            context.waitFor(client -> client.player.containerMenu.getSlot(FletchingMenu.OUTPUT).getItem().is(ArrowParts.END_COMPLETE.item));
            choosePattern(context, MeowFletching.PIERCING_PATTERN);
            world.getServer().waitFor(server -> server.getPlayerList().getPlayers().getFirst().containerMenu
                .getSlot(FletchingMenu.OUTPUT).getItem().is(ArrowParts.END_PIERCING.item));
            context.waitFor(client -> client.player.containerMenu.getSlot(FletchingMenu.OUTPUT).getItem().is(ArrowParts.END_PIERCING.item));
            context.getInput().setCursorPos(0, 0);
            context.takeScreenshot("end-piercing-arrows");
            // The wheel walks back through the stored patterns to the basic shape.
            hoverSlot(context, FletchingMenu.PATTERN_SLOT);
            context.getInput().scroll(1);
            context.waitFor(client -> ((FletchingMenu) client.player.containerMenu).selectedPattern() == null);
            context.getInput().setCursorPos(0, 0);
            world.getServer().runOnServer(server -> {
                var menu = server.getPlayerList().getPlayers().getFirst().containerMenu;
                menu.getSlot(FletchingMenu.SHAFT).set(new ItemStack(Items.STICK));
                menu.broadcastChanges();
            });
            context.waitFor(client -> client.player.containerMenu.getSlot(FletchingMenu.OUTPUT).getItem().is(Items.ARROW));
            context.runOnClient(client -> client.gameMode.handleContainerInput(client.player.containerMenu.containerId,
                FletchingMenu.OUTPUT, 0, ContainerInput.PICKUP, client.player));
            world.getServer().waitFor(server -> {
                var menu = server.getPlayerList().getPlayers().getFirst().containerMenu;
                return menu.getCarried().getItem() == Items.ARROW && menu.getCarried().getCount() == 6
                    && !menu.getSlot(FletchingMenu.OUTPUT).hasItem();
            });
            world.getServer().runOnServer(server -> {
                var player = server.getPlayerList().getPlayers().getFirst();
                var menu = player.containerMenu;
                menu.setCarried(ItemStack.EMPTY);
                player.giveExperienceLevels(2);
                menu.getSlot(FletchingMenu.SHAFT).set(new ItemStack(Items.BREEZE_ROD));
                menu.broadcastChanges();
            });
            // A shaft pattern turns the Ammo groove into tuning.
            choosePattern(context, MeowFletching.CROSSWIND_PATTERN);
            context.waitFor(client -> ((FletchingMenu) client.player.containerMenu).tuning() == ShaftUpgrade.CROSSWIND
                && client.player.containerMenu.getSlot(FletchingMenu.UPGRADE_SLOT).isActive());
            context.getInput().setCursorPos(0, 0);
            world.getServer().runOnServer(server -> {
                var menu = server.getPlayerList().getPlayers().getFirst().containerMenu;
                menu.getSlot(FletchingMenu.UPGRADE_SLOT).set(new ItemStack(Items.LAPIS_LAZULI, 3));
                menu.broadcastChanges();
            });
            world.getServer().waitFor(server -> ShaftUpgrade.CROSSWIND.active(server.getPlayerList().getPlayers().getFirst().containerMenu.getSlot(FletchingMenu.OUTPUT).getItem()));
            context.waitFor(client -> client.player.containerMenu.getSlot(FletchingMenu.UPGRADE_SLOT).isActive()
                && ShaftUpgrade.CROSSWIND.active(client.player.containerMenu.getSlot(FletchingMenu.OUTPUT).getItem()));
            context.takeScreenshot("crosswind-shaft-upgrade");
            context.runOnClient(client -> client.gameMode.handleContainerInput(client.player.containerMenu.containerId,
                FletchingMenu.OUTPUT, 0, ContainerInput.PICKUP, client.player));
            world.getServer().waitFor(server -> ShaftUpgrade.CROSSWIND.active(server.getPlayerList().getPlayers().getFirst().containerMenu.getCarried()));
            world.getServer().runOnServer(server -> {
                var player = server.getPlayerList().getPlayers().getFirst();
                player.containerMenu.setCarried(ItemStack.EMPTY);
                player.giveExperienceLevels(2);
                player.containerMenu.getSlot(FletchingMenu.SHAFT).set(new ItemStack(ArrowParts.COPPER_COMPLETE.item, 4));
                player.containerMenu.broadcastChanges();
            });
            context.waitFor(client -> client.player.containerMenu.getSlot(FletchingMenu.SHAFT).getItem().is(ArrowParts.COPPER_COMPLETE.item));
            choosePattern(context, MeowFletching.PULSE_PATTERN);
            context.getInput().setCursorPos(0, 0);
            context.waitFor(client -> client.player.containerMenu.getSlot(FletchingMenu.UPGRADE_SLOT).mayPlace(new ItemStack(Items.REDSTONE))
                && !client.player.containerMenu.getSlot(FletchingMenu.UPGRADE_SLOT).mayPlace(new ItemStack(Items.LAPIS_LAZULI)));
            context.takeScreenshot("redstone-shaft-upgrade");
            world.getServer().runOnServer(server -> {
                var menu = server.getPlayerList().getPlayers().getFirst().containerMenu;
                menu.getSlot(FletchingMenu.UPGRADE_SLOT).set(new ItemStack(Items.REDSTONE, 3));
                menu.broadcastChanges();
            });
            context.waitFor(client -> ShaftUpgrade.REDSTONE_PULSE.active(client.player.containerMenu.getSlot(FletchingMenu.OUTPUT).getItem()));
            context.clickScreenButton("Quiver");
            world.getServer().waitFor(server -> ((FletchingMenu) server.getPlayerList().getPlayers().getFirst().containerMenu).quiversTab());
            context.runOnClient(client -> client.gameMode.handleContainerInput(client.player.containerMenu.containerId,
                FletchingMenu.HOLDER, 0, ContainerInput.QUICK_MOVE, client.player));
            world.getServer().waitFor(server -> {
                var player = server.getPlayerList().getPlayers().getFirst();
                return !player.containerMenu.getSlot(FletchingMenu.HOLDER).hasItem() && Quiver.isQuiver(Quiver.find(player));
            });
            context.waitFor(client -> Quiver.isQuiver(Quiver.find(client.player)));
            context.runOnClient(client -> client.player.closeContainer());
            context.waitFor(client -> client.gui.screen() == null);
            world.getServer().runOnServer(server -> {
                var player = server.getPlayerList().getPlayers().getFirst();
                var inventory = player.getInventory();
                var quiver = Quiver.find(player);
                int from = inventory.findSlotMatchingItem(quiver);
                inventory.setItem(from, player.getMainHandItem());
                player.setItemInHand(InteractionHand.MAIN_HAND, quiver);
                inventory.setItem(9, new ItemStack(Items.ARROW, 16));
                inventory.setItem(10, new ItemStack(Items.SPECTRAL_ARROW, 8));
                inventory.setItem(11, new ItemStack(MeowFletching.FEATHERED, 4));
                player.inventoryMenu.broadcastChanges();
            });
            context.waitFor(client -> Quiver.isQuiver(client.player.getMainHandItem()));
            int initialHotbar = context.computeOnClient(client -> client.player.getInventory().getSelectedSlot());
            context.getInput().pressKey(com.mojang.blaze3d.platform.InputConstants.KEY_V);
            context.getInput().scroll(1);
            context.waitFor(client -> client.player.getInventory().getSelectedSlot() != initialHotbar);
            context.getInput().scroll(-1);
            context.waitFor(client -> client.player.getInventory().getSelectedSlot() == initialHotbar
                && Quiver.selection(client.player.getMainHandItem()) == 0);
            altScroll(context, 1);
            context.waitFor(client -> Quiver.selection(client.player.getMainHandItem()) == 3);
            altScroll(context, -1);
            context.waitFor(client -> Quiver.isQuiver(client.player.getMainHandItem()) && Quiver.selection(client.player.getMainHandItem()) == 0);
            context.runOnClient(client -> {
                if (client.player.getInventory().getSelectedSlot() != initialHotbar) throw new AssertionError("Held scroll moved the hotbar");
            });
            context.runOnClient(client -> client.gameMode.useItem(client.player, InteractionHand.MAIN_HAND));
            context.waitForScreen(dev.meow.fletching.client.QuiverScreen.class);
            context.waitFor(client -> client.player.containerMenu.getSlot(6).getItem().getCount() == 4);
            context.runOnClient(client -> {
                var menu = (QuiverMenu) client.player.containerMenu;
                if (menu.pocketCount() != 4) throw new AssertionError("Table layout did not carry over");
                for (int i = 4; i <= 6; i++)
                    client.gameMode.handleContainerInput(menu.containerId, i, 0, ContainerInput.QUICK_MOVE, client.player);
            });
            world.getServer().waitFor(server -> {
                var held = server.getPlayerList().getPlayers().getFirst().getMainHandItem();
                return Quiver.contents(held).get(2).getCount() == 4;
            });
            context.waitFor(client -> client.player.containerMenu.getSlot(2).getItem().getCount() == 4);
            context.takeScreenshot("quiver-open");
            context.runOnClient(client -> client.player.closeContainer());
            world.getServer().waitFor(server -> {
                var player = server.getPlayerList().getPlayers().getFirst();
                return player.containerMenu == player.inventoryMenu;
            });
            world.getServer().runOnServer(server -> {
                var player = server.getPlayerList().getPlayers().getFirst();
                var quiver = player.getMainHandItem();
                player.setItemInHand(InteractionHand.MAIN_HAND, player.getOffhandItem());
                player.setItemInHand(InteractionHand.OFF_HAND, quiver);
                player.inventoryMenu.broadcastChanges();
            });
            context.waitFor(client -> Quiver.isQuiver(client.player.getOffhandItem()));
            context.runOnClient(client -> client.gameMode.useItem(client.player, InteractionHand.OFF_HAND));
            context.waitForScreen(dev.meow.fletching.client.QuiverScreen.class);
            context.waitFor(client -> client.player.containerMenu.getSlot(0).getItem().getCount() == 16);
            hoverSlot(context, 0);
            altScroll(context, -1);
            context.waitFor(client -> ((QuiverMenu) client.player.containerMenu).selectedPocket() == 1);
            altScroll(context, 1);
            context.waitFor(client -> ((QuiverMenu) client.player.containerMenu).selectedPocket() == 0);
            context.runOnClient(client -> {
                var menu = client.player.containerMenu;
                client.gameMode.handleContainerInput(menu.containerId, 0, 1, ContainerInput.PICKUP, client.player);
            });
            world.getServer().waitFor(server -> {
                var player = server.getPlayerList().getPlayers().getFirst();
                return player.containerMenu.getCarried().getCount() == 8
                    && Quiver.contents(player.getOffhandItem()).getFirst().getCount() == 8;
            });
            context.runOnClient(client -> {
                var quiver = client.player.getOffhandItem();
                var image = quiver.getTooltipImage().orElseThrow();
                if (!(net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipComponent.create(image)
                    instanceof dev.meow.fletching.client.QuiverPreview)) throw new AssertionError("Graphical quiver tooltip is missing");
                var tooltipContext = net.minecraft.world.item.Item.TooltipContext.of(client.level);
                // Other mods may add lines of their own (the mod name, Shulker Box Tooltip's key hint): only ours are checked.
                var lines = quiver.getTooltipLines(tooltipContext, client.player, net.minecraft.world.item.TooltipFlag.NORMAL).stream()
                    .filter(line -> !line.getString().contains("Meow Enhancements") && !line.toString().contains("shulkerboxtooltip."))
                    .toList();
                if (lines.size() != 2 || !lines.getFirst().getString().equals(quiver.getHoverName().getString())
                    || !lines.get(1).getString().equals("Manual selection"))
                    throw new AssertionError("Expected the quiver name and manual selection mode: " + lines);
                client.player.closeContainer();
            });
            context.waitFor(client -> client.gui.screen() == null);
            context.getInput().pressKey(com.mojang.blaze3d.platform.InputConstants.KEY_E);
            context.waitForScreen(net.minecraft.client.gui.screens.inventory.InventoryScreen.class);
            // Two quivers ensure scrolling over an inventory item targets that exact stack.
            world.getServer().runOnServer(server -> {
                var player = server.getPlayerList().getPlayers().getFirst();
                var spare = new ItemStack(MeowFletching.QUIVER);
                Quiver.changeLayout(spare, 2);
                player.getInventory().setItem(12, spare);
                player.inventoryMenu.broadcastChanges();
            });
            context.waitFor(client -> Quiver.isQuiver(client.player.getInventory().getItem(12)));
            int spareSlot = context.computeOnClient(client -> client.player.inventoryMenu.slots.stream()
                .filter(s -> s.getItem() == client.player.getInventory().getItem(12)).findFirst().orElseThrow().index);
            hoverSlot(context, spareSlot);
            altScroll(context, -1);
            context.waitFor(client -> Quiver.selection(client.player.getInventory().getItem(12)) == 1);
            context.getInput().pressKey(com.mojang.blaze3d.platform.InputConstants.KEY_V);
            context.waitFor(client -> Quiver.selection(client.player.getInventory().getItem(12)) == 0);
            int offhandSlot = context.computeOnClient(client -> client.player.inventoryMenu.slots.stream()
                .filter(s -> s.getItem() == client.player.getOffhandItem()).findFirst().orElseThrow().index);
            hoverSlot(context, offhandSlot);
            context.takeScreenshot("quiver-inventory");
            for (var mode : java.util.List.of(PocketOrder.FIRST, PocketOrder.FULLEST)) {
                world.getServer().runOnServer(server -> {
                    var p = server.getPlayerList().getPlayers().getFirst();
                    p.getOffhandItem().set(MeowFletching.POCKET_ORDER, mode);
                    p.inventoryMenu.broadcastChanges();
                });
                context.waitFor(client -> Quiver.order(client.player.getOffhandItem()) == mode);
                int before = context.computeOnClient(client -> Quiver.selection(client.player.getOffhandItem()));
                altScroll(context, -1);
                context.runOnClient(client -> {
                    var held = client.player.getOffhandItem();
                    String label = mode == PocketOrder.FIRST ? "Auto-select · In order" : "Auto-select · Fullest";
                    if (!arrowInfo(client, held).contains(label) || Quiver.selection(held) != before)
                        throw new AssertionError("Automatic selection should explain its mode and keep the same pocket");
                });
            }
            context.takeScreenshot("quiver-automatic-mode");
            context.getInput().pressKey(com.mojang.blaze3d.platform.InputConstants.KEY_E);
            context.waitFor(client -> client.gui.screen() == null);
            int autoHotbar = context.computeOnClient(client -> client.player.getInventory().getSelectedSlot());
            altScroll(context, -1);
            context.runOnClient(client -> {
                if (client.player.getInventory().getSelectedSlot() != autoHotbar)
                    throw new AssertionError("Automatic quiver feedback leaves the hotbar in place");
            });
            world.getServer().runOnServer(server -> {
                var p = server.getPlayerList().getPlayers().getFirst();
                p.getOffhandItem().set(MeowFletching.POCKET_ORDER, PocketOrder.MANUAL);
                p.inventoryMenu.broadcastChanges();
            });
            context.waitFor(client -> Quiver.order(client.player.getOffhandItem()) == PocketOrder.MANUAL);
            altScroll(context, -1);
            context.waitFor(client -> Quiver.selection(client.player.getOffhandItem()) == 1);
            altScroll(context, 1);
            context.waitFor(client -> Quiver.selection(client.player.getOffhandItem()) == 0);
            world.getServer().runOnServer(server -> {
                var player = server.getPlayerList().getPlayers().getFirst();
                player.getInventory().setItem(9, player.getOffhandItem());
                player.setItemInHand(InteractionHand.OFF_HAND, ItemStack.EMPTY);
                player.inventoryMenu.broadcastChanges();
            });
            context.waitFor(client -> client.player.getOffhandItem().isEmpty() && Quiver.isQuiver(client.player.getInventory().getItem(9)));
            context.getInput().scroll(-1);
            context.waitFor(client -> client.player.getInventory().getSelectedSlot() != initialHotbar);
            int storedHotbar = context.computeOnClient(client -> client.player.getInventory().getSelectedSlot());
            altScroll(context, -1);
            context.waitFor(client -> Quiver.selection(client.player.getInventory().getItem(9)) == 1);
            context.runOnClient(client -> {
                if (client.player.getInventory().getSelectedSlot() != storedHotbar
                    || Quiver.selection(client.player.getInventory().getItem(12)) != 0)
                    throw new AssertionError("Alt-wheel must only select from the preferred quiver");
            });
            altScroll(context, 1);
            context.waitFor(client -> Quiver.selection(client.player.getInventory().getItem(9)) == 0);
            context.getInput().pressKey(com.mojang.blaze3d.platform.InputConstants.KEY_V);
            world.getServer().waitFor(server -> Quiver.selection(Quiver.find(server.getPlayerList().getPlayers().getFirst())) == 1);
            context.waitFor(client -> Quiver.selection(Quiver.find(client.player)) == 1);
            context.takeScreenshot("quiver-selection");
            for (int i = 2; i <= 4; i++) {
                int selected = i % 4;
                context.getInput().pressKey(com.mojang.blaze3d.platform.InputConstants.KEY_V);
                context.waitFor(client -> Quiver.selection(Quiver.find(client.player)) == selected);
            }
            world.getServer().runOnServer(server -> server.getPlayerList().getPlayers().getFirst().setGameMode(GameType.CREATIVE));
            context.waitFor(client -> client.gameMode.getPlayerMode() == GameType.CREATIVE);
            context.getInput().pressKey(com.mojang.blaze3d.platform.InputConstants.KEY_E);
            context.waitForScreen(CreativeModeInventoryScreen.class);
            context.runOnClient(client -> {
                var screen = (FabricCreativeModeInventoryScreen) client.gui.screen();
                var tab = BuiltInRegistries.CREATIVE_MODE_TAB.getValue(MeowFletching.CREATIVE_TAB);
                int page = screen.getPage(tab);
                if (page < 0) throw new AssertionError("Archery tab has no visible page");
                screen.switchToPage(page);
                screen.setSelectedTab(tab);
                if (screen.getSelectedTab() != tab) throw new AssertionError("Cannot open archery tab");
            });
            context.takeScreenshot("archery-tab");
            context.runOnClient(client -> {
                var screen = (FabricCreativeModeInventoryScreen) client.gui.screen();
                var arrows = BuiltInRegistries.CREATIVE_MODE_TAB.getValue(MeowFletching.ARROWS_TAB);
                screen.switchToPage(screen.getPage(arrows));
                screen.setSelectedTab(arrows);
                if (screen.getSelectedTab() != arrows) throw new AssertionError("Cannot open arrows tab");
            });
            context.takeScreenshot("arrows-tab");
            context.runOnClient(client -> client.player.closeContainer());
            for (var tier : java.util.List.of(MeowFletching.COPPER_QUIVER, MeowFletching.ECHO_QUIVER)) {
                int capacity = Quiver.totalCapacity(new ItemStack(tier));
                world.getServer().runOnServer(server -> {
                    var player = server.getPlayerList().getPlayers().getFirst();
                    player.setGameMode(GameType.SURVIVAL);
                    var quiver = new ItemStack(tier);
                    Quiver.store(quiver, java.util.List.of(new ItemStack(Items.ARROW, capacity)));
                    player.setItemInHand(InteractionHand.MAIN_HAND, quiver);
                    player.inventoryMenu.broadcastChanges();
                });
                context.waitFor(client -> client.player.getMainHandItem().is(tier) && client.gui.screen() == null);
                context.runOnClient(client -> client.gameMode.useItem(client.player, InteractionHand.MAIN_HAND));
                context.waitForScreen(dev.meow.fletching.client.QuiverScreen.class);
                context.waitFor(client -> client.player.containerMenu.slots.size() == 37
                    && client.player.containerMenu.getSlot(0).getItem().getCount() == capacity);
                context.getInput().setCursorPos(0, 0);
                context.takeScreenshot("single-pocket-" + capacity);
                context.runOnClient(client -> client.gameMode.handleContainerInput(client.player.containerMenu.containerId, 0, 0,
                    ContainerInput.PICKUP, client.player));
                world.getServer().waitFor(server -> {
                    var menu = server.getPlayerList().getPlayers().getFirst().containerMenu;
                    return menu.getCarried().getCount() == 64 && menu.getSlot(0).getItem().getCount() == capacity - 64;
                });
                context.runOnClient(client -> client.player.closeContainer());
                world.getServer().waitFor(server -> {
                    var player = server.getPlayerList().getPlayers().getFirst();
                    return player.containerMenu == player.inventoryMenu;
                });
            }
            world.getServer().runOnServer(server -> {
                var player = server.getPlayerList().getPlayers().getFirst();
                var level = player.level();
                var pos = player.blockPosition().relative(Direction.NORTH);
                level.setBlockAndUpdate(pos, Blocks.GRINDSTONE.defaultBlockState());
                level.getBlockState(pos).useWithoutItem(level, player, new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false));
                var shaft = ArrowParts.of(ArrowParts.Body.END, Items.AIR, false);
                var batch = ShaftUpgrade.RIFT_STRIKE.upgrade(new ItemStack(shaft.item)).result().copyWithCount(64);
                player.containerMenu.getSlot(3).set(batch);
                player.containerMenu.broadcastChanges();
            });
            context.waitFor(client -> client.player.containerMenu instanceof net.minecraft.world.inventory.GrindstoneMenu menu
                && ShaftUpgrade.RIFT_STRIKE.active(menu.getSlot(3).getItem()));
            context.runOnClient(client -> client.gameMode.handleContainerInput(client.player.containerMenu.containerId, 3, 0, ContainerInput.QUICK_MOVE, client.player));
            context.waitFor(client -> client.player.containerMenu.getSlot(2).getItem().getCount() == 64);
            context.getInput().setCursorPos(0, 0);
            context.waitTicks(3);
            context.takeScreenshot("grindstone-batch");
            context.runOnClient(client -> client.gameMode.handleContainerInput(client.player.containerMenu.containerId, 2, 0, ContainerInput.PICKUP, client.player));
            world.getServer().waitFor(server -> {
                var menu = server.getPlayerList().getPlayers().getFirst().containerMenu;
                return !menu.getSlot(0).hasItem() && !menu.getSlot(2).hasItem() && menu.getCarried().getCount() == 64
                    && !menu.getCarried().has(MeowFletching.ATTUNED);
            });
            context.runOnClient(client -> client.player.closeContainer());
        }
    }

    private static void checkWorkbenchPresentations(ClientGameTestContext context) {
        context.getInput().setCursorPos(0, 0);
        context.waitTicks(3);
        context.takeScreenshot("workshop-ammo");
        context.clickScreenButton("Parts");
        context.waitFor(client -> ((FletchingMenu) client.player.containerMenu).activeTab() == FletchingMenu.PARTS_TAB);
        context.takeScreenshot("workshop-parts");
        context.clickScreenButton("Ammo");
        context.waitFor(client -> ((FletchingMenu) client.player.containerMenu).activeTab() == FletchingMenu.ARROWS_TAB);
    }

    private static void altScroll(ClientGameTestContext context, int steps) {
        int alt = com.mojang.blaze3d.platform.InputConstants.KEY_LALT;
        context.getInput().holdKey(alt);
        try {
            context.getInput().scroll(steps);
        } finally {
            context.getInput().releaseKey(alt);
        }
    }

    private static void checkTableCenter(ClientGameTestContext context) {
        context.runOnClient(client -> {
            var screen = (FletchingScreen) client.gui.screen();
            var position = (dev.meow.fletching.test.mixin.TestContainerScreenAccessor) (Object) screen;
            int left = position.meow$left(), top = position.meow$top();
            if (left != (screen.width - 176) / 2 || top != (screen.height - 222) / 2)
                throw new AssertionError("The workbench panel must be centered independently of its tabs");
            int raised = 0;
            for (String name : java.util.List.of("Ammo", "Parts", "Storage", "Upgrades", "Quiver")) {
                var tab = screen.children().stream().filter(w -> w instanceof net.minecraft.client.gui.components.Button)
                    .map(w -> (net.minecraft.client.gui.components.Button) w)
                    .filter(b -> b.getMessage().getString().equals(name)).findFirst().orElseThrow();
                int right = tab.getX() + tab.getWidth();
                // Closed tabs end at the frame, the open one overlaps it by two pixels.
                if (tab.getX() < 0 || right != left && right != left + 2 || tab.getY() < top || tab.getY() + tab.getHeight() > top + 130)
                    throw new AssertionError("Tab must fit against the left edge of the frame above the inventory: " + name);
                if (right == left + 2) raised++;
            }
            if (raised != 1) throw new AssertionError("Exactly the open tab must stand out, got " + raised);
        });
    }

    /** Clicks the empty pattern slot until the wanted stored pattern, or the basic shape for null, is selected. */
    private static void choosePattern(ClientGameTestContext context, net.minecraft.world.item.Item pattern) {
        for (int click = 0; click <= BlueprintShelf.SIZE; click++) {
            if (context.computeOnClient(client -> ((FletchingMenu) client.player.containerMenu).selectedPattern() == pattern)) return;
            var before = context.computeOnClient(client -> java.util.Optional.ofNullable(((FletchingMenu) client.player.containerMenu).selectedPattern()));
            hoverSlot(context, FletchingMenu.PATTERN_SLOT);
            context.getInput().pressMouse(0);
            context.waitFor(client -> !java.util.Optional.ofNullable(((FletchingMenu) client.player.containerMenu).selectedPattern()).equals(before));
        }
        throw new AssertionError("Clicking the pattern slot never selected " + pattern);
    }

    private static void hoverNoteRow(ClientGameTestContext context, int supply) {
        var cursor = context.computeOnClient(client -> {
            var screen = (dev.meow.fletching.test.mixin.TestContainerScreenAccessor) client.gui.screen();
            double scale = client.getWindow().getGuiScale();
            // Note rows start at (180, 26) beside the frame, 14 pixels apart.
            return new double[]{(screen.meow$left() + 228) * scale, (screen.meow$top() + 26 + supply * 14 + 6) * scale};
        });
        context.getInput().setCursorPos(cursor[0], cursor[1]);
        context.waitTicks(4);
    }

    private static void choosePriority(ClientGameTestContext context, String choice) {
        // The Cloth Config screen stores the choice in the settings file and tells the server, as done here.
        context.runOnClient(client -> {
            for (var priority : QuiverPriority.values()) {
                var name = net.minecraft.network.chat.Component.translatable("meow_fletching.priority." + priority.getSerializedName()).getString();
                if (!name.equals(choice)) continue;
                FletchingConfig.local().client.quiverPriority = priority;
                FletchingConfig.save();
                // Outside a world the mod sends the choice itself on join (QuiverSettings.sync).
                if (net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking.canSend(QuiverPriority.Update.TYPE))
                    net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking.send(new QuiverPriority.Update(priority));
            }
        });
        context.waitTicks(2);
    }

    private static String arrowInfo(Minecraft client, ItemStack stack) {
        var context = net.minecraft.world.item.Item.TooltipContext.of(client.level);
        return String.join("\n", stack.getTooltipLines(context, client.player, net.minecraft.world.item.TooltipFlag.NORMAL)
            .stream().map(net.minecraft.network.chat.Component::getString).toList());
    }

    private static void hoverSlot(ClientGameTestContext context, int index) {
        var cursor = context.computeOnClient(client -> {
            var screen = (dev.meow.fletching.test.mixin.TestContainerScreenAccessor) client.gui.screen();
            var slot = client.player.containerMenu.getSlot(index);
            double scale = client.getWindow().getGuiScale();
            return new double[]{(screen.meow$left() + slot.x + 8) * scale, (screen.meow$top() + slot.y + 8) * scale};
        });
        context.getInput().setCursorPos(cursor[0], cursor[1]);
        context.waitTicks(4);
    }

    private static void checkQuiverSprites(Minecraft client) {
        for (var tier : java.util.List.of(MeowFletching.COPPER_QUIVER, MeowFletching.GOLD_QUIVER, MeowFletching.EMERALD_QUIVER, MeowFletching.ECHO_QUIVER)) {
            var quiver = new ItemStack(tier);
            int capacity = Quiver.totalCapacity(quiver);
            var id = BuiltInRegistries.ITEM.getKey(tier);
            int[] fills = {0, 1, capacity / 3, capacity / 3 + 1, 2 * capacity / 3, 2 * capacity / 3 + 1, capacity};
            String[] suffixes = {"", "_one", "_one", "_two", "_two", "_three", "_three"};
            for (int i = 0; i < fills.length; i++) {
                Quiver.store(quiver, fills[i] == 0 ? java.util.List.of() : java.util.List.of(new ItemStack(Items.ARROW, fills[i])));
                checkRenderedSprite(client, quiver, Identifier.fromNamespaceAndPath(MeowFletching.ID, "item/" + id.getPath() + suffixes[i]));
            }
        }
        for (int slots : Quiver.layouts(new ItemStack(MeowFletching.QUIVER))) {
            var quiver = new ItemStack(MeowFletching.QUIVER);
            Quiver.changeLayout(quiver, slots);
            for (int total : new int[]{0, 1, 21, 22, 42, 43, 64, 42, 1, 0}) {
                var pockets = Quiver.contents(quiver);
                int remaining = total;
                for (int i = slots - 1; i >= 0; i--) {
                    int count = Math.min(remaining, Quiver.capacity(quiver));
                    pockets.set(i, count == 0 ? ItemStack.EMPTY : new ItemStack(i % 2 == 0 ? Items.ARROW : Items.SPECTRAL_ARROW, count));
                    remaining -= count;
                }
                Quiver.store(quiver, pockets);
                String model = total == 0 ? "quiver" : total <= 21 ? "quiver_one" : total <= 42 ? "quiver_two" : "quiver_three";
                checkRenderedSprite(client, quiver, Identifier.fromNamespaceAndPath(MeowFletching.ID, "item/" + model));
            }
        }
    }

    private static void checkRenderedSprite(Minecraft client, ItemStack stack, Identifier expected) {
        var state = new ItemStackRenderState();
        client.getItemModelResolver().updateForTopItem(state, stack, ItemDisplayContext.FIRST_PERSON_RIGHT_HAND,
            client.level, client.player, 0);
        var material = state.pickParticleMaterial(RandomSource.create(1));
        if (material == null || !material.sprite().contents().name().equals(expected))
            throw new AssertionError("Expected rendered sprite " + expected + ", got " + material);
    }
}
