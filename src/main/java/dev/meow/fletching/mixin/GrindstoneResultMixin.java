package dev.meow.fletching.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import dev.meow.fletching.ArrowGrindstone;
import net.minecraft.world.inventory.GrindstoneMenu;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;

@Mixin(targets = "net.minecraft.world.inventory.GrindstoneMenu$4")
abstract class GrindstoneResultMixin {
    @Shadow @Final private GrindstoneMenu this$0;

    @WrapMethod(method = "getExperienceAmount")
    private int meow$rollExperiencePerArrow(Level level, Operation<Integer> roll) {
        int xp = roll.call(level);
        if (xp == 0) return 0;
        var first = this$0.getSlot(GrindstoneMenu.INPUT_SLOT).getItem();
        var input = first.isEmpty() ? this$0.getSlot(GrindstoneMenu.ADDITIONAL_SLOT).getItem() : first;
        if (ArrowGrindstone.attuned(input)) {
            for (int i = 1; i < input.getCount(); i++) xp += roll.call(level);
        }
        return xp;
    }
}
