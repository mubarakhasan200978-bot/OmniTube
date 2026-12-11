package com.newtube.mobile.ui.common;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.drawable.Animatable;
import android.os.Bundle;
import android.provider.Settings;
import android.view.ViewGroup;
import android.widget.ImageView;

import androidx.core.content.ContextCompat;

import com.liskovsoft.smartyoutubetv2.tv.R;

/**
 * OmniTube launch animation (one of the avd_splash_* drawables, picked in Settings >
 * Customize theme > Launch animation), played over Home's first frame once per process. Not the
 * system splash's animated icon: vivo's launcher shows its own starting window and never plays it
 * (YouTube animates in-app the same way).
 */
public final class LaunchSplash {
    public static final int OFF = 0;
    public static final int GLASS_TILE = 1;
    public static final int GLASS_SHADOW = 2;
    public static final int TRACE = 3;
    public static final int PILL = 4;
    public static final int RIPPLE = 5;
    private static final String PREFS = "launch_splash";
    private static final String STYLE = "style";
    private static final long OMNITUBE_PLAY_MS = 450;
    private static final long ALTERNATE_PLAY_MS = 480;
    private static final long FADE_MS = 180;
    private static boolean sPlayed;
    private static boolean sLauncherEligible;

    private LaunchSplash() {
    }

    public static int style(Context context) {
        return prefs(context).getInt(STYLE, GLASS_TILE);
    }

    public static void setStyle(Context context, int style) {
        prefs(context).edit().putInt(STYLE, style).apply();
    }

    public static void setLauncherEligible(Intent intent, Bundle savedInstanceState) {
        sLauncherEligible = savedInstanceState == null && intent != null
                && Intent.ACTION_MAIN.equals(intent.getAction())
                && intent.hasCategory(Intent.CATEGORY_LAUNCHER)
                && intent.getData() == null && intent.getExtras() == null;
    }

    private static SharedPreferences prefs(Context context) {
        return context.getApplicationContext().getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }

    private static int drawable(int style) {
        if (style == GLASS_TILE) return R.drawable.avd_omnitube_splash;
        switch (style) {
            case GLASS_SHADOW: return R.drawable.avd_splash_shadow;
            case TRACE: return R.drawable.avd_splash_trace;
            case PILL: return R.drawable.avd_splash_pill;
            case RIPPLE: return R.drawable.avd_splash_ripple;
            default: return R.drawable.avd_splash_glass;
        }
    }

    public static void play(Activity activity, Bundle savedInstanceState) {
        boolean eligible = sLauncherEligible;
        sLauncherEligible = false;
        if (sPlayed || !eligible || savedInstanceState != null
                || activity.isInPictureInPictureMode()
                || Settings.Global.getFloat(activity.getContentResolver(),
                        Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f) {
            return;
        }
        sPlayed = true;
        int style = style(activity);
        if (style == OFF) {
            return;
        }
        if (style == GLASS_TILE) {
            ViewGroup content = activity.findViewById(android.R.id.content);
            OmniSplashOverlay overlay = new OmniSplashOverlay(activity);
            content.addView(overlay, new ViewGroup.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
            overlay.start();
            return;
        }
        ImageView splash = new ImageView(activity);
        splash.setBackgroundColor(ContextCompat.getColor(activity, R.color.mobile_color_background));
        splash.setScaleType(ImageView.ScaleType.FIT_CENTER);
        splash.setImageResource(drawable(style));
        splash.setClickable(true); // nothing under it takes a tap before it is gone
        ((ViewGroup) activity.getWindow().getDecorView()).addView(splash,
                new ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        ((Animatable) splash.getDrawable()).start();
        long playMs = style == GLASS_TILE ? OMNITUBE_PLAY_MS : ALTERNATE_PLAY_MS;
        splash.animate().alpha(0f).setStartDelay(playMs).setDuration(FADE_MS).setInterpolator(Motion.STANDARD)
                .withEndAction(() -> ((ViewGroup) splash.getParent()).removeView(splash));
    }
}
