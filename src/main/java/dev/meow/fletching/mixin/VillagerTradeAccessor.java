package dev.meow.fletching.mixin;

import java.util.Optional;
import net.minecraft.core.Holder;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.item.trading.VillagerTrade;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(VillagerTrade.class)
public interface VillagerTradeAccessor {
    @Accessor("merchantPredicate") Optional<Holder<LootItemCondition>> meow$merchantPredicate();
    @Accessor("gives") ItemStackTemplate meow$gives();
}
