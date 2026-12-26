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
    private final Path fpPath = new Path();
    private final RectF arcBounds = new RectF();
    private ValueAnimator animator;
    private ValueAnimator scanAnimator;
    private float progress;
    private float scanPhase;
    private float inputProgress;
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

    void setInputProgress(float value) {
        float clamped = Math.max(0f, Math.min(1f, value));
        if (Math.abs(inputProgress - clamped) < 0.005f) return;
        inputProgress = clamped;
        if (!scanning && !succeeded) {
            invalidate();
        }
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

        // Outer sensor housing
        paint.setStyle(Paint.Style.FILL);
        paint.setColor(BADGE_OUTER);
        paint.setAlpha(255);
        canvas.drawCircle(cx, cy, outerR, paint);

        // Recessed ring track
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(3.5f * unit);
        paint.setColor(BADGE_RING);
        canvas.drawCircle(cx, cy, ringR, paint);

        // Inner dark surface
        paint.setStyle(Paint.Style.FILL);
        paint.setColor(BADGE_INNER);
        canvas.drawCircle(cx, cy, innerR, paint);

        // Mint progress / scan arc
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeCap(Paint.Cap.ROUND);
        paint.setStrokeWidth(3.3f * unit);
        arcBounds.set(cx - ringR, cy - ringR, cx + ringR, cy + ringR);
        if (scanning) {
            paint.setColor(MINT_GLOW);
            paint.setAlpha(240);
            canvas.drawArc(arcBounds, -90f + scanPhase * 360f, 54f, false, paint);
        } else if (succeeded) {
            paint.setColor(MINT_GLOW);
            paint.setAlpha(255);
            canvas.drawArc(arcBounds, -90f, 360f, false, paint);
        } else {
            paint.setColor(MINT_GLOW);
            paint.setAlpha(inputProgress > 0f ? 255 : 220);
            float sweep = inputProgress > 0f ? Math.max(24f, inputProgress * 360f) : 24f;
            float start = inputProgress > 0f ? -90f : -102f;
            canvas.drawArc(arcBounds, start, sweep, false, paint);
        }

        if (!succeeded) {
            int alpha = scanning ? Math.round(170 + 85 * (float) Math.sin(scanPhase * Math.PI * 2)) : 235;
            drawRealisticFingerprint(canvas, cx, cy, innerR, MINT_IDLE, alpha);
            return;
        }

        float checkPhase = Math.max(0f, Math.min(1f, (progress - 0.52f) / 0.40f));
        if (checkPhase < 1f) {
            int fpAlpha = Math.round(255 * (1f - checkPhase));
            drawRealisticFingerprint(canvas, cx, cy, innerR, MINT_GLOW, fpAlpha);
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

    private void drawRealisticFingerprint(Canvas canvas, float cx, float cy, float innerR, int color, int alpha) {
        paint.setStyle(Paint.Style.STROKE);
        paint.setColor(color);
        paint.setAlpha(alpha);
        paint.setStrokeWidth(1.45f);
        paint.setStrokeCap(Paint.Cap.ROUND);
        paint.setStrokeJoin(Paint.Join.ROUND);

        float s = (innerR * 1.25f) / 24f;
        canvas.save();
        canvas.translate(cx - 12 * s, cy - 12 * s);
        canvas.scale(s, s);

        // Ridge 1 (top left outer arch)
        fpPath.reset();
        fpPath.moveTo(4.2f, 10.5f);
        fpPath.cubicTo(4.2f, 5.8f, 7.6f, 2.5f, 12.0f, 2.5f);
        fpPath.cubicTo(16.4f, 2.5f, 19.8f, 5.8f, 19.8f, 10.5f);
        canvas.drawPath(fpPath, paint);

        // Ridge 2 (left outer curve)
        fpPath.reset();
        fpPath.moveTo(3.8f, 13.5f);
        fpPath.cubicTo(4.8f, 16.5f, 6.2f, 18.8f, 8.2f, 20.4f);
        canvas.drawPath(fpPath, paint);

        // Ridge 3 (second arch left-to-top-right)
        fpPath.reset();
        fpPath.moveTo(6.6f, 13.0f);
        fpPath.cubicTo(6.1f, 8.6f, 8.4f, 5.4f, 12.0f, 5.4f);
        fpPath.cubicTo(15.6f, 5.4f, 17.8f, 8.2f, 17.8f, 12.6f);
        fpPath.cubicTo(17.8f, 14.8f, 17.2f, 16.8f, 16.0f, 18.5f);
        canvas.drawPath(fpPath, paint);

        // Ridge 4 (bottom left inner sweep)
        fpPath.reset();
        fpPath.moveTo(7.4f, 16.2f);
        fpPath.cubicTo(8.3f, 18.2f, 9.8f, 19.8f, 11.7f, 21.0f);
        canvas.drawPath(fpPath, paint);

        // Ridge 5 (inner whorl)
        fpPath.reset();
        fpPath.moveTo(9.4f, 14.2f);
        fpPath.cubicTo(8.8f, 11.0f, 9.9f, 8.2f, 12.2f, 8.2f);
        fpPath.cubicTo(14.3f, 8.2f, 15.4f, 10.0f, 15.2f, 13.2f);
        fpPath.cubicTo(15.0f, 15.6f, 14.2f, 17.8f, 12.6f, 19.4f);
        canvas.drawPath(fpPath, paint);

        // Ridge 6 (core loop)
        fpPath.reset();
        fpPath.moveTo(12.0f, 10.8f);
        fpPath.cubicTo(12.5f, 13.4f, 11.8f, 16.2f, 9.8f, 18.2f);
        canvas.drawPath(fpPath, paint);

        // Ridge 7 (right outer sweep)
        fpPath.reset();
        fpPath.moveTo(20.2f, 13.4f);
        fpPath.cubicTo(19.9f, 15.8f, 19.0f, 17.8f, 17.6f, 19.4f);
        canvas.drawPath(fpPath, paint);

        canvas.restore();
    }
}
