package dev.meow.fletching.test.mixin;

import dev.meow.fletching.FletchingClientTest;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.network.protocol.game.ClientboundLevelParticlesPacket;
import net.minecraft.world.level.block.Blocks;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ClientPacketListener.class)
abstract class TestParticleListener {
    @Inject(method = "handleParticleEvent", at = @At("RETURN"))
    private void meow$countShaftFragments(ClientboundLevelParticlesPacket packet, CallbackInfo ci) {
        if (packet.count() == 5 && packet.particle() instanceof BlockParticleOption chips && chips.getState().is(Blocks.OAK_PLANKS))
            FletchingClientTest.woodenBreakBursts++;
    }
}
