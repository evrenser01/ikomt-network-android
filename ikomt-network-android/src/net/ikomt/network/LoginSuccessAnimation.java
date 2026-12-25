package net.ikomt.network;

import android.animation.Animator;
import android.animation.AnimatorListenerAdapter;
import android.animation.ValueAnimator;
import android.app.NotificationManager;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.drawable.GradientDrawable;
import android.media.AudioAttributes;
import android.media.AudioManager;
import android.media.MediaPlayer;
import android.view.View;
import android.view.animation.AccelerateDecelerateInterpolator;
import android.widget.EditText;
import android.widget.FrameLayout;

final class LoginSuccessAnimation extends View {
    private static final int MUTED_GREEN = 0xffb8cabf;
    private static final int SUCCESS_GREEN = 0xff20764e;
    private static final int SUCCESS_BADGE = 0xffdff1e6;

    private final EditText password;
    private final FrameLayout passwordBox;
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path check = new Path();
    private final RectF arcBounds = new RectF();
    private ValueAnimator animator;
    private float progress;
    private boolean pingPlayed;

    LoginSuccessAnimation(EditText password) {
        super(password.getContext());
        this.password = password;
        passwordBox = (FrameLayout) password.getParent();
        setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
        GradientDrawable background = EntryViews.surface(getContext(), 0xfff6f8f4, 12);
        background.setStroke(EntryViews.dp(getContext(), 1), 0xffc4d4ca);
        setBackground(background);
    }

    void show() {
        if (getParent() != null) return;
        int fieldHeight = Math.max(password.getHeight(), password.getMinHeight());
        setInputVisibility(INVISIBLE);
        progress = 0f;
        pingPlayed = false;
        // The password box wraps its contents. A match-parent animation would fill the scroll area.
        passwordBox.addView(this, new FrameLayout.LayoutParams(
            android.view.ViewGroup.LayoutParams.MATCH_PARENT, fieldHeight));
    }

    void reset() {
        if (getParent() == null) return;
        passwordBox.removeView(this);
        setInputVisibility(VISIBLE);
    }

    void play(Runnable complete) {
        show();
        if (!isShown()) {
            complete.run();
            return;
        }
        if (android.os.Build.VERSION.SDK_INT >= 26 && !ValueAnimator.areAnimatorsEnabled()) {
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
            if (progress >= 0.62f && !pingPlayed) playPingOnce();
        });
        animator.addListener(new AnimatorListenerAdapter() {
            @Override public void onAnimationEnd(Animator animation) {
                animator = null;
                if (isAttachedToWindow()) complete.run();
            }
        });
        animator.start();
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

    private void setInputVisibility(int visibility) {
        for (int index = 0; index < passwordBox.getChildCount(); index++) {
            passwordBox.getChildAt(index).setVisibility(visibility);
        }
    }

    @Override protected void onDetachedFromWindow() {
        if (animator != null) {
            animator.removeAllListeners();
            animator.cancel();
            animator = null;
        }
        super.onDetachedFromWindow();
    }

    @Override protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        float centerX = getWidth() / 2f;
        float centerY = getHeight() / 2f;
        float unit = EntryViews.dp(getContext(), 1);

        // Phase 1 (0.00 - 0.62): bottom-to-top fingerprint fill
        float fill = Math.min(1f, progress / 0.62f);
        // Phase 2 (0.58 - 1.00): cross-fade to checkmark badge
        float checkPhase = Math.max(0f, Math.min(1f, (progress - 0.58f) / 0.36f));

        if (checkPhase < 1f) {
            int fpAlpha = Math.round(255 * (1f - checkPhase));
            drawFingerprint(canvas, centerX, centerY, unit, MUTED_GREEN, fpAlpha);

            canvas.save();
            float top = centerY + (14 * unit) - (28 * unit * fill);
            canvas.clipRect(centerX - 16 * unit, top, centerX + 16 * unit, centerY + 15 * unit);
            drawFingerprint(canvas, centerX, centerY, unit, SUCCESS_GREEN, fpAlpha);
            canvas.restore();
        }

        if (checkPhase > 0f) {
            paint.setStyle(Paint.Style.FILL);
            paint.setColor(SUCCESS_BADGE);
            paint.setAlpha(Math.round(255 * checkPhase));
            canvas.drawCircle(centerX, centerY, 15 * unit, paint);

            float firstStroke = Math.min(1f, checkPhase / 0.4f);
            float secondStroke = Math.max(0f, (checkPhase - 0.4f) / 0.6f);
            check.reset();
            check.moveTo(centerX - 7 * unit, centerY);
            check.lineTo(centerX + (-7 + 5 * firstStroke) * unit, centerY + 5 * firstStroke * unit);
            if (secondStroke > 0f) {
                check.lineTo(centerX + (-2 + 10 * secondStroke) * unit,
                    centerY + (5 - 11 * secondStroke) * unit);
            }
            paint.setAlpha(255);
            paint.setColor(SUCCESS_GREEN);
            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeWidth(2.5f * unit);
            paint.setStrokeCap(Paint.Cap.ROUND);
            paint.setStrokeJoin(Paint.Join.ROUND);
            canvas.drawPath(check, paint);
        }
    }

    private void drawFingerprint(Canvas canvas, float cx, float cy, float unit, int color, int alpha) {
        paint.setStyle(Paint.Style.STROKE);
        paint.setColor(color);
        paint.setAlpha(alpha);
        paint.setStrokeWidth(1.8f * unit);
        paint.setStrokeCap(Paint.Cap.ROUND);

        // Outer ridge arc
        arcBounds.set(cx - 11 * unit, cy - 11 * unit, cx + 11 * unit, cy + 12 * unit);
        canvas.drawArc(arcBounds, 195f, 150f, false, paint);
        canvas.drawArc(arcBounds, 15f, 55f, false, paint);
        canvas.drawArc(arcBounds, 110f, 55f, false, paint);

        // Middle ridge arc
        arcBounds.set(cx - 7.5f * unit, cy - 7.5f * unit, cx + 7.5f * unit, cy + 8.5f * unit);
        canvas.drawArc(arcBounds, 185f, 175f, false, paint);
        canvas.drawArc(arcBounds, 18f, 130f, false, paint);

        // Inner ridge loop
        arcBounds.set(cx - 4 * unit, cy - 4 * unit, cx + 4 * unit, cy + 5 * unit);
        canvas.drawArc(arcBounds, 175f, 190f, false, paint);

        // Center ridge line
        canvas.drawLine(cx, cy - 1 * unit, cx, cy + 6.5f * unit, paint);
    }
}
