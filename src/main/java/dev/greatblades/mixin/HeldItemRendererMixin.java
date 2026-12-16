package dev.greatblades.mixin;

import com.llamalad7.mixinextras.sugar.Local;
import dev.greatblades.client.FirstPersonPoses;
import dev.greatblades.item.BladeItem;
import dev.greatblades.item.OffhandBladeItem;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.client.render.command.OrderedRenderCommandQueue;
import net.minecraft.client.render.item.HeldItemRenderer;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.item.ItemStack;
import net.minecraft.util.Hand;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** First person: the blade in your hand winds up, slams, slashes and spins with each ability. */
@Mixin(HeldItemRenderer.class)
public abstract class HeldItemRendererMixin {

    /** Blades swing with their own real cuts (see SwingTracker), so the vanilla arm flap is turned off for them. */
    @ModifyVariable(method = "renderFirstPersonItem", at = @At("HEAD"), argsOnly = true, ordinal = 2, require = 0)
    private float gb$noVanillaSwing(float swingProgress, @Local(argsOnly = true) ItemStack item) {
        if (!dev.greatblades.Config.get().firstPersonAnimations) return swingProgress;
        return item.getItem() instanceof BladeItem || item.getItem() instanceof OffhandBladeItem ? 0f : swingProgress;
    }

    @Inject(method = "renderFirstPersonItem",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/client/util/math/MatrixStack;push()V", ordinal = 0, shift = At.Shift.AFTER),
            require = 0)
    private void gb$bladeMoves(AbstractClientPlayerEntity player, float tickProgress, float pitch, Hand hand, float swingProgress,
                               ItemStack item, float equipProgress, MatrixStack matrices, OrderedRenderCommandQueue queue,
                               int light, CallbackInfo ci) {
        FirstPersonPoses.apply(player, hand, item, matrices, tickProgress);
    }
}
