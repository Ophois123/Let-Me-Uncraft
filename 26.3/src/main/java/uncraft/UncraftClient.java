package uncraft;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.Screens;
import net.minecraft.client.gui.components.ImageButton;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraft.client.gui.screens.inventory.CraftingScreen;
import net.minecraft.network.chat.Component;

public class UncraftClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        MenuScreens.register(Uncraft.MENU, UncraftScreen::new);

        ScreenEvents.AFTER_INIT.register((client, screen, width, height) -> {
            if (!(screen instanceof CraftingScreen)) return;
            ImageButton book = Screens.getWidgets(screen).stream()
                    .filter(widget -> widget instanceof ImageButton)
                    .map(widget -> (ImageButton) widget)
                    .findFirst().orElse(null);
            if (book == null) return;

            ImageButton uncraft = new ImageButton(book.getX(), height / 2 - 39, 20, 18, UncraftScreen.BUTTON,
                    button -> ClientPlayNetworking.send(OpenPayload.INSTANCE));
            uncraft.setTooltip(Tooltip.create(Component.translatable("container.uncraft")));
            Screens.getWidgets(screen).add(uncraft);

            // the game moves the book button when the recipe book opens, so follow it every frame
            ScreenEvents.beforeExtract(screen).register((current, graphics, mouseX, mouseY, delta) -> {
                book.setPosition(book.getX(), current.height / 2 - 59);
                uncraft.setPosition(book.getX(), current.height / 2 - 39);
            });
        });
    }
}
