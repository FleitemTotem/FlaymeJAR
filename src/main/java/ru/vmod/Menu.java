package ru.vmod;

import java.io.IOException;
import net.minecraft.client.gui.*;
import org.lwjgl.input.Keyboard;

public class Menu extends GuiScreen {
    private GuiTextField name;

    @Override
    public void initGui() {
        Keyboard.enableRepeatEvents(true);
        int x = width / 2 - 100, y = height / 2 - 90;
        buttonList.clear();
        buttonList.add(new GuiButton(0, x, y + 20, ""));
        buttonList.add(new GuiButton(1, x, y + 42, ""));
        buttonList.add(new GuiButton(2, x, y + 64, ""));
        name = new GuiTextField(9, fontRenderer, x, y + 88, 200, 18);
        name.setMaxStringLength(20);
        name.setText(Client.group);
        buttonList.add(new GuiButton(3, x, y + 110, 98, 20, "Войти в группу"));
        buttonList.add(new GuiButton(4, x + 102, y + 110, 98, 20, "Выйти"));
        buttonList.add(new GuiButton(5, x, y + 132, 40, 20, "-"));
        buttonList.add(new GuiButton(6, x + 160, y + 132, 40, 20, "+"));
        labels();
    }

    private void labels() {
        buttonList.get(0).displayString = "Микрофон: " + (Client.micOn ? "ВКЛ" : "ВЫКЛ");
        buttonList.get(1).displayString = "Режим: " + (Client.byVoice ? "по голосу" : "по кнопке");
        buttonList.get(2).displayString = "Громкость: " + Math.round(Audio.outVolume * 100) + "%";
    }

    @Override
    protected void actionPerformed(GuiButton b) {
        if (b.id == 0) Client.micOn = !Client.micOn;
        if (b.id == 1) Client.byVoice = !Client.byVoice;
        if (b.id == 2) Audio.outVolume = Audio.outVolume >= 2 ? 0.25f : Audio.outVolume + 0.25f;
        if (b.id == 3) Client.group = name.getText().trim();
        if (b.id == 4) { Client.group = ""; name.setText(""); }
        if (b.id == 5) Client.freq = Math.max(1, Client.freq - 1);
        if (b.id == 6) Client.freq = Math.min(99, Client.freq + 1);
        if (b.id >= 3) Client.sync();
        labels();
    }

    @Override
    public void drawScreen(int mx, int my, float pt) {
        drawDefaultBackground();
        int y = height / 2 - 90;
        drawCenteredString(fontRenderer, "Микрофон: " + Audio.status, width / 2, y, 0xFFFFFF);
        drawCenteredString(fontRenderer, "Группа: " + (Client.group.isEmpty() ? "нет" : Client.group), width / 2, y + 10, 0xAAAAAA);
        drawCenteredString(fontRenderer, "Рация, канал " + Client.freq, width / 2, y + 138, 0xFFFFFF);
        name.drawTextBox();
        super.drawScreen(mx, my, pt);
    }

    @Override
    protected void keyTyped(char c, int key) throws IOException {
        if (!name.textboxKeyTyped(c, key)) super.keyTyped(c, key);
    }

    @Override
    protected void mouseClicked(int x, int y, int button) throws IOException {
        super.mouseClicked(x, y, button);
        name.mouseClicked(x, y, button);
    }

    @Override
    public void onGuiClosed() { Keyboard.enableRepeatEvents(false); }

    @Override
    public boolean doesGuiPauseGame() { return false; }
}
