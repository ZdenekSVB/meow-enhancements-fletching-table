package dev.meow.fletching;

import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.core.Registry;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.decoration.Cushion;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.component.DyedItemColor;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.throwableitemprojectile.ThrowableItemProjectile;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.VaultBlock;
import net.minecraft.world.level.block.entity.vault.VaultState;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;

public final class CrossbowPayload extends ThrowableItemProjectile {
    private static final TagKey<Item> TOOLS = TagKey.create(Registries.ITEM,
        Identifier.fromNamespaceAndPath(MeowFletching.ID, "crossbow_tools"));
    private static final ScopedValue<ItemStack> PAID_CREATIVE_TOOL = ScopedValue.newInstance();
    private static final ResourceKey<EntityType<?>> KEY = ResourceKey.create(Registries.ENTITY_TYPE,
        Identifier.fromNamespaceAndPath(MeowFletching.ID, "crossbow_payload"));
    public static final EntityType<CrossbowPayload> TYPE =
        EntityType.Builder.<CrossbowPayload>of(CrossbowPayload::new, MobCategory.MISC)
            .sized(0.25f, 0.25f).clientTrackingRange(8).updateInterval(2).build(KEY);

    static void register() { Registry.register(BuiltInRegistries.ENTITY_TYPE, KEY, TYPE); }

    CrossbowPayload(EntityType<? extends CrossbowPayload> type, Level level) { super(type, level); }
    public CrossbowPayload(Level level, LivingEntity shooter, ItemStack item) { super(TYPE, shooter, level, item); }
    @Override protected Item getDefaultItem() { return Items.STICK; }

    public static boolean isTool(ItemStack stack) { return stack.is(TOOLS); }

    public static boolean isUsingPaidCreativeTool(Player player) {
        return PAID_CREATIVE_TOOL.isBound() && player.getMainHandItem() == PAID_CREATIVE_TOOL.get();
    }

    /** A crossbow with OmniCrossbow's Omni enchantment: there OmniCrossbow decides what a loaded item does. */
    public static boolean omniEnchanted(ItemStack weapon) {
        for (var enchantment : weapon.getEnchantments().keySet())
            if (enchantment.is(net.minecraft.resources.Identifier.fromNamespaceAndPath("omnicrossbow", "omni"))) return true;
        return false;
    }

    public static boolean supports(ItemStack stack) {
        return isTool(stack) || stack.has(DataComponents.DYE) || stack.is(Items.GOLDEN_DANDELION)
            || stack.is(Items.TRIAL_KEY) || stack.is(Items.OMINOUS_TRIAL_KEY) || stack.is(Items.TORCH)
            || stack.is(Items.REDSTONE_TORCH) || stack.is(ItemTags.SAPLINGS) || stack.is(ItemTags.VILLAGER_PLANTABLE_SEEDS)
            || stack.is(Items.PUMPKIN_SEEDS) || stack.is(Items.MELON_SEEDS) || stack.is(Items.TORCHFLOWER_SEEDS)
            || stack.is(Items.PITCHER_POD);
    }

    @Override protected void onHit(HitResult hit) {
        super.onHit(hit);
        if (!(level() instanceof ServerLevel level) || isRemoved() || hit.getType() == HitResult.Type.MISS) return;
        var cargo = getItem().copy();
        boolean recoverable = cargo.remove(DataComponents.INTANGIBLE_PROJECTILE) == null;
        if (getOwner() instanceof ServerPlayer player && player.level() == level && player.isAlive()
            && !player.isSpectator() && (recoverable || player.hasInfiniteMaterials())) {
            // Vanilla tools, vaults and baby mobs read and sometimes replace the stack in the acting hand.
            var held = player.getMainHandItem();
            player.setItemInHand(InteractionHand.MAIN_HAND, cargo);
            try {
                if (hit instanceof BlockHitResult block && mayAct(level, player, block.getBlockPos())) {
                    applyBlockHit(level, player, cargo, block, recoverable);
                } else if (player.mayBuild() && hit instanceof EntityHitResult entity && mayAct(level, player, entity.getEntity().blockPosition())) {
                    if (cargo.has(DataComponents.DYE) && recolorEntity(player, entity, cargo.get(DataComponents.DYE))) {
                        cargo.consume(1, player);
                    } else if (cargo.is(Items.GOLDEN_DANDELION) && entity.getEntity() instanceof Mob mob && mob.isBaby()) {
                        mob.interact(player, InteractionHand.MAIN_HAND, hit.getLocation().subtract(mob.position()));
                    }
                }
                cargo = player.getMainHandItem();
            } finally {
                player.setItemInHand(InteractionHand.MAIN_HAND, held);
            }
        }
        if (recoverable && !cargo.isEmpty()) {
            setPos(hit.getLocation());
            spawnAtLocation(level, cargo);
        }
        discard();
    }

    private static boolean recolorEntity(ServerPlayer player, EntityHitResult hit, DyeColor color) {
        if (hit.getEntity() instanceof Cushion cushion) {
            if (cushion.getColor() == color) return false;
            cushion.setColor(color);
            return true;
        }
        if (!(hit.getEntity() instanceof LivingEntity target) || !target.isAlive() || target.isSpectator()
            || target instanceof Player other && !player.canHarmPlayer(other)) return false;
        var box = target.getBoundingBox();
        double height = (hit.getLocation().y - box.minY) / box.getYsize();
        if (target.isFallFlying() || target.isVisuallySwimming() || target.isSleeping()) {
            var facing = target.getLookAngle().multiply(1, 0, 1).normalize();
            height = 0.5 + hit.getLocation().subtract(box.getCenter()).dot(facing) / Math.max(box.getXsize(), box.getZsize());
        }
        EquipmentSlot slot;
        if (height > 0.2 && !target.getItemBySlot(EquipmentSlot.BODY).isEmpty()) slot = EquipmentSlot.BODY;
        else if (height >= 0.78) slot = EquipmentSlot.HEAD;
        else if (height >= 0.44) slot = EquipmentSlot.CHEST;
        else if (height >= 0.20) slot = EquipmentSlot.LEGS;
        else slot = EquipmentSlot.FEET;
        var armor = target.getItemBySlot(slot);
        if (!armor.is(ItemTags.CAULDRON_CAN_REMOVE_DYE)) return false;
        var dyed = new DyedItemColor(net.minecraft.util.CommonColors.TEXTURE_TINT_COLORS.pick(color) & 0xFFFFFF);
        if (dyed.equals(armor.get(DataComponents.DYED_COLOR))) return false;
        var replacement = armor.copy();
        replacement.set(DataComponents.DYED_COLOR, dyed);
        target.setItemSlot(slot, replacement);
        return true;
    }

    static boolean mayAct(ServerLevel level, ServerPlayer player, BlockPos pos) {
        return level.isInWorldBounds(pos) && level.getWorldBorder().isWithinBounds(pos) && level.mayInteract(player, pos);
    }

    private static void applyBlockHit(ServerLevel level, ServerPlayer player, ItemStack cargo, BlockHitResult hit,
                                      boolean recoverable) {
        if (recoverable && isTool(cargo) && player.hasInfiniteMaterials()) {
            // The real tool was removed at loading. Use normal harvesting and wear for this impact only.
            ScopedValue.where(PAID_CREATIVE_TOOL, cargo).run(() -> useOnBlock(level, player, cargo, hit));
        } else {
            useOnBlock(level, player, cargo, hit);
        }
    }

    private static void useOnBlock(ServerLevel level, ServerPlayer player, ItemStack cargo, BlockHitResult hit) {
        var pos = hit.getBlockPos();
        var state = level.getBlockState(pos);
        if (!player.mayBuild()) {
            if (player.gameMode.getGameModeForPlayer() == GameType.ADVENTURE && isTool(cargo) && toolMatches(cargo, state)) {
                harvest(player, cargo, pos, state);
            }
            return;
        }
        if (cargo.has(DataComponents.DYE)) {
            if (DyeBlocks.recolor(level, player, pos, cargo.get(DataComponents.DYE))) cargo.consume(1, player);
            return;
        }
        if (cargo.is(Items.TRIAL_KEY) || cargo.is(Items.OMINOUS_TRIAL_KEY)) {
            if (state.is(Blocks.VAULT)) {
                var phase = state.getValue(VaultBlock.STATE);
                // A remote shooter can be outside the proximity detector. The vault still validates the key and owner.
                if (phase == VaultState.INACTIVE || phase == VaultState.ACTIVE)
                    state.setValue(VaultBlock.STATE, VaultState.ACTIVE)
                        .useItemOn(cargo, level, player, InteractionHand.MAIN_HAND, hit);
            }
            return;
        }
        if (cargo.is(Items.GOLDEN_DANDELION)) return;
        boolean miningTarget = isTool(cargo) && toolMatches(cargo, state);
        // A fired shovel only digs. Hoes can still till soil before trying to harvest.
        boolean useFirst = !cargo.is(ItemTags.SHOVELS) && (!miningTarget || cargo.is(ItemTags.HOES));
        if (useFirst && mayAct(level, player, pos.relative(hit.getDirection()))
            && cargo.useOn(new UseOnContext(player, InteractionHand.MAIN_HAND, hit)).consumesAction()) return;
        if (miningTarget) harvest(player, cargo, pos, state);
    }

    private static void harvest(ServerPlayer player, ItemStack cargo, BlockPos pos, BlockState state) {
        if (state.getDestroySpeed(player.level(), pos) >= 0
            && (!state.requiresCorrectToolForDrops() || cargo.isCorrectToolForDrops(state))) {
            // Vanilla snapshots the fired tool for loot and XP before applying mining wear to it.
            player.gameMode.destroyBlock(pos);
        }
    }

    private static boolean toolMatches(ItemStack item, BlockState block) {
        return item.isCorrectToolForDrops(block)
            || (item.is(ItemTags.PICKAXES) && block.is(BlockTags.MINEABLE_WITH_PICKAXE))
            || (item.is(ItemTags.SHOVELS) && block.is(BlockTags.MINEABLE_WITH_SHOVEL))
            || (item.is(ItemTags.AXES) && block.is(BlockTags.MINEABLE_WITH_AXE))
            || (item.is(ItemTags.HOES) && block.is(BlockTags.MINEABLE_WITH_HOE));
    }
}
