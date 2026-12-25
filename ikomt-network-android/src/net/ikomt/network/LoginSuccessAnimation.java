package net.ikomt.network;

import android.animation.Animator;
import android.animation.AnimatorListenerAdapter;
import android.animation.ValueAnimator;
import android.app.NotificationManager;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.media.AudioAttributes;
import android.media.AudioManager;
import android.media.MediaPlayer;
import android.view.View;
import android.view.animation.AccelerateDecelerateInterpolator;
import android.widget.EditText;
import android.widget.FrameLayout;

final class LoginSuccessAnimation extends View {
    private static final int FOREST = 0xff12362e;
    private static final int SUCCESS_GREEN = 0xff20764e;
    private static final int SOFT_GREEN = 0xffdff1e6;

    private final EditText password;
    private final FrameLayout passwordBox;
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint textPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF arcBounds = new RectF();
    private final Path check = new Path();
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
        textPaint.setColor(FOREST);
        textPaint.setTypeface(Typeface.create(Typeface.DEFAULT, Typeface.BOLD));
        textPaint.setTextSize(EntryViews.dp(getContext(), 14));
        textPaint.setTextAlign(Paint.Align.LEFT);
    }

    void show() {
        if (getParent() != null) return;
        int fieldHeight = Math.max(password.getHeight(), password.getMinHeight());
        setInputVisibility(INVISIBLE);
        progress = 0f;
        pingPlayed = false;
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
            if (progress >= 0.72f && !pingPlayed) playPingOnce();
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
        float unit = EntryViews.dp(getContext(), 1);
        float centerY = getHeight() / 2f;
        float radius = 14f * unit;

        if (progress < 0.72f) {
            float centerX = getWidth() / 2f;
            float ringPhase = progress / 0.72f;
            paint.setStyle(Paint.Style.FILL);
            paint.setColor(FOREST);
            canvas.drawCircle(centerX, centerY, radius, paint);

            arcBounds.set(centerX - radius - 3 * unit, centerY - radius - 3 * unit,
                centerX + radius + 3 * unit, centerY + radius + 3 * unit);
            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeWidth(2.6f * unit);
            paint.setStrokeCap(Paint.Cap.ROUND);
            paint.setColor(SUCCESS_GREEN);
            canvas.drawArc(arcBounds, -90f + ringPhase * 240f, 110f + ringPhase * 170f, false, paint);

            paint.setColor(0xff9be0be);
            paint.setStrokeWidth(1.6f * unit);
            canvas.drawArc(centerX - 7 * unit, centerY - 7 * unit, centerX + 7 * unit, centerY + 7 * unit,
                200f, 140f, false, paint);
            canvas.drawArc(centerX - 4 * unit, centerY - 4 * unit, centerX + 4 * unit, centerY + 4 * unit,
                190f, 160f, false, paint);
            canvas.drawLine(centerX, centerY - 2 * unit, centerX, centerY + 5 * unit, paint);
        } else {
            float done = Math.min(1f, (progress - 0.72f) / 0.28f);
            String label = "Doğrulandı";
            float textWidth = textPaint.measureText(label);
            float totalWidth = radius * 2f + 10 * unit + textWidth;
            float iconCenterX = (getWidth() - totalWidth) / 2f + radius;

            paint.setStyle(Paint.Style.FILL);
            paint.setColor(SOFT_GREEN);
            canvas.drawCircle(iconCenterX, centerY, radius, paint);

            paint.setStyle(Paint.Style.STROKE);
            paint.setColor(SUCCESS_GREEN);
            paint.setStrokeWidth(2.4f * unit);
            paint.setStrokeCap(Paint.Cap.ROUND);
            paint.setStrokeJoin(Paint.Join.ROUND);

            float firstStroke = Math.min(1f, done / 0.45f);
            float secondStroke = Math.max(0f, (done - 0.45f) / 0.55f);
            check.reset();
            check.moveTo(iconCenterX - 6 * unit, centerY + 0.5f * unit);
            check.lineTo(iconCenterX + (-6 + 4.5f * firstStroke) * unit,
                centerY + (0.5f + 4.5f * firstStroke) * unit);
            if (secondStroke > 0f) {
                check.lineTo(iconCenterX + (-1.5f + 8.5f * secondStroke) * unit,
                    centerY + (5f - 9.5f * secondStroke) * unit);
            }
            canvas.drawPath(check, paint);

            textPaint.setAlpha(Math.round(255 * done));
            Paint.FontMetrics fm = textPaint.getFontMetrics();
            float textY = centerY - (fm.ascent + fm.descent) / 2f;
            canvas.drawText(label, iconCenterX + radius + 10 * unit, textY, textPaint);
            textPaint.setAlpha(255);
        }
    }
}
