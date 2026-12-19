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
        button.setTooltip(Tooltip.create(label(name + ".tip")));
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

    @Override
    protected void init() {
        int left = width / 2 - 154, right = width / 2 + 4, y = height / 2 - 74;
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
        int bottom = y + 157;
        addRenderableWidget(Button.builder(label("reset"), b -> {
            switches.replaceAll((key, old) -> key.getDefault());
            numbers.replaceAll((key, old) -> key.value().getDefault());
            rebuildWidgets();
        }).bounds(left, bottom, 98, 20).build());
        addRenderableWidget(Button.builder(CommonComponents.GUI_CANCEL, b -> onClose())
                .bounds(width / 2 - 49, bottom, 98, 20).build());
        addRenderableWidget(Button.builder(CommonComponents.GUI_DONE, b -> {
            switches.forEach(this::stage);
            numbers.forEach((key, value) -> stage(key.value(), value));
            SPEC.save();
            onClose();
        }).bounds(right + 52, bottom, 98, 20).build());
    }

    @Override
    public void onClose() {
        minecraft.setScreen(parent);
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partial) {
        renderBackground(graphics);
        int y = height / 2 - 74;
        graphics.drawCenteredString(font, title, width / 2, y - 37, 0xffffff);
        graphics.drawCenteredString(font, label("touch"), width / 2, y - 14, 0xb0e28d);
        graphics.drawCenteredString(font, label("air"), width / 2, y + 74, 0xb0e28d);
        graphics.drawCenteredString(font, label("pack"), width / 2, y + 139, 0xbbbbbb);
        super.render(graphics, mouseX, mouseY, partial);
    }
}
