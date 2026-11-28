package dev.meow.fletching.test.mixin;

import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(AbstractContainerScreen.class)
public interface TestContainerScreenAccessor {
    @Accessor("leftPos") int meow$left();
    @Accessor("topPos") int meow$top();
}
