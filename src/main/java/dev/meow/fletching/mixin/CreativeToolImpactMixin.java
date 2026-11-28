package dev.meow.fletching.mixin;

import dev.meow.fletching.CrossbowPayload;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Player.class)
abstract class CreativeToolImpactMixin {
    @Inject(method = {"preventsBlockDrops", "hasInfiniteMaterials"}, at = @At("HEAD"), cancellable = true)
    private void meow$usePhysicalTool(CallbackInfoReturnable<Boolean> result) {
        if (CrossbowPayload.isUsingPaidCreativeTool((Player) (Object) this)) result.setReturnValue(false);
    }
}
