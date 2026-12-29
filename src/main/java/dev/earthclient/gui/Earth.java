package dev.earthclient.gui;

import net.minecraft.client.gui.GuiGraphics;

public final class Earth {
    /** A 9 px globe: blue sea with a few patches of land. */
    public static void globe(GuiGraphics g, int x, int y, int land) {
        int[] half = {2, 3, 4, 4, 4, 4, 4, 3, 2};
        for (int row = 0; row < half.length; row++) g.fill(x + 4 - half[row], y + row, x + 5 + half[row], y + row + 1, 0xFF3B82C4);
        g.fill(x + 2, y + 1, x + 5, y + 4, land);
        g.fill(x + 3, y + 4, x + 6, y + 5, land);
        g.fill(x + 6, y + 5, x + 8, y + 8, land);
        g.fill(x + 1, y + 6, x + 3, y + 7, land);
    }
}
