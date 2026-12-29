package uncraft;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.flag.FeatureFlagSet;
import net.minecraft.world.inventory.ContainerLevelAccess;
import uncraft.mixin.CraftingMenuAccessor;
import net.minecraft.world.inventory.CraftingMenu;
import net.minecraft.world.inventory.MenuType;

public class Uncraft implements ModInitializer {
    public static final MenuType<UncraftMenu> MENU = new MenuType<>(UncraftMenu::new, FeatureFlagSet.of());

    public static Identifier id(String path) {
        return Identifier.fromNamespaceAndPath("uncraft", path);
    }

    @Override
    public void onInitialize() {
        Registry.register(BuiltInRegistries.MENU, id("uncraft"), MENU);
        PayloadTypeRegistry.serverboundPlay().register(OpenPayload.TYPE, OpenPayload.CODEC);
        PayloadTypeRegistry.serverboundPlay().register(BackPayload.TYPE, BackPayload.CODEC);

        // doCloseContainer() closes the old menu without telling the client, so the cursor does not jump
        ServerPlayNetworking.registerGlobalReceiver(OpenPayload.TYPE, (payload, context) -> {
            if (context.player().containerMenu instanceof CraftingMenu table) {
                ContainerLevelAccess access = ((CraftingMenuAccessor) table).uncraft$access();
                context.player().doCloseContainer();
                context.player().openMenu(new SimpleMenuProvider(
                        (syncId, inventory, player) -> new UncraftMenu(syncId, inventory, access),
                        Component.translatable("container.uncraft")));
            }
        });
        ServerPlayNetworking.registerGlobalReceiver(BackPayload.TYPE, (payload, context) -> {
            if (context.player().containerMenu instanceof UncraftMenu menu) {
                ContainerLevelAccess access = menu.access();
                context.player().doCloseContainer();
                context.player().openMenu(new SimpleMenuProvider(
                        (syncId, inventory, player) -> new CraftingMenu(syncId, inventory, access),
                        Component.translatable("container.crafting")));
            }
        });
    }
}
