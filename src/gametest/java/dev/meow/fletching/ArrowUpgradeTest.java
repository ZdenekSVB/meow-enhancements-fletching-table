package dev.meow.fletching;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.npc.villager.VillagerProfession;
import net.minecraft.world.entity.projectile.arrow.Arrow;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.EntityHitResult;
import static dev.meow.fletching.FletchingMenu.*;

public final class ArrowUpgradeTest {
    @GameTest
    public void storedInlayMaterial(GameTestHelper test) {
        var player = test.makeMockPlayer(GameType.SURVIVAL);
        var menu = FletchingGameTest.equipped(test, player);
        menu.clickMenuButton(player, BLUEPRINTS_TAB);
        menu.getSlot(FIRST_SUPPLY + SUPPLIES.indexOf(Items.QUARTZ)).set(new ItemStack(Items.QUARTZ, 3));
        menu.getSlot(FIRST_SUPPLY + SUPPLIES.indexOf(Items.AMETHYST_SHARD)).set(new ItemStack(Items.AMETHYST_SHARD, 2));
        menu.clickMenuButton(player, INLAYS_TAB);
        test.assertFalse(menu.getSlot(INLAY_MATERIAL).isActive(), "With storage the material comes from the shelf");
        test.assertTrue(menu.inlayMaterial().is(Items.QUARTZ), "The first stocked supply is picked");
        test.assertFalse(menu.clickMenuButton(player, FIRST_INLAY_PICK + SUPPLIES.indexOf(Items.SLIME_BALL)), "An empty supply cannot be picked");
        test.assertTrue(menu.clickMenuButton(player, FIRST_INLAY_PICK + SUPPLIES.indexOf(Items.AMETHYST_SHARD)), "A stocked supply can be picked");
        menu.getSlot(INLAY_ARROW).set(new ItemStack(Items.ARROW, 4));
        menu.clicked(INLAY_OUTPUT, 0, ContainerInput.PICKUP, player);
        var crafted = menu.getCarried();
        test.assertTrue(crafted.getCount() == 4 && ArrowInlays.of(crafted).level(ArrowInlays.Kind.AMETHYST) == 1, "The picked supply upgrades the arrows");
        menu.setCarried(ItemStack.EMPTY);
        test.assertTrue(menu.storedSupply(SUPPLIES.indexOf(Items.AMETHYST_SHARD)) == 1 && menu.storedSupply(SUPPLIES.indexOf(Items.QUARTZ)) == 3,
            "Only the picked supply pays");
        menu.clickMenuButton(player, ARROWS_TAB);
        test.assertTrue(menu.getSlot(FIRST_TOOL).isActive(), "The tool rack stays open on Ammo");
        test.succeed();
    }

    @GameTest
    public void tableKeepsIndependentSlots(GameTestHelper test) {
        var player = test.makeMockPlayer(GameType.SURVIVAL);
        var menu = FletchingGameTest.equipped(test, player);
        var base = ShaftUpgrade.CROSSWIND.upgrade(new ItemStack(ArrowParts.BREEZE_COMPLETE.item, 4)).result();
        menu.getSlot(SHAFT).set(new ItemStack(Items.STICK));
        menu.clickMenuButton(player, INLAYS_TAB);
        test.assertTrue(menu.getSlot(INLAY_OUTPUT).getItem().isEmpty() && !menu.getSlot(SHAFT).isActive(), "The previous recipe stays on Ammo");
        menu.getSlot(INLAY_ARROW).set(base);
        menu.getSlot(INLAY_MATERIAL).set(new ItemStack(Items.AMETHYST_SHARD, 3));
        menu.clicked(INLAY_OUTPUT, 0, ContainerInput.PICKUP, player);
        var first = menu.getCarried();
        test.assertTrue(first.getCount() == 4 && ArrowInlays.of(first).level(ArrowInlays.Kind.AMETHYST) == 1
            && ShaftUpgrade.CROSSWIND.active(first), "Four arrows keep both their blueprint and gemstone");
        test.assertTrue(!menu.getSlot(INLAY_ARROW).hasItem() && menu.getSlot(INLAY_MATERIAL).getItem().getCount() == 2, "Only one shard is paid");
        test.assertTrue(ArrowInlays.apply(first, new ItemStack(Items.SLIME_BALL)) == null, "One socket without echo");
        var expanded = ArrowInlays.apply(first, new ItemStack(Items.ECHO_SHARD)).result();
        test.assertTrue(ArrowInlays.apply(expanded, new ItemStack(Items.ECHO_SHARD)) == null, "A second echo shard cannot be used");
        var upgraded = ArrowInlays.apply(expanded, new ItemStack(Items.AMETHYST_SHARD)).result();
        test.assertTrue(ArrowInlays.of(upgraded).level(ArrowInlays.Kind.AMETHYST) == 2 &&
            ArrowInlays.apply(upgraded, new ItemStack(Items.QUARTZ)) == null, "The second upgrade fills the final socket");
        for (var kind : ArrowInlays.Kind.values()) {
            var material = kind.ingredient.getDefaultInstance();
            var one = ArrowInlays.apply(new ItemStack(Items.ARROW), material).result();
            test.assertTrue(ArrowInlays.apply(one, material) == null, "Second socket requires echo: " + kind);
            if (kind == ArrowInlays.Kind.RESIN) {
                test.assertTrue(ArrowInlays.apply(ArrowInlays.apply(one, new ItemStack(Items.ECHO_SHARD)).result(), material) == null, "Duplicate resin is never charged");
                continue;
            }
            var two = ArrowInlays.apply(ArrowInlays.apply(one, new ItemStack(Items.ECHO_SHARD)).result(), material).result();
            test.assertTrue(ArrowInlays.of(two).level(kind) == 2 && ArrowInlays.apply(two, material) == null,
                "Two upgrades of the same material, no third: " + kind);
            if (kind == ArrowInlays.Kind.AMETHYST || kind == ArrowInlays.Kind.PRISMARINE || kind == ArrowInlays.Kind.QUARTZ) {
                test.assertValueEqual(ArrowInlays.of(one).damageBonus(kind), 10, "Level I damage bonus");
                test.assertValueEqual(ArrowInlays.of(two).damageBonus(kind), kind == ArrowInlays.Kind.AMETHYST ? 15 : 25, "Level II damage bonus");
            }
        }
        menu.clickMenuButton(player, ARROWS_TAB);
        test.assertTrue(menu.getSlot(SHAFT).getItem().is(Items.STICK) && !menu.getSlot(OUTPUT).hasItem(), "Ammo preserves the base and waits for a part");
        test.succeed();
    }

    @GameTest
    public void windFeatherRecipeAndFlight(GameTestHelper test) {
        var level = test.getLevel();
        var grid = new ArrayList<>(Collections.nCopies(9, new ItemStack(Items.WIND_CHARGE)));
        for (int corner : List.of(0, 2, 6, 8)) grid.set(corner, ItemStack.EMPTY);
        grid.set(4, new ItemStack(MeowFletching.FLETCHING));
        var input = CraftingInput.of(3, 3, grid);
        var feather = level.getServer().getRecipeManager().getRecipeFor(RecipeType.CRAFTING, input, level).orElseThrow().value().assemble(input);
        test.assertTrue(feather.is(MeowFletching.BOOSTED_FLETCHING) && feather.getCount() == 1, "Four wind charges boost one feather");
        var bulk = new ArrayList<>(Collections.nCopies(9, new ItemStack(Items.WIND_CHARGE)));
        bulk.set(4, new ItemStack(Items.FEATHER));
        var bulkInput = CraftingInput.of(3, 3, bulk);
        var four = level.getServer().getRecipeManager().getRecipeFor(RecipeType.CRAFTING, bulkInput, level).orElseThrow().value().assemble(bulkInput);
        test.assertTrue(four.is(MeowFletching.WIND_FEATHER) && four.getCount() == 1, "Eight charges keep the whole feather intact");
        var cut = FletchingBatch.cut(four, HeadShape.BASIC).result();
        test.assertTrue(cut.is(MeowFletching.BOOSTED_FLETCHING) && cut.getCount() == 4, "Cutting a whole wind feather yields four vanes");
        var six = FletchingBatch.match(new ItemStack(Items.STICK), new ItemStack(Items.FLINT), four, HeadShape.BASIC).result();
        test.assertTrue(six.getCount() == 6 && six.has(MeowFletching.BOOSTED_FLIGHT), "Direct crafting yields six wind arrows");
        bulk.set(4, new ItemStack(MeowFletching.FLETCHING));
        test.assertFalse(level.getServer().getRecipeManager().getRecipeFor(RecipeType.CRAFTING, CraftingInput.of(3, 3, bulk), level).isPresent(),
            "The eight-charge batch requires an ordinary feather");
        var ammo = FletchingBatch.match(new ItemStack(Items.ARROW), ItemStack.EMPTY, feather, HeadShape.BASIC).result();
        var plain = new Arrow(level, 0, 100, 0, new ItemStack(Items.ARROW), null);
        var boosted = new Arrow(level, 0, 100, 0, ammo, null);
        plain.shoot(1, 0, 0, 2, 0);
        boosted.shoot(1, 0, 0, 2, 0);
        test.assertTrue(Math.abs(boosted.getDeltaMovement().x / plain.getDeltaMovement().x - 1.25) < 0.00001, "25 percent faster at launch");
        test.succeed();
    }

    @GameTest
    public void impactModifiersAndWaterDrag(GameTestHelper test) {
        var level = test.getLevel();
        var plain = new ItemStack(Items.ARROW);
        var first = ArrowInlays.apply(plain, new ItemStack(Items.PRISMARINE_SHARD)).result();
        var second = ArrowInlays.apply(ArrowInlays.apply(first, new ItemStack(Items.ECHO_SHARD)).result(), new ItemStack(Items.PRISMARINE_SHARD)).result();
        var tidal = FletchingBatch.match(plain, ItemStack.EMPTY, new ItemStack(MeowFletching.CURRENT_FLETCHING), HeadShape.BASIC).result();
        for (var stack : List.of(plain, first, second, tidal)) {
            var shot = new Arrow(level, 0, 100, 0, stack, null) {
                float drag() { return getWaterInertia(); }
            };
            float drag = stack == tidal ? 0.99f : 0.6f;
            test.assertValueEqual(shot.drag(), drag, "Water drag for this level");
        }
        test.assertValueEqual(ArrowInlays.of(second).damageMultiplier(EntityTypes.COD), 1.25f, "Prismarine II on fish");
        test.assertValueEqual(ArrowInlays.of(second).damageMultiplier(EntityTypes.COW), 1f, "No prismarine bonus on land mobs");
        var quartz = ArrowInlays.apply(plain, new ItemStack(Items.QUARTZ)).result();
        test.assertValueEqual(ArrowInlays.of(quartz).damageMultiplier(EntityTypes.BLAZE), 1.1f, "Quartz on a Nether mob");
        var mixed = ArrowInlays.apply(ArrowInlays.apply(quartz, new ItemStack(Items.ECHO_SHARD)).result(), new ItemStack(Items.AMETHYST_SHARD)).result();
        test.assertValueEqual(ArrowInlays.of(mixed).damageMultiplier(EntityTypes.BLAZE), 1.2f, "Distinct damage bonuses add");
        var slime = ArrowInlays.apply(plain, new ItemStack(Items.SLIME_BALL)).result();
        var slimeII = ArrowInlays.apply(ArrowInlays.apply(slime, new ItemStack(Items.ECHO_SHARD)).result(), new ItemStack(Items.SLIME_BALL)).result();
        for (var ammo : List.of(slime, slimeII)) {
            var cow = EntityTypes.COW.create(level, EntitySpawnReason.COMMAND);
            var hit = new Arrow(level, 0, 100, 0, ammo, null) {
                void strike() { setDeltaMovement(1, 0, 0); onHitEntity(new EntityHitResult(cow)); }
            };
            hit.strike();
            int ticks = ammo == slime ? 100 : 200;
            test.assertTrue(cow.getEffect(MobEffects.SLOWNESS).getDuration() == ticks && cow.getEffect(MobEffects.OOZING).getDuration() == ticks,
                "Actual slime impact gives both effects for " + ticks + " ticks");
        }
        test.succeed();
    }

    @GameTest
    public void survivalOnBlockImpact(GameTestHelper test) {
        var level = test.getLevel();
        var pos = test.absolutePos(new net.minecraft.core.BlockPos(0, 3, 0));
        level.setBlockAndUpdate(pos, net.minecraft.world.level.block.Blocks.STONE.defaultBlockState());
        var hit = new net.minecraft.world.phys.BlockHitResult(net.minecraft.world.phys.Vec3.atCenterOf(pos), net.minecraft.core.Direction.UP, pos, false);
        for (var body : ArrowParts.Body.values()) {
            var stack = new ItemStack(ArrowParts.of(body, HeadShape.BASIC.point(), true).item);
            var resin = ArrowInlays.apply(stack, new ItemStack(Items.RESIN_CLUMP)).result();
            int baseline = switch (body) {
                case WOOD -> 20;
                case BLAZE, BREEZE -> 35;
                case BAMBOO -> 40;
                case BONE -> 50;
                case COPPER -> 70;
                case END -> 80;
            };
            for (var ammo : List.of(stack, resin)) {
                int rank = ammo == stack ? 0 : 1;
                int expected = rank > 0 ? 100 : baseline;
                test.assertValueEqual(ArrowInlays.of(ammo).recovery(ArrowParts.appearance(ammo.getItem())), expected, "Displayed recovery");
                int survived = 0, trials = 500;
                var seeds = new java.util.Random(20261129L);
                for (int i = 0; i < trials; i++) {
                    var shot = new Arrow(level, pos.getX(), pos.getY() + 1, pos.getZ(), ammo.copy(), null) {
                        void impact() { onHitBlock(hit); }
                    };
                    shot.getRandom().setSeed(seeds.nextLong());
                    shot.impact();
                    if (!shot.isRemoved()) survived++;
                }
                com.mojang.logging.LogUtils.getLogger().info("Shaft recovery {} resin {}: {}/{} (expected {}%)", body, rank, survived, trials, expected);
                test.assertTrue(expected == 100 ? survived == trials : Math.abs(survived * 100.0 / trials - expected) < 7,
                    body + " resin " + rank + " actual impact survival " + survived + "/" + trials);
            }
        }
        test.succeed();
    }

    @GameTest
    public void mobAmmunition(GameTestHelper test) {
        var level = test.getLevel();
        for (boolean pillager : List.of(false, true)) {
            var mob = pillager ? EntityTypes.PILLAGER.create(level, EntitySpawnReason.COMMAND) : EntityTypes.SKELETON.create(level, EntitySpawnReason.COMMAND);
            var weapon = new ItemStack(pillager ? Items.CROSSBOW : Items.BOW);
            mob.getRandom().setSeed(702);
            int[] bodies = new int[ArrowParts.Body.values().length];
            int[] shapes = new int[HeadShape.values().length];
            int amethyst = 0;
            for (int i = 0; i < 10000; i++) {
                var ammo = mob.getProjectile(weapon);
                var parts = ArrowParts.appearance(ammo.getItem());
                bodies[parts.body.ordinal()]++;
                shapes[parts.shape.ordinal()]++;
                amethyst += ArrowInlays.of(ammo).level(ArrowInlays.Kind.AMETHYST);
            }
            int[] expected = pillager ? new int[]{70, 0, 0, 0, 0, 20, 10} : new int[]{25, 0, 0, 0, 5, 60, 10};
            for (var body : ArrowParts.Body.values())
                test.assertTrue(Math.abs(bodies[body.ordinal()] - expected[body.ordinal()] * 100) < 160, "Shaft rate " + body);
            for (var shape : HeadShape.values()) {
                int rate = pillager ? (shape == HeadShape.BASIC ? 50 : 25) : (shape == HeadShape.BASIC ? 100 : 0);
                test.assertTrue(Math.abs(shapes[shape.ordinal()] - rate * 100) < 160, "Head rate " + shape);
            }
            test.assertTrue(Math.abs(amethyst - 2000) < 160, "Independent 20 percent amethyst roll");
            var special = new ItemStack(Items.SPECTRAL_ARROW);
            mob.setItemSlot(EquipmentSlot.OFFHAND, special);
            test.assertTrue(mob.getProjectile(weapon) == special, "Explicitly equipped ammunition wins");
        }
        test.succeed();
    }

    @GameTest
    public void realMobShotsCarryUpgrades(GameTestHelper test) {
        var level = test.getLevel();
        var from = test.absoluteVec(new net.minecraft.world.phys.Vec3(1, 12, 1));
        var cow = EntityTypes.COW.create(level, EntitySpawnReason.COMMAND);
        cow.setPos(from.add(6, 0, 0));
        var skeleton = EntityTypes.SKELETON.create(level, EntitySpawnReason.COMMAND);
        var pillager = EntityTypes.PILLAGER.create(level, EntitySpawnReason.COMMAND);
        for (var mob : List.of(skeleton, pillager)) {
            mob.setPos(from);
            mob.getRandom().setSeed(94);
            var weapon = new ItemStack(mob == skeleton ? Items.BOW : Items.CROSSBOW);
            mob.setItemSlot(EquipmentSlot.MAINHAND, weapon);
            boolean sawSpecial = false, sawAmethyst = false;
            for (int i = 0; i < 60 && !(sawSpecial && sawAmethyst); i++) {
                if (mob == skeleton) skeleton.performRangedAttack(cow, 1);
                else {
                    var crossbow = (net.minecraft.world.item.CrossbowItem) weapon.getItem();
                    crossbow.onUseTick(level, pillager, weapon, weapon.getUseDuration(pillager) - net.minecraft.world.item.CrossbowItem.getChargeDuration(weapon, pillager) - 1);
                    crossbow.performShooting(level, pillager, net.minecraft.world.InteractionHand.MAIN_HAND, weapon, 2f, 0f, cow);
                }
                var shots = level.getEntitiesOfClass(Arrow.class, mob.getBoundingBox().inflate(3), a -> a.getOwner() == mob);
                test.assertValueEqual(shots.size(), 1, "A ranged attack creates one projectile");
                var arrow = shots.getFirst();
                var ammo = arrow.getPickupItemStackOrigin();
                var drop = new ArrayList<ItemStack>();
                MobArrows.matchArrowDrops(mob, drop::add).accept(new ItemStack(Items.ARROW, 3));
                var expectedDrop = ammo.copyWithCount(3);
                expectedDrop.remove(net.minecraft.core.component.DataComponents.INTANGIBLE_PROJECTILE);
                test.assertTrue(drop.size() == 1 && ItemStack.matches(drop.getFirst(), expectedDrop),
                    "A skeleton or pillager arrow loot roll follows this specific shot");
                sawAmethyst |= ArrowInlays.of(ammo).level(ArrowInlays.Kind.AMETHYST) == 1;
                sawSpecial |= !ammo.is(Items.ARROW);
                arrow.discard();
            }
            test.assertTrue(sawSpecial && sawAmethyst, "The actual mob projectile retains its rolled shaft and gem");
        }
        test.succeed();
    }

    @GameTest
    public void fletcherRolledOffers(GameTestHelper test) {
        var level = test.getLevel();
        var observed = new java.util.HashSet<net.minecraft.world.item.Item>();
        for (int rank = 1; rank <= 5; rank++) {
            int samples = rank >= 3 ? 100 : 1;
            for (int sample = 0; sample < samples; sample++) {
                var villager = EntityTypes.VILLAGER.create(level, EntitySpawnReason.COMMAND);
                villager.setVillagerData(villager.getVillagerData().withProfession(level.registryAccess(), VillagerProfession.FLETCHER).withLevel(rank));
                for (var trade : villager.getOffers()) {
                    var price = trade.getBaseCostA();
                    var result = trade.getResult();
                    int cost = price.getCount(), sold = result.getCount();
                    observed.add(result.getItem());
                    test.assertFalse(result.is(Items.ECHO_SHARD), "Fletchers never sell echo shards");
                    boolean valid = switch (rank) {
                        case 1 -> price.is(Items.COBWEB) ? cost >= 15 && cost <= 20 && result.is(Items.EMERALD)
                            : cost == 1 && result.is(Items.ARROW) && sold >= 8 && sold <= 16 && ArrowInlays.of(result).level(ArrowInlays.Kind.RESIN) == 1;
                        case 2 -> price.is(Items.FEATHER) ? cost >= 10 && cost <= 15 && result.is(Items.EMERALD)
                            : result.is(Items.BOW) && cost >= 2 && cost <= 3;
                        case 3 -> (result.is(Items.RESIN_CLUMP) || result.is(Items.SLIME_BALL) || result.is(Items.AMETHYST_SHARD))
                            && cost >= 2 && cost <= 4 && sold >= 1 && sold <= 2;
                        case 4 -> result.is(MeowFletching.QUIVER) && sold == 1 && cost >= 2 && cost <= 4
                            || result.is(MeowFletching.COPPER_QUIVER) && sold == 1 && cost >= 4 && cost <= 10
                            || result.is(MeowFletching.GOLD_QUIVER) && sold == 1 && cost >= 12 && cost <= 20
                            || (result.is(Items.PRISMARINE_SHARD) || result.is(Items.QUARTZ)) && sold >= 1 && sold <= 2 && cost >= 2 && cost <= 4;
                        default -> result.is(MeowFletching.ANCIENT_QUIVER_CLASP)
                            || (result.is(MeowFletching.BARBED_PATTERN) || result.is(MeowFletching.PIERCING_PATTERN)) && cost == 12 && sold == 1
                            || ArrowInlays.complete(result) && sold >= 8 && sold <= 16 && cost >= 2 && cost <= 6;
                    };
                    test.assertTrue(valid, "Unexpected offer at level " + rank + ": " + price + " for " + result);
                }
                test.assertValueEqual(villager.getOffers().size(), rank == 5 ? 3 : rank == 4 ? 1 : 2, "Offers generated at level " + rank);
                if (rank == 5) test.assertValueEqual(villager.getOffers().stream().filter(o -> ArrowInlays.complete(o.getResult())).count(), 2L,
                    "Specialties never take the place of the two regular master arrow offers");
            }
        }
        test.assertTrue(observed.containsAll(List.of(MeowFletching.QUIVER, MeowFletching.COPPER_QUIVER, MeowFletching.GOLD_QUIVER,
            Items.RESIN_CLUMP, Items.SLIME_BALL, Items.AMETHYST_SHARD, Items.PRISMARINE_SHARD, Items.QUARTZ)),
            "Actual merchants roll every quiver tier, every material and experts without quivers");
        test.succeed();
    }

    @GameTest
    public void dimensionalFeathersRecipesAndParts(GameTestHelper test) {
        var level = test.getLevel();
        var ingredients = java.util.Map.of(FlightVane.BLAZE, Items.BLAZE_POWDER, FlightVane.MAGMA, Items.MAGMA_CREAM,
            FlightVane.CHORUS, Items.POPPED_CHORUS_FRUIT, FlightVane.PHANTOM, Items.PHANTOM_MEMBRANE);
        ingredients.forEach((vane, ingredient) -> {
            var grid = new ArrayList<>(Collections.nCopies(9, new ItemStack(ingredient)));
            grid.set(4, new ItemStack(Items.FEATHER));
            var input = CraftingInput.of(3, 3, grid);
            var feather = level.getServer().getRecipeManager().getRecipeFor(RecipeType.CRAFTING, input, level).orElseThrow().value().assemble(input);
            test.assertTrue(feather.is(vane.feather()) && feather.getCount() == 1, "Eight ingredients around a feather make one " + vane);
            var cut = FletchingBatch.cut(feather, HeadShape.BASIC).result();
            test.assertTrue(cut.is(vane.vane()) && cut.getCount() == 4, "A sword cuts the whole feather into four vanes");
            var six = FletchingBatch.match(new ItemStack(Items.STICK), new ItemStack(Items.FLINT), feather, HeadShape.BASIC).result();
            test.assertTrue(six.getCount() == 6 && FlightVane.of(six) == vane, "Direct crafting yields six arrows with the vane");
        });
        var ring = new ArrayList<>(Collections.nCopies(9, new ItemStack(Items.FEATHER)));
        ring.set(4, new ItemStack(Items.SHULKER_SHELL));
        var ringInput = CraftingInput.of(3, 3, ring);
        var shulker = level.getServer().getRecipeManager().getRecipeFor(RecipeType.CRAFTING, ringInput, level).orElseThrow().value().assemble(ringInput);
        test.assertTrue(shulker.is(MeowFletching.SHULKER_FEATHER) && shulker.getCount() == 8, "One shulker shell turns eight feathers");
        var wind = FletchingBatch.match(new ItemStack(Items.ARROW), ItemStack.EMPTY, new ItemStack(MeowFletching.BOOSTED_FLETCHING), HeadShape.BASIC).result();
        var swapped = FletchingBatch.match(wind, ItemStack.EMPTY, new ItemStack(MeowFletching.PHANTOM_VANE), HeadShape.BASIC).result();
        test.assertTrue(FlightVane.of(swapped) == FlightVane.PHANTOM && !swapped.has(MeowFletching.BOOSTED_FLIGHT), "A new vane replaces the old one");
        test.assertTrue(FletchingBatch.vane(swapped) == MeowFletching.PHANTOM_VANE, "Taking the arrow apart returns the phantom vane");
        test.assertTrue(FletchingBatch.match(swapped, ItemStack.EMPTY, new ItemStack(MeowFletching.PHANTOM_VANE), HeadShape.BASIC) == null,
            "The same vane cannot go on twice");
        test.succeed();
    }

    private static ItemStack vaned(FlightVane vane) {
        var stack = new ItemStack(Items.ARROW);
        vane.apply(stack);
        return stack;
    }

    @GameTest
    public void dimensionalVanesInFlight(GameTestHelper test) {
        var level = test.getLevel();
        var plain = new Arrow(level, 0, 100, 0, new ItemStack(Items.ARROW), null);
        var blaze = new Arrow(level, 0, 100, 0, vaned(FlightVane.BLAZE), null);
        var chorus = new Arrow(level, 0, 100, 0, vaned(FlightVane.CHORUS), null);
        for (var arrow : List.of(plain, blaze, chorus)) arrow.shoot(1, 0, 0, 2, 0);
        test.assertValueEqual(blaze.getDeltaMovement().x, plain.getDeltaMovement().x, "Blaze vanes only speed up in the Nether");
        test.assertValueEqual(chorus.getDeltaMovement().x, plain.getDeltaMovement().x, "Chorus vanes only speed up in the End");
        test.assertValueEqual(FlightVane.BLAZE.launchSpeed(level), 1f, "No blaze bonus in the overworld");
        var phantom = new Arrow(level, 0, 100, 0, vaned(FlightVane.PHANTOM), null) {
            double fall() { return getGravity(); }
        };
        var still = new Arrow(level, 0, 100, 0, new ItemStack(Items.ARROW), null) {
            double fall() { return getGravity(); }
        };
        test.assertTrue(Math.abs(phantom.fall() / still.fall() - FletchingConfig.gameplay().phantomGravity()) < 1e-6, "Phantom vanes fall slower");

        var start = test.absoluteVec(new net.minecraft.world.phys.Vec3(1.5, 4, 1.5));
        var burning = new Arrow(level, start.x, start.y, start.z, new ItemStack(Items.ARROW), null);
        var magma = new Arrow(level, start.x, start.y, start.z + 2, vaned(FlightVane.MAGMA), null);
        for (var arrow : List.of(burning, magma)) {
            level.addFreshEntity(arrow);
            arrow.setDeltaMovement(0.5, 0, 0);
            arrow.igniteForSeconds(5);
            arrow.tick();
        }
        test.assertTrue(Math.abs(magma.getDeltaMovement().x / burning.getDeltaMovement().x - ArrowInlays.BOOST_SPEED) < 1e-4,
            "A burning magma arrow speeds up once");
        test.assertValueEqual(((ArrowAppearance) magma).meow$vaneBoost(), ArrowInlays.BOOST_SPEED, "Impact ignores the magma boost");

        var zombie = EntityTypes.ZOMBIE.create(level, EntitySpawnReason.COMMAND);
        zombie.setNoAi(true);
        zombie.setPos(start.add(4, -1, 1));
        level.addFreshEntity(zombie);
        var homing = new Arrow(level, start.x, start.y, start.z, vaned(FlightVane.SHULKER), null);
        var straight = new Arrow(level, start.x, start.y, start.z, new ItemStack(Items.ARROW), null);
        for (var arrow : List.of(homing, straight)) {
            level.addFreshEntity(arrow);
            arrow.setDeltaMovement(0.5, 0, 0);
            for (int i = 0; i < 4; i++) arrow.tick();
        }
        test.assertTrue(homing.getDeltaMovement().z > 0.01 && Math.abs(straight.getDeltaMovement().z) < 1e-6, "A shulker arrow curves toward the zombie");
        for (var entity : List.of(burning, magma, homing, straight, zombie)) entity.discard();
        test.succeed();
    }

    @GameTest
    public void gameplaySettingsTravelToClients(GameTestHelper test) {
        var values = new FletchingConfig.Gameplay();
        values.vaneSpeedBonus = 40;
        values.phantomDropReduction = 95;
        values.shulkerRange = 9;
        values.magmaVane = false;
        values.featherSalvage = 33;
        var buffer = io.netty.buffer.Unpooled.buffer();
        FletchingConfig.Gameplay.CODEC.encode(buffer, values);
        var copy = FletchingConfig.Gameplay.CODEC.decode(buffer);
        test.assertValueEqual(copy.vaneSpeedBonus, 40, "Speed bonus survives the trip");
        test.assertValueEqual(copy.phantomDropReduction, 90, "Values are clamped to their range");
        test.assertValueEqual(copy.shulkerRange, 9, "Range survives the trip");
        test.assertTrue(!copy.enabled(FlightVane.MAGMA) && copy.enabled(FlightVane.BLAZE) && copy.enabled(FlightVane.WIND),
            "Disabled vanes stay disabled, the rest stay on");
        test.assertValueEqual(copy.featherSalvage, 33, "Salvage chance survives the trip");
        test.assertValueEqual(copy.speedMultiplier(), 1.4f, "The bonus turns into a multiplier");
        test.succeed();
    }
}
