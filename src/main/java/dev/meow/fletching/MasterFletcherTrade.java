package dev.meow.fletching;

import dev.meow.fletching.mixin.VillagerTradeAccessor;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.function.Consumer;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Unit;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.entity.npc.villager.VillagerData;
import net.minecraft.world.entity.npc.villager.VillagerProfession;
import net.minecraft.world.item.trading.MerchantOffer;
import net.minecraft.world.item.trading.MerchantOffers;
import net.minecraft.world.item.trading.TradeSet;
import net.minecraft.world.item.trading.VillagerTrade;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;

public final class MasterFletcherTrade {
    private MasterFletcherTrade() {}

    public static void update(Villager villager, ServerLevel level, MerchantOffers offers, Consumer<MerchantOffers> rollMasterTrades) {
        var data = villager.getVillagerData();
        if (!data.profession().is(VillagerProfession.FLETCHER)) return;
        boolean master = data.level() == VillagerData.MAX_VILLAGER_LEVEL;
        var specialties = specialties(level, data.profession().value().getTrades(VillagerData.MAX_VILLAGER_LEVEL));
        // The same villager keeps its specialty after restocking or loading a saved world.
        var reward = specialties.isEmpty() ? null
            : specialties.get((int) Math.floorMod(villager.getUUID().getLeastSignificantBits(), (long) specialties.size()));
        var rewardItem = reward == null ? null : ((VillagerTradeAccessor) reward.value()).meow$gives().item().value();
        var specialtyItems = specialties.stream().map(trade -> ((VillagerTradeAccessor) trade.value()).meow$gives().item().value()).toList();
        boolean keptReward = false, hadClasp = false, hadHeadPattern = false;
        for (var it = offers.iterator(); it.hasNext();) {
            var item = it.next().getResult();
            boolean clasp = item.is(MeowFletching.ANCIENT_QUIVER_CLASP);
            if (!clasp && !BlueprintShelf.isPattern(item) && !specialtyItems.contains(item.getItem())) continue;
            hadClasp |= clasp;
            hadHeadPattern |= item.is(MeowFletching.BARBED_PATTERN) || item.is(MeowFletching.PIERCING_PATTERN);
            if (master && !keptReward && rewardItem != null && item.is(rewardItem)) keptReward = true;
            else it.remove();
        }
        if (!master) return;
        if (hadClasp && hadHeadPattern) restoreMissingArrowOffer(offers, rollMasterTrades);
        if (!keptReward && reward != null) {
            var offer = MasterSpecialtyCondition.grant(() -> reward.value().getOffer(context(level, villager)));
            if (offer != null) offers.add(offer);
        }
    }

    /** Level 5 trades marked with {@code meow_fletching:master_specialty}, in a stable order. */
    public static List<Holder<VillagerTrade>> specialties(ServerLevel level, ResourceKey<TradeSet> masterTrades) {
        if (masterTrades == null) return List.of();
        return level.registryAccess().lookupOrThrow(Registries.TRADE_SET).getOptional(masterTrades)
            .map(set -> set.trades().stream()
                .filter(trade -> ((VillagerTradeAccessor) trade.value()).meow$merchantPredicate()
                    .map(condition -> condition.value() instanceof MasterSpecialtyCondition).orElse(false))
                .sorted(Comparator.comparing(Holder::getRegisteredName))
                .toList())
            .orElse(List.of());
    }

    private static LootContext context(ServerLevel level, Villager villager) {
        var params = new LootParams.Builder(level)
            .withParameter(LootContextParams.ORIGIN, villager.position())
            .withParameter(LootContextParams.THIS_ENTITY, villager)
            .withParameter(LootContextParams.ADDITIONAL_COST_COMPONENT_ALLOWED, Unit.INSTANCE)
            .create(LootContextParamSets.VILLAGER_TRADE);
        return new LootContext.Builder(params).create(Optional.empty());
    }

    // The earlier test build gave masters a clasp, a pattern and just one regular arrow offer.
    private static void restoreMissingArrowOffer(MerchantOffers offers, Consumer<MerchantOffers> rollMasterTrades) {
        var previous = offers.stream().map(MerchantOffer::getResult).filter(stack -> {
            var parts = ArrowParts.appearance(stack.getItem());
            return parts != null && parts.tipped && parts.feathered && parts.shape != HeadShape.BASIC;
        }).toList();
        if (previous.size() != 1) return;
        var candidates = new MerchantOffers();
        rollMasterTrades.accept(candidates);
        candidates.stream().filter(offer -> !offer.getResult().is(previous.getFirst().getItem()))
            .findFirst().ifPresent(offers::add);
    }
}
