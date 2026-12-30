package com.example.cardflow;

import android.content.Context;
import android.content.res.Configuration;
import android.graphics.Color;
import android.util.TypedValue;
import android.view.ContextThemeWrapper;

import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;

import org.junit.Test;
import org.junit.runner.RunWith;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertTrue;

@RunWith(AndroidJUnit4.class)
public class TraditionalColorThemeInstrumentedTest {

    @Test
    public void lightModeKeepsTraditionalPaletteAndNightModeUsesMaterialDefaults() {
        Context base = InstrumentationRegistry.getInstrumentation().getTargetContext();

        Context lightContext = createThemedContext(base, Configuration.UI_MODE_NIGHT_NO);
        assertEquals(Configuration.UI_MODE_NIGHT_NO, nightModeOf(lightContext));
        assertLightTheme(lightContext);

        Context nightContext = createThemedContext(base, Configuration.UI_MODE_NIGHT_YES);
        assertEquals(Configuration.UI_MODE_NIGHT_YES, nightModeOf(nightContext));
        assertDarkTheme(nightContext);
    }

    private static Context createThemedContext(Context base, int nightMode) {
        Configuration configuration = new Configuration(base.getResources().getConfiguration());
        configuration.uiMode =
                (configuration.uiMode & ~Configuration.UI_MODE_NIGHT_MASK) | nightMode;
        Context configured = base.createConfigurationContext(configuration);
        return new ContextThemeWrapper(configured, R.style.Theme_CardFlow);
    }

    private static int nightModeOf(Context context) {
        return context.getResources().getConfiguration().uiMode & Configuration.UI_MODE_NIGHT_MASK;
    }

    private static void assertLightTheme(Context context) {
        assertTrue("light config isLightTheme must be true", isLightTheme(context));
        assertEquals(
                "light colorPrimary",
                Color.rgb(0x27, 0x75, 0xB6),
                resolveColor(context, androidx.appcompat.R.attr.colorPrimary));
        assertEquals(
                "light colorSecondary",
                Color.rgb(0x24, 0x80, 0x67),
                resolveColor(context, com.google.android.material.R.attr.colorSecondary));
        assertEquals(
                "light colorTertiary",
                Color.rgb(0xFE, 0xBA, 0x07),
                resolveColor(context, com.google.android.material.R.attr.colorTertiary));
        assertEquals(
                "light colorError",
                Color.rgb(0x63, 0x07, 0x1C),
                resolveColor(context, androidx.appcompat.R.attr.colorError));
        assertEquals(
                "light android:colorBackground",
                Color.rgb(0xEE, 0xF7, 0xF2),
                resolveColor(context, android.R.attr.colorBackground));
        assertContrasts(context, "light");
    }

    private static void assertDarkTheme(Context context) {
        assertFalse("night config isLightTheme must be false", isLightTheme(context));
        assertEquals(
                "night colorPrimary",
                Color.rgb(0xD0, 0xBC, 0xFF),
                resolveColor(context, androidx.appcompat.R.attr.colorPrimary));
        assertEquals(
                "night colorSecondary",
                Color.rgb(0xCC, 0xC2, 0xDC),
                resolveColor(context, com.google.android.material.R.attr.colorSecondary));
        assertEquals(
                "night colorTertiary",
                Color.rgb(0xEF, 0xB8, 0xC8),
                resolveColor(context, com.google.android.material.R.attr.colorTertiary));
        assertEquals(
                "night colorError",
                Color.rgb(0xF2, 0xB8, 0xB5),
                resolveColor(context, androidx.appcompat.R.attr.colorError));
        assertEquals(
                "night android:colorBackground",
                Color.rgb(0x14, 0x12, 0x18),
                resolveColor(context, android.R.attr.colorBackground));
        assertNotEquals(
                "night colorPrimary must not reuse cf_primary",
                Color.rgb(0x27, 0x75, 0xB6),
                resolveColor(context, androidx.appcompat.R.attr.colorPrimary));
        assertNotEquals(
                "night background must not reuse cf_background",
                Color.rgb(0xEE, 0xF7, 0xF2),
                resolveColor(context, android.R.attr.colorBackground));
        assertContrasts(context, "night");
    }

    private static boolean isLightTheme(Context context) {
        TypedValue value = new TypedValue();
        assertTrue(
                "isLightTheme must resolve",
                context.getTheme().resolveAttribute(
                        androidx.appcompat.R.attr.isLightTheme, value, true));
        return value.data != 0;
    }

    private static void assertContrasts(Context context, String label) {
        assertContrast(
                context,
                label + " primary content",
                androidx.appcompat.R.attr.colorPrimary,
                com.google.android.material.R.attr.colorOnPrimary);
        assertContrast(
                context,
                label + " secondary content",
                com.google.android.material.R.attr.colorSecondary,
                com.google.android.material.R.attr.colorOnSecondary);
        assertContrast(
                context,
                label + " secondary container content",
                com.google.android.material.R.attr.colorSecondaryContainer,
                com.google.android.material.R.attr.colorOnSecondaryContainer);
        assertContrast(
                context,
                label + " tertiary content",
                com.google.android.material.R.attr.colorTertiary,
                com.google.android.material.R.attr.colorOnTertiary);
        assertContrast(
                context,
                label + " error content",
                androidx.appcompat.R.attr.colorError,
                com.google.android.material.R.attr.colorOnError);
        assertContrast(
                context,
                label + " background content",
                android.R.attr.colorBackground,
                com.google.android.material.R.attr.colorOnBackground);
        assertContrast(
                context,
                label + " surface content",
                com.google.android.material.R.attr.colorSurface,
                com.google.android.material.R.attr.colorOnSurface);
        assertContrast(
                context,
                label + " surface variant content",
                com.google.android.material.R.attr.colorSurfaceVariant,
                com.google.android.material.R.attr.colorOnSurfaceVariant);
    }

    private static int resolveColor(Context context, int attribute) {
        TypedValue value = new TypedValue();
        assertTrue(
                "Theme attribute did not resolve: " + attribute,
                context.getTheme().resolveAttribute(attribute, value, true));
        assertTrue(
                "Theme attribute is not a color: " + attribute,
                value.type >= TypedValue.TYPE_FIRST_COLOR_INT
                        && value.type <= TypedValue.TYPE_LAST_COLOR_INT);
        return value.data;
    }

    private static void assertContrast(
            Context context, String label, int foregroundAttribute, int backgroundAttribute) {
        double ratio = contrastRatio(
                resolveColor(context, foregroundAttribute),
                resolveColor(context, backgroundAttribute));
        assertTrue(
                label + " contrast must be at least 4.5:1 but was " + ratio,
                ratio >= 4.5d);
    }

    private static double contrastRatio(int first, int second) {
        double firstLuminance = relativeLuminance(first);
        double secondLuminance = relativeLuminance(second);
        double lighter = Math.max(firstLuminance, secondLuminance);
        double darker = Math.min(firstLuminance, secondLuminance);
        return (lighter + 0.05d) / (darker + 0.05d);
    }

    private static double relativeLuminance(int color) {
        return 0.2126d * linearize(Color.red(color) / 255.0d)
                + 0.7152d * linearize(Color.green(color) / 255.0d)
                + 0.0722d * linearize(Color.blue(color) / 255.0d);
    }

    private static double linearize(double component) {
        return component <= 0.04045d
                ? component / 12.92d
                : Math.pow((component + 0.055d) / 1.055d, 2.4d);
    }
}
