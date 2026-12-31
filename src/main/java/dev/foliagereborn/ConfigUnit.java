package dev.foliagereborn;

import java.math.BigDecimal;
import net.minecraft.network.chat.Component;

/** Display units for the menu. The saved settings still use integers. */
enum ConfigUnit {
    PERCENT("percent", 0),
    DEGREES("degrees", 0),
    BLOCKS("blocks", 0),
    HUNDREDTHS_OF_A_BLOCK("blocks", 2),
    TICKS("seconds", 2);

    private final String key;
    private final int decimalPlaces;

    ConfigUnit(String key, int decimalPlaces) {
        this.key = key;
        this.decimalPlaces = decimalPlaces;
    }

    Component format(int value) {
        // Each game tick is 0.05 seconds at the standard tick rate.
        long displayed = this == TICKS ? value * 5L : value;
        String number = BigDecimal.valueOf(displayed, decimalPlaces).stripTrailingZeros().toPlainString();
        return Component.translatable("foliagereborn.config.unit." + key, number);
    }
}
