package dev.earthclient.mixin;

import net.minecraft.client.gui.components.PlayerTabOverlay;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(PlayerTabOverlay.class)
public interface TabAccessor {
    @Accessor("header")
    Component earthclient$header();

    @Accessor("footer")
    Component earthclient$footer();
}
