package com.miteinfo.hud;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.CycleButton;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import java.io.IOException;
import java.util.EnumSet;

final class HudSettingsScreen extends Screen {
    private final Screen parent;
    private final EnumSet<HudPreferences.Option> options;
    private Component saveError;
    private int page;
    private int pageSize;
    private int fontPercent = HudPreferences.defaultFontPercent();
    private HudPreferences.Language language = HudPreferences.defaultLanguage();
    private static final int ROW_COUNT = HudPreferences.Option.values().length + 2;

    HudSettingsScreen(Screen parent) {
        super(Component.translatable("mite_info_hud.settings.title"));
        this.parent = parent;
        this.options = HudPreferences.defaults();
        try {
            this.options.clear();
            this.options.addAll(HudPreferences.load(HudClient.CONFIG_PATH));
            fontPercent = HudPreferences.loadFontPercent(HudClient.CONFIG_PATH);
            language = HudPreferences.loadLanguage(HudClient.CONFIG_PATH);
        } catch (IOException failure) {
            this.options.addAll(HudPreferences.defaults());
        }
    }

    @Override
    protected void init() {
        int width = Math.min(280, this.width - 12);
        int x = (this.width - width) / 2;
        int doneY = Math.max(4, height - 28);
        int pageY = Math.max(4, doneY - 24);
        pageSize = Math.max(1, (pageY - 46) / 24);
        int pageCount = (ROW_COUNT + pageSize - 1) / pageSize;
        page = Math.max(0, Math.min(page, pageCount - 1));
        int start = page * pageSize;
        int end = Math.min(ROW_COUNT, start + pageSize);
        for (int index = start; index < end; index++) {
            int y = 38 + 24 * (index - start);
            if (index == 0) {
                addRenderableWidget(CycleButton.builder((Integer value) ->
                                Component.translatable("mite_info_hud.font_size.value", value), fontPercent)
                        .withValues(HudPreferences.FONT_SIZES)
                        .create(x, y, width, 20, Component.translatable("mite_info_hud.option.font_size"),
                                (button, value) -> fontPercent = value));
            } else if (index == 1) {
                addRenderableWidget(CycleButton.builder((HudPreferences.Language value) ->
                                Component.translatable("mite_info_hud.language." + value.key()), language)
                        .withValues(HudPreferences.Language.values())
                        .create(x, y, width, 20, Component.translatable("mite_info_hud.option.language"),
                                (button, value) -> language = value));
            } else {
                HudPreferences.Option option = HudPreferences.Option.values()[index - 2];
                addRenderableWidget(CycleButton.onOffBuilder(options.contains(option))
                        .create(x, y, width, 20, Component.translatable("mite_info_hud.option." + option.key()),
                                (button, value) -> {
                                    if (value) options.add(option); else options.remove(option);
                                }));
            }
        }
        addRenderableWidget(Button.builder(Component.literal("<"), button -> {
            page--;
            rebuildWidgets();
        }).bounds(x, pageY, 36, 20).build()).active = page > 0;
        addRenderableWidget(Button.builder(Component.literal(">"), button -> {
            page++;
            rebuildWidgets();
        }).bounds(x + width - 36, pageY, 36, 20).build()).active = page + 1 < pageCount;
        addRenderableWidget(Button.builder(Component.translatable("gui.done"), button -> save())
                .bounds(x, doneY, width, 20).build());
    }

    private void save() {
        try {
            HudPreferences.save(HudClient.CONFIG_PATH, options, fontPercent, language);
            HudClient.setOptions(options);
            HudClient.setPresentation(fontPercent, language);
            minecraft.gui.setScreen(parent);
        } catch (IOException failure) {
            saveError = Component.translatable("mite_info_hud.settings.save_failed");
        }
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        super.extractRenderState(graphics, mouseX, mouseY, partialTick);
        graphics.centeredText(font, title, width / 2, 12, 0xFFFFFFFF);
        graphics.centeredText(font, Component.translatable("mite_info_hud.settings.page", page + 1,
                (ROW_COUNT + pageSize - 1) / pageSize), width / 2, height - 46, 0xFFFFFFFF);
        if (saveError != null) graphics.centeredText(font, saveError, width / 2, height - 68, 0xFFFF7777);
    }

    @Override
    public void onClose() { minecraft.gui.setScreen(parent); }
}
