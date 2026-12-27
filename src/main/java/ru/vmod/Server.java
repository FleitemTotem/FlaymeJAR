package ru.vmod;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.PlayerEvent;

public class Server {

    private static final double RANGE = 32.0;

    private static final Map<UUID, Packets.Ctrl> SETTINGS =
        new ConcurrentHashMap<>();

    static void settings(EntityPlayerMP player, Packets.Ctrl message) {
        if (player == null || message == null) return;

        if (message.group == null || message.group.length() > 20) return;
        if (message.freq < 1 || message.freq > 99) return;

        SETTINGS.put(player.getUniqueID(), message);
    }

    static void route(EntityPlayerMP from, Packets.Voice message) {
        if (from == null || message == null || message.audio == null) return;

        Packets.Ctrl senderSettings = SETTINGS.get(from.getUniqueID());

        if (senderSettings == null) return;

        for (EntityPlayerMP to :
                from.getServer().getPlayerList().getPlayers()) {

            if (to == from) continue;

            Packets.Ctrl receiverSettings =
                SETTINGS.get(to.getUniqueID());

            if (receiverSettings == null) continue;

            float volume = 0.0f;

            // Рация: только игроки на той же частоте.
            if (message.radio) {
                if (senderSettings.freq == receiverSettings.freq) {
                    volume = 1.0f;
                }
            }

            // Обычный голос: группа или близость.
            else {
                if (!senderSettings.group.isEmpty()
                        && senderSettings.group.equals(receiverSettings.group)) {

                    volume = 1.0f;
                }

                else if (to.dimension == from.dimension) {
                    double distance = to.getDistance(from);

                    if (distance < RANGE) {
                        volume = (float) (1.0 - distance / RANGE);
                    }
                }
            }

            if (volume > 0.0f) {
                VMod.NET.sendTo(
                    new Packets.Play(
                        from.getEntityId(),
                        volume,
                        message.audio
                    ),
                    to
                );
            }
        }
    }

    @SubscribeEvent
    public void logout(PlayerEvent.PlayerLoggedOutEvent event) {
        SETTINGS.remove(event.player.getUniqueID());
    }
}
