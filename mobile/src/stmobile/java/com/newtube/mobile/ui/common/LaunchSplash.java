package com.newtube.mobile.ui.common;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.drawable.Animatable;
import android.os.Bundle;
import android.provider.Settings;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.animation.OvershootInterpolator;
import android.widget.FrameLayout;
import android.widget.ImageView;

import androidx.core.content.ContextCompat;

import com.liskovsoft.smartyoutubetv2.tv.R;

/**
 * OmniTube launch animation, played over Home on each eligible launcher entry. The default 16:9
 * badge follows the selected app icon; alternate launch styles use their avd_splash_* drawable.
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
    private static final long SCALE_MS = 600;
    private static final long HOLD_MS = 50;
    private static final long FADE_MS = 180;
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
        if (!eligible || savedInstanceState != null
                || activity.isInPictureInPictureMode()
                || Settings.Global.getFloat(activity.getContentResolver(),
                        Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f) {
            return;
        }
        int style = style(activity);
        if (style == OFF) {
            return;
        }
        int drawable = drawable(style);
        FrameLayout overlay = new FrameLayout(activity);
        overlay.setBackgroundColor(ContextCompat.getColor(activity, R.color.mobile_color_background));
        overlay.setClickable(true);
        overlay.setFocusable(true);
        overlay.setFocusableInTouchMode(true);

        ImageView splash = new ImageView(activity);
        splash.setScaleType(ImageView.ScaleType.FIT_CENTER);
        splash.setImageResource(style == GLASS_TILE ? AppIcon.mark(activity) : drawable);
        splash.setLayerType(View.LAYER_TYPE_HARDWARE, null);
        float initialScale = style == GLASS_TILE ? 0.65f : 0.82f;
        splash.setScaleX(initialScale);
        splash.setScaleY(initialScale);
        FrameLayout.LayoutParams splashParams;
        if (style == GLASS_TILE) {
            int size = Math.round(108 * activity.getResources().getDisplayMetrics().density);
            splashParams = new FrameLayout.LayoutParams(size, size, Gravity.CENTER);
        } else {
            splashParams = new FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT);
        }
        overlay.addView(splash, splashParams);

        ViewGroup content = activity.findViewById(android.R.id.content);
        content.addView(overlay, new ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        if (splash.getDrawable() instanceof Animatable) {
            ((Animatable) splash.getDrawable()).start();
        }
        splash.animate()
                .scaleX(1f)
                .scaleY(1f)
                .setDuration(SCALE_MS)
                .setInterpolator(new OvershootInterpolator(0.8f))
                .withEndAction(() -> splash.animate()
                        .alpha(0f)
                        .setStartDelay(HOLD_MS)
                        .setDuration(FADE_MS)
                        .setInterpolator(Motion.STANDARD)
                        .withEndAction(() -> {
                            if (overlay.getParent() instanceof ViewGroup) {
                                ((ViewGroup) overlay.getParent()).removeView(overlay);
                            }
                        })
                        .start())
                .start();
    }
}
