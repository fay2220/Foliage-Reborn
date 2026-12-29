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

@Mod.EventBusSubscriber(modid = FoliageReborn.ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class FoliageScreen extends Screen {
    static final KeyMapping OPEN = new KeyMapping("key.foliagereborn.settings", -1, "key.categories.misc");

    @SubscribeEvent
    public static void registerKeys(RegisterKeyMappingsEvent event) {
        event.register(OPEN);
    }

    private final Screen parent;
    private enum Page { MOTION, CANOPY, LEAVES, BOP_LEAVES }
    private Page page = Page.MOTION;
    private static final int BOP_PER_PAGE = 7;
    private int bopPage, bopPages;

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
        if (event.getConfig().getSpec() == SPEC) clientConfig = event.getConfig();
    }

    // Forge 47 autosaves every root ConfigValue.set(). Stage changes on the
    // nested tables so the file watcher only sees one complete write.
    private <T> void stage(ForgeConfigSpec.ConfigValue<T> key, T value) {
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

    private void toggle(int x, int y, String name, ForgeConfigSpec.BooleanValue value) {
        boolean initial = switches.computeIfAbsent(value, k -> k.get());
        var button = CycleButton.onOffBuilder(initial).create(x, y, 150, 20, label(name),
                (control, enabled) -> switches.put(value, enabled));
        button.setTooltip(Tooltip.create(label(name.startsWith("leaf.") ? "leaves.tip" : name + ".tip")));
        addRenderableWidget(button);
    }

    private void slider(int x, int y, String name, Slider option, String unit) {
        int initial = numbers.computeIfAbsent(option, Slider::get);
        var control = new ForgeSlider(x, y, 150, 20, label(name).copy().append("  "), Component.literal(unit),
                option.min(), option.max(), initial, option.step(), 0, true) {
            @Override protected void applyValue() {
                numbers.put(option, getValueInt());
            }
        };
        control.setTooltip(Tooltip.create(label(name + ".tip")));
        addRenderableWidget(control);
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
        int left = width / 2 - 154, right = width / 2 + 4, y = height / 2 - 74;
        var trees = FoliageConfig.availableBop;
        if (trees.isEmpty() && page == Page.BOP_LEAVES) page = Page.LEAVES;
        if (page == Page.BOP_LEAVES) {
            toggle(width / 2 - 75, y, "bop", BOP);
            // Filter in enum order before paging so absent IDs never leave empty slots.
            var visible = BOP_LEAVES.keySet().stream().filter(trees::contains).toList();
            bopPages = (visible.size() + BOP_PER_PAGE - 1) / BOP_PER_PAGE;
            bopPage = Math.min(bopPage, bopPages - 1);
            if (bopPages > 1) {
                bopNavigation(left, y, -1);
                bopNavigation(right + 80, y, 1);
            }
            int start = bopPage * BOP_PER_PAGE;
            int count = Math.min(BOP_PER_PAGE, visible.size() - start);
            for (int i = 0; i < count; i++) {
                var tree = visible.get(start + i);
                int x = i % 2 == 1 ? right : i + 1 == count ? width / 2 - 75 : left;
                toggle(x, y + 28 + 24 * (i / 2), "leaf.bop." + tree.key, BOP_LEAVES.get(tree));
            }
        } else if (page == Page.LEAVES) {
            int i = 0;
            for (var option : LEAVES.entrySet()) {
                String key = option.getKey().name().toLowerCase(java.util.Locale.ROOT);
                toggle(i % 2 == 0 ? left : right, y + 24 * (i / 2), "leaf." + key, option.getValue());
                i++;
            }
        } else if (page == Page.CANOPY) {
            slider(left, y + 0, "density", DENSITY, "%");
            slider(right, y + 0, "clustering", CLUSTER, "%");
            slider(left, y + 24, "size", SIZE, "%");
            slider(right, y + 24, "rotation", YAW, "°");
            slider(left, y + 48, "tilt", TILT, "°");
            slider(right, y + 48, "cherryBranches", BRANCHES, "%");
            toggle(left, y + 72, "smallCards", SMALL_CARDS);
            slider(right, y + 72, "branchChance", BRANCH_CHANCE, "%");
        } else {
            toggle(left, y, "players", PLAYERS);
            toggle(right, y, "mobs", MOBS);
            slider(left, y + 24, "bend", BEND, "%");
            slider(right, y + 24, "reach", REACH, "%");
            slider(left, y + 48, "recovery", RECOVERY, " t");
            slider(right, y + 48, "range", RANGE, "");
            toggle(left, y + 72, "wind", WIND);
            toggle(right, y + 72, "weather", WEATHER);
            slider(left, y + 96, "power", POWER, "%");
            slider(right, y + 96, "distance", DISTANCE, "");
            toggle(width / 2 - 75, y + 120, "rain", RAIN);
        }
        for (var tab : Page.values()) {
            if (tab == Page.BOP_LEAVES && trees.isEmpty()) continue;
            String name = tab == Page.BOP_LEAVES ? "bopPage" : tab.name().toLowerCase(java.util.Locale.ROOT) + "Page";
            var button = Button.builder(label(name), b -> {
                page = tab;
                rebuildWidgets();
            }).bounds(left + tab.ordinal() * (trees.isEmpty() ? 105 : 78), y + 146, trees.isEmpty() ? 98 : 74, 20).build();
            button.active = tab != page;
            addRenderableWidget(button);
        }
        int bottom = y + 170;
        addRenderableWidget(Button.builder(label("reset"), b -> {
            for (var option : new Slider[]{BEND, REACH, RECOVERY, RANGE, POWER, DISTANCE, DENSITY,
                    CLUSTER, SIZE, YAW, TILT, BRANCHES, BRANCH_CHANCE}) numbers.put(option, option.value().getDefault());
            for (var option : new ForgeConfigSpec.BooleanValue[]{PLAYERS, MOBS, WIND, WEATHER, RAIN, SMALL_CARDS})
                switches.put(option, option.getDefault());
            LEAVES.values().forEach(option -> switches.put(option, option.getDefault()));
            if (BOP != null) switches.put(BOP, BOP.getDefault());
            BOP_LEAVES.values().forEach(option -> switches.put(option, option.getDefault()));
            rebuildWidgets();
        }).bounds(left, bottom, 98, 20).build());
        addRenderableWidget(Button.builder(CommonComponents.GUI_CANCEL, b -> onClose())
                .bounds(width / 2 - 49, bottom, 98, 20).build());
        addRenderableWidget(Button.builder(CommonComponents.GUI_DONE, b -> {
            switches.forEach(this::stage);
            numbers.forEach((key, value) -> stage(key.value(), value));
            SPEC.save();
            reloadDelay = 0;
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
        var heading = label(switch (page) {
            case MOTION -> "touch";
            case CANOPY -> "canopy";
            case LEAVES -> "leaves";
            case BOP_LEAVES -> "bopTitle";
        });
        if (page == Page.BOP_LEAVES && bopPages > 1)
            heading = heading.copy().append("  " + (bopPage + 1) + " / " + bopPages);
        graphics.drawCenteredString(font, heading, width / 2, y - 14, 0xb0e28d);
        if (page == Page.BOP_LEAVES) {
            graphics.drawCenteredString(font, label("bop.hint"), width / 2, y + 125, 0xbbbbbb);
        }
        if (page == Page.LEAVES) {
            graphics.drawCenteredString(font, label("leaves.hint"), width / 2, y + 125, 0xbbbbbb);
        }
        if (page == Page.CANOPY) {
            graphics.drawCenteredString(font, label("rebuild"), width / 2, y + 99, 0xbbbbbb);
            graphics.drawCenteredString(font, label("pack"), width / 2, y + 116, 0xbbbbbb);
        }
    }
}
