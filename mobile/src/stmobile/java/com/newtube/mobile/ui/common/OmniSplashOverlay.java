package com.newtube.mobile.ui.common;

import android.animation.Animator;
import android.animation.AnimatorListenerAdapter;
import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.Typeface;
import android.view.View;
import android.view.ViewGroup;
import android.view.animation.AccelerateDecelerateInterpolator;
import android.view.animation.OvershootInterpolator;

import androidx.core.content.ContextCompat;

import com.liskovsoft.smartyoutubetv2.tv.R;

/** Canvas-drawn launch mark, shown over Home while its initial content warms underneath. */
final class OmniSplashOverlay extends View {
    private static final long DURATION_MS = 1_050;
    private static final int BADGE_START = 0xFFFF453A;
    private static final int BADGE_END = 0xFFE62E2D;
    private static final int WHITE = 0xFFFFFFFF;

    private final Paint mPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint mTextPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint mRingPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint mShimmerPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path mPlayPath = new Path();
    private final RectF mBadge = new RectF();
    private final Matrix mBadgeShaderMatrix = new Matrix();
    private final Matrix mShimmerShaderMatrix = new Matrix();
    private final OvershootInterpolator mBadgePop = new OvershootInterpolator(1.15f);
    private final OvershootInterpolator mPlayPop = new OvershootInterpolator(1.2f);
    private final float mDensity;
    private final int mBackground;
    private final ValueAnimator mAnimator;
    private final LinearGradient mBadgeGradient;
    private final LinearGradient mShimmerGradient;
    private float mProgress;
    private float mBadgeWidth;
    private float mBadgeHeight;
    private float mCornerRadius;
    private float mGap;
    private float mTextWidth;
    private float mTextSize;

    OmniSplashOverlay(Context context) {
        super(context);
        mDensity = getResources().getDisplayMetrics().density;
        mBackground = ContextCompat.getColor(context, R.color.mobile_color_background);
        mBadgeWidth = 64 * mDensity;
        mBadgeHeight = 36 * mDensity;
        mCornerRadius = 8 * mDensity;
        mGap = 12 * mDensity;
        mTextSize = 28 * mDensity;
        mTextPaint.setColor(ContextCompat.getColor(context, R.color.mobile_color_on_surface));
        mTextPaint.setTextSize(mTextSize);
        mTextPaint.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        mTextWidth = mTextPaint.measureText("OmniTube");
        mBadgeGradient = new LinearGradient(0, 0, mBadgeWidth, mBadgeHeight,
                BADGE_START, BADGE_END, Shader.TileMode.CLAMP);
        mShimmerGradient = new LinearGradient(-18 * mDensity, 0, 18 * mDensity, 0,
                new int[] {0x00FFFFFF, 0x66FFFFFF, 0x00FFFFFF}, null, Shader.TileMode.CLAMP);
        mRingPaint.setStyle(Paint.Style.STROKE);
        mRingPaint.setStrokeWidth(1.5f * mDensity);
        setClickable(true);
        setFocusable(true);
        setFocusableInTouchMode(true);

        mAnimator = ValueAnimator.ofFloat(0f, 1f);
        mAnimator.setDuration(DURATION_MS);
        mAnimator.setInterpolator(new AccelerateDecelerateInterpolator());
        mAnimator.addUpdateListener(animation -> {
            mProgress = (float) animation.getAnimatedValue();
            invalidate();
        });
        mAnimator.addListener(new AnimatorListenerAdapter() {
            @Override
            public void onAnimationEnd(Animator animation) {
                if (getParent() instanceof ViewGroup) {
                    ((ViewGroup) getParent()).removeView(OmniSplashOverlay.this);
                }
            }
        });
    }

    void start() {
        requestFocus();
        mAnimator.start();
    }

    @Override
    protected void onDetachedFromWindow() {
        if (mAnimator.isRunning()) {
            mAnimator.cancel();
        }
        super.onDetachedFromWindow();
    }

    @Override
    public boolean onTouchEvent(android.view.MotionEvent event) {
        return true;
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        float width = getWidth();
        float height = getHeight();
        float time = mProgress * DURATION_MS;
        float centerX = width * 0.5f;
        float centerY = height * 0.5f;
        float totalWidth = mBadgeWidth + mGap + mTextWidth;
        float finalLeft = centerX - totalWidth * 0.5f;
        float startLeft = centerX - mBadgeWidth * 0.5f;
        float slide = smooth(320, 760, time);
        float badgeLeft = lerp(startLeft, finalLeft, slide);
        float top = centerY - mBadgeHeight * 0.5f;

        float pop = mBadgePop.getInterpolation(clamp(time / 360f));
        float badgeScale = lerp(0.82f, 1f, pop);
        float playScale = lerp(0.55f,
                1f, mPlayPop.getInterpolation(clamp((time - 45f) / 300f)));

        float exit = smooth(780, 1_050, time);
        float fade = 1f - exit;
        float zoom = lerp(1f, 1.06f, exit);
        int save = canvas.save();
        canvas.scale(zoom, zoom, centerX, centerY);
        canvas.saveLayerAlpha(0, 0, width, height, Math.round(255 * fade));
        canvas.drawColor(mBackground);

        float ringProgress = clamp((time - 55f) / 345f);
        if (ringProgress > 0 && ringProgress < 1) {
            mRingPaint.setColor(0x66FF453A);
            mRingPaint.setAlpha(Math.round(102 * (1f - ringProgress)));
            float radius = lerp(22 * mDensity, 96 * mDensity, ringProgress);
            canvas.drawCircle(startLeft + mBadgeWidth * 0.5f, centerY, radius, mRingPaint);
        }

        mBadge.set(badgeLeft, top, badgeLeft + mBadgeWidth, top + mBadgeHeight);
        float badgeCenterX = mBadge.centerX();
        float badgeCenterY = mBadge.centerY();
        canvas.save();
        canvas.scale(badgeScale, badgeScale, badgeCenterX, badgeCenterY);
        mBadgeShaderMatrix.setTranslate(mBadge.left, mBadge.top);
        mBadgeGradient.setLocalMatrix(mBadgeShaderMatrix);
        mPaint.setShader(mBadgeGradient);
        canvas.drawRoundRect(mBadge, mCornerRadius, mCornerRadius, mPaint);
        mPaint.setShader(null);
        canvas.restore();

        canvas.save();
        canvas.scale(playScale, playScale, badgeCenterX, badgeCenterY);
        drawPlay(canvas, badgeCenterX, badgeCenterY);
        canvas.restore();

        float textLeft = badgeLeft + mBadgeWidth + mGap;
        float reveal = smooth(360, 710, time);
        if (reveal > 0) {
            int textSave = canvas.save();
            canvas.clipRect(textLeft, 0, textLeft + mTextWidth * reveal, height);
            canvas.drawText("OmniTube", textLeft, centerY - (mTextPaint.ascent() + mTextPaint.descent()) * 0.5f,
                    mTextPaint);
            canvas.restoreToCount(textSave);
        }

        float shimmer = smooth(570, 900, time);
        if (shimmer > 0 && shimmer < 1) {
            float sweepX = lerp(finalLeft - 40 * mDensity, finalLeft + totalWidth + 40 * mDensity, shimmer);
            int shimmerSave = canvas.save();
            canvas.clipRect(finalLeft - 3 * mDensity, top - 8 * mDensity,
                    finalLeft + totalWidth + 3 * mDensity, top + mBadgeHeight + 8 * mDensity);
            canvas.rotate(-18, centerX, centerY);
            mShimmerShaderMatrix.setTranslate(sweepX, 0);
            mShimmerGradient.setLocalMatrix(mShimmerShaderMatrix);
            mShimmerPaint.setShader(mShimmerGradient);
            canvas.drawRect(sweepX - 18 * mDensity, 0, sweepX + 18 * mDensity, height, mShimmerPaint);
            mShimmerPaint.setShader(null);
            canvas.restoreToCount(shimmerSave);
        }
        canvas.restore();
        canvas.restoreToCount(save);
    }

    private void drawPlay(Canvas canvas, float centerX, float centerY) {
        float halfHeight = 9.5f * mDensity;
        float halfWidth = 8.5f * mDensity;
        mPlayPath.reset();
        mPlayPath.moveTo(centerX - halfWidth * 0.65f, centerY - halfHeight);
        mPlayPath.quadTo(centerX - halfWidth, centerY - halfHeight * 1.15f,
                centerX - halfWidth, centerY - halfHeight * 0.55f);
        mPlayPath.lineTo(centerX + halfWidth * 0.8f, centerY - halfHeight * 0.12f);
        mPlayPath.quadTo(centerX + halfWidth * 1.25f, centerY,
                centerX + halfWidth * 0.8f, centerY + halfHeight * 0.12f);
        mPlayPath.lineTo(centerX - halfWidth, centerY + halfHeight * 0.55f);
        mPlayPath.quadTo(centerX - halfWidth, centerY + halfHeight * 1.15f,
                centerX - halfWidth * 0.65f, centerY + halfHeight);
        mPlayPath.close();
        mPaint.setShader(null);
        mPaint.setColor(WHITE);
        canvas.drawPath(mPlayPath, mPaint);
    }

    private static float smooth(float start, float end, float value) {
        float t = clamp((value - start) / (end - start));
        return t * t * (3f - 2f * t);
    }

    private static float lerp(float from, float to, float amount) {
        return from + (to - from) * amount;
    }

    private static float clamp(float value) {
        return Math.max(0f, Math.min(1f, value));
    }
}
