package dev.foliagereborn;

import java.util.LinkedHashMap;
import java.util.Map;
import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.CycleButton;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;

import static dev.foliagereborn.FoliageConfig.*;

public final class FoliageScreen extends Screen {
    private final Screen parent;
    private boolean canopy;
    private final Map<Toggle, Boolean> switches = new LinkedHashMap<>();
    private final Map<Slider, Integer> numbers = new LinkedHashMap<>();

    public FoliageScreen(Screen parent) {
        super(Component.literal("Foliage Reborn"));
        this.parent = parent;
    }

    private static Component label(String name) {
        return Component.translatable("foliagereborn.config." + name);
    }

    private void toggle(int x, int y, String name, Toggle value) {
        boolean initial = switches.computeIfAbsent(value, k -> k.get());
        var button = CycleButton.onOffBuilder(initial).create(x, y, 150, 20, label(name),
                (control, enabled) -> switches.put(value, enabled));
        button.setTooltip(Tooltip.create(label(name + ".tip")));
        addRenderableWidget(button);
    }

    private void slider(int x, int y, String name, Slider option, String unit) {
        int initial = numbers.computeIfAbsent(option, Slider::get);
        int span = option.max() - option.min();
        var control = new AbstractSliderButton(x, y, 150, 20, Component.empty(), (initial - option.min()) / (double) span) {
            { updateMessage(); }
            @Override protected void updateMessage() {
                setMessage(label(name).copy().append("  " + numbers.get(option) + unit));
            }
            @Override protected void applyValue() {
                numbers.put(option, option.min() + (int) Math.round(value * span / option.step()) * option.step());
            }
        };
        control.setTooltip(Tooltip.create(label(name + ".tip")));
        addRenderableWidget(control);
    }

    @Override
    protected void init() {
        int left = width / 2 - 154, right = width / 2 + 4, y = height / 2 - 74;
        if (canopy) {
            slider(left, y + 0, "density", DENSITY, "%");
            slider(right, y + 0, "clustering", CLUSTER, "%");
            slider(left, y + 24, "size", SIZE, "%");
            slider(right, y + 24, "rotation", YAW, "°");
            slider(left, y + 48, "tilt", TILT, "°");
            slider(right, y + 48, "cherryBranches", BRANCHES, "%");
        } else {
            toggle(left, y, "players", PLAYERS);
            toggle(right, y, "mobs", MOBS);
            slider(left, y + 24, "bend", BEND, "%");
            slider(right, y + 24, "reach", REACH, "%");
            slider(left, y + 48, "recovery", RECOVERY, " t");
            slider(right, y + 48, "range", RANGE, "");
            toggle(left, y + 88, "wind", WIND);
            toggle(right, y + 88, "weather", WEATHER);
            slider(left, y + 112, "power", POWER, "%");
            slider(right, y + 112, "distance", DISTANCE, "");
        }
        addRenderableWidget(Button.builder(label(canopy ? "motionPage" : "canopyPage"), b -> {
            canopy = !canopy;
            rebuildWidgets();
        }).bounds(width / 2 - 100, y + 134, 200, 20).build());
        int bottom = y + 157;
        addRenderableWidget(Button.builder(label("reset"), b -> {
            for (var option : new Slider[]{BEND, REACH, RECOVERY, RANGE, POWER, DISTANCE, DENSITY,
                    CLUSTER, SIZE, YAW, TILT, BRANCHES}) numbers.put(option, option.getDefault());
            for (var option : new Toggle[]{PLAYERS, MOBS, WIND, WEATHER})
                switches.put(option, option.getDefault());
            rebuildWidgets();
        }).bounds(left, bottom, 98, 20).build());
        addRenderableWidget(Button.builder(CommonComponents.GUI_CANCEL, b -> onClose())
                .bounds(width / 2 - 49, bottom, 98, 20).build());
        addRenderableWidget(Button.builder(CommonComponents.GUI_DONE, b -> {
            switches.forEach(Toggle::set);
            numbers.forEach(Slider::set);
            FoliageConfig.save();
            ClientModels.updateShape();
            onClose();
        }).bounds(right + 52, bottom, 98, 20).build());
    }

    @Override
    public void onClose() {
        minecraft.setScreen(parent);
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partial) {
        ClientPlatform.background(this, graphics, mouseX, mouseY, partial);
        super.render(graphics, mouseX, mouseY, partial);
        int y = height / 2 - 74;
        String warning = WindShader.warning();
        graphics.drawCenteredString(font, warning == null ? title : label(warning),
                width / 2, y - 37, warning == null ? 0xffffff : 0xffbb66);
        graphics.drawCenteredString(font, label(canopy ? "canopy" : "touch"), width / 2, y - 14, 0xb0e28d);
        if (!canopy) graphics.drawCenteredString(font, label("air"), width / 2, y + 74, 0xb0e28d);
        if (canopy) {
            graphics.drawCenteredString(font, label("rebuild"), width / 2, y + 83, 0xbbbbbb);
            graphics.drawCenteredString(font, label("pack"), width / 2, y + 101, 0xbbbbbb);
        }
    }
}
