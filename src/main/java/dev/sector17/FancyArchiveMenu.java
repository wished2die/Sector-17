package dev.sector17;

import de.keksuccino.fancymenu.customization.customgui.CustomGui;
import de.keksuccino.fancymenu.customization.customgui.CustomGuiBaseScreen;
import de.keksuccino.fancymenu.customization.customgui.CustomGuiHandler;
import de.keksuccino.fancymenu.util.rendering.ui.widget.button.ExtendedButton;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.neoforged.neoforge.client.event.ScreenEvent;

final class FancyArchiveMenu {
    static boolean isConfigured() {
        return CustomGuiHandler.guiExists("sector17_codex");
    }

    static boolean addButtons(ScreenEvent.Init.Post event) {
        var gui = CustomGuiHandler.getGui("sector17_codex");
        if (gui == null) return false;
        var title = event.getScreen();
        event.addListener(new ExtendedButton(36, title.height / 2 - 42, 182, 16, "Архив данных",
            button -> FrontEnd.openArchive(title)).setWidgetIdentifierFancyMenu("archive_tablet"));
        event.addListener(new ExtendedButton(36, title.height / 2 - 23, 182, 16, "Кодекс / Связи",
            button -> Minecraft.getInstance().setScreen(new Codex(gui, title))).setWidgetIdentifierFancyMenu("archive_codex"));
        return true;
    }

    private static final class Codex extends CustomGuiBaseScreen {
        private Codex(CustomGui gui, Screen parent) {
            super(gui, parent, null);
        }

        @Override
        public String getTitleString() {
            return "";
        }

        @Override
        protected void init() {
            super.init();
            addRenderableWidget(new ExtendedButton(41, height - 43, 124, 16, "Назад", button -> onClose())
                .setWidgetIdentifierFancyMenu("codex_close"));
        }
    }
}
