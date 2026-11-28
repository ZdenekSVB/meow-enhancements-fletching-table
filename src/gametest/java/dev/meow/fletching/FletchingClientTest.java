package dev.meow.fletching;

import dev.meow.fletching.client.ArrowVisuals;
import dev.meow.fletching.client.FletchingScreen;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.core.component.DataComponents;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.ChargedProjectiles;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.core.Direction;
import org.lwjgl.sdl.SDLVideo;

public final class FletchingClientTest implements FabricClientGameTest {
    @Override
    public void runTest(ClientGameTestContext context) {
        context.runOnClient(client -> {
            if ((SDLVideo.SDL_GetWindowFlags(client.getWindow().handle()) & SDLVideo.SDL_WINDOW_HIDDEN) == 0)
                throw new AssertionError("Test window must be hidden");
            if (!"null".equals(System.getenv("ALSOFT_DRIVERS"))) throw new AssertionError("Expected silent audio");
            var atlas = client.getAtlasManager().getAtlasOrThrow(TextureAtlas.LOCATION_ITEMS);
            for (ArrowParts parts : new ArrowParts[]{ArrowParts.WOOD, ArrowParts.FEATHER, ArrowParts.FLINT}) {
                var crossbow = new ItemStack(Items.CROSSBOW);
                crossbow.set(DataComponents.CHARGED_PROJECTILES, ChargedProjectiles.of(new ItemStack(parts.item).asTemplate()));
                var id = ArrowVisuals.nockedModel(crossbow, null);
                if (id == null) throw new AssertionError("Missing charged crossbow model for " + parts);
                for (String pose : new String[]{"crossbow", "bow_0", "bow_1", "bow_2"}) {
                    var spriteId = id.withPath(id.getPath().replaceFirst("crossbow$", pose));
                    var sprite = atlas.getSprite(spriteId);
                    if (!sprite.contents().name().equals(spriteId)) throw new AssertionError("Missing sprite " + spriteId);
                }
                if (client.getResourceManager().getResource(ArrowVisuals.projectile(parts)).isEmpty())
                    throw new AssertionError("Missing projectile texture " + parts);
            }
        });
        try (var world = context.worldBuilder().create()) {
            world.getServer().runOnServer(server -> {
                var player = server.getPlayerList().getPlayers().getFirst();
                var level = player.level();
                var pos = player.blockPosition().relative(Direction.NORTH);
                level.setBlockAndUpdate(pos, Blocks.FLETCHING_TABLE.defaultBlockState());
                level.getBlockState(pos).useWithoutItem(level, player, new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false));
            });
            context.waitForScreen(FletchingScreen.class);
        }
    }
}
