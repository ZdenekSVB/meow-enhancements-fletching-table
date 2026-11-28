package dev.meow.fletching;

import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.entity.npc.villager.VillagerData;
import net.minecraft.world.entity.npc.villager.VillagerProfession;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.trading.ItemCost;
import net.minecraft.world.item.trading.MerchantOffer;

public final class MasterFletcherTrade {
    private MasterFletcherTrade() {}

    public static void ensureOffer(Villager villager) {
        var data = villager.getVillagerData();
        if (data.level() != VillagerData.MAX_VILLAGER_LEVEL || !data.profession().is(VillagerProfession.FLETCHER)) return;
        var offers = villager.getOffers();
        for (var offer : offers) {
            if (offer.getResult().is(MeowFletching.ANCIENT_QUIVER_CLASP)) return;
        }
        offers.add(new MerchantOffer(new ItemCost(Items.EMERALD, 24),
            new ItemStack(MeowFletching.ANCIENT_QUIVER_CLASP), 3, 30, 0.05F));
    }
}
