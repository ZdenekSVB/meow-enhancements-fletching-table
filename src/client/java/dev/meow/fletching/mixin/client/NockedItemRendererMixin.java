package dev.meow.fletching.mixin.client;

import dev.meow.fletching.client.ArrowVisuals;
import net.minecraft.client.render.item.ItemRenderer;
import net.minecraft.client.render.model.BakedModel;
import net.minecraft.entity.LivingEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.util.Identifier;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ItemRenderer.class)
abstract class NockedItemRendererMixin {
    @Inject(method = "getModel", at = @At("RETURN"), cancellable = true)
    private void meow$useLoadedArrow(ItemStack stack, World world, LivingEntity holder, int seed,
                                     CallbackInfoReturnable<BakedModel> cir) {
        Identifier id = ArrowVisuals.nockedModel(stack, holder);
        if (id == null) return;
        var models = ((ItemRenderer) (Object) this).getModels().getModelManager();
        BakedModel model = models.getModel(id);
        if (model != models.getMissingModel()) cir.setReturnValue(model);
    }
}
