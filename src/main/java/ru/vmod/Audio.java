package ru.vmod;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import javax.sound.sampled.*;

public class Audio {
    static final AudioFormat FORMAT = new AudioFormat(16000, 16, 1, true, false);
    static final int FRAME = 1280; // 40 ms
    static final Map<Integer, SourceDataLine> LINES = new ConcurrentHashMap<>();
    static volatile String status = "запуск...";
    static volatile float outVolume = 1;

    static void startMic() {
        Thread t = new Thread(() -> {
            try (TargetDataLine mic = AudioSystem.getTargetDataLine(FORMAT)) {
                mic.open(FORMAT, FRAME * 4);
                mic.start();
                status = "работает";
                byte[] pcm = new byte[FRAME];
                while (true) {
                    int n = mic.read(pcm, 0, FRAME);
                    if (n == FRAME) Client.onFrame(pcm);
                    else Thread.sleep(5);
                }
            } catch (Throwable e) {
                status = "НЕ НАЙДЕН";
                e.printStackTrace();
            }
        }, "vmod-mic");
        t.setDaemon(true);
        t.start();
    }

    static int level(byte[] pcm) {
        int max = 0;
        for (int i = 0; i < pcm.length; i += 2)
            max = Math.max(max, Math.abs((short) ((pcm[i] & 255) | pcm[i + 1] << 8)));
        return max;
    }

    // mu-law: вдвое меньше трафика
    static byte[] encode(byte[] pcm) {
        byte[] out = new byte[pcm.length / 2];
        for (int i = 0; i < out.length; i++) {
            float s = (short) ((pcm[2 * i] & 255) | pcm[2 * i + 1] << 8) / 32768f;
            double v = Math.log1p(255 * Math.min(1, Math.abs(s))) / Math.log(256);
            out[i] = (byte) Math.round(Math.signum(s) * v * 127);
        }
        return out;
    }

    static synchronized void play(int from, float volume, byte[] data) {
        try {
            SourceDataLine line = LINES.get(from);
            if (line == null) {
                line = AudioSystem.getSourceDataLine(FORMAT);
                line.open(FORMAT, FRAME * 8);
                line.start();
                LINES.put(from, line);
            }
            byte[] pcm = new byte[data.length * 2];
            for (int i = 0; i < data.length; i++) {
                double v = data[i] / 127.0;
                double s = Math.signum(v) * (Math.pow(256, Math.abs(v)) - 1) / 255;
                int x = (int) Math.max(-32768, Math.min(32767, s * 32767 * volume * outVolume));
                pcm[2 * i] = (byte) x;
                pcm[2 * i + 1] = (byte) (x >> 8);
            }
            if (line.available() >= pcm.length) line.write(pcm, 0, pcm.length);
        } catch (Exception e) {
            e.printStackTrace();
        }
    }
}
