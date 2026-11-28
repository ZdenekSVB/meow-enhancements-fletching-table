package dev.meow.fletching;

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
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.projectile.throwableitemprojectile.ThrowableItemProjectile;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.VaultBlock;
import net.minecraft.world.level.block.entity.vault.VaultState;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;

public final class CrossbowPayload extends ThrowableItemProjectile {
    private static final ResourceKey<EntityType<?>> KEY = ResourceKey.create(Registries.ENTITY_TYPE,
        Identifier.fromNamespaceAndPath(MeowFletching.ID, "crossbow_payload"));
    public static final EntityType<CrossbowPayload> TYPE =
        EntityType.Builder.<CrossbowPayload>of(CrossbowPayload::new, MobCategory.MISC)
            .sized(0.25f, 0.25f).clientTrackingRange(8).updateInterval(2).build(KEY);

    static void register() { Registry.register(BuiltInRegistries.ENTITY_TYPE, KEY, TYPE); }

    CrossbowPayload(EntityType<? extends CrossbowPayload> type, Level level) { super(type, level); }
    public CrossbowPayload(Level level, LivingEntity shooter, ItemStack item) { super(TYPE, shooter, level, item); }
    @Override protected Item getDefaultItem() { return Items.STICK; }

    public static boolean supports(ItemStack stack) {
        return stack.is(ItemTags.PICKAXES) || stack.is(ItemTags.SHOVELS) || stack.is(ItemTags.AXES)
            || stack.is(ItemTags.HOES) || stack.has(DataComponents.DYE) || stack.is(Items.GOLDEN_DANDELION)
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
            && player.mayBuild() && (recoverable || player.hasInfiniteMaterials())) {
            // Vanilla tools, vaults and baby mobs read and sometimes replace the stack in the acting hand.
            var held = player.getMainHandItem();
            player.setItemInHand(InteractionHand.MAIN_HAND, cargo);
            try {
                if (hit instanceof BlockHitResult block && mayAct(level, player, block.getBlockPos())) {
                    useOnBlock(level, player, cargo, block);
                } else if (hit instanceof EntityHitResult entity && cargo.is(Items.GOLDEN_DANDELION)
                    && entity.getEntity() instanceof Mob mob && mob.isBaby() && mayAct(level, player, mob.blockPosition())) {
                    mob.interact(player, InteractionHand.MAIN_HAND, hit.getLocation().subtract(mob.position()));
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

    static boolean mayAct(ServerLevel level, ServerPlayer player, net.minecraft.core.BlockPos pos) {
        return level.isInWorldBounds(pos) && level.getWorldBorder().isWithinBounds(pos) && level.mayInteract(player, pos);
    }

    private static void useOnBlock(ServerLevel level, ServerPlayer player, ItemStack cargo, BlockHitResult hit) {
        var pos = hit.getBlockPos();
        var state = level.getBlockState(pos);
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
        if (!mayAct(level, player, pos.relative(hit.getDirection()))) return;
        if (cargo.useOn(new UseOnContext(player, InteractionHand.MAIN_HAND, hit)).consumesAction()) return;
        if (state.getDestroySpeed(level, pos) < 0 || !toolMatches(cargo, state)
            || (state.requiresCorrectToolForDrops() && !cargo.isCorrectToolForDrops(state))) return;
        player.gameMode.destroyBlock(pos);
    }

    private static boolean toolMatches(ItemStack item, BlockState block) {
        return (item.is(ItemTags.PICKAXES) && block.is(BlockTags.MINEABLE_WITH_PICKAXE))
            || (item.is(ItemTags.SHOVELS) && block.is(BlockTags.MINEABLE_WITH_SHOVEL))
            || (item.is(ItemTags.AXES) && block.is(BlockTags.MINEABLE_WITH_AXE))
            || (item.is(ItemTags.HOES) && block.is(BlockTags.MINEABLE_WITH_HOE));
    }
}
