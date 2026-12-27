package ru.vmod;

import net.minecraft.client.Minecraft;
import net.minecraft.client.settings.KeyBinding;
import net.minecraftforge.fml.client.registry.ClientRegistry;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import net.minecraftforge.fml.common.network.FMLNetworkEvent;

import org.lwjgl.input.Keyboard;

public class Client {

    static final KeyBinding MENU =
        new KeyBinding("Меню голоса", Keyboard.KEY_V, "VMod");

    static final KeyBinding TALK =
        new KeyBinding("Говорить", Keyboard.KEY_N, "VMod");

    static final KeyBinding RADIO =
        new KeyBinding("Рация", Keyboard.KEY_B, "VMod");

    static volatile boolean micOn = true;
    static volatile boolean byVoice = false;
    static volatile boolean talking = false;
    static volatile boolean radio = false;

    static volatile String group = "";
    static volatile int freq = 1;

    private boolean joined = false;
    private int hang = 0;

    private static int silence = 100;

    static void init() {
        ClientRegistry.registerKeyBinding(MENU);
        ClientRegistry.registerKeyBinding(TALK);
        ClientRegistry.registerKeyBinding(RADIO);

        // Микрофон подключим через Android AudioRecord позже.
    }

    static void sync() {
        Minecraft mc = Minecraft.getMinecraft();

        if (mc.getConnection() == null || VMod.NET == null) {
            return;
        }

        VMod.NET.sendToServer(
            new Packets.Ctrl(group, freq)
        );
    }

    static void onFrame(byte[] pcm) {
        if (pcm == null || pcm.length != Audio.FRAME) {
            return;
        }

        if (Audio.level(pcm) > 1500) {
            silence = 0;
        } else if (silence < 100) {
            silence++;
        }

        boolean send = micOn &&
            (radio || talking || (byVoice && silence < 10));

        if (!send) return;

        Minecraft mc = Minecraft.getMinecraft();

        if (mc.getConnection() == null) return;

        Packets.Voice packet = new Packets.Voice(
            radio,
            Audio.encode(pcm)
        );

        mc.addScheduledTask(() -> {
            if (mc.getConnection() != null) {
                VMod.NET.sendToServer(packet);
            }
        });
    }

    @SubscribeEvent
    public void tick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;

        Minecraft mc = Minecraft.getMinecraft();

        talking = mc.currentScreen == null && TALK.isKeyDown();
        radio = mc.currentScreen == null && RADIO.isKeyDown();

        if (mc.player == null || mc.getConnection() == null) {
            joined = false;
            hang = 0;
            return;
        }

        if (!joined && ++hang > 40) {
            joined = true;
            sync();
        }

        if (MENU.isPressed()) {
            mc.displayGuiScreen(new Menu());
        }
    }

    @SubscribeEvent
    public void leave(
        FMLNetworkEvent.ClientDisconnectionFromServerEvent event
    ) {
        joined = false;
        hang = 0;
        talking = false;
        radio = false;
        silence = 100;
    }
}
