package dev.greatblades.mixin;

import net.minecraft.entity.decoration.DisplayEntity;
import net.minecraft.item.ItemDisplayContext;
import net.minecraft.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(DisplayEntity.ItemDisplayEntity.class)
public interface ItemDisplayInvoker {

    @Invoker("setItemStack")
    void gb$setItemStack(ItemStack stack);

    @Invoker("setItemDisplayContext")
    void gb$setItemDisplayContext(ItemDisplayContext context);
}
