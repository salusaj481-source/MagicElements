package magic;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import org.lwjgl.glfw.GLFW;

public class ElementsClient implements ClientModInitializer {
    private static KeyBinding menuKey;
    private static KeyBinding nextKey;
    private static KeyBinding castKey;
    private static KeyBinding upgradeKey;

    @Override
    public void onInitializeClient() {
        KeyBinding.Category category = new KeyBinding.Category(Identifier.of("magicelements", "magic"));
        menuKey = KeyBindingHelper.registerKeyBinding(new KeyBinding("key.magicelements.menu", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_M, category));
        nextKey = KeyBindingHelper.registerKeyBinding(new KeyBinding("key.magicelements.next", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_R, category));
        castKey = KeyBindingHelper.registerKeyBinding(new KeyBinding("key.magicelements.cast", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_V, category));
        upgradeKey = KeyBindingHelper.registerKeyBinding(new KeyBinding("key.magicelements.upgrade", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_G, category));

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (menuKey.wasPressed()) client.setScreen(new MagicSelectionScreen());
            while (nextKey.wasPressed()) send(client, "magic next");
            while (castKey.wasPressed()) send(client, "magic cast");
            while (upgradeKey.wasPressed()) send(client, "magic upgrade");
        });

        HudElementRegistry.addLast(Identifier.of("magicelements", "magic_hud"), (drawContext, tickCounter) -> renderHud(drawContext));
    }

    private static void send(MinecraftClient client, String command) {
        if (client.player != null && client.getNetworkHandler() != null) client.getNetworkHandler().sendChatCommand(command);
    }

    private static void renderHud(DrawContext context) {
        MinecraftClient client = MinecraftClient.getInstance();
        if (client.player == null) return;
        int x = 10;
        int y = 10;
        context.fill(x, y, x + 176, y + 34, 0xA91A1028);
        context.fill(x, y, x + 3, y + 34, 0xFFB66CFF);
        context.drawTextWithShadow(client.textRenderer, Text.literal("✦ MAGIC ELEMENTS"), x + 10, y + 6, 0xFFE6C9FF);
        context.drawTextWithShadow(client.textRenderer, Text.literal("M меню  •  R смена  •  V заклинание"), x + 10, y + 19, 0xFFD8D0E8);
    }

    private static class MagicSelectionScreen extends Screen {
        private MagicSelectionScreen() { super(Text.literal("Magic Elements")); }

        @Override
        protected void init() {
            int buttonWidth = 126;
            int gap = 8;
            int columns = 2;
            int totalWidth = columns * buttonWidth + gap;
            int left = (this.width - totalWidth) / 2;
            int top = Math.max(54, (this.height - 230) / 2);

            for (int i = 0; i < Elements.IDS.length; i++) {
                final String id = Elements.IDS[i];
                final String name = Elements.NAMES[i];
                int column = i % columns;
                int row = i / columns;
                int bx = left + column * (buttonWidth + gap);
                int by = top + row * 25;
                addDrawableChild(ButtonWidget.builder(Text.literal(Elements.ICONS[i] + "  " + name), button -> {
                    send(MinecraftClient.getInstance(), "magic select " + id);
                    close();
                }).dimensions(bx, by, buttonWidth, 21).build());
            }
            addDrawableChild(ButtonWidget.builder(Text.literal("Улучшить выбранную стихию [G]"), button -> {
                send(MinecraftClient.getInstance(), "magic upgrade");
            }).dimensions(left, top + 5 * 25 + 8, totalWidth, 22).build());
            addDrawableChild(ButtonWidget.builder(Text.literal("Закрыть"), button -> close())
                    .dimensions(left, top + 5 * 25 + 35, totalWidth, 20).build());
        }

        @Override
        public void render(DrawContext context, int mouseX, int mouseY, float delta) {
            this.renderBackground(context, mouseX, mouseY, delta);
            context.fill(0, 0, width, height, 0x55080018);
            context.fill(width / 2 - 150, 25, width / 2 + 150, height - 20, 0xE51A1028);
            context.fill(width / 2 - 150, 25, width / 2 + 150, 27, 0xFFB66CFF);
            context.drawCenteredTextWithShadow(textRenderer, Text.literal("MAGIC ELEMENTS"), width / 2, 34, 0xFFFFD8FF);
            context.drawCenteredTextWithShadow(textRenderer, Text.literal("Выбери одну из десяти стихий"), width / 2, 45, 0xFFD8D0E8);
            super.render(context, mouseX, mouseY, delta);
        }

        @Override
        public boolean shouldPause() { return false; }
    }
}
