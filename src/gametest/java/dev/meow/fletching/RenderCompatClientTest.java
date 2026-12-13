package dev.meow.fletching;

import dev.lambdaurora.lambdynlights.api.DynamicLightsContext;
import dev.lambdaurora.lambdynlights.api.DynamicLightsInitializer;
import java.util.List;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.loader.api.FabricLoader;
import net.irisshaders.iris.api.v0.IrisApi;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.projectile.arrow.Arrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.ChargedProjectiles;
import net.minecraft.world.phys.Vec3;

/**
 * Our own rendering beside Sodium, Iris and LambDynamicLights (K5, K6): arrows lodged in a mob, fiery arrows hanging
 * in the air at night, a crossbow loaded with a tool and a drawn bow with its nocked arrow. Runs with
 * {@code ./gradlew runClientGameTest -Pshaders} (Sodium, Iris with Complementary, LambDynamicLights) and in the
 * whole test instance ({@code -PwithMods}, without shaders: Complementary crashes in Sodium's shadow pass there).
 * Screenshots go to build/run/clientGameTest/screenshots.
 */
public final class RenderCompatClientTest implements FabricClientGameTest {
    private static DynamicLightsContext lights;

    @Override
    public void runTest(ClientGameTestContext context) {
        if (!Boolean.getBoolean("meow.test.render")) return;
        boolean shaders = Boolean.getBoolean("meow.test.shaders");
        for (String mod : shaders ? List.of("sodium", "iris", "lambdynlights") : List.of("sodium", "lambdynlights")) {
            if (!FabricLoader.getInstance().isModLoaded(mod)) throw new AssertionError(mod + " is not loaded");
        }
        var ember = ShaftUpgrade.EMBER_TRAIL.upgrade(new ItemStack(ArrowParts.BLAZE_COMPLETE.item)).result();
        var blazeVane = new ItemStack(Items.ARROW);
        blazeVane.set(MeowFletching.BLAZE_FLIGHT, net.minecraft.util.Unit.INSTANCE);
        if (!ShaftUpgrade.EMBER_TRAIL.active(ember)) throw new AssertionError("Ember Trail fixture is not tuned");

        try (var world = context.worldBuilder().create()) {
            context.waitFor(client -> client.player != null && client.level != null);
            int[] ids = world.getServer().computeOnServer(server -> {
                server.getCommands().performPrefixedCommand(server.createCommandSourceStack(), "time set midnight");
                var player = server.getPlayerList().getPlayers().getFirst();
                var level = player.level();
                player.snapTo(player.getX(), player.getY(), player.getZ(), 0, 10);
                player.setYHeadRot(0);
                var forward = new Vec3(0, 0, 1);
                var side = new Vec3(1, 0, 0);
                var cow = EntityTypes.COW.create(level, EntitySpawnReason.COMMAND);
                cow.snapTo(player.position().add(forward.scale(3.5)), 90, 0);
                cow.setYHeadRot(90);
                cow.setYBodyRot(90);
                cow.setNoAi(true);
                level.addFreshEntity(cow);
                var marks = new java.util.ArrayList<EmbeddedArrows.Mark>();
                for (var item : List.of(ArrowParts.END_COMPLETE.item, ArrowParts.BLAZE_COMPLETE.item, MeowFletching.BARBED)) {
                    var shot = new Arrow(level, cow.getX(), cow.getY(), cow.getZ(), new ItemStack(item), null);
                    shot.setDeltaMovement(forward.add(side.scale(0.4 * marks.size() - 0.4)));
                    marks.add(EmbeddedArrows.Mark.at(shot, cow, cow.position().add(side.scale(-0.45 + 0.3 * marks.size())).add(0, 0.9, -0.3)));
                }
                cow.setAttached(EmbeddedArrows.MARKS, List.copyOf(marks));
                int[] found = new int[3];
                found[0] = cow.getId();
                int i = 1;
                for (var ammo : List.of(ember, blazeVane)) {
                    var at = player.position().add(forward.scale(2.2)).add(side.scale(i == 1 ? -1.1 : 1.1)).add(0, 1.6, 0);
                    var arrow = new Arrow(level, at.x, at.y, at.z, ammo.copy(), null);
                    arrow.setNoGravity(true);
                    arrow.setDeltaMovement(Vec3.ZERO);
                    arrow.setYRot(90);
                    level.addFreshEntity(arrow);
                    found[i++] = arrow.getId();
                }
                player.setItemSlot(EquipmentSlot.MAINHAND, loadedCrossbow());
                player.getInventory().add(ember.copyWithCount(16));
                return found;
            });
            context.waitFor(client -> client.level.getEntity(ids[0]) instanceof Mob mob
                && mob.getAttachedOrElse(EmbeddedArrows.MARKS, List.of()).size() == 3
                && client.level.getEntity(ids[1]) instanceof ArrowAppearance first && first.meow$glow() == ArrowGlow.EMBER_TRAIL
                && client.level.getEntity(ids[2]) instanceof ArrowAppearance second && second.meow$glow() == ArrowGlow.BLAZE_VANE);

            // LambDynamicLights: the same light in hand and in flight.
            context.runOnClient(client -> {
                if (lights == null) throw new AssertionError("LambDynamicLights never called our initializer");
                var items = lights.itemLightSourceManager();
                check("Ember Trail arrow in hand", items.getLuminance(ember), ArrowGlow.EMBER_TRAIL);
                check("Blaze vane arrow in hand", items.getLuminance(blazeVane), ArrowGlow.BLAZE_VANE);
                check("Blaze rod shaft in hand", items.getLuminance(new ItemStack(ArrowParts.BLAZE_COMPLETE.item)), ArrowGlow.BLAZE_SHAFT);
                check("Plain arrow in hand", items.getLuminance(new ItemStack(Items.ARROW)), 0);
                var entities = lights.entityLightSourceManager();
                check("Ember Trail arrow in flight", entities.getLuminance(client.level.getEntity(ids[1])), ArrowGlow.EMBER_TRAIL);
                check("Blaze vane arrow in flight", entities.getLuminance(client.level.getEntity(ids[2])), ArrowGlow.BLAZE_VANE);
            });
            context.waitTicks(40);
            jeiTrades(context);
            shoot(context, world, "sodium");

            if (shaders) {
                context.runOnClient(client -> IrisApi.getInstance().getConfig().setShadersEnabledAndApply(true));
                context.waitFor(client -> IrisApi.getInstance().isShaderPackInUse(), 20 * 120);
                context.waitTicks(80);
                shoot(context, world, "iris");
                context.runOnClient(client -> IrisApi.getInstance().getConfig().setShadersEnabledAndApply(false));
                context.waitTicks(20);
            }
        }
    }

    /** With JEI Trades: the recipe screen for the ancient quiver clasp shows the master fletcher's bonus trade. */
    private static void jeiTrades(ClientGameTestContext context) {
        if (!net.fabricmc.loader.api.FabricLoader.getInstance().isModLoaded("jeitrades")) return;
        context.waitFor(client -> JeiCatcher.ready(), 20 * 60);
        context.runOnClient(client -> JeiCatcher.showRecipesFor(new ItemStack(MeowFletching.ANCIENT_QUIVER_CLASP)));
        context.waitTicks(20);
        context.runOnClient(client -> {
            if (client.gui.screen() == null) throw new AssertionError("JEI did not open a recipe screen for the clasp");
        });
        context.takeScreenshot("jei-trades-clasp");
        context.runOnClient(client -> client.gui.setScreen(null));
        context.waitTicks(5);
    }

    /** One picture with the loaded crossbow, then one with the drawn bow and its nocked Ember Trail arrow. */
    private static void shoot(ClientGameTestContext context, TestSingleplayerContext world, String renderer) {
        world.getServer().runOnServer(server -> server.getPlayerList().getPlayers().getFirst().setItemSlot(EquipmentSlot.MAINHAND, loadedCrossbow()));
        context.waitFor(client -> client.player.getMainHandItem().is(Items.CROSSBOW));
        context.waitTicks(5);
        context.takeScreenshot("render-" + renderer + "-crossbow");
        world.getServer().runOnServer(server -> server.getPlayerList().getPlayers().getFirst().setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.BOW)));
        context.waitFor(client -> client.player.getMainHandItem().is(Items.BOW));
        context.getInput().holdKey(options -> options.keyUse);
        context.waitTicks(25);
        context.runOnClient(client -> {
            if (!client.player.isUsingItem()) throw new AssertionError("The bow is not drawn");
        });
        context.takeScreenshot("render-" + renderer + "-bow");
        // Swap the bow away before letting go so no arrow flies off.
        world.getServer().runOnServer(server -> server.getPlayerList().getPlayers().getFirst().setItemSlot(EquipmentSlot.MAINHAND, loadedCrossbow()));
        context.waitFor(client -> client.player.getMainHandItem().is(Items.CROSSBOW));
        context.getInput().releaseKey(options -> options.keyUse);
        context.waitTicks(2);
    }

    private static ItemStack loadedCrossbow() {
        var crossbow = new ItemStack(Items.CROSSBOW);
        crossbow.set(DataComponents.CHARGED_PROJECTILES, ChargedProjectiles.of(new ItemStackTemplate(Items.IRON_PICKAXE)));
        return crossbow;
    }

    private static void check(String what, int actual, int expected) {
        if (actual != expected) throw new AssertionError(what + " gives light " + actual + ", expected " + expected);
    }

    public static final class LightCatcher implements DynamicLightsInitializer {
        @Override
        public void onInitializeDynamicLights(DynamicLightsContext context) {
            lights = context;
        }
    }
}
