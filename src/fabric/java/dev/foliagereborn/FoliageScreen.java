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
import static dev.foliagereborn.ConfigUnit.*;

public final class FoliageScreen extends Screen {
    private final Screen parent;
    private enum Page { MOTION, CANOPY, LEAVES, BOP_LEAVES }
    private static final int BOP_PER_PAGE = 6;
    private int bopPage;
    private Page page = Page.MOTION;
    private final Map<Toggle, Boolean> switches = new LinkedHashMap<>();
    private final Map<Slider, Integer> numbers = new LinkedHashMap<>();

    public FoliageScreen(Screen parent) {
        super(Component.literal("Foliage Reborn"));
        this.parent = parent;
    }

    private static Component label(String name) {
        return Component.translatable("foliagereborn.config." + name);
    }

    private void toggle(int x, int y, int width, String name, Toggle value) {
        boolean initial = switches.computeIfAbsent(value, k -> k.get());
        var button = CycleButton.onOffBuilder(initial).create(x, y, width, 20, label(name),
                (control, enabled) -> {
                    switches.put(value, enabled);
                    if (value == BOP_GLOBAL) rebuildWidgets();
                });
        button.setTooltip(Tooltip.create(label(name.startsWith("leaf.") ? "leaves.tip" : name + ".tip")));
        addRenderableWidget(button);
    }

    private void slider(int x, int y, String name, Slider option, ConfigUnit unit) {
        slider(x, y, 150, name, option, unit);
    }

    private void slider(int x, int y, int width, String name, Slider option, ConfigUnit unit) {
        int initial = numbers.computeIfAbsent(option, Slider::get);
        int span = option.max() - option.min();
        var control = new AbstractSliderButton(x, y, width, 20, Component.empty(), (initial - option.min()) / (double) span) {
            { updateMessage(); }
            @Override protected void updateMessage() {
                setMessage(label(name).copy().append("  ").append(unit.format(numbers.get(option))));
            }
            @Override protected void applyValue() {
                numbers.put(option, option.min() + (int) Math.round(value * span / option.step()) * option.step());
            }
        };
        if (option == BOP_SIZE) control.active = !switches.getOrDefault(BOP_GLOBAL, BOP_GLOBAL.get());
        control.setTooltip(Tooltip.create(label(name.startsWith("leaf.") ? "leaves.tip" : name + ".tip")));
        addRenderableWidget(control);
    }

    @Override
    protected void init() {
        int left = width / 2 - 154, right = width / 2 + 4, y = height / 2 - 70;
        var trees = BOP_LEAVES.keySet().stream().filter(ClientModels.availableBop::contains).toList();
        if (page == Page.BOP_LEAVES && trees.isEmpty()) page = Page.LEAVES;
        if (page == Page.BOP_LEAVES) {
            int pages = (trees.size() + BOP_PER_PAGE - 1) / BOP_PER_PAGE;
            bopPage = Math.min(bopPage, pages - 1);
            toggle(width / 2 - 90, y, 180, "bop", BOP);
            toggle(left, y + 22, 150, "bopGlobal", BOP_GLOBAL);
            slider(right, y + 22, "leafSize", BOP_SIZE, PERCENT);
            int start = bopPage * BOP_PER_PAGE;
            for (int i = 0; i < BOP_PER_PAGE && start + i < trees.size(); i++) {
                var tree = trees.get(start + i);
                toggle(i % 2 == 0 ? left : right, y + 44 + 22 * (i / 2), 150,
                        "leaf.bop." + tree.key, BOP_LEAVES.get(tree));
            }
            if (pages > 1) {
                navigation(left, y + 112, -1, pages);
                navigation(right, y + 112, 1, pages);
            }
        } else if (page == Page.LEAVES) {
            int i = 0;
            for (var option : LEAVES.entrySet()) {
                String key = option.getKey().name().toLowerCase(java.util.Locale.ROOT);
                toggle(i % 2 == 0 ? left : right, y + 24 * (i / 2), 150, "leaf." + key, option.getValue());
                i++;
            }
        } else if (page == Page.CANOPY) {
            slider(left, y, "density", DENSITY, PERCENT);
            slider(right, y, "clustering", CLUSTER, PERCENT);
            slider(left, y + 22, "size", SIZE, PERCENT);
            slider(right, y + 22, "rotation", YAW, DEGREES);
            slider(left, y + 44, "tilt", TILT, DEGREES);
            slider(right, y + 44, "cherryBranches", BRANCHES, PERCENT);
            slider(left, y + 66, 308, "branchChance", BRANCH_CHANCE, PERCENT);
            slider(left, y + 88, 308, "leafSize", LEAF_SIZE, PERCENT);
        } else {
            toggle(left, y, 150, "players", PLAYERS);
            toggle(right, y, 150, "mobs", MOBS);
            slider(left, y + 24, "bend", BEND, PERCENT);
            slider(right, y + 24, "reach", REACH, HUNDREDTHS_OF_A_BLOCK);
            slider(left, y + 48, "recovery", RECOVERY, TICKS);
            slider(right, y + 48, "range", RANGE, BLOCKS);
            toggle(left, y + 72, 150, "wind", WIND);
            toggle(right, y + 72, 150, "weather", WEATHER);
            slider(left, y + 96, "power", POWER, PERCENT);
            slider(right, y + 96, "distance", DISTANCE, BLOCKS);
            toggle(trees.isEmpty() ? width / 2 - 75 : left, y + 120, 150, "rain", RAIN);
        }
        for (var tab : new Page[]{Page.MOTION, Page.CANOPY, Page.LEAVES}) {
            var button = Button.builder(label(tab.name().toLowerCase(java.util.Locale.ROOT) + "Page"), b -> {
                page = tab;
                rebuildWidgets();
            }).bounds(left + tab.ordinal() * 105, y - 34, 98, 20).build();
            button.active = tab != page;
            addRenderableWidget(button);
        }
        int bottom = y + 146;
        if (!trees.isEmpty() && page != Page.BOP_LEAVES) {
            boolean motion = page == Page.MOTION;
            var compatibility = Button.builder(label("bopPage"), b -> {
                page = Page.BOP_LEAVES;
                rebuildWidgets();
            }).bounds(motion ? right : left, y + 120, motion ? 150 : 308, 20).build();
            compatibility.setTooltip(Tooltip.create(label("bopPage.tip")));
            addRenderableWidget(compatibility);
        }
        addRenderableWidget(Button.builder(label("reset"), b -> {
            for (var option : new Slider[]{BEND, REACH, RECOVERY, RANGE, POWER, DISTANCE, DENSITY,
                    CLUSTER, SIZE, YAW, TILT, BRANCHES, BRANCH_CHANCE, LEAF_SIZE}) numbers.put(option, option.getDefault());
            for (var option : new Toggle[]{PLAYERS, MOBS, WIND, WEATHER, RAIN})
                switches.put(option, option.getDefault());
            LEAVES.values().forEach(option -> switches.put(option, true));
            switches.put(BOP, BOP.getDefault());
            switches.put(BOP_GLOBAL, BOP_GLOBAL.getDefault());
            numbers.put(BOP_SIZE, BOP_SIZE.getDefault());
            BOP_LEAVES.values().forEach(option -> switches.put(option, option.getDefault()));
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

    private void navigation(int x, int y, int step, int pages) {
        int target = bopPage + step;
        var button = Button.builder(label(step < 0 ? "bop.previous" : "bop.next"), b -> {
            bopPage = target;
            rebuildWidgets();
        }).bounds(x, y, 150, 20).build();
        button.active = target >= 0 && target < pages;
        addRenderableWidget(button);
    }

    @Override
    public void onClose() {
        minecraft.setScreen(parent);
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partial) {
        ClientPlatform.background(this, graphics, mouseX, mouseY, partial);
        super.render(graphics, mouseX, mouseY, partial);
        int y = height / 2 - 70;
        String warning = WindShader.warning();
        graphics.drawCenteredString(font, warning == null ? title : label(warning),
                width / 2, y - 47, warning == null ? 0xffffff : 0xffbb66);
        graphics.drawCenteredString(font, label(switch (page) {
            case MOTION -> "touch";
            case CANOPY -> "canopy";
            case LEAVES -> "leaves";
            case BOP_LEAVES -> "bopTitle";
        }), width / 2, y - 12, 0xb0e28d);
        if (page == Page.LEAVES && ClientModels.availableBop.isEmpty()) {
            graphics.drawCenteredString(font, label("leaves.hint"), width / 2, y + 125, 0xbbbbbb);
        }
        if (page == Page.CANOPY) {
            int percent = numbers.get(LEAF_SIZE);
            graphics.drawCenteredString(font, label(LeafSize.hint(percent)), width / 2, y + 114, LeafSize.color(percent));
            graphics.drawCenteredString(font, label("rebuild"), width / 2, y + 128, 0xbbbbbb);
        }
    }
}
