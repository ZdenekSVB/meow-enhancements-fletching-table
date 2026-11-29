package dev.meow.fletching;

import java.util.function.Consumer;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.entity.npc.villager.VillagerData;
import net.minecraft.world.entity.npc.villager.VillagerProfession;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.trading.ItemCost;
import net.minecraft.world.item.trading.MerchantOffer;
import net.minecraft.world.item.trading.MerchantOffers;

public final class MasterFletcherTrade {
    private MasterFletcherTrade() {}

    public static void update(Villager villager, MerchantOffers offers, Consumer<MerchantOffers> rollMasterTrades) {
        var data = villager.getVillagerData();
        if (!data.profession().is(VillagerProfession.FLETCHER)) return;
        boolean master = data.level() == VillagerData.MAX_VILLAGER_LEVEL;
        // The same villager keeps its specialty after restocking or loading a saved world.
        var reward = switch (Math.floorMod(villager.getUUID().getLeastSignificantBits(), 3)) {
            case 0 -> MeowFletching.BARBED_PATTERN;
            case 1 -> MeowFletching.PIERCING_PATTERN;
            default -> MeowFletching.ANCIENT_QUIVER_CLASP;
        };
        boolean keptReward = false, hadClasp = false, hadHeadPattern = false;
        for (var it = offers.iterator(); it.hasNext();) {
            var item = it.next().getResult();
            boolean clasp = item.is(MeowFletching.ANCIENT_QUIVER_CLASP);
            if (!clasp && !BlueprintShelf.isPattern(item)) continue;
            hadClasp |= clasp;
            hadHeadPattern |= item.is(MeowFletching.BARBED_PATTERN) || item.is(MeowFletching.PIERCING_PATTERN);
            if (master && !keptReward && item.is(reward)) keptReward = true;
            else it.remove();
        }
        if (!master) return;
        if (hadClasp && hadHeadPattern) restoreMissingArrowOffer(offers, rollMasterTrades);
        if (!keptReward) {
            boolean clasp = reward == MeowFletching.ANCIENT_QUIVER_CLASP;
            offers.add(new MerchantOffer(new ItemCost(Items.EMERALD, clasp ? 24 : 12),
                new ItemStack(reward), clasp ? 3 : 4, clasp ? 30 : 10, 0.05F));
        }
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
