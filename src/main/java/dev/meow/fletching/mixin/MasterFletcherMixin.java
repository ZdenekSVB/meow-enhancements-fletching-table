package dev.meow.fletching.mixin;

import dev.meow.fletching.MasterFletcherTrade;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.npc.villager.AbstractVillager;
import net.minecraft.world.level.Level;
import net.minecraft.world.entity.npc.villager.Villager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Villager.class)
abstract class MasterFletcherMixin extends AbstractVillager {
    private MasterFletcherMixin(EntityType<? extends AbstractVillager> type, Level level) { super(type, level); }

    @Inject(method = {"updateTrades", "readAdditionalSaveData", "setOffers"}, at = @At("TAIL"))
    private void meow$updateFletcherOffers(CallbackInfo callback) {
        if (offers == null || !(level() instanceof ServerLevel level)) return;
        var villager = (Villager) (Object) this;
        MasterFletcherTrade.update(villager, level, offers,
            candidates -> addOffersFromTradeSet(level, candidates, villager.getVillagerData().profession().value().getTrades(5)));
    }
}
