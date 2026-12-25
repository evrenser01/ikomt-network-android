package net.ikomt.network;

import android.animation.Animator;
import android.animation.AnimatorListenerAdapter;
import android.animation.ValueAnimator;
import android.app.NotificationManager;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.drawable.GradientDrawable;
import android.media.AudioAttributes;
import android.media.AudioManager;
import android.media.MediaPlayer;
import android.view.View;
import android.view.animation.AccelerateDecelerateInterpolator;
import android.widget.EditText;
import android.widget.FrameLayout;

final class LoginSuccessAnimation extends View {
    private static final int DOT_COUNT = 5;
    private static final int MUTED_GREEN = 0xff53746a;
    private static final int SUCCESS_GREEN = 0xff20764e;

    private final EditText password;
    private final FrameLayout passwordBox;
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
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
        animator.setDuration(460);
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
        float gather = Math.min(1f, progress / 0.52f);
        float draw = Math.max(0f, Math.min(1f, (progress - 0.45f) / 0.40f));

        paint.setStyle(Paint.Style.FILL);
        if (draw > 0f) {
            paint.setColor(0xffdff1e6);
            paint.setAlpha(Math.round(255 * draw));
            canvas.drawCircle(centerX, centerY, 15 * unit, paint);
        }
        paint.setColor(progress > 0f ? SUCCESS_GREEN : MUTED_GREEN);
        paint.setAlpha(Math.round(255 * (1f - draw)));
        for (int dot = 0; dot < DOT_COUNT; dot++) {
            float offset = (dot - (DOT_COUNT - 1) / 2f) * 9 * unit;
            canvas.drawCircle(centerX + offset * (1f - gather) - 3 * unit * gather,
                centerY + 6 * unit * gather, 2.5f * unit, paint);
        }

        float firstStroke = Math.min(1f, draw / 0.4f);
        float secondStroke = Math.max(0f, (draw - 0.4f) / 0.6f);
        if (draw == 0f) return;
        check.reset();
        check.moveTo(centerX - 7 * unit, centerY);
        check.lineTo(centerX + (-7 + 5 * firstStroke) * unit, centerY + 5 * firstStroke * unit);
        if (secondStroke > 0f) {
            check.lineTo(centerX + (-2 + 10 * secondStroke) * unit,
                centerY + (5 - 11 * secondStroke) * unit);
        }
        paint.setAlpha(255);
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(2.5f * unit);
        paint.setStrokeCap(Paint.Cap.ROUND);
        paint.setStrokeJoin(Paint.Join.ROUND);
        canvas.drawPath(check, paint);
    }
}
