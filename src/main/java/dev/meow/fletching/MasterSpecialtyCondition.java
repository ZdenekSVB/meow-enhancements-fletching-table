package dev.meow.fletching;

import com.mojang.serialization.MapCodec;
import java.util.function.Supplier;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.ValidationContext;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;

/**
 * Marks a master fletcher trade as a specialty: the regular roll skips it and
 * {@link MasterFletcherTrade} hands exactly one out per master, chosen by UUID.
 * Keeping the trades in the level 5 tag lets registry readers such as JEI Trades list them.
 */
public final class MasterSpecialtyCondition implements LootItemCondition {
    public static final MasterSpecialtyCondition INSTANCE = new MasterSpecialtyCondition();
    public static final MapCodec<MasterSpecialtyCondition> MAP_CODEC = MapCodec.unit(INSTANCE);
    private static final ThreadLocal<Boolean> GRANTING = ThreadLocal.withInitial(() -> false);

    private MasterSpecialtyCondition() {}

    static <T> T grant(Supplier<T> action) {
        GRANTING.set(true);
        try { return action.get(); } finally { GRANTING.set(false); }
    }

    @Override public MapCodec<MasterSpecialtyCondition> codec() { return MAP_CODEC; }
    @Override public Boolean constantValue(ConstantConditionEvaluationContext context) { return null; }
    @Override public void validate(ValidationContext context) {}
    @Override public boolean test(LootContext context) { return GRANTING.get(); }
}
