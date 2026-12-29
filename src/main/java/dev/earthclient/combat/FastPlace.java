package dev.earthclient.combat;

import dev.earthclient.config.Config;
import dev.earthclient.mixin.MinecraftAccessor;
import net.minecraft.client.Minecraft;
import net.minecraft.world.item.BlockItem;

import java.util.concurrent.ThreadLocalRandom;

/** Shortens the delay between block placements while you hold right click. */
public final class FastPlace {
    public static void tick(Minecraft mc) {
        if (!Config.on("fastplace") || mc.player == null) return;
        if (!(mc.player.getMainHandItem().getItem() instanceof BlockItem)
                && !(mc.player.getOffhandItem().getItem() instanceof BlockItem)) return;
        MinecraftAccessor access = (MinecraftAccessor) mc;
        // vanilla has just set 4 if a use happened this tick
        if (access.earthclient$getRightClickDelay() != 4) return;
        int a = Config.pick("fastplace.min"), b = Config.pick("fastplace.max");
        access.earthclient$setRightClickDelay(ThreadLocalRandom.current().nextInt(Math.min(a, b), Math.max(a, b) + 1));
    }
}
