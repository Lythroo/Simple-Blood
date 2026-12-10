package com.simpleblood.gui;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import java.util.List;

public final class ChoiceScreen extends Screen {

    public record Choice(String label, Runnable then) {}

    private static final int BUTTON_W = 200, BUTTON_H = 20, GAP = 4, TEXT_W = 340, LINE = 11;
    private static final int TITLE = 0xFFFFFFFF, TEXT = 0xFFD0D0D0;

    private final String title, text;
    private final List<Choice> choices;
    private final Screen back;
    private boolean answered;

    public ChoiceScreen(String title, String text, List<Choice> choices, Screen back) {
        super(Component.literal(title));
        if (choices.isEmpty()) throw new IllegalArgumentException("no choices");
        this.title = title;
        this.text = text;
        this.choices = List.copyOf(choices);
        this.back = back;
    }

    public List<Choice> choices() {
        return choices;
    }

    public String text() {
        return text;
    }

    public void choose(int i) {
        if (answered) return;
        answered = true;
        Screens.open(Minecraft.getInstance(), back);
        choices.get(i).then().run();
    }

    @Override
    public void onClose() {
        choose(choices.size() - 1);
    }

    private int textWidth() {
        return Math.min(TEXT_W, width - 40);
    }

    private int buttonsTop(int lines) {
        int total = LINE + 10 + lines * LINE + 14 + choices.size() * (BUTTON_H + GAP);
        return Math.max(10, (height - total) / 2) + LINE + 10 + lines * LINE + 14;
    }

    private int buttonAt(double mx, double my, int lines) {
        int x0 = (width - BUTTON_W) / 2, y = buttonsTop(lines);
        for (int i = 0; i < choices.size(); i++, y += BUTTON_H + GAP) {
            if (mx >= x0 && mx < x0 + BUTTON_W && my >= y && my < y + BUTTON_H) return i;
        }
        return -1;
    }

    private int lines;

    private void draw(Gfx g, int mouseX, int mouseY) {
        List<String> wrapped = g.wrap(text, textWidth());
        lines = wrapped.size();
        int top = buttonsTop(lines);
        int y = top - 14 - lines * LINE - 10 - LINE;
        g.textCentered(title, width / 2, y, TITLE);
        y += LINE + 10;
        for (String line : wrapped) {
            g.textCentered(line, width / 2, y, TEXT);
            y += LINE;
        }
        int x0 = (width - BUTTON_W) / 2, over = buttonAt(mouseX, mouseY, lines);
        y = top;
        for (int i = 0; i < choices.size(); i++, y += BUTTON_H + GAP) {
            g.button(x0, y, BUTTON_W, BUTTON_H, true, i == over);
            g.textCentered(choices.get(i).label(), width / 2, y + (BUTTON_H - 8) / 2, TITLE);
        }
    }

    private boolean click(double mx, double my, int button) {
        int i = button == 0 ? buttonAt(mx, my, lines) : -1;
        if (i < 0) return false;
        choose(i);
        return true;
    }

    //? if 1.20.1 {
    /*@Override
    public void render(net.minecraft.client.gui.GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        renderBackground(graphics);
        draw(new Gfx(graphics, font), mouseX, mouseY);
    }
    *///?} elif 1.21.1 {
    /*@Override
    public void render(net.minecraft.client.gui.GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        renderBackground(graphics, mouseX, mouseY, partialTick);
        draw(new Gfx(graphics, font), mouseX, mouseY);
    }
    *///?} elif <26.1 {
    /*@Override
    public void render(net.minecraft.client.gui.GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        draw(new Gfx(graphics, font), mouseX, mouseY);
    }
    *///?} elif <26.4 {
    @Override
    public void extractRenderState(net.minecraft.client.gui.GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        draw(new Gfx(graphics, font), mouseX, mouseY);
    }
    //?} else {
    /*@Override
    public void extractRenderState(net.minecraft.client.gui.GuiGraphicsExtractor graphics) {
        draw(new Gfx(graphics, font), graphics.mouseX(), graphics.mouseY());
    }
    *///?}

    //? if <=1.21.1 {
    /*@Override
    public boolean mouseClicked(double mx, double my, int button) { return click(mx, my, button); }
    *///?} else {
    @Override
    public boolean mouseClicked(net.minecraft.client.input.MouseButtonEvent e, boolean doubleClick) { return click(e.x(), e.y(), e.button()); }
    //?}
}
