package dev.foliagereborn;

import java.util.LinkedHashMap;
import java.util.Map;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.CycleButton;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.ConfigScreenHandler;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.client.gui.widget.ForgeSlider;
import net.minecraftforge.common.ForgeConfigSpec;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.config.ModConfig;
import net.minecraftforge.fml.event.config.ModConfigEvent;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;

import static dev.foliagereborn.FoliageConfig.*;
import static dev.foliagereborn.ConfigUnit.*;

@Mod.EventBusSubscriber(modid = FoliageReborn.ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class FoliageScreen extends Screen {
    static final KeyMapping OPEN = new KeyMapping("key.foliagereborn.settings", -1, "key.categories.misc");

    @SubscribeEvent
    public static void registerKeys(RegisterKeyMappingsEvent event) {
        event.register(OPEN);
    }

    private final Screen parent;
    private enum Page { MOTION, CANOPY, LEAVES, BOP_LEAVES }
    private static final Page[] FOLIAGE_PAGES = {Page.MOTION, Page.CANOPY, Page.LEAVES};
    private Page page = Page.MOTION;
    private record Integration(Page page, String label, boolean available) {}

    private static java.util.List<Integration> integrations() {
        return java.util.stream.Stream.of(
                new Integration(Page.BOP_LEAVES, "bopPage", BOP != null && !availableBop.isEmpty())
        ).filter(Integration::available).toList();
    }

    private static final int BOP_PER_PAGE = 6;
    private int bopPage, bopPages;
    private boolean showCompatibility;
    private int top, menuWidth, columnWidth;

    private static int reloadDelay;

    static void tickReload() {
        if (reloadDelay > 0 && --reloadDelay == 0 && FoliageConfig.loaded()) ClientModels.updateShape();
    }

    @SubscribeEvent
    public static void reloaded(ModConfigEvent.Reloading event) {
        if (event.getConfig().getSpec() == SPEC) {
            net.minecraft.client.Minecraft.getInstance().execute(() -> reloadDelay = 5);
        }
    }
    private static ModConfig clientConfig;
    private final Map<ForgeConfigSpec.BooleanValue, Boolean> switches = new LinkedHashMap<>();
    private final Map<Slider, Integer> numbers = new LinkedHashMap<>();

    @SubscribeEvent
    public static void setup(FMLClientSetupEvent event) {
        ModList.get().getModContainerById(FoliageReborn.ID).orElseThrow()
                .registerExtensionPoint(ConfigScreenHandler.ConfigScreenFactory.class,
                () -> new ConfigScreenHandler.ConfigScreenFactory(FoliageScreen::new));
    }

    @SubscribeEvent
    public static void configLoaded(ModConfigEvent.Loading event) {
        if (event.getConfig().getSpec() != SPEC) return;
        clientConfig = event.getConfig();
        if (LEGACY_SMALL.get()) {
            if (LEAF_SIZE.get() == LeafSize.NORMAL) stage(LEAF_SIZE.value(), LeafSize.LEGACY_SMALL);
            stage(LEGACY_SMALL, false);
            SPEC.save();
        }
    }

    // Forge 47 autosaves every root ConfigValue.set(). Stage changes on the
    // nested tables so the file watcher only sees one complete write.
    private static <T> void stage(ForgeConfigSpec.ConfigValue<T> key, T value) {
        var path = key.getPath();
        com.electronwill.nightconfig.core.Config section = clientConfig.getConfigData().get(path.get(0));
        section.set(path.get(1), value);
        key.clearCache();
    }

    public FoliageScreen(Screen parent) {
        super(Component.literal("Foliage Reborn"));
        this.parent = parent;
    }

    private static Component label(String name) {
        return Component.translatable("foliagereborn.config." + name);
    }

    private void toggle(int x, int y, int width, String name, ForgeConfigSpec.BooleanValue value) {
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
        slider(x, y, columnWidth, name, option, unit);
    }

    private void slider(int x, int y, int span, String name, Slider option, ConfigUnit unit) {
        boolean inherited = option == BOP_SIZE && switches.get(BOP_GLOBAL);
        int initial = numbers.computeIfAbsent(inherited ? LEAF_SIZE : option, Slider::get);
        var control = new ForgeSlider(x, y, span, 20, Component.empty(), Component.empty(),
                option.min(), option.max(), initial, option.step(), 0, true) {
            @Override protected void updateMessage() {
                setMessage(label(name).copy().append("  ").append(unit.format(getValueInt())));
            }

            @Override protected void applyValue() {
                if (!inherited) numbers.put(option, getValueInt());
            }
        };
        control.active = !inherited;
        control.setTooltip(Tooltip.create(label(inherited ? "bopGlobal.tip" : name + ".tip")));
        addRenderableWidget(control);
    }

    private void pageButton(Page target, String name, int x, int y, int width) {
        var button = Button.builder(label(name), b -> {
            page = target;
            rebuildWidgets();
        }).bounds(x, y, width, 20).build();
        button.active = target != page;
        if (target == Page.BOP_LEAVES) button.setTooltip(Tooltip.create(label(name + ".tip")));
        addRenderableWidget(button);
    }

    private void bopNavigation(int x, int y, int step) {
        int target = bopPage + step;
        var button = Button.builder(label(step < 0 ? "bop.previous" : "bop.next"), b -> {
            bopPage = target;
            rebuildWidgets();
        }).bounds(x, y, 70, 20).build();
        button.active = target >= 0 && target < bopPages;
        addRenderableWidget(button);
    }

    @Override
    protected void init() {
        menuWidth = Math.min(404, width - 16);
        columnWidth = (menuWidth - 8) / 2;
        int left = (width - menuWidth) / 2, right = width - left - columnWidth;
        var trees = FoliageConfig.availableBop;
        var mods = integrations();
        showCompatibility = !mods.isEmpty();
        int bottomOffset = showCompatibility ? 168 : 132;
        top = Math.max(50, (height - bottomOffset - 20 + 48) / 2);
        int y = top;
        int buttonWidth = (menuWidth - 12) / 3;
        if (!showCompatibility && page == Page.BOP_LEAVES) page = Page.LEAVES;
        for (int i = 0; i < FOLIAGE_PAGES.length; i++) {
            var tab = FOLIAGE_PAGES[i];
            pageButton(tab, tab.name().toLowerCase(java.util.Locale.ROOT) + "Page",
                    left + i * (buttonWidth + 6), y - 34, buttonWidth);
        }
        if (page == Page.BOP_LEAVES) {
            int masterWidth = menuWidth - 152;
            toggle(width / 2 - masterWidth / 2, y, masterWidth, "bop", BOP);
            // Filter in enum order before paging so absent IDs never leave empty slots.
            var visible = BOP_LEAVES.keySet().stream().filter(trees::contains).toList();
            bopPages = (visible.size() + BOP_PER_PAGE - 1) / BOP_PER_PAGE;
            bopPage = Math.min(bopPage, bopPages - 1);
            if (bopPages > 1) {
                bopNavigation(left, y, -1);
                bopNavigation(left + menuWidth - 70, y, 1);
            }
            toggle(left, y + 22, columnWidth, "bopGlobal", BOP_GLOBAL);
            slider(right, y + 22, "leafSize", BOP_SIZE, PERCENT);
            int start = bopPage * BOP_PER_PAGE;
            int count = Math.min(BOP_PER_PAGE, visible.size() - start);
            for (int i = 0; i < count; i++) {
                var tree = visible.get(start + i);
                int x = i % 2 == 1 ? right : i + 1 == count ? width / 2 - columnWidth / 2 : left;
                toggle(x, y + 44 + 22 * (i / 2), columnWidth, "leaf.bop." + tree.key, BOP_LEAVES.get(tree));
            }
        } else if (page == Page.LEAVES) {
            int i = 0;
            for (var option : LEAVES.entrySet()) {
                String key = option.getKey().name().toLowerCase(java.util.Locale.ROOT);
                toggle(i % 2 == 0 ? left : right, y + 22 * (i / 2), columnWidth, "leaf." + key, option.getValue());
                i++;
            }
        } else if (page == Page.CANOPY) {
            slider(left, y, "density", DENSITY, PERCENT);
            slider(right, y, "clustering", CLUSTER, PERCENT);
            slider(left, y + 22, "size", SIZE, PERCENT);
            slider(right, y + 22, "rotation", YAW, DEGREES);
            slider(left, y + 44, "tilt", TILT, DEGREES);
            slider(right, y + 44, "cherryBranches", BRANCHES, PERCENT);
            slider(left, y + 66, menuWidth, "branchChance", BRANCH_CHANCE, PERCENT);
            slider(left, y + 88, menuWidth, "leafSize", LEAF_SIZE, PERCENT);
        } else {
            toggle(left, y, columnWidth, "players", PLAYERS);
            toggle(right, y, columnWidth, "mobs", MOBS);
            slider(left, y + 21, "bend", BEND, PERCENT);
            slider(right, y + 21, "reach", REACH, HUNDREDTHS_OF_A_BLOCK);
            slider(left, y + 42, "recovery", RECOVERY, TICKS);
            slider(right, y + 42, "range", RANGE, BLOCKS);
            toggle(left, y + 63, columnWidth, "wind", WIND);
            toggle(right, y + 63, columnWidth, "weather", WEATHER);
            slider(left, y + 84, "power", POWER, PERCENT);
            slider(right, y + 84, "distance", DISTANCE, BLOCKS);
            toggle(width / 2 - columnWidth / 2, y + 105, columnWidth, "rain", RAIN);
        }
        if (showCompatibility) {
            var row = new CompatibilityRow(menuWidth, mods.size());
            for (int i = 0; i < mods.size(); i++) {
                var mod = mods.get(i);
                pageButton(mod.page(), mod.label(), left + row.start(i), y + 143, row.span(i));
            }
        }
        int bottom = y + bottomOffset;
        addRenderableWidget(Button.builder(label("reset"), b -> {
            for (var option : new Slider[]{BEND, REACH, RECOVERY, RANGE, POWER, DISTANCE, DENSITY,
                    CLUSTER, SIZE, YAW, TILT, BRANCHES, BRANCH_CHANCE, LEAF_SIZE}) numbers.put(option, option.value().getDefault());
            for (var option : new ForgeConfigSpec.BooleanValue[]{PLAYERS, MOBS, WIND, WEATHER, RAIN})
                switches.put(option, option.getDefault());
            LEAVES.values().forEach(option -> switches.put(option, option.getDefault()));
            if (BOP != null) {
                switches.put(BOP, BOP.getDefault());
                switches.put(BOP_GLOBAL, BOP_GLOBAL.getDefault());
                numbers.put(BOP_SIZE, BOP_SIZE.value().getDefault());
            }
            BOP_LEAVES.values().forEach(option -> switches.put(option, option.getDefault()));
            rebuildWidgets();
        }).bounds(left, bottom, buttonWidth, 20).build());
        addRenderableWidget(Button.builder(CommonComponents.GUI_CANCEL, b -> onClose())
                .bounds(left + buttonWidth + 6, bottom, buttonWidth, 20).build());
        addRenderableWidget(Button.builder(CommonComponents.GUI_DONE, b -> {
            switches.forEach(FoliageScreen::stage);
            numbers.forEach((key, value) -> stage(key.value(), value));
            SPEC.save();
            reloadDelay = 0;
            ClientModels.updateShape();
            onClose();
        }).bounds(left + 2 * (buttonWidth + 6), bottom, buttonWidth, 20).build());
    }

    @Override
    public void onClose() {
        minecraft.setScreen(parent);
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partial) {
        ClientPlatform.background(this, graphics, mouseX, mouseY, partial);
        super.render(graphics, mouseX, mouseY, partial);
        int y = top;
        String warning = WindShader.warning();
        graphics.drawCenteredString(font, warning == null ? title : label(warning),
                width / 2, y - 47, warning == null ? 0xffffff : 0xffbb66);
        var heading = label(switch (page) {
            case MOTION -> "touch";
            case CANOPY -> "canopy";
            case LEAVES -> "leaves";
            case BOP_LEAVES -> "bopTitle";
        });
        if (page == Page.BOP_LEAVES && bopPages > 1)
            heading = heading.copy().append("  " + (bopPage + 1) + " / " + bopPages);
        graphics.drawCenteredString(font, heading, width / 2, y - 12, 0xb0e28d);
        if (page == Page.BOP_LEAVES) {
            if (switches.get(BOP_GLOBAL)) {
                graphics.drawCenteredString(font, label("bop.hint"), width / 2, y + 116, 0xbbbbbb);
            } else {
                int percent = numbers.get(BOP_SIZE);
                graphics.drawCenteredString(font, label(LeafSize.hint(percent)), width / 2, y + 116, LeafSize.color(percent));
            }
        }
        if (page == Page.LEAVES) {
            graphics.drawCenteredString(font, label("leaves.hint"), width / 2, y + 116, 0xbbbbbb);
        }
        if (page == Page.CANOPY) {
            int percent = numbers.get(LEAF_SIZE);
            graphics.drawCenteredString(font, label(LeafSize.hint(percent)), width / 2, y + 114, LeafSize.color(percent));
        }
        if (showCompatibility) {
            graphics.drawCenteredString(font, label("compatibility"), width / 2, y + 130, 0xffb0e28d);
        }
    }
}
