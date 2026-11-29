package dev.meow.fletching;

import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Prediction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;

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
            var inventory = player.getInventory();
            inventory.placeItemBackInInventory(shaft, Prediction.PREDICTED);
            if (parts.tipped) inventory.placeItemBackInInventory(new ItemStack(parts.tip), Prediction.PREDICTED);
            if (parts.feathered) {
                var feather = arrow.has(MeowFletching.BOOSTED_FLIGHT) ? MeowFletching.BOOSTED_FLETCHING : MeowFletching.FLETCHING;
                inventory.placeItemBackInInventory(new ItemStack(feather), Prediction.PREDICTED);
            }
            parts.scatterChips(server, hit.getLocation().add(hit.getDirection().getUnitVec3().scale(0.04)), 3);
            level.playSound(null, hit.getBlockPos(), SoundEvents.GRINDSTONE_USE, SoundSource.BLOCKS, 0.8f, 1.0f);
        }
        return InteractionResult.SUCCESS;
    }

    public static boolean attuned(ItemStack stack) {
        return stack.has(MeowFletching.ATTUNED) && ArrowParts.appearance(stack.getItem()) != null;
    }
}
