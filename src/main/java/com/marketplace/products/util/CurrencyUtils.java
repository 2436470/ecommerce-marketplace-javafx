package com.marketplace.products.util;

import java.math.BigDecimal;
import java.text.NumberFormat;
import java.util.Locale;

public final class CurrencyUtils {
    private static final NumberFormat GBP = NumberFormat.getCurrencyInstance(Locale.UK);

    private CurrencyUtils() { }

    public static String format(BigDecimal value) {
        if (value == null) return "£0.00";
        return GBP.format(value);
    }
}
