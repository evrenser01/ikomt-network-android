package net.ikomt.network;

import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.view.Gravity;
import android.view.View;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import static net.ikomt.network.EntryViews.*;

final class ClinicChrome {
    private static final int MUTED = 0xff4d665d;
    private static final int BORDER = 0xffdce5d9;

    private ClinicChrome() {}

    static LinearLayout header(Context context, boolean network, Runnable notifications, Runnable logout) {
        LinearLayout bar = new LinearLayout(context);
        bar.setGravity(Gravity.CENTER_VERTICAL);
        bar.setPadding(dp(context, 18), 0, dp(context, 15), 0);
        bar.setBackgroundColor(PAPER);
        ImageView mark = new ImageView(context);
        mark.setBackground(surface(context, FOREST, 11));
        int padding = dp(context, 6);
        mark.setPadding(padding, padding, padding, padding);
        mark.setImageResource(R.drawable.ikomt_mark);
        bar.addView(mark, dp(context, 38), dp(context, 38));

        TextView title = text(bar, network ? "IKOMT Network" : "IKOMT Clinic", 20, FOREST, true);
        title.setPadding(dp(context, 10), 0, 0, 0);
        title.setLayoutParams(new LinearLayout.LayoutParams(0, -2, 1));
        if (!network) {
            headerAction(bar, "Bildirimlerim", R.drawable.ic_clinic_bell, notifications);
            headerAction(bar, "Çıkış yap", R.drawable.ic_clinic_logout, logout);
        }
        return bar;
    }

    private static void headerAction(LinearLayout bar, String label, int icon, Runnable action) {
        Context context = bar.getContext();
        ImageButton button = new ImageButton(context);
        button.setImageResource(icon);
        button.setContentDescription(label);
        button.setScaleType(ImageView.ScaleType.CENTER);
        button.setBackground(tappable(context, 0xffe4ede2, 24, 0));
        LinearLayout.LayoutParams size = new LinearLayout.LayoutParams(dp(context, 48), dp(context, 48));
        size.setMarginStart(dp(context, 5));
        bar.addView(button, size);
        button.setOnClickListener(view -> action.run());
    }

    static LinearLayout tabs(Context context, int selected, Runnable home, Runnable modules, Runnable profile) {
        LinearLayout bar = new LinearLayout(context);
        bar.setBackgroundColor(0xfffffdf7);
        bar.setPadding(dp(context, 4), dp(context, 4), dp(context, 4), dp(context, 4));
        bar.setBaselineAligned(false);
        String[] labels = {"Ana Panel", "Modüller", "Profilim"};
        int[] icons = {R.drawable.ic_clinic_home, R.drawable.ic_clinic_grid, R.drawable.ic_entry_advisor};
        Runnable[] callbacks = {home, modules, profile};
        for (int i = 0; i < labels.length; i++) {
            final int item = i;
            boolean active = selected == i;
            LinearLayout tab = new LinearLayout(context);
            tab.setOrientation(LinearLayout.VERTICAL);
            tab.setGravity(Gravity.CENTER);
            tab.setBackground(tappable(context, 0xfffffdf7, 16, 0));
            tab.setContentDescription(labels[i]);
            tab.setSelected(active);
            tab.setFocusable(true);
            ImageView symbol = new ImageView(context);
            symbol.setImageResource(icons[i]);
            symbol.setScaleType(ImageView.ScaleType.CENTER);
            symbol.setBackground(surface(context, active ? MINT : 0xfffffdf7, 14));
            symbol.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
            tab.addView(symbol, dp(context, 49), dp(context, 30));
            TextView label = text(tab, labels[i], 12, active ? FOREST : MUTED, true);
            label.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
            label.setPadding(dp(context, 3), dp(context, 4), dp(context, 3), 0);
            label.setGravity(Gravity.CENTER);
            label.setSingleLine(true);
            label.setIncludeFontPadding(false);
            label.setEllipsize(android.text.TextUtils.TruncateAt.END);
            label.setLayoutParams(new LinearLayout.LayoutParams(-1, dp(context, 22)));
            if (android.os.Build.VERSION.SDK_INT >= 26) {
                label.setAutoSizeTextTypeUniformWithConfiguration(10, 13, 1, android.util.TypedValue.COMPLEX_UNIT_SP);
            }
            tab.setOnClickListener(view -> callbacks[item].run());
            bar.addView(tab, new LinearLayout.LayoutParams(0, -1, 1));
        }
        return bar;
    }

    static void city(LinearLayout panel, String city, Runnable choose) {
        Context context = panel.getContext();
        TextView chip = text(panel, city.isEmpty() ? "İl tercihim  ⌄" : city + "  ⌄", 14, FOREST, true);
        chip.setGravity(Gravity.CENTER_VERTICAL);
        chip.setPadding(dp(context, 10), 0, dp(context, 12), 0);
        chip.setCompoundDrawablesRelativeWithIntrinsicBounds(R.drawable.ic_clinic_pin, 0, 0, 0);
        chip.setCompoundDrawablePadding(dp(context, 6));
        chip.setBackground(tappable(context, 0xfffffdf7, 23, BORDER));
        chip.setLayoutParams(new LinearLayout.LayoutParams(-2, dp(context, 45)));
        chip.setContentDescription(city.isEmpty() ? "İl tercihini seç" : city + ", ili değiştir");
        chip.setOnClickListener(view -> choose.run());
        chip.setFocusable(true);
    }

    static void tile(LinearLayout panel, String title, String detail, int icon, boolean strong, boolean warm,
            Runnable callback) {
        Context context = panel.getContext();
        LinearLayout row = new LinearLayout(context);
        row.setGravity(Gravity.CENTER_VERTICAL);
        int inset = dp(context, 15);
        row.setPadding(inset, inset, inset, inset);
        row.setMinimumHeight(dp(context, 89));
        row.setBackground(tappable(context, strong ? 0xff194b3d : warm ? 0xfff4ebdd : 0xfffffdf8,
            19, strong ? 0 : warm ? 0xffe8d9bf : BORDER));
        ImageView iconView = new ImageView(context);
        iconView.setImageResource(icon);
        iconView.setScaleType(ImageView.ScaleType.CENTER);
        iconView.setBackground(surface(context, strong ? 0xff376857 : warm ? 0xffead9bd : MINT, 13));
        iconView.setColorFilter(strong ? PAPER : warm ? 0xff74532a : FOREST);
        row.addView(iconView, dp(context, 44), dp(context, 44));
        LinearLayout labels = new LinearLayout(context);
        labels.setOrientation(LinearLayout.VERTICAL);
        labels.setPadding(dp(context, 12), 0, dp(context, 7), 0);
        row.addView(labels, new LinearLayout.LayoutParams(0, -2, 1));
        text(labels, title, 16, strong ? PAPER : FOREST, true);
        text(labels, detail, 13, strong ? MINT : MUTED, false);
        text(row, "›", 23, strong ? PAPER : MUTED, false);
        for (int i = 0; i < row.getChildCount(); i++) {
            row.getChildAt(i).setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS);
        }
        row.setContentDescription(title + ". " + detail);
        row.setOnClickListener(view -> callback.run());
        row.setFocusable(true);
        panel.addView(row, new LinearLayout.LayoutParams(-1, -2));
    }

    static void profileRow(LinearLayout panel, String title, int icon, Runnable action, boolean divider) {
        Context context = panel.getContext();
        LinearLayout row = new LinearLayout(context);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setMinimumHeight(dp(context, 55));
        int padding = dp(context, 7);
        row.setPadding(padding, padding, padding, padding);
        row.setBackground(tappable(context, 0xfffffdf7, 12, 0));
        row.setContentDescription(title);
        row.setFocusable(true);
        row.setOnClickListener(view -> action.run());

        ImageView symbol = new ImageView(context);
        symbol.setImageResource(icon);
        symbol.setColorFilter(FOREST);
        symbol.setScaleType(ImageView.ScaleType.CENTER);
        symbol.setBackground(surface(context, MINT, 9));
        symbol.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        row.addView(symbol, dp(context, 36), dp(context, 36));

        TextView label = text(row, title, 15, FOREST, true);
        label.setPadding(dp(context, 11), 0, dp(context, 5), 0);
        label.setLayoutParams(new LinearLayout.LayoutParams(0, -2, 1));
        label.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        text(row, "›", 21, MUTED, false).setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        panel.addView(row, new LinearLayout.LayoutParams(-1, -2));

        if (divider) {
            View line = new View(context);
            line.setBackgroundColor(BORDER);
            LinearLayout.LayoutParams lineSize = new LinearLayout.LayoutParams(-1, dp(context, 1));
            lineSize.setMarginStart(dp(context, 54));
            panel.addView(line, lineSize);
        }
    }

    private static RippleDrawable tappable(Context context, int fill, int radius, int border) {
        GradientDrawable shape = surface(context, fill, radius);
        if (border != 0) shape.setStroke(dp(context, 1), border);
        return new RippleDrawable(ColorStateList.valueOf(0x23245143), shape, null);
    }
}
