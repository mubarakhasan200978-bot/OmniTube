package com.newtube.mobile.ui.common;

import android.app.Activity;
import android.app.ActivityManager;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import android.widget.ImageView;

import androidx.annotation.DrawableRes;

import com.liskovsoft.smartyoutubetv2.tv.R;

/**
 * OmniTube app icon selection. Each icon is an
 * {@code activity-alias} of SplashActivity (stmobile AndroidManifest, com.newtube.mobile.icon.*) and
 * exactly one is enabled. The in-app marks (Home's brand pill, the update sheet) follow the pick too;
 * the launch animation is the same for every icon (LaunchSplash). Only icons built into the APK can
 * be a launcher icon, so there is no upload-your-own (tried: it could only ever be a shortcut beside the real icon).
 *
 * <p>Disabling an alias makes Android close the task it started, and the system then refuses to
 * reopen the app from the background. So a pick is remembered here and applied either by the
 * Restart the pick offers ({@link #restart}: the app reopens through the new alias first, then the
 * old one is disabled) or once the app leaves the screen ({@link #applyPending}, from
 * onTrimMemory(UI_HIDDEN)).
 */
public final class AppIcon {
    /**
     * Stable product identities used by the picker and launcher aliases.
     */
    public static final String DEFAULT = "OmniTube";
    public static final String OMNI_PULSE = "OmniPulse";
    public static final String CRIMSON_PRO = "CrimsonPro";
    public static final String LIQUID_FROST = "LiquidFrost";
    public static final String CYBER_SYNTH = "CyberSynth";
    public static final String SOLAR_FLARE = "SolarFlare";
    public static final String EMERALD_MATRIX = "EmeraldMatrix";
    public static final String TITANIUM_CHROME = "TitaniumChrome";
    public static final String MIDNIGHT_VOID = "MidnightVoid";
    public static final String ARCTIC_ICE = "ArcticIce";
    public static final String ROYAL_GOLD = "RoyalGold";
    public static final String RETRO_ARCADE = "RetroArcade";
    public static final String NEBULA_AURA = "NebulaAura";
    private static final String[] ICONS = {DEFAULT, OMNI_PULSE, CRIMSON_PRO, LIQUID_FROST, CYBER_SYNTH,
            SOLAR_FLARE, EMERALD_MATRIX, TITANIUM_CHROME, MIDNIGHT_VOID, ARCTIC_ICE, ROYAL_GOLD,
            RETRO_ARCADE, NEBULA_AURA};
    private static final String[] LEGACY_ICONS = {"Default", "Classic", "Fantasy", "GlassHeart", "Ruby",
            "Play", "PlayDark", "Blaze", "RedCrt", "Chrome", "PixelPlay", "StarryNight", "ViceCity"};
    // Per icon, in ICONS' order: launcher icon.
    private static final int[] LAUNCHERS = {
            R.drawable.ic_omnitube_logo, R.drawable.icon_omni_pulse, R.drawable.icon_crimson_pro,
            R.drawable.icon_liquid_frost, R.drawable.icon_cyber_synth, R.drawable.icon_solar_flare,
            R.drawable.icon_emerald_matrix, R.drawable.icon_titanium_chrome, R.drawable.icon_midnight_void,
            R.drawable.icon_arctic_ice, R.drawable.icon_royal_gold, R.drawable.icon_retro_arcade,
            R.drawable.icon_nebula_aura};
    private static final int[] MARKS = {
            R.drawable.ic_omnitube_logo, R.drawable.icon_omni_pulse, R.drawable.icon_crimson_pro,
            R.drawable.icon_liquid_frost, R.drawable.icon_cyber_synth, R.drawable.icon_solar_flare,
            R.drawable.icon_emerald_matrix, R.drawable.icon_titanium_chrome, R.drawable.icon_midnight_void,
            R.drawable.icon_arctic_ice, R.drawable.icon_royal_gold, R.drawable.icon_retro_arcade,
            R.drawable.icon_nebula_aura};
    /** Optional launcher background treatments, retained for the first eight icon themes. */
    public static final String[] BACKGROUNDS = {"", "White", "Red", "Glass"};
    private static final int PLAIN = 8;
    private static final String[] ALIASES = new String[ICONS.length + PLAIN * (BACKGROUNDS.length - 1)];
    static {
        int n = 0;
        for (String icon : ICONS) {
            ALIASES[n++] = icon;
        }
        for (int i = 0; i < PLAIN; i++) {
            for (int b = 1; b < BACKGROUNDS.length; b++) {
                ALIASES[n++] = ICONS[i] + BACKGROUNDS[b];
            }
        }
    }
    private static final String PREFIX = "com.newtube.mobile.icon.";
    private static final String PREFS = "meetube_app_icon";
    private static final String KEY_PENDING = "pending";
    private static final String KEY_BACKGROUND = "background";
    /** Long enough for the relaunch to replace the old task's root before its alias goes. */
    private static final long DISABLE_DELAY_MS = 1_000;

    private AppIcon() {
    }

    /** The icon Settings shows: a pick waiting to be applied, else the enabled alias. */
    public static String current(Context context) {
        return base(currentAlias(context));
    }

    private static String currentAlias(Context context) {
        String pending = prefs(context).getString(KEY_PENDING, null);
        if (pending == null) {
            return enabled(context);
        }
        String normalized = normalizeAlias(pending);
        if (!pending.equals(normalized)) {
            prefs(context).edit().putString(KEY_PENDING, normalized).apply();
        }
        return normalized;
    }

    /** The picked icon background, one of {@link #BACKGROUNDS}. */
    public static String background(Context context) {
        String background = prefs(context).getString(KEY_BACKGROUND, "");
        return java.util.Arrays.asList(BACKGROUNDS).contains(background) ? background : "";
    }

    public static void setBackground(Context context, String background) {
        prefs(context).edit().putString(KEY_BACKGROUND, background).apply();
        setAlias(context, alias(current(context), background));
    }

    /** Whether the selected theme supports alternate launcher backgrounds. */
    public static boolean hasBackground(Context context) {
        return index(current(context)) < PLAIN;
    }

    /** The selected icon artwork for previews and task descriptions. */
    @DrawableRes
    public static int launcherIcon(Context context) {
        String alias = currentAlias(context);
        return launcherIcon(base(alias));
    }

    @DrawableRes
    public static int launcherIcon(String icon) {
        return LAUNCHERS[index(icon)];
    }

    /** The brand mark without the launcher background, for widgets and in-app brand pills. */
    @DrawableRes
    public static int mark(Context context) {
        return MARKS[index(current(context))];
    }

    /**
     * The monochrome OmniTube mark used as a notification's small icon.
     */
    public static androidx.core.graphics.drawable.IconCompat notificationIcon(Context context) {
        return androidx.core.graphics.drawable.IconCompat.createWithResource(context, R.drawable.ic_notification);
    }

    /** Puts the picked icon in {@code view}: its mark ({@code mark}, the brand pill) or the launcher icon. */
    public static void show(ImageView view, boolean mark) {
        int i = index(current(view.getContext()));
        view.setImageResource(mark ? MARKS[i] : launcherIcon(view.getContext()));
    }

    public static void set(Context context, String icon) {
        setAlias(context, alias(normalizeIcon(icon), background(context)));
    }

    private static void setAlias(Context context, String icon) {
        if (icon.equals(currentAlias(context))) {
            return;
        }
        String pending = icon.equals(enabled(context)) ? null : icon;
        prefs(context).edit().putString(KEY_PENDING, pending).apply();
        if (context instanceof Activity) {
            syncTask((Activity) context);
        }
        if (pending != null && context instanceof Activity) {
            MobileSnackbar.show(context, context.getString(R.string.mobile_app_icon_pending),
                    context.getString(R.string.mobile_settings_restart), () -> restart((Activity) context));
        }
    }

    /**
     * Reopens the app through the picked alias and then disables the others. The relaunch must be
     * a NEW task rooted at the new alias: a task cleared and reused (CLEAR_TASK) keeps the old
     * alias as its origin, and the disable then closes it ("disabled-package").
     */
    public static void restart(Activity context) {
        String icon = prefs(context).getString(KEY_PENDING, null);
        if (icon == null) {
            return;
        }
        prefs(context).edit().remove(KEY_PENDING).apply();
        PackageManager pm = context.getPackageManager();
        pm.setComponentEnabledSetting(component(context, icon),
                PackageManager.COMPONENT_ENABLED_STATE_ENABLED, PackageManager.DONT_KILL_APP);
        context.startActivity(new Intent(Intent.ACTION_MAIN)
                .addCategory(Intent.CATEGORY_LAUNCHER)
                .setComponent(component(context, icon))
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_MULTIPLE_TASK));
        context.finishAndRemoveTask();
        Context app = context.getApplicationContext();
        new Handler(Looper.getMainLooper()).postDelayed(() -> disableOthers(app, icon), DISABLE_DELAY_MS);
    }

    /** Enables the picked alias first, then disables the other, so a launcher entry always exists. */
    public static void applyPending(Context context) {
        String icon = prefs(context).getString(KEY_PENDING, null);
        if (icon == null) {
            return;
        }
        prefs(context).edit().remove(KEY_PENDING).apply();
        context.getPackageManager().setComponentEnabledSetting(component(context, icon),
                PackageManager.COMPONENT_ENABLED_STATE_ENABLED, PackageManager.DONT_KILL_APP);
        disableOthers(context, icon);
    }

    private static void disableOthers(Context context, String icon) {
        PackageManager pm = context.getPackageManager();
        for (String other : ALIASES) {
            if (!other.equals(icon)) {
                pm.setComponentEnabledSetting(component(context, other),
                        PackageManager.COMPONENT_ENABLED_STATE_DISABLED, PackageManager.DONT_KILL_APP);
            }
        }
    }

    /**
     * Recents and the task switcher show the picked icon. Without this they take the manifest's
     * application icon - the default one - for every task not started from the launcher alias.
     */
    @SuppressWarnings("deprecation")
    public static void syncTask(Activity activity) {
        if (Build.VERSION.SDK_INT >= 28) {
            activity.setTaskDescription(new ActivityManager.TaskDescription(null, launcherIcon(activity)));
        }
    }

    /** True for one of the built-in icons (an imported settings file names one). */
    public static boolean exists(String icon) {
        return java.util.Arrays.asList(ICONS).contains(normalizeIcon(icon));
    }

    /** {@code icon}'s place in ICONS; an unknown name (a pick from a later version) is the default. */
    private static int index(String icon) {
        icon = normalizeIcon(icon);
        for (int i = 0; i < ICONS.length; i++) {
            if (ICONS[i].equals(icon)) {
                return i;
            }
        }
        return 0;
    }

    /** {@code icon}'s alias on {@code background}, when that theme supports background variants. */
    private static String alias(String icon, String background) {
        icon = normalizeIcon(icon);
        return index(icon) < PLAIN && exists(icon) ? icon + background : icon;
    }

    /** The icon an alias shows, without its background suffix. */
    private static String base(String alias) {
        alias = normalizeAlias(alias);
        for (int b = 1; b < BACKGROUNDS.length; b++) {
            String rest = alias.endsWith(BACKGROUNDS[b])
                    ? alias.substring(0, alias.length() - BACKGROUNDS[b].length()) : null;
            if (rest != null && exists(rest)) {
                return rest;
            }
        }
        return alias;
    }

    private static String normalizeIcon(String icon) {
        if (icon == null) {
            return DEFAULT;
        }
        for (int i = 0; i < LEGACY_ICONS.length; i++) {
            if (LEGACY_ICONS[i].equals(icon)) {
                return ICONS[i];
            }
        }
        return icon;
    }

    private static String normalizeAlias(String alias) {
        if (alias == null) {
            return DEFAULT;
        }
        for (int b = 1; b < BACKGROUNDS.length; b++) {
            String suffix = BACKGROUNDS[b];
            if (alias.endsWith(suffix)) {
                String base = alias.substring(0, alias.length() - suffix.length());
                String normalized = normalizeIcon(base);
                if (!normalized.equals(base)) {
                    return normalized + suffix;
                }
            }
        }
        return normalizeIcon(alias);
    }

    private static String enabled(Context context) {
        PackageManager pm = context.getPackageManager();
        for (String icon : ALIASES) {
            int state = pm.getComponentEnabledSetting(component(context, icon));
            if (state == PackageManager.COMPONENT_ENABLED_STATE_DEFAULT ? DEFAULT.equals(icon)
                    : state == PackageManager.COMPONENT_ENABLED_STATE_ENABLED) {
                return icon;
            }
        }
        return DEFAULT;
    }

    private static SharedPreferences prefs(Context context) {
        return context.getApplicationContext().getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }

    private static ComponentName component(Context context, String icon) {
        return new ComponentName(context.getPackageName(), PREFIX + icon);
    }
}
