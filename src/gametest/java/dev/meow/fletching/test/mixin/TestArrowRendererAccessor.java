package dev.meow.fletching.test.mixin;

import net.minecraft.client.renderer.entity.TippableArrowRenderer;
import net.minecraft.client.renderer.entity.state.TippableArrowRenderState;
import net.minecraft.resources.Identifier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(TippableArrowRenderer.class)
public interface TestArrowRendererAccessor {
    @Invoker("getTextureLocation")
    Identifier meow$texture(TippableArrowRenderState state);
}
