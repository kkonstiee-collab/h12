package com.example.hotbarfade;

import java.util.ArrayList;
import java.util.List;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.GameOptions;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.util.math.MathHelper;

public class HotbarFadeClient implements ClientModInitializer {

    // ===== Einstellungen =====
    private static final int IDLE_TICKS = 60;        // 20 Ticks = 1 Sekunde bis zum Ausblenden
    private static final int ANIM_TICKS = 10;        // Dauer der Animation (10 Ticks = 0,5 s)
    private static final float SLIDE_DISTANCE = 32f; // Pixel, um die die Hotbar nach unten rutscht

    // ===== Zustand =====
    private static int idleTicks = 0;
    private static float progress = 0f;      // 0 = sichtbar, 1 = versteckt
    private static float prevProgress = 0f;
    private static int lastSelected = -1;
    private static final List<ItemStack> lastInventory = new ArrayList<>();

    @Override
    public void onInitializeClient() {
        ClientTickEvents.END_CLIENT_TICK.register(HotbarFadeClient::onTick);
    }

    private static void onTick(MinecraftClient client) {
        ClientPlayerEntity player = client.player;
        if (player == null) {
            reset();
            return;
        }

        if (detectActivity(client, player)) {
            idleTicks = 0;
        } else {
            idleTicks++;
        }

        boolean hide = idleTicks >= IDLE_TICKS;
        prevProgress = progress;
        float step = 1f / ANIM_TICKS;
        progress = MathHelper.clamp(progress + (hide ? step : -step), 0f, 1f);
    }

    private static boolean detectActivity(MinecraftClient client, ClientPlayerEntity player) {
        boolean active = false;
        PlayerInventory inv = player.getInventory();

        // Inventar, Chat, Menüs usw. offen
        if (client.currentScreen != null) active = true;

        // Schaden genommen
        if (player.hurtTime > 0) active = true;

        // Slot gewechselt (Mausrad oder Zahlentasten)
        if (inv.selectedSlot != lastSelected) {
            lastSelected = inv.selectedSlot;
            active = true;
        }

        // Inventar verändert (Item aufgesammelt, benutzt, Werkzeug abgenutzt, ...)
        int size = inv.size();
        if (lastInventory.size() != size) {
            lastInventory.clear();
            for (int i = 0; i < size; i++) lastInventory.add(inv.getStack(i).copy());
        } else {
            for (int i = 0; i < size; i++) {
                ItemStack now = inv.getStack(i);
                if (!ItemStack.areEqual(lastInventory.get(i), now)) {
                    lastInventory.set(i, now.copy());
                    active = true;
                }
            }
        }

        // Tasten: Abbauen/Angreifen, Benutzen/Platzieren, Hände tauschen, Droppen, Hotbar-Tasten
        GameOptions o = client.options;
        if (o.attackKey.isPressed() || o.useKey.isPressed()
                || o.swapHandsKey.isPressed() || o.dropKey.isPressed()) {
            active = true;
        }
        for (KeyBinding key : o.hotbarKeys) {
            if (key.isPressed()) active = true;
        }

        return active;
    }

    private static void reset() {
        idleTicks = 0;
        progress = 0f;
        prevProgress = 0f;
        lastSelected = -1;
        lastInventory.clear();
    }

    // Weiche Kurve (smoothstep), zwischen den Ticks interpoliert für flüssige Bewegung
    private static float eased(float tickDelta) {
        float p = MathHelper.lerp(tickDelta, prevProgress, progress);
        return p * p * (3f - 2f * p);
    }

    /** Wird vom Mixin aufgerufen: Verschiebung der Hotbar in Pixeln nach unten. */
    public static float getOffset(float tickDelta) {
        return eased(tickDelta) * SLIDE_DISTANCE;
    }

    /** Wird vom Mixin aufgerufen: true, sobald die Hotbar (teilweise) ausgeblendet ist. */
    public static boolean isHiding() {
        return progress > 0f || prevProgress > 0f;
    }
}
