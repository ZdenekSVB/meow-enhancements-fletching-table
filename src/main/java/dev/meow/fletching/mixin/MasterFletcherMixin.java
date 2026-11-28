package dev.meow.fletching.mixin;

import dev.meow.fletching.MasterFletcherTrade;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.npc.villager.Villager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Villager.class)
abstract class MasterFletcherMixin {
    @Inject(method = "updateTrades", at = @At("TAIL"))
    private void meow$appendMasterTrade(ServerLevel level, CallbackInfo callback) {
        MasterFletcherTrade.ensureOffer((Villager) (Object) this);
    }
}
