package net.ikomt.network;

import android.content.Context;
import android.content.res.ColorStateList;
import android.text.SpannableString;
import android.text.Spanned;
import android.text.TextPaint;
import android.text.method.LinkMovementMethod;
import android.text.style.ClickableSpan;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.LinearLayout;
import android.widget.TextView;

final class RegistrationLegal {
    static final String VERSION = "1.1";
    private final CheckBox membership;
    private final CheckBox notice;

    RegistrationLegal(LinearLayout form, boolean clinic) {
        String privacyLabel = "Gizlilik Politikası’nı";
        String termsLabel = "Üyelik Koşulları’nı";
        String noticeLabel = "KVKK Aydınlatma Metni’ni";

        SpannableString membershipText = new SpannableString(
            privacyLabel + " okudum ve " + termsLabel + " kabul ediyorum.");
        setDocumentLink(membershipText, privacyLabel, LegalReader.Document.PRIVACY);
        setDocumentLink(membershipText, termsLabel, LegalReader.Document.TERMS);
        membership = addCheckBox(form, membershipText);

        SpannableString noticeText = new SpannableString(noticeLabel + " okudum.");
        setDocumentLink(noticeText, noticeLabel, clinic ? LegalReader.Document.CLINIC : LegalReader.Document.NETWORK);
        notice = addCheckBox(form, noticeText);
        EntryViews.gap(form, 8);
    }

    boolean isAcknowledged() {
        return membership.isChecked() && notice.isChecked();
    }

    void bindCreateButton(Button create) {
        membership.setOnCheckedChangeListener((box, checked) -> updateCreateButton(create));
        notice.setOnCheckedChangeListener((box, checked) -> updateCreateButton(create));
        updateCreateButton(create);
    }

    void setEnabled(boolean enabled, Button create) {
        membership.setEnabled(enabled);
        notice.setEnabled(enabled);
        updateCreateButton(create);
    }

    private void updateCreateButton(Button create) {
        create.setEnabled(membership.isEnabled() && notice.isEnabled() && isAcknowledged());
        create.setAlpha(create.isEnabled() ? 1f : 0.45f);
    }

    private static CheckBox addCheckBox(LinearLayout form, SpannableString message) {
        Context context = form.getContext();
        LinearLayout row = new LinearLayout(context);
        row.setGravity(Gravity.TOP);
        form.addView(row, new LinearLayout.LayoutParams(-1, -2));

        CheckBox choice = new CheckBox(context);
        choice.setContentDescription(message.toString());
        choice.setButtonTintList(ColorStateList.valueOf(EntryViews.FOREST));
        int touchSize = EntryViews.dp(context, 48);
        row.addView(choice, new LinearLayout.LayoutParams(touchSize, touchSize));

        TextView text = new TextView(context);
        text.setTextSize(16);
        text.setTextColor(EntryViews.FOREST);
        text.setPadding(0, EntryViews.dp(context, 12), 0, EntryViews.dp(context, 8));
        text.setText(message);
        text.setMovementMethod(LinkMovementMethod.getInstance());
        row.addView(text, new LinearLayout.LayoutParams(0, -2, 1));
        return choice;
    }

    private static void setDocumentLink(SpannableString message, String label, LegalReader.Document document) {
        int start = message.toString().indexOf(label);
        message.setSpan(new ClickableSpan() {
            @Override
            public void onClick(View widget) {
                LegalReader.open(widget.getContext(), document);
            }

            @Override
            public void updateDrawState(TextPaint paint) {
                paint.setColor(EntryViews.FOREST);
                paint.setUnderlineText(true);
            }
        }, start, start + label.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
    }

}
