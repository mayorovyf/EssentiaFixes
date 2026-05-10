package dev.mayo.essentiafixes.compat;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;

public final class DrippyTransitionHooks {
    private DrippyTransitionHooks() {
    }

    public static boolean filterVanillaDrippyRender(boolean original) {
        if (!original || !CompatService.get().config().enableDrippyRedFrameFix()) {
            return false;
        }

        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.level != null) {
            return true;
        }

        Screen screen = minecraft.screen;
        return !(screen instanceof TitleScreen);
    }
}
