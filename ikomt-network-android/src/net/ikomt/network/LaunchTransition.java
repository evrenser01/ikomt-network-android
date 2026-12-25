package net.ikomt.network;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PathMeasure;
import android.graphics.RadialGradient;
import android.graphics.Shader;
import android.graphics.Typeface;
import android.os.SystemClock;
import android.provider.Settings;
import android.view.Gravity;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

final class LaunchTransition extends FrameLayout {
    private static final int FOREST = 0xff12362e;
    private static final long DURATION_MS = 1200;
    private final FrameLayout parent;
    private final View readyView;
    private ValueAnimator animation;
    private View settledBrand;

    static void play(FrameLayout root, View readyView) {
        if (Settings.Global.getFloat(root.getContext().getContentResolver(),
                Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f) return;
        LaunchTransition view = new LaunchTransition(root, readyView, "IKOMT Network", false);
        root.addView(view, new LayoutParams(-1, -1));
    }

    static Runnable holdForClinic(FrameLayout root) {
        View ready = new View(root.getContext());
        ready.setVisibility(INVISIBLE);
        LaunchTransition overlay = new LaunchTransition(root, ready, "IKOMT Clinic", true);
        root.addView(overlay, new LayoutParams(-1, -1));
        return () -> ready.setVisibility(VISIBLE);
    }

    static void addSettledGlow(FrameLayout root) {
        LogoBackdrop backdrop = new LogoBackdrop(root.getContext());
        backdrop.setProgress(1f);
        root.addView(backdrop, new LayoutParams(-1, -1));
    }

    private LaunchTransition(FrameLayout parent, View readyView, String product, boolean waitForSession) {
        super(parent.getContext());
        this.parent = parent;
        this.readyView = readyView;
        setBackgroundColor(FOREST);
        setClickable(true);
        setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS);

        LogoBackdrop backdrop = new LogoBackdrop(getContext());
        addView(backdrop, new LayoutParams(-1, -1));

        LinearLayout wordmark = new LinearLayout(getContext());
        wordmark.setGravity(Gravity.CENTER_VERTICAL);
        FrameLayout symbol = new FrameLayout(getContext());
        wordmark.addView(symbol, new LinearLayout.LayoutParams(dp(44), dp(44)));
        ImageView mark = new ImageView(getContext());
        mark.setImageResource(R.drawable.ikomt_mark);
        mark.setScaleType(ImageView.ScaleType.FIT_CENTER);
        mark.setAlpha(0f);
        symbol.addView(mark, new LayoutParams(-1, -1));
        LogoTrace trace = new LogoTrace();
        symbol.addView(trace, new LayoutParams(-1, -1));

        TextView name = new TextView(getContext());
        name.setText(product);
        name.setTextColor(0xfffffff9);
        name.setTextSize(21);
        name.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        name.setPadding(dp(10), 0, 0, 0);
        name.setAlpha(0);
        wordmark.addView(name);
        addView(wordmark, new LayoutParams(-2, dp(44), Gravity.CENTER));

        getViewTreeObserver().addOnPreDrawListener(new android.view.ViewTreeObserver.OnPreDrawListener() {
            @Override public boolean onPreDraw() {
                getViewTreeObserver().removeOnPreDrawListener(this);
                settledBrand = readyView.findViewWithTag(EntryViews.BRAND_TAG);
                if (settledBrand != null) {
                    int[] target = new int[2];
                    int[] overlay = new int[2];
                    settledBrand.getLocationInWindow(target);
                    wordmark.getLocationInWindow(overlay);
                    wordmark.setTranslationX(target[0] - overlay[0]);
                    wordmark.setTranslationY(target[1] - overlay[1]);
                    settledBrand.setAlpha(0f);
                }
                startAnimation();
                return true;
            }

            private void startAnimation() {
                animation = ValueAnimator.ofFloat(0f, 1f);
                animation.setDuration(DURATION_MS);
                animation.setInterpolator(new android.view.animation.LinearInterpolator());
                animation.addUpdateListener(value -> {
                    float progress = (float) value.getAnimatedValue();
                    float markVisible = range(progress, .44f, .57f);
                    trace.setProgress(progress);
                    trace.setAlpha(1f - markVisible);
                    mark.setAlpha(markVisible);
                    name.setAlpha(ease(range(progress, .29f, .58f)));
                    backdrop.setProgress(progress);
                    if (progress == 1f) removeWhenReady(waitForSession ? Long.MAX_VALUE : SystemClock.uptimeMillis() + 3500);
                });
                animation.start();
            }
        });
    }

    private void removeWhenReady(long deadline) {
        if (!isAttachedToWindow()) return;
        if (readyView.getVisibility() != VISIBLE && SystemClock.uptimeMillis() < deadline) {
            postDelayed(() -> removeWhenReady(deadline), 80);
            return;
        }
        if (settledBrand != null) settledBrand.setAlpha(1f);
        animate().alpha(0f).setDuration(170).withEndAction(() -> parent.removeView(this)).start();
    }

    @Override protected void onDetachedFromWindow() {
        if (animation != null) animation.cancel();
        if (settledBrand != null) settledBrand.setAlpha(1f);
        super.onDetachedFromWindow();
    }

    private int dp(float value) { return dp(getContext(), value); }
    private static int dp(Context context, float value) {
        return Math.round(value * context.getResources().getDisplayMetrics().density);
    }
    private static float range(float x, float start, float end) { return Math.max(0, Math.min(1, (x - start) / (end - start))); }
    private static float ease(float p) { return 1f - (1f - p) * (1f - p) * (1f - p); }

    private final class LogoTrace extends View {
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Path[] strokes = {
            path(124, 28, 124, 105), path(154, 28, 154, 105),
            path(94, 70, 94, 162, 25, 229), path(184, 70, 184, 162, 252, 229),
            path(64, 95, 64, 153, 7, 211), path(214, 95, 214, 153, 272, 211)
        };
        private final PathMeasure measure = new PathMeasure();
        private final Path partial = new Path();
        private float progress;

        LogoTrace() {
            super(LaunchTransition.this.getContext());
            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeCap(Paint.Cap.SQUARE);
            paint.setStrokeJoin(Paint.Join.MITER);
            paint.setStrokeWidth(16f);
            paint.setColor(0xffdce9dd);
        }

        void setProgress(float value) {
            progress = value;
            invalidate();
        }

        @Override protected void onDraw(Canvas canvas) {
            canvas.save();
            canvas.scale(getWidth() / 280f, getHeight() / 280f);
            for (int index = 0; index < strokes.length; index++) {
                float start = .015f + .033f * index;
                float amount = ease(range(progress, start, start + .24f));
                if (amount == 0f) continue;
                measure.setPath(strokes[index], false);
                partial.rewind();
                measure.getSegment(0, measure.getLength() * amount, partial, true);
                canvas.save();
                canvas.translate(48f * (1f - amount), -12f * (1f - amount));
                canvas.drawPath(partial, paint);
                canvas.restore();
            }
            float ring = ease(range(progress, .21f, .43f));
            if (ring > 0f) canvas.drawArc(123f, 126f, 155f, 158f, -90, ring * 360f, false, paint);
            canvas.restore();
        }
    }

    private Path path(float... points) {
        Path shape = new Path();
        shape.moveTo(points[0], points[1]);
        for (int index = 2; index < points.length; index += 2) {
            shape.lineTo(points[index], points[index + 1]);
        }
        return shape;
    }

    private static final class LogoBackdrop extends View {
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Path[] trails = {new Path(), new Path(), new Path()};
        private final PathMeasure measure = new PathMeasure();
        private final Path visibleTrail = new Path();
        private Shader gradient;
        private Shader cornerGlow;
        private float progress;

        LogoBackdrop(Context context) {
            super(context);
            setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
        }

        void setProgress(float value) {
            progress = value;
            invalidate();
        }

        @Override protected void onSizeChanged(int width, int height, int previousWidth, int previousHeight) {
            gradient = new LinearGradient(0, height, width, 0, FOREST, 0xff265749, Shader.TileMode.CLAMP);
            cornerGlow = new RadialGradient(width * .94f, height * .13f,
                Math.max(1f, width * .5f), new int[] {0xff779e81, 0xff50755f, 0x0050755f},
                new float[] {0f, .4f, 1f}, Shader.TileMode.CLAMP);
            height = Math.min(height, dp(getContext(), 246));
            for (int index = 0; index < trails.length; index++) {
                float spacing = height * .045f * index;
                Path trail = trails[index];
                trail.rewind();
                trail.moveTo(width * 1.12f, height * .10f + spacing);
                trail.cubicTo(width * .92f, height * .02f + spacing,
                    width * .72f, height * .23f + spacing,
                    width * .79f, height * .44f + spacing);
                trail.cubicTo(width * .85f, height * .62f + spacing,
                    width * 1.02f, height * .42f + spacing,
                    width * .94f + spacing * .06f, height * .13f + spacing * .12f);
            }
        }

        @Override protected void onDraw(Canvas canvas) {
            canvas.drawColor(FOREST);
            paint.setStyle(Paint.Style.FILL);
            paint.setShader(gradient);
            paint.setAlpha(Math.round(ease(progress) * 160));
            canvas.drawRect(0, 0, getWidth(), getHeight(), paint);

            float settled = ease(range(progress, .64f, .93f));
            float flashTime = range(progress, .69f, .97f);
            float arrivalFlash = (float) Math.sin(Math.PI * flashTime);
            paint.setShader(cornerGlow);
            paint.setAlpha(Math.round(123f * settled + 52f * arrivalFlash));
            canvas.drawRect(0, 0, getWidth(), getHeight(), paint);

            if (progress <= .16f || progress >= 1f) return;
            paint.setShader(null);
            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeCap(Paint.Cap.ROUND);
            for (int index = 0; index < trails.length; index++) {
                float time = range(progress, .16f + index * .075f, .84f + index * .075f);
                if (time == 0f || time == 1f) continue;
                float opacity = (float) Math.sin(Math.PI * time);
                measure.setPath(trails[index], false);
                float length = measure.getLength();
                float head = Math.min(1f, time * 1.35f);
                float tail = Math.max(0f, time * 1.35f - .42f);
                visibleTrail.rewind();
                if (!measure.getSegment(length * tail, length * head, visibleTrail, true)) continue;

                paint.setColor(0xff9adaac);
                paint.setAlpha(Math.round(opacity * (32 - index * 6)));
                paint.setStrokeWidth(dp(getContext(), 9 - index * 2));
                canvas.drawPath(visibleTrail, paint);
                paint.setColor(index == 0 ? 0xffdceac6 : 0xff9fc8ad);
                paint.setAlpha(Math.round(opacity * (165 - index * 28)));
                paint.setStrokeWidth(Math.max(1f, dp(getContext(), 1.35f - index * .3f)));
                canvas.drawPath(visibleTrail, paint);
            }
        }
    }
}
