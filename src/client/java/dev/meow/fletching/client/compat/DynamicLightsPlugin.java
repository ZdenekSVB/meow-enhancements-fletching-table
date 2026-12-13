package dev.meow.fletching.client.compat;

import dev.lambdaurora.lambdynlights.api.DynamicLightsContext;
import dev.lambdaurora.lambdynlights.api.DynamicLightsInitializer;
import dev.lambdaurora.lambdynlights.api.entity.luminance.EntityLuminance;
import dev.lambdaurora.lambdynlights.api.item.ItemLightSource;
import dev.lambdaurora.lambdynlights.api.item.ItemLightSourceManager;
import dev.meow.fletching.ArrowAppearance;
import dev.meow.fletching.ArrowGlow;
import dev.meow.fletching.MeowFletching;
import net.minecraft.advancements.predicates.DataComponentMatchers;
import net.minecraft.advancements.predicates.ItemPredicate;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.item.Item;

/**
 * LambDynamicLights (loaded only when it is installed): blaze rod shafts glow in hand like a blaze rod, brighter
 * with Ember Trail, and so does any arrow with a blaze vane. Flying arrows glow the same; the client only knows
 * their synced look, so {@link ArrowAppearance#meow$glow()} decides the light in flight.
 */
public final class DynamicLightsPlugin implements DynamicLightsInitializer {
    private static final EntityLuminance FIERY_ARROW = new EntityLuminance() {
        @Override public Type type() { return FIERY_ARROW_TYPE; }
        @Override public int getLuminance(ItemLightSourceManager items, Entity entity) {
            return entity instanceof ArrowAppearance arrow ? arrow.meow$glow() : 0;
        }
    };
    private static final EntityLuminance.Type FIERY_ARROW_TYPE =
        EntityLuminance.Type.registerSimple(Identifier.fromNamespaceAndPath(MeowFletching.ID, "fiery_arrow"), FIERY_ARROW);

    @Override
    public void onInitializeDynamicLights(DynamicLightsContext context) {
        var items = context.itemLightSourceManager().onRegisterEvent();
        items.register(items.defaultPhaseId(), register -> {
            var lookup = register.registryLookup().lookupOrThrow(Registries.ITEM);
            var shafts = ArrowGlow.blazeShafts().toArray(Item[]::new);
            register.register(new ItemLightSource(ItemPredicate.Builder.item().of(lookup, shafts).build(), ArrowGlow.BLAZE_SHAFT));
            register.register(new ItemLightSource(ItemPredicate.Builder.item().of(lookup, shafts)
                .withComponents(DataComponentMatchers.Builder.components().any(MeowFletching.ATTUNED).build()).build(), ArrowGlow.EMBER_TRAIL));
            register.register(new ItemLightSource(ItemPredicate.Builder.item()
                .withComponents(DataComponentMatchers.Builder.components().any(MeowFletching.BLAZE_FLIGHT).build()).build(), ArrowGlow.BLAZE_VANE));
        });
        var entities = context.entityLightSourceManager().onRegisterEvent();
        entities.register(entities.defaultPhaseId(), register -> register.register(EntityTypes.ARROW, FIERY_ARROW));
    }
}
