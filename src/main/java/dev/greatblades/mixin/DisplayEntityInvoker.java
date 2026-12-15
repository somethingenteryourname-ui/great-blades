package dev.greatblades.mixin;

import net.minecraft.entity.decoration.Brightness;
import net.minecraft.entity.decoration.DisplayEntity;
import net.minecraft.util.math.AffineTransformation;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

/** Lets the mod drive display entities (used for the big 3D power effects). */
@Mixin(DisplayEntity.class)
public interface DisplayEntityInvoker {

    @Invoker("setTransformation")
    void gb$setTransformation(AffineTransformation transformation);

    @Invoker("setInterpolationDuration")
    void gb$setInterpolationDuration(int ticks);

    @Invoker("setStartInterpolation")
    void gb$setStartInterpolation(int ticks);

    @Invoker("setTeleportDuration")
    void gb$setTeleportDuration(int ticks);

    @Invoker("setBillboardMode")
    void gb$setBillboardMode(DisplayEntity.BillboardMode mode);

    @Invoker("setBrightness")
    void gb$setBrightness(Brightness brightness);

    @Invoker("setViewRange")
    void gb$setViewRange(float range);

    @Invoker("setShadowRadius")
    void gb$setShadowRadius(float radius);
}
