package dev.meow.fletching;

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

    public static void update(Villager villager, MerchantOffers offers) {
        var data = villager.getVillagerData();
        if (!data.profession().is(VillagerProfession.FLETCHER)) return;
        boolean master = data.level() == VillagerData.MAX_VILLAGER_LEVEL;
        // UUIDs are random and survive restocks and world reloads, including for pre-existing villagers.
        var pattern = (villager.getUUID().getLeastSignificantBits() & 1L) == 0L ? MeowFletching.BARBED_PATTERN : MeowFletching.PIERCING_PATTERN;
        boolean hasHeadPattern = false;
        boolean hasClasp = false;
        for (var it = offers.iterator(); it.hasNext();) {
            var item = it.next().getResult();
            if (item.is(MeowFletching.ANCIENT_QUIVER_CLASP)) hasClasp = true;
            if (!BlueprintShelf.isPattern(item)) continue;
            if (master && !hasHeadPattern && item.is(pattern))
                hasHeadPattern = true;
            else it.remove(); // Also clean up retired offers in existing worlds.
        }
        if (!master) return;
        if (!hasHeadPattern) {
            offers.add(new MerchantOffer(new ItemCost(Items.EMERALD, 12), new ItemStack(pattern), 4, 10, 0.05F));
        }
        if (!hasClasp) offers.add(new MerchantOffer(new ItemCost(Items.EMERALD, 24),
            new ItemStack(MeowFletching.ANCIENT_QUIVER_CLASP), 3, 30, 0.05F));
    }
}
