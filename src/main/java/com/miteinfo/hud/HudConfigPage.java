package com.miteinfo.hud;

import com.miteinfo.config.api.ConfigPage;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

public final class HudConfigPage implements ConfigPage {
    @Override public Screen createScreen(Screen parent) { return new HudSettingsScreen(parent); }
    @Override public Component title(Component modName) { return Component.translatable("mite_info_hud.settings.title"); }
}
