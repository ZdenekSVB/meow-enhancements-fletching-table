package dev.meow.fletching;

import java.util.Map;
import net.minecraft.world.item.Item;

/**
 * Arrow patterns in chests of popular structure mods (Dungeons and Taverns, Moog's structures, Formations,
 * Towers of the Wild). Matched by loot table id, so nothing happens when the mod is absent. Themes follow the
 * vanilla sources: Nether keeps give ember, End ships rift, illager camps piercing, sky and trial-like ruins crosswind.
 */
final class StructureLoot {
    private StructureLoot() {}

    private static final Map<String, Character> TABLES = Map.ofEntries(
        // Piercing: illager and pillager camps
        Map.entry("nova_structures:chests/illager_hideout_weaponry", 'P'),
        Map.entry("nova_structures:chests/illager_hideout_tresure", 'P'),
        Map.entry("nova_structures:chests/illager_barracks/smith", 'P'),
        Map.entry("nova_structures:chests/illager_barracks/tower_top", 'P'),
        Map.entry("nova_structures:chests/illager_camp", 'P'),
        Map.entry("nova_structures:chests/pillager_outpost_treasure", 'P'),
        Map.entry("minecraft:chests/illager_mansion/pillager_chest", 'P'),
        Map.entry("mvs:pillager", 'P'),
        Map.entry("formationsoverworld:witch_tower/arrow_trap", 'P'),
        // Ember: Nether keeps and castles
        Map.entry("nova_structures:chests/nether_keep/vault_keep", 'E'),
        Map.entry("nova_structures:chests/nether_port/nether_port_vault", 'E'),
        Map.entry("nova_structures:chests/nether_skeleton_tower/skeleton_tower_chest", 'E'),
        Map.entry("nova_structures:chests/nether_tower/nether_tower_chart_chest", 'E'),
        Map.entry("nova_structures:chests/piglin_donjon/vault_piglin_donjon", 'E'),
        Map.entry("nova_structures:chests/piglin_outstation/outstation_treasure", 'E'),
        Map.entry("minecraft:chests/nether_fortress/fort_inside", 'E'),
        Map.entry("formationsnether:blackstone_castle", 'E'),
        Map.entry("formationsnether:large_house/chest", 'E'),
        Map.entry("mvs:large_warped_tower/cell", 'E'),
        // Rift: End ships and castles
        Map.entry("nova_structures:chests/end_castle/greater_loot", 'R'),
        Map.entry("nova_structures:chests/end_castle/treasure_lighthouse", 'R'),
        Map.entry("nova_structures:chests/end_lighthouse/vault_lighthouse", 'R'),
        Map.entry("mes:end_rare", 'R'),
        Map.entry("mes:mega_ship_treasure", 'R'),
        Map.entry("mes:royal_mega_ship_treasure", 'R'),
        Map.entry("mes:bloody_mary_treasure", 'R'),
        Map.entry("mes:astral_hideaway_chest", 'R'),
        // Crosswind: sky islands, towers and trial-like shrines
        Map.entry("nova_structures:chests/shrine/combat_treasure_5", 'C'),
        Map.entry("nova_structures:chests/stray_fort_archer", 'C'),
        Map.entry("nova_structures:chests/stray_fort/stray_fort_fletcher", 'C'),
        Map.entry("nova_structures:chests/pale_residence/pale_fletcher", 'C'),
        Map.entry("mss:castle_tower_top", 'C'),
        Map.entry("mss:arena_dungeon_chest", 'C'),
        Map.entry("mss:rare", 'C'),
        Map.entry("mvs:large_floating_island/study", 'C'),
        Map.entry("mvs:red_tower/treasure", 'C'),
        Map.entry("mvs:ocean_tower/treasure", 'C'),
        Map.entry("totw_modded:tower_chest", 'C'),
        Map.entry("totw_modded:ocean_tower_chest", 'C'),
        Map.entry("formationsoverworld:stone_tower/smithing", 'C'));

    /** The pattern to add to this loot table, or null when it is not a known structure chest. */
    static Item pattern(String table) {
        Character kind = TABLES.get(table);
        if (kind == null) return null;
        return switch (kind) {
            case 'P' -> MeowFletching.PIERCING_PATTERN;
            case 'E' -> MeowFletching.EMBER_PATTERN;
            case 'R' -> MeowFletching.RIFT_PATTERN;
            default -> MeowFletching.CROSSWIND_PATTERN;
        };
    }

    static int size() { return TABLES.size(); }
}
