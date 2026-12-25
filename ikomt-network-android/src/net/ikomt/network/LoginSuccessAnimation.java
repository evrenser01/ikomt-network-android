package net.ikomt.network;

import android.animation.Animator;
import android.animation.AnimatorListenerAdapter;
import android.animation.ValueAnimator;
import android.app.NotificationManager;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.media.AudioAttributes;
import android.media.AudioManager;
import android.media.MediaPlayer;
import android.view.Gravity;
import android.view.View;
import android.view.animation.AccelerateDecelerateInterpolator;
import android.widget.LinearLayout;

final class LoginSuccessAnimation extends View {
    private static final int BADGE_OUTER = 0xff162c25;
    private static final int BADGE_RING = 0xff28463c;
    private static final int BADGE_INNER = 0xff0d1e19;
    private static final int MINT_IDLE = 0xff3fd49b;
    private static final int MINT_GLOW = 0xff62eab6;
    private static final int SUCCESS_BADGE = 0xff1c5f43;
    private static final int CHECK_COLOR = 0xffe6fff4;

    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path check = new Path();
    private final RectF arcBounds = new RectF();
    private ValueAnimator animator;
    private ValueAnimator scanAnimator;
    private float progress;
    private float scanPhase;
    private boolean scanning;
    private boolean succeeded;
    private boolean pingPlayed;

    LoginSuccessAnimation(LinearLayout form) {
        super(form.getContext());
        Context context = form.getContext();
        int size = EntryViews.dp(context, 92);
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(size, size);
        params.gravity = Gravity.CENTER_HORIZONTAL;
        params.topMargin = EntryViews.dp(context, 2);
        params.bottomMargin = EntryViews.dp(context, 18);
        setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
        form.addView(this, params);
    }

    void show() {
        stopAnimators();
        succeeded = false;
        scanning = true;
        progress = 0f;
        pingPlayed = false;
        if (android.os.Build.VERSION.SDK_INT >= 26 && !ValueAnimator.areAnimatorsEnabled()) {
            invalidate();
            return;
        }
        scanAnimator = ValueAnimator.ofFloat(0f, 1f);
        scanAnimator.setDuration(1100);
        scanAnimator.setRepeatCount(ValueAnimator.INFINITE);
        scanAnimator.setInterpolator(new AccelerateDecelerateInterpolator());
        scanAnimator.addUpdateListener(animation -> {
            scanPhase = (float) animation.getAnimatedValue();
            invalidate();
        });
        scanAnimator.start();
    }

    void reset() {
        stopAnimators();
        scanning = false;
        succeeded = false;
        progress = 0f;
        scanPhase = 0f;
        pingPlayed = false;
        invalidate();
    }

    void play(Runnable complete) {
        stopAnimators();
        scanning = false;
        succeeded = true;
        progress = 0f;
        pingPlayed = false;
        if (!isShown()) {
            complete.run();
            return;
        }
        if (android.os.Build.VERSION.SDK_INT >= 26 && !ValueAnimator.areAnimatorsEnabled()) {
            progress = 1f;
            invalidate();
            playPingOnce();
            complete.run();
            return;
        }
        animator = ValueAnimator.ofFloat(0f, 1f);
        animator.setDuration(680);
        animator.setInterpolator(new AccelerateDecelerateInterpolator());
        animator.addUpdateListener(animation -> {
            progress = (float) animation.getAnimatedValue();
            invalidate();
            if (progress >= 0.58f && !pingPlayed) playPingOnce();
        });
        animator.addListener(new AnimatorListenerAdapter() {
            @Override public void onAnimationEnd(Animator animation) {
                animator = null;
                if (isAttachedToWindow()) complete.run();
            }
        });
        animator.start();
    }

    private void stopAnimators() {
        if (scanAnimator != null) {
            scanAnimator.removeAllListeners();
            scanAnimator.cancel();
            scanAnimator = null;
        }
        if (animator != null) {
            animator.removeAllListeners();
            animator.cancel();
            animator = null;
        }
    }

    private void playPingOnce() {
        pingPlayed = true;
        if (!hasWindowFocus()) return;

        AudioManager audio = getContext().getSystemService(AudioManager.class);
        if (audio == null || audio.getRingerMode() != AudioManager.RINGER_MODE_NORMAL) return;

        NotificationManager notifications = getContext().getSystemService(NotificationManager.class);
        if (notifications != null) {
            int filter = notifications.getCurrentInterruptionFilter();
            if (filter != NotificationManager.INTERRUPTION_FILTER_ALL
                    && filter != NotificationManager.INTERRUPTION_FILTER_UNKNOWN) return;
        }

        AudioAttributes attributes = new AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build();
        MediaPlayer player = null;
        try {
            player = MediaPlayer.create(getContext(), R.raw.login_success_ping, attributes,
                AudioManager.AUDIO_SESSION_ID_GENERATE);
            if (player == null) return;
            player.setOnCompletionListener(MediaPlayer::release);
            player.setOnErrorListener((failed, what, extra) -> {
                failed.release();
                return true;
            });
            player.start();
        } catch (RuntimeException unavailable) {
            if (player != null) player.release();
            // Audio feedback is optional. Authentication and navigation continue.
        }
    }

    @Override protected void onDetachedFromWindow() {
        stopAnimators();
        super.onDetachedFromWindow();
    }

    @Override protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        float cx = getWidth() / 2f;
        float cy = getHeight() / 2f;
        float unit = EntryViews.dp(getContext(), 1);
        float outerR = Math.min(cx, cy) - 2 * unit;
        float ringR = outerR - 5.5f * unit;
        float innerR = outerR - 9 * unit;

        // Dark outer sensor housing
        paint.setStyle(Paint.Style.FILL);
        paint.setColor(BADGE_OUTER);
        paint.setAlpha(255);
        canvas.drawCircle(cx, cy, outerR, paint);

        // Inner recessed ring
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(3.5f * unit);
        paint.setColor(BADGE_RING);
        canvas.drawCircle(cx, cy, ringR, paint);

        // Inner dark surface
        paint.setStyle(Paint.Style.FILL);
        paint.setColor(BADGE_INNER);
        canvas.drawCircle(cx, cy, innerR, paint);

        // Top glowing mint indicator arc (matches iOS sensor top bar)
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeCap(Paint.Cap.ROUND);
        paint.setStrokeWidth(3.2f * unit);
        arcBounds.set(cx - ringR, cy - ringR, cx + ringR, cy + ringR);
        if (scanning) {
            paint.setColor(MINT_GLOW);
            paint.setAlpha(235);
            canvas.drawArc(arcBounds, -90f + scanPhase * 360f, 38f, false, paint);
        } else if (succeeded) {
            paint.setColor(MINT_GLOW);
            paint.setAlpha(255);
            float sweep = 360f * Math.min(1f, progress / 0.55f);
            canvas.drawArc(arcBounds, -90f, sweep, false, paint);
        } else {
            paint.setColor(MINT_GLOW);
            paint.setAlpha(220);
            canvas.drawArc(arcBounds, -102f, 24f, false, paint);
        }

        if (!succeeded) {
            int alpha = scanning ? Math.round(165 + 90 * (float) Math.sin(scanPhase * Math.PI * 2)) : 235;
            drawFingerprint(canvas, cx, cy, unit, MINT_IDLE, alpha);
            return;
        }

        // Success phase: fingerprint fills out then cross-fades to checkmark
        float checkPhase = Math.max(0f, Math.min(1f, (progress - 0.52f) / 0.40f));
        if (checkPhase < 1f) {
            int fpAlpha = Math.round(255 * (1f - checkPhase));
            drawFingerprint(canvas, cx, cy, unit, MINT_GLOW, fpAlpha);
        }
        if (checkPhase > 0f) {
            paint.setStyle(Paint.Style.FILL);
            paint.setColor(SUCCESS_BADGE);
            paint.setAlpha(Math.round(255 * checkPhase));
            canvas.drawCircle(cx, cy, innerR, paint);

            float firstStroke = Math.min(1f, checkPhase / 0.4f);
            float secondStroke = Math.max(0f, (checkPhase - 0.4f) / 0.6f);
            check.reset();
            check.moveTo(cx - 12 * unit, cy + 1 * unit);
            check.lineTo(cx + (-12 + 9 * firstStroke) * unit, cy + (1 + 9 * firstStroke) * unit);
            if (secondStroke > 0f) {
                check.lineTo(cx + (-3 + 17 * secondStroke) * unit,
                    cy + (10 - 18 * secondStroke) * unit);
            }
            paint.setAlpha(255);
            paint.setColor(CHECK_COLOR);
            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeWidth(3.4f * unit);
            paint.setStrokeCap(Paint.Cap.ROUND);
            paint.setStrokeJoin(Paint.Join.ROUND);
            canvas.drawPath(check, paint);
        }
    }

    private void drawFingerprint(Canvas canvas, float cx, float cy, float unit, int color, int alpha) {
        paint.setStyle(Paint.Style.STROKE);
        paint.setColor(color);
        paint.setAlpha(alpha);
        paint.setStrokeWidth(2.6f * unit);
        paint.setStrokeCap(Paint.Cap.ROUND);

        // Outer ridge arcs
        arcBounds.set(cx - 18 * unit, cy - 18 * unit, cx + 18 * unit, cy + 19 * unit);
        canvas.drawArc(arcBounds, 195f, 150f, false, paint);
        canvas.drawArc(arcBounds, 12f, 58f, false, paint);
        canvas.drawArc(arcBounds, 108f, 58f, false, paint);

        // Middle ridge arcs
        arcBounds.set(cx - 12.5f * unit, cy - 12.5f * unit, cx + 12.5f * unit, cy + 13.5f * unit);
        canvas.drawArc(arcBounds, 185f, 175f, false, paint);
        canvas.drawArc(arcBounds, 18f, 130f, false, paint);

        // Inner ridge loop
        arcBounds.set(cx - 7 * unit, cy - 7 * unit, cx + 7 * unit, cy + 8 * unit);
        canvas.drawArc(arcBounds, 175f, 192f, false, paint);

        // Center ridge line
        canvas.drawLine(cx, cy - 1.5f * unit, cx, cy + 10.5f * unit, paint);
    }
}
