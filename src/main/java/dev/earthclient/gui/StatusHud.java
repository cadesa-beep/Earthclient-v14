package dev.earthclient.gui;

import dev.earthclient.config.Config;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

/** Small information panels. Display only: nothing here presses or moves anything. */
public final class StatusHud {
    private static final EquipmentSlot[] GEAR = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS,
            EquipmentSlot.FEET, EquipmentSlot.MAINHAND, EquipmentSlot.OFFHAND};

    private record Line(String text, int color, ItemStack icon) {}

    private static final List<Line> ARMOR = new ArrayList<>(), MEND = new ArrayList<>(), GAPS = new ArrayList<>(),
            XP = new ArrayList<>(), EFFECTS = new ArrayList<>(), SHIELD = new ArrayList<>(), REACH = new ArrayList<>();
    private static long builtAt, hitAt;
    private static double lastReach = -1;

    /** Distance from your eyes to the nearest point of the target's hitbox at the moment you hit. */
    public static void hit(Player player, Entity target) {
        Vec3 eye = player.getEyePosition();
        lastReach = Math.sqrt(target.getBoundingBox().distanceToSqr(eye));
        hitAt = System.currentTimeMillis();
    }

    public static void draw(GuiGraphics g, Minecraft mc) {
        long now = System.currentTimeMillis();
        // the text is rebuilt 10 times a second rather than every frame
        if (now - builtAt >= 100) {
            builtAt = now;
            build(mc, now);
        }
        panel(g, mc, "armor", ARMOR);
        panel(g, mc, "mend", MEND);
        panel(g, mc, "gaps", GAPS);
        panel(g, mc, "xp", XP);
        panel(g, mc, "effects", EFFECTS);
        panel(g, mc, "shield", SHIELD);
        panel(g, mc, "reach", REACH);
    }

    private static void build(Minecraft mc, long now) {
        ARMOR.clear();
        MEND.clear();
        GAPS.clear();
        XP.clear();
        EFFECTS.clear();
        SHIELD.clear();
        REACH.clear();
        gear(mc);
        if (Config.on("gaps")) {
            for (Item item : new Item[]{Items.GOLDEN_APPLE, Items.ENCHANTED_GOLDEN_APPLE}) {
                int n = count(mc, item);
                if (n > 0) GAPS.add(new Line("x" + n, Config.color("gaps.color"), new ItemStack(item)));
            }
        }
        if (Config.on("xp")) {
            int n = count(mc, Items.EXPERIENCE_BOTTLE);
            if (n > 0) XP.add(new Line("x" + n + "  Lv " + mc.player.experienceLevel, Config.color("xp.color"), new ItemStack(Items.EXPERIENCE_BOTTLE)));
        }
        if (Config.on("effects")) effects(mc, now);
        if (Config.on("shield")) shield(mc);
        if (Config.on("reach") && lastReach >= 0) {
            float keep = Config.num("reach.time");
            if (keep < 1 || now - hitAt < keep * 1000) {
                REACH.add(new Line(String.format("%.2f blocks", lastReach), Config.color("reach.color"), ItemStack.EMPTY));
            }
        }
    }

    private static void gear(Minecraft mc) {
        int missing = 0;
        ItemStack next = ItemStack.EMPTY;
        for (EquipmentSlot slot : GEAR) {
            ItemStack stack = mc.player.getItemBySlot(slot);
            if (!stack.isEmpty() && stack.isDamageableItem() && Config.on("armor")) {
                int left = stack.getMaxDamage() - stack.getDamageValue();
                int percent = left * 100 / Math.max(1, stack.getMaxDamage());
                int colour = Config.color(percent <= Config.num("armor.warn") ? "armor.low" : "armor.color");
                ARMOR.add(new Line(Config.on("armor.percent") ? percent + "%" : String.valueOf(left), colour, stack));
            }
            if (mending(stack)) missing += stack.getDamageValue();
        }
        if (!Config.on("mend")) return;
        // the most damaged Mending item you carry but are not wearing or holding
        for (int i = 0; i < 36; i++) {
            ItemStack stack = mc.player.getInventory().getItem(i);
            if (stack != mc.player.getMainHandItem() && mending(stack) && stack.getDamageValue() > next.getDamageValue()) next = stack;
        }
        int colour = Config.color("mend.color");
        ItemStack off = mc.player.getOffhandItem();
        if (missing > 0) {
            // 1 XP repairs 2 durability and a bottle averages 7 XP
            int need = (missing + 13) / 14;
            int have = count(mc, Items.EXPERIENCE_BOTTLE);
            MEND.add(new Line("Worn gear: about " + need + " bottles (have " + have + ")", have >= need ? colour : 0xFFFFC85E, ItemStack.EMPTY));
        }
        boolean offDone = !mending(off) || off.getDamageValue() == 0;
        if (offDone && !next.isEmpty()) {
            MEND.add(new Line("Next in offhand (" + next.getDamageValue() + " damage)", colour, next));
        } else if (missing == 0 && next.isEmpty() && mc.player.getMainHandItem().is(Items.EXPERIENCE_BOTTLE)) {
            MEND.add(new Line("All mended, stop throwing", 0xFF7CFFA8, ItemStack.EMPTY));
        }
    }

    private static boolean mending(ItemStack stack) {
        return stack.isDamageableItem() && stack.getEnchantments().keySet().stream().anyMatch(e -> e.is(Enchantments.MENDING));
    }

    private static void effects(Minecraft mc, long now) {
        for (MobEffectInstance effect : mc.player.getActiveEffects()) {
            // the hidden night vision used by fullbright is not a potion
            if (!effect.showIcon() && effect.isInfiniteDuration()) continue;
            int seconds = effect.getDuration() / 20;
            String time = effect.isInfiniteDuration() ? "inf" : String.format("%d:%02d", seconds / 60, seconds % 60);
            String level = effect.getAmplifier() > 0 ? " " + (effect.getAmplifier() + 1) : "";
            int colour = Config.on("effects.own") ? 0xFF000000 | effect.getEffect().value().getColor() : Config.color("effects.color");
            if (Config.on("effects.flash") && !effect.isInfiniteDuration() && seconds < 10 && now / 250 % 2 == 0) colour = 0xFFFF5566;
            EFFECTS.add(new Line(effect.getEffect().value().getDisplayName().getString() + level + "  " + time, colour, ItemStack.EMPTY));
        }
    }

    private static void shield(Minecraft mc) {
        ItemStack mine = mc.player.getOffhandItem().is(Items.SHIELD) ? mc.player.getOffhandItem()
                : mc.player.getMainHandItem().is(Items.SHIELD) ? mc.player.getMainHandItem() : ItemStack.EMPTY;
        if (!mine.isEmpty()) {
            boolean disabled = mc.player.getCooldowns().isOnCooldown(mine);
            boolean blocking = mc.player.isBlocking();
            String state = disabled ? "disabled" : blocking ? "blocking" : "ready";
            SHIELD.add(new Line("Your shield: " + state, Config.color(disabled || blocking ? "shield.busy" : "shield.color"), mine));
        }
        if (Config.on("shield.target") && mc.hitResult instanceof EntityHitResult hit && hit.getEntity() instanceof Player target) {
            boolean raised = target.isBlocking();
            boolean held = target.getMainHandItem().is(Items.SHIELD) || target.getOffhandItem().is(Items.SHIELD);
            String state = raised ? "BLOCKING" : held ? "shield down" : "no shield";
            SHIELD.add(new Line("Target: " + state, Config.color(raised ? "shield.busy" : "shield.color"), ItemStack.EMPTY));
        }
    }

    private static int count(Minecraft mc, Item item) {
        int total = 0;
        for (int i = 0; i < mc.player.getInventory().getContainerSize(); i++) {
            ItemStack stack = mc.player.getInventory().getItem(i);
            if (stack.is(item)) total += stack.getCount();
        }
        return total;
    }

    private static void panel(GuiGraphics g, Minecraft mc, String key, List<Line> lines) {
        if (lines.isEmpty()) return;
        int width = 0, height = 4;
        for (Line line : lines) {
            width = Math.max(width, mc.font.width(line.text()) + (line.icon().isEmpty() ? 0 : 19));
            height += line.icon().isEmpty() ? 11 : 17;
        }
        width += 8;
        Hud.begin(g, key, width, height);
        if (Config.on("status.bg")) g.fill(0, 0, width, height, 0x80101813);
        int y = 2;
        for (Line line : lines) {
            boolean icon = !line.icon().isEmpty();
            if (icon) g.renderItem(line.icon(), 3, y);
            g.drawString(mc.font, line.text(), icon ? 23 : 4, y + (icon ? 4 : 2), line.color(), true);
            y += icon ? 17 : 11;
        }
        g.pose().popMatrix();
    }
}
