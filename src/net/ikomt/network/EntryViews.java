package net.ikomt.network;

import android.content.Context;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.widget.Button;
import android.widget.EditText;
import android.view.View;
import android.widget.ImageView;
import android.widget.ImageButton;
import android.widget.FrameLayout;
import android.text.InputType;
import android.text.method.PasswordTransformationMethod;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

final class EntryViews {
    static final String BRAND_TAG = "ikomt-brand";
    static final int FOREST = 0xff12362e;
    static final int PAPER = 0xfffaf7ef;
    static final int MINT = 0xffdcebe2;

    static int dp(Context context, int value) {
        return Math.round(value * context.getResources().getDisplayMetrics().density);
    }

    static LinearLayout column(Context context, ScrollView scroll) {
        LinearLayout box = new LinearLayout(context);
        box.setOrientation(LinearLayout.VERTICAL);
        int inset = dp(context, 25);
        box.setPadding(inset, dp(context, 24), inset, inset);
        scroll.setFillViewport(true);
        scroll.addView(box);
        return box;
    }

    static TextView text(LinearLayout box, String value, int size, int color, boolean bold) {
        TextView label = new TextView(box.getContext());
        label.setText(value);
        label.setTextSize(size);
        label.setTextColor(color);
        label.setTypeface(Typeface.create(bold ? "sans-serif-medium" : "sans-serif", Typeface.NORMAL));
        box.addView(label);
        return label;
    }

    static void gap(LinearLayout box, int size) {
        box.addView(new android.view.View(box.getContext()), 1, dp(box.getContext(), size));
    }

    static Button action(LinearLayout box, String label, boolean primary, Runnable run) {
        Context context = box.getContext();
        Button button = new Button(context);
        button.setAllCaps(false);
        button.setGravity(Gravity.START | Gravity.CENTER_VERTICAL);
        button.setText(label);
        button.setTextSize(17);
        button.setTextColor(primary ? PAPER : FOREST);
        button.setMinHeight(dp(context, 58));
        button.setPadding(dp(context, 16), dp(context, 10), dp(context, 16), dp(context, 10));
        GradientDrawable surface = new GradientDrawable();
        surface.setColor(primary ? 0xff205747 : MINT);
        surface.setCornerRadius(dp(context, 16));
        button.setBackground(new android.graphics.drawable.RippleDrawable(
            android.content.res.ColorStateList.valueOf(0x241d5345), surface, null));
        box.addView(button, new LinearLayout.LayoutParams(-1, -2));
        button.setOnClickListener(view -> run.run());
        return button;
    }

    static EditText accountField(LinearLayout form, String label, int inputType) {
        Context context = form.getContext();
        TextView caption = text(form, label, 15, FOREST, false);
        EditText field = new EditText(context);
        field.setId(View.generateViewId());
        caption.setLabelFor(field.getId());
        field.setSingleLine();
        field.setInputType(inputType);
        field.setTextSize(16);
        field.setMinHeight(dp(context, 50));
        int inset = dp(context, 12);
        field.setPadding(inset, 0, inset, 0);
        android.graphics.drawable.GradientDrawable background = surface(context, 0xfff6f8f4, 12);
        background.setStroke(dp(context, 1), 0xffc4d4ca);
        field.setBackground(background);
        if ((inputType & InputType.TYPE_MASK_VARIATION) == InputType.TYPE_TEXT_VARIATION_PASSWORD) {
            FrameLayout passwordBox = new FrameLayout(context);
            field.setPaddingRelative(inset, 0, dp(context, 54), 0);
            field.setSaveEnabled(false);
            passwordBox.addView(field, new FrameLayout.LayoutParams(-1, -2));
            ImageButton toggle = new ImageButton(context);
            toggle.setImageResource(R.drawable.ic_password_show);
            toggle.setBackground(new android.graphics.drawable.RippleDrawable(
                android.content.res.ColorStateList.valueOf(0x241d5345),
                null, surface(context, MINT, 24)));
            toggle.setContentDescription("Şifreyi göster");
            toggle.setScaleType(ImageView.ScaleType.CENTER);
            passwordBox.addView(toggle, new FrameLayout.LayoutParams(
                dp(context, 48), dp(context, 48), Gravity.END | Gravity.CENTER_VERTICAL));
            toggle.setOnClickListener(view -> {
                boolean reveal = field.getTransformationMethod() instanceof PasswordTransformationMethod;
                int start = field.getSelectionStart();
                int end = field.getSelectionEnd();
                field.setTransformationMethod(reveal ? null : PasswordTransformationMethod.getInstance());
                if (start >= 0 && end >= 0) field.setSelection(start, end);
                toggle.setImageResource(reveal ? R.drawable.ic_password_hide : R.drawable.ic_password_show);
                toggle.setContentDescription(reveal ? "Şifreyi gizle" : "Şifreyi göster");
            });
            form.addView(passwordBox, new LinearLayout.LayoutParams(-1, -2));
        } else {
            form.addView(field, new LinearLayout.LayoutParams(-1, -2));
        }
        gap(form, 13);
        return field;
    }

    static Button back(LinearLayout box, String label, Runnable run) {
        Context context = box.getContext();
        Button button = action(box, label, false, run);
        button.setTextColor(0xff604524);
        button.setMinHeight(dp(context, 48));
        button.setCompoundDrawablesRelativeWithIntrinsicBounds(R.drawable.ic_entry_back, 0, 0, 0);
        button.setCompoundDrawablePadding(dp(context, 9));
        GradientDrawable shape = surface(context, 0xfff4e7d3, 14);
        shape.setStroke(dp(context, 1), 0xffdcc8aa);
        button.setBackground(new android.graphics.drawable.RippleDrawable(
            android.content.res.ColorStateList.valueOf(0x2b604524), shape, null));
        return button;
    }

    static GradientDrawable surface(Context context, int color, int radius) {
        GradientDrawable shape = new GradientDrawable();
        shape.setColor(color);
        shape.setCornerRadius(dp(context, radius));
        return shape;
    }

    static LinearLayout panel(LinearLayout parent) {
        Context context = parent.getContext();
        LinearLayout box = new LinearLayout(context);
        box.setOrientation(LinearLayout.VERTICAL);
        int inset = dp(context, 17);
        box.setPadding(inset, inset, inset, inset);
        box.setBackground(surface(context, PAPER, 26));
        parent.addView(box, new LinearLayout.LayoutParams(-1, -2));
        return box;
    }

    static void card(LinearLayout box, String title, String detail, int icon, boolean primary, Runnable run) {
        Context context = box.getContext();
        LinearLayout row = new LinearLayout(context);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setMinimumHeight(dp(context, 78));
        int inset = dp(context, 13);
        row.setPadding(inset, inset, inset, inset);
        GradientDrawable shape = surface(context, primary ? 0xff205747 : 0xfff2f6f0, 18);
        if (!primary) shape.setStroke(dp(context, 1), 0xffd5e2d9);
        row.setBackground(new android.graphics.drawable.RippleDrawable(
            android.content.res.ColorStateList.valueOf(0x391d5345), shape, null));

        ImageView symbol = new ImageView(context);
        symbol.setImageResource(icon);
        symbol.setColorFilter(primary ? PAPER : FOREST);
        symbol.setScaleType(ImageView.ScaleType.CENTER);
        symbol.setBackground(surface(context, primary ? 0xff3a7865 : MINT, 12));
        row.addView(symbol, dp(context, 42), dp(context, 42));

        LinearLayout copy = new LinearLayout(context);
        copy.setOrientation(LinearLayout.VERTICAL);
        copy.setPadding(dp(context, 12), 0, dp(context, 8), 0);
        row.addView(copy, new LinearLayout.LayoutParams(0, -2, 1));
        text(copy, title, 19, primary ? PAPER : FOREST, true);
        text(copy, detail, 14, primary ? MINT : 0xff4d665d, false);
        text(row, "›", 25, primary ? PAPER : FOREST, false);
        row.setFocusable(true);
        row.setOnClickListener(view -> run.run());
        row.setContentDescription(title + ". " + detail);
        for (int i = 0; i < row.getChildCount(); i++) {
            row.getChildAt(i).setImportantForAccessibility(android.view.View.IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS);
        }
        box.addView(row, new LinearLayout.LayoutParams(-1, -2));
    }

    static void brand(LinearLayout box) {
        Context context = box.getContext();
        LinearLayout row = new LinearLayout(context);
        row.setTag(BRAND_TAG);
        row.setGravity(Gravity.CENTER_VERTICAL);
        ImageView mark = new ImageView(context);
        mark.setImageResource(R.drawable.ikomt_mark);
        row.addView(mark, dp(context, 44), dp(context, 44));
        TextView name = text(row, "IKOMT Network", 21, PAPER, true);
        name.setPadding(dp(context, 10), 0, 0, 0);
        box.addView(row);
    }
}
