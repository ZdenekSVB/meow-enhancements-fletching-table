package dev.meow.fletching;

import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

public final class ArrowGrindstone {
    private ArrowGrindstone() {}

    public static void initialize() {
        UseBlockCallback.EVENT.register(ArrowGrindstone::use);
    }

    static InteractionResult use(Player player, Level level, InteractionHand hand, BlockHitResult hit) {
        if (player.isSpectator() || !player.isSecondaryUseActive() || !level.getBlockState(hit.getBlockPos()).is(Blocks.GRINDSTONE))
            return InteractionResult.PASS;
        var held = player.getItemInHand(hand);
        var parts = ArrowParts.appearance(held.getItem());
        if (parts == null || !parts.tipped && !parts.feathered) return InteractionResult.PASS;
        if (level instanceof ServerLevel server) {
            // Keep the shaft's upgrades on its single physical item; the wind bonus belongs to the feather.
            var arrow = held.split(1);
            var shaft = arrow.transmuteCopy(ArrowParts.of(parts.body, Items.AIR, false).item, 1);
            shaft.remove(MeowFletching.BOOSTED_FLIGHT);
            var front = hit.getDirection().getAxis().isHorizontal() ? hit.getDirection() : player.getDirection().getOpposite();
            var origin = Vec3.atCenterOf(hit.getBlockPos()).add(front.getUnitVec3().scale(0.72));
            if (!server.noCollision(AABB.ofSize(origin.add(0, 0.125, 0), 0.25, 0.25, 0.25))) {
                front = hit.getDirection();
                origin = hit.getLocation().add(front.getUnitVec3().scale(0.28));
            }
            dropPart(server, origin, front, shaft);
            if (parts.tipped) dropPart(server, origin, front, new ItemStack(parts.tip));
            if (parts.feathered) {
                var feather = arrow.has(MeowFletching.BOOSTED_FLIGHT) ? MeowFletching.BOOSTED_FLETCHING : MeowFletching.FLETCHING;
                dropPart(server, origin, front, new ItemStack(feather));
            }
            parts.scatterChips(server, hit.getLocation().add(hit.getDirection().getUnitVec3().scale(0.04)), 3);
            level.playSound(null, hit.getBlockPos(), SoundEvents.GRINDSTONE_USE, SoundSource.BLOCKS, 0.8f, 1.0f);
        }
        return InteractionResult.SUCCESS;
    }

    private static void dropPart(ServerLevel level, Vec3 origin, Direction front, ItemStack stack) {
        double scatter = (level.getRandom().nextDouble() - 0.5) * 0.12;
        var drop = new ItemEntity(level, origin.x, origin.y, origin.z, stack,
            front.getStepX() * 0.05 + front.getStepZ() * scatter, 0.12,
            front.getStepZ() * 0.05 - front.getStepX() * scatter);
        drop.setPickUpDelay(20);
        level.addFreshEntity(drop);
    }

    public static boolean attuned(ItemStack stack) {
        return stack.has(MeowFletching.ATTUNED) && ArrowParts.appearance(stack.getItem()) != null;
    }
}
