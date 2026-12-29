package dev.earthclient.mixin;

import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(Minecraft.class)
public interface MinecraftAccessor {
    @Accessor("rightClickDelay")
    int earthclient$getRightClickDelay();

    @Accessor("rightClickDelay")
    void earthclient$setRightClickDelay(int delay);
}
