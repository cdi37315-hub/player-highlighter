package com.playerhighlighter.client;

import com.playerhighlighter.config.HighlightConfig;
import com.playerhighlighter.gui.HighlighterScreen;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import org.lwjgl.glfw.GLFW;

public class PlayerHighlighterClient implements ClientModInitializer {

    public static KeyBinding openGuiKey;

    @Override
    public void onInitializeClient() {
        // Load saved config
        HighlightConfig.load();

        // Register keybind  (default: H)
        openGuiKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.playerhighlighter.open",
                InputUtil.Type.KEYSYM,
                GLFW.GLFW_KEY_H,
                "category.playerhighlighter"
        ));

        // Open GUI on key press
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (openGuiKey.wasPressed()) {
                if (client.currentScreen == null) {
                    client.setScreen(new HighlighterScreen());
                }
            }
        });

        // Register glow renderer
        GlowRenderer.register();
    }
}
