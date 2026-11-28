package dev.meow.fletching.client;

import com.mojang.serialization.MapCodec;
import dev.meow.fletching.ArrowParts;
import dev.meow.fletching.MeowFletching;
import net.fabricmc.fabric.api.client.rendering.v1.AtlasSourceTypeRegistry;
import net.minecraft.client.texture.NativeImage;
import net.minecraft.client.texture.SpriteContents;
import net.minecraft.client.texture.SpriteDimensions;
import net.minecraft.client.texture.atlas.AtlasSource;
import net.minecraft.client.texture.atlas.AtlasSourceType;
import net.minecraft.registry.Registries;
import net.minecraft.resource.ResourceManager;
import net.minecraft.resource.metadata.ResourceMetadata;
import net.minecraft.util.Identifier;
import org.slf4j.LoggerFactory;
import java.io.IOException;

/** Builds the nocked sprites from the installed weapon texture and the selected shaft artwork at atlas reload. */
public final class NockedArrowAtlas implements AtlasSource {
    private static final AtlasSourceType TYPE = new AtlasSourceType(MapCodec.unit(new NockedArrowAtlas()));

    static void register() {
        AtlasSourceTypeRegistry.register(Identifier.of(MeowFletching.ID, "nocked_arrows"), TYPE);
    }

    @Override public AtlasSourceType getType() { return TYPE; }

    @Override
    public void load(ResourceManager resources, SpriteRegions regions) {
        for (ArrowParts parts : ArrowVisuals.VARIANTS) {
            Identifier ammo = Registries.ITEM.getId(parts.item).withPath(path -> "textures/item/" + path + ".png");
            for (ArrowVisuals.Pose pose : ArrowVisuals.Pose.values()) {
                Identifier id = ArrowVisuals.model(parts, pose);
                regions.add(id, opener -> compose(resources, id, ammo, pose));
            }
        }
    }

    private static SpriteContents compose(ResourceManager resources, Identifier id, Identifier ammo, ArrowVisuals.Pose pose) {
        boolean crossbow = pose == ArrowVisuals.Pose.CROSSBOW;
        int stage = crossbow ? 1 : pose.ordinal();
        // The fully drawn crossbow sprite has the rail and string in place, with an empty channel.
        String weapon = crossbow ? "crossbow_pulling_2" : "bow_pulling_" + stage;
        Identifier texture = Identifier.ofVanilla("textures/item/" + weapon + ".png");
        try (var bowStream = resources.open(texture); var arrowStream = resources.open(ammo);
             var bow = NativeImage.read(bowStream); var arrow = NativeImage.read(arrowStream)) {
            int size = bow.getWidth();
            var sprite = new NativeImage(size, size, false);
            int extent = crossbow ? 12 : 11;
            for (int y = 0; y < size; y++) {
                for (int x = 0; x < size; x++) {
                    double u = (x + 0.5) * 16 / size;
                    double v = (y + 0.5) * 16 / size;
                    int base = bow.getColor(x, Math.min(y, bow.getHeight() - 1));
                    if (!crossbow && isExposedArrow((int) u, (int) v, stage)) base = 0;
                    double alongX = (u - stage) / extent, alongY = (v - stage) / extent;
                    if (alongX >= 0 && alongX < 1 && alongY >= 0 && alongY < 1) {
                        // Turn the inventory arrow from north-east to north-west on the weapon.
                        int sx = arrow.getWidth() - 1 - (int) (alongY * arrow.getWidth());
                        int sy = (int) (alongX * Math.min(arrow.getHeight(), arrow.getWidth()));
                        int pixel = arrow.getColor(sx, sy);
                        if ((pixel >>> 24) != 0) base = pixel;
                    }
                    sprite.setColor(x, y, base);
                }
            }
            return new SpriteContents(id, new SpriteDimensions(size, size), sprite, ResourceMetadata.NONE);
        } catch (IOException ex) {
            LoggerFactory.getLogger(MeowFletching.ID).warn("Could not compose arrow sprite {}", id, ex);
            return null;
        }
    }

    private static boolean isExposedArrow(int x, int y, int stage) {
        if (y < stage || y > stage + 9 || (x != y && x != y + 1)) return false;
        return x + y < 9 || x + y > 12;
    }
}
