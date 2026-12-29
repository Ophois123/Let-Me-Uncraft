package uncraft;

import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.ImageButton;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.components.WidgetSprites;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.RecipeBookType;

public class UncraftScreen extends AbstractContainerScreen<UncraftMenu> {
    public static final WidgetSprites BUTTON = new WidgetSprites(Uncraft.id("button"), Uncraft.id("button_highlighted"));
    private static final WidgetSprites BOOK = new WidgetSprites(
            Identifier.withDefaultNamespace("recipe_book/button"),
            Identifier.withDefaultNamespace("recipe_book/button_highlighted"));
    // the vanilla crafting table texture, so arrow and slots look exactly the same (resource packs apply too)
    private static final Identifier TEXTURE = Identifier.withDefaultNamespace("textures/gui/container/crafting_table.png");

    public UncraftScreen(UncraftMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
    }

    @Override
    protected void init() {
        super.init();
        titleLabelX = imageWidth - 29 - font.width(title);
        // same place as the uncraft button on the crafting table, so the mouse does not have to move
        ImageButton back = new ImageButton(leftPos + 5, height / 2 - 39, 20, 18, BUTTON,
                button -> ClientPlayNetworking.send(BackPayload.INSTANCE));
        back.setTooltip(Tooltip.create(Component.translatable("container.crafting")));
        addRenderableWidget(back);

        // the vanilla recipe book button: goes back to the crafting table with the book open
        ImageButton book = new ImageButton(leftPos + 5, height / 2 - 59, 20, 18, BOOK, button -> {
            minecraft.player.getRecipeBook().setOpen(RecipeBookType.CRAFTING, true);
            ClientPlayNetworking.send(BackPayload.INSTANCE);
        });
        addRenderableWidget(book);
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float delta) {
        super.extractBackground(graphics, mouseX, mouseY, delta);
        part(graphics, 0, 0, 0, 0, imageWidth, imageHeight);
        // hide the normal layout, then put its pieces back mirrored
        graphics.fill(leftPos + 4, topPos + 4, leftPos + 172, topPos + 72, 0xFFC6C6C6);
        part(graphics, 93, 16, 29, 16, 54, 54); // 3x3 grid
        part(graphics, 62, 34, 89, 34, 24, 17); // arrow
        part(graphics, 31, 30, 119, 30, 26, 26); // large single slot
    }

    private void part(GuiGraphicsExtractor graphics, int x, int y, int u, int v, int width, int height) {
        graphics.blit(RenderPipelines.GUI_TEXTURED, TEXTURE, leftPos + x, topPos + y, u, v, width, height, 256, 256);
    }
}
