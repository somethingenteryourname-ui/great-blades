package dev.greatblades.client;

import dev.greatblades.GreatBlades;
import dev.greatblades.item.Anim;
import dev.greatblades.item.BladeItem;
import dev.greatblades.net.AnimS2C;
import dev.greatblades.net.CooldownS2C;
import dev.greatblades.net.MasteryS2C;
import dev.greatblades.net.ShakeS2C;
import dev.greatblades.net.UseMoveC2S;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import org.lwjgl.glfw.GLFW;

public final class GreatBladesClient implements ClientModInitializer {

    private static final KeyBinding.Category CATEGORY = KeyBinding.Category.create(GreatBlades.id("blades"));

    public static KeyBinding moveR;
    public static KeyBinding moveG;
    public static KeyBinding moveH;

    @Override
    public void onInitializeClient() {
        moveR = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.greatblades.move1", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_R, CATEGORY));
        moveG = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.greatblades.move2", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_G, CATEGORY));
        moveH = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.greatblades.move3", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_H, CATEGORY));

        ClientPlayNetworking.registerGlobalReceiver(CooldownS2C.ID, (payload, context) ->
                BladeHud.setCooldown(payload.slot(), payload.ticks(), payload.total()));
        ClientPlayNetworking.registerGlobalReceiver(AnimS2C.ID, (payload, context) ->
                ClientAnims.start(payload.entityId(), Anim.byId(payload.anim())));
        ClientPlayNetworking.registerGlobalReceiver(MasteryS2C.ID, (payload, context) ->
                ClientMastery.set(payload.entityId(), payload.levels(), payload.progress()));
        ClientPlayNetworking.registerGlobalReceiver(ShakeS2C.ID, (payload, context) ->
                CameraFx.start(payload.strength(), payload.ticks(), payload.kick()));

        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> {
            ClientAnims.clear();
            BladeHud.clear();
            ClientMastery.clear();
            SwingTracker.clear();
        });

        ClientTickEvents.END_CLIENT_TICK.register(GreatBladesClient::onTick);

        HudElementRegistry.attachElementAfter(VanillaHudElements.HOTBAR, GreatBlades.id("blade_hud"), BladeHud::render);
    }

    private static void onTick(MinecraftClient client) {
        CameraFx.tick();
        BladeHud.tick();
        SwingTracker.tick(client);
        KeyBinding[] keys = {moveR, moveG, moveH};
        boolean holding = client.player != null && client.currentScreen == null
                && client.player.getMainHandStack().getItem() instanceof BladeItem;
        for (int i = 0; i < 3; i++) {
            boolean pressed = false;
            while (keys[i].wasPressed()) pressed = true;
            if (pressed && holding) ClientPlayNetworking.send(new UseMoveC2S(i));
        }
    }
}
