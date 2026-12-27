package ru.vmod;

import io.netty.buffer.ByteBuf;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraftforge.fml.common.network.ByteBufUtils;
import net.minecraftforge.fml.common.network.simpleimpl.*;
import net.minecraftforge.fml.relauncher.Side;

public class Packets {

    static final int MAX_AUDIO = 2048;

    static byte[] readAudio(ByteBuf b) {
        int length = b.readableBytes();

        if (length <= 0 || length > MAX_AUDIO) {
            throw new IllegalArgumentException("Invalid audio packet size: " + length);
        }

        byte[] audio = new byte[length];
        b.readBytes(audio);
        return audio;
    }

    public static class Voice implements IMessage {
        boolean radio;
        byte[] audio;

        public Voice() {}

        Voice(boolean radio, byte[] audio) {
            this.radio = radio;
            this.audio = audio;
        }

        @Override
        public void toBytes(ByteBuf b) {
            b.writeBoolean(radio);
            b.writeBytes(audio);
        }

        @Override
        public void fromBytes(ByteBuf b) {
            radio = b.readBoolean();
            audio = readAudio(b);
        }
    }

    public static class Ctrl implements IMessage {
        String group = "";
        int freq;

        public Ctrl() {}

        Ctrl(String group, int freq) {
            this.group = group;
            this.freq = freq;
        }

        @Override
        public void toBytes(ByteBuf b) {
            ByteBufUtils.writeUTF8String(b, group);
            b.writeInt(freq);
        }

        @Override
        public void fromBytes(ByteBuf b) {
            group = ByteBufUtils.readUTF8String(b);
            freq = b.readInt();

            if (group == null || group.length() > 20) {
                throw new IllegalArgumentException("Invalid group");
            }

            if (freq < 1 || freq > 99) {
                throw new IllegalArgumentException("Invalid frequency");
            }
        }
    }

    public static class Play implements IMessage {
        int from;
        float volume;
        byte[] audio;

        public Play() {}

        Play(int from, float volume, byte[] audio) {
            this.from = from;
            this.volume = volume;
            this.audio = audio;
        }

        @Override
        public void toBytes(ByteBuf b) {
            b.writeInt(from);
            b.writeFloat(volume);
            b.writeBytes(audio);
        }

        @Override
        public void fromBytes(ByteBuf b) {
            from = b.readInt();
            volume = b.readFloat();
            audio = readAudio(b);

            if (!Float.isFinite(volume)) {
                throw new IllegalArgumentException("Invalid volume");
            }

            volume = Math.max(0.0f, Math.min(1.0f, volume));
        }
    }

    public static class VoiceHandler
            implements IMessageHandler<Voice, IMessage> {

        @Override
        public IMessage onMessage(Voice m, MessageContext c) {
            EntityPlayerMP player = c.getServerHandler().player;

            player.getServerWorld().addScheduledTask(
                () -> Server.route(player, m)
            );

            return null;
        }
    }

    public static class CtrlHandler
            implements IMessageHandler<Ctrl, IMessage> {

        @Override
        public IMessage onMessage(Ctrl m, MessageContext c) {
            EntityPlayerMP player = c.getServerHandler().player;

            player.getServerWorld().addScheduledTask(
                () -> Server.settings(player, m)
            );

            return null;
        }
    }

    public static class PlayHandler
            implements IMessageHandler<Play, IMessage> {

        @Override
        public IMessage onMessage(Play m, MessageContext c) {
            if (c.side != Side.CLIENT) {
                return null;
            }

            net.minecraft.client.Minecraft.getMinecraft()
                .addScheduledTask(
                    () -> Audio.play(m.from, m.volume, m.audio)
                );

            return null;
        }
    }
}
