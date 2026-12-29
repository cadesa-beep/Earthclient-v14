package dev.earthclient;

import com.mojang.blaze3d.platform.InputConstants;
import dev.earthclient.combat.AxeSwap;
import dev.earthclient.combat.FastPlace;
import dev.earthclient.combat.ShieldDoubleClick;
import dev.earthclient.config.Config;
import dev.earthclient.gui.AppleSkin;
import dev.earthclient.gui.BetterTab;
import dev.earthclient.gui.Hud;
import dev.earthclient.gui.MenuScreen;
import dev.earthclient.gui.StatusHud;
import dev.earthclient.render.WorldHook;
import dev.earthclient.world.Fullbright;
import dev.earthclient.world.Optimizer;
import dev.earthclient.world.Webs;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.item.v1.ItemTooltipCallback;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderEvents;
import net.fabricmc.fabric.api.event.client.player.ClientPreAttackCallback;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.Identifier;
import net.minecraft.world.InteractionResult;
import org.lwjgl.glfw.GLFW;

public final class EarthClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        Config.load();
        KeyMapping menu = KeyBindingHelper.registerKeyBinding(new KeyMapping(
                "key.earthclient.menu", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_RIGHT_SHIFT, KeyMapping.Category.MISC));
        ClientLifecycleEvents.CLIENT_STOPPING.register(Optimizer::restoreCap);
        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            while (menu.consumeClick()) if (mc.screen == null) mc.setScreen(new MenuScreen());
            Optimizer.frameCap(mc);
            tick(mc);
        });

        AttackEntityCallback.EVENT.register((player, level, hand, entity, hitResult) -> {
            if (level.isClientSide()) {
                StatusHud.hit(player, entity);
                ShieldDoubleClick.onAttack(entity);
            }
            return InteractionResult.PASS;
        });
        ClientPreAttackCallback.EVENT.register((mc, player, clickCount) -> {
            if (clickCount > 0) AxeSwap.beforeClick(mc, player);
            return false;
        });

        // hide the vanilla outline while the custom one is on
        WorldRenderEvents.BEFORE_BLOCK_OUTLINE.register((context, outline) -> !Config.on("outline"));
        WorldRenderEvents.AFTER_ENTITIES.register(WorldHook::render);

        HudElementRegistry.addLast(Identifier.fromNamespaceAndPath("earthclient", "hud"), Hud::draw);
        HudElementRegistry.attachElementAfter(VanillaHudElements.FOOD_BAR,
                Identifier.fromNamespaceAndPath("earthclient", "food"), AppleSkin::draw);
        HudElementRegistry.replaceElement(VanillaHudElements.PLAYER_LIST, original -> (g, delta) -> {
            if (Config.on("tab")) BetterTab.draw(g);
            else original.render(g, delta);
        });
        ItemTooltipCallback.EVENT.register((stack, context, type, lines) -> AppleSkin.tooltip(stack, lines));
    }

    private static void tick(Minecraft mc) {
        if (mc.level == null || mc.player == null || mc.isPaused()) return;
        AxeSwap.tick(mc.player);
        FastPlace.tick(mc);
        Fullbright.tick(mc.player);
        Webs.tick(mc);
        Optimizer.tick(mc);
    }
}
