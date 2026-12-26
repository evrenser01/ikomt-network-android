package net.ikomt.network;

import android.app.Dialog;
import android.content.Context;
import android.graphics.drawable.ColorDrawable;
import android.net.Uri;
import android.text.Html;
import android.text.SpannableString;
import android.text.Spanned;
import android.text.TextPaint;
import android.text.method.LinkMovementMethod;
import android.text.style.ClickableSpan;
import android.text.style.URLSpan;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import org.json.JSONObject;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.Executors;
import java.util.concurrent.ExecutorService;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

final class LegalReader {
    private static final String API = "https://ikomt.net/wp-json/wp/v2/pages/";
    private static final int MUTED = 0xff4d665d;
    private static final int CARD = 0xfffffdf8;
    private static final int MAX_BYTES = 128 * 1024;
    private static final Pattern HEADING = Pattern.compile("<h[2-6]\\b[^>]*>(.*?)</h[2-6]>", Pattern.CASE_INSENSITIVE | Pattern.DOTALL);
    private static final ExecutorService LOADER = Executors.newFixedThreadPool(2);

    enum Document {
        PRIVACY(3509, "network-gizlilik-politikasi", "Gizlilik Politikası"),
        TERMS(3829, "uyelik-ve-kullanim-kosullari", "Üyelik ve Kullanım Koşulları"),
        CLINIC(3831, "clinic-danisan-gizlilik-ve-aydinlatma", "Danışan Hesabı Aydınlatma Metni"),
        NETWORK(3832, "kvkk-uyelik-aydinlatma-metni", "KVKK Üyelik Aydınlatma Metni"),
        COMMUNICATIONS(3830, "bildirim-ve-iletisim-tercihleri", "Bildirim ve İletişim Tercihleri"),
        SUPPORT(3535, "ikomt-network-destek", "IKOMT Destek");

        final int id;
        final String slug;
        final String title;

        Document(int id, String slug, String title) {
            this.id = id;
            this.slug = slug;
            this.title = title;
        }

        static Document fromLink(Uri link) {
            if (link == null || !"https".equalsIgnoreCase(link.getScheme())
                || (!"ikomt.net".equalsIgnoreCase(link.getHost())
                    && !"www.ikomt.net".equalsIgnoreCase(link.getHost()))) return null;
            String path = link.getPath();
            for (Document document : values()) {
                String documentPath = "/" + document.slug;
                if (documentPath.equals(path) || (documentPath + "/").equals(path)) return document;
            }
            return null;
        }
    }

    private LegalReader() {}

    static boolean openIfDocument(Context context, Uri link) {
        Document document = Document.fromLink(link);
        if (document == null) return false;
        open(context, document);
        return true;
    }

    static void open(Context context, Document document) {
        Dialog dialog = new Dialog(context);
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);
        LinearLayout layout = new LinearLayout(context);
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setBackgroundColor(EntryViews.PAPER);

        LinearLayout header = new LinearLayout(context);
        header.setOrientation(LinearLayout.VERTICAL);
        int inset = EntryViews.dp(context, 18);
        header.setPadding(inset, EntryViews.dp(context, 8), inset, inset);
        header.setBackgroundColor(EntryViews.FOREST);
        layout.addView(header, new LinearLayout.LayoutParams(-1, -2));
        TextView back = EntryViews.text(header, "‹  Geri", 16, EntryViews.PAPER, true);
        back.setMinHeight(EntryViews.dp(context, 48));
        back.setGravity(android.view.Gravity.CENTER_VERTICAL);
        back.setFocusable(true);
        back.setOnClickListener(view -> dialog.dismiss());
        TextView heading = EntryViews.text(header, document.title, 25, EntryViews.PAPER, true);
        if (android.os.Build.VERSION.SDK_INT >= 28) heading.setAccessibilityHeading(true);

        ScrollView scroll = new ScrollView(context);
        scroll.setFillViewport(true);
        scroll.setClipToPadding(false);
        scroll.setPadding(inset, EntryViews.dp(context, 14), inset, inset);
        layout.addView(scroll, new LinearLayout.LayoutParams(-1, 0, 1));
        LinearLayout body = new LinearLayout(context);
        body.setOrientation(LinearLayout.VERTICAL);
        scroll.addView(body, new ScrollView.LayoutParams(-1, -2));

        dialog.setContentView(layout);
        Window window = dialog.getWindow();
        if (window != null) {
            window.setBackgroundDrawable(new ColorDrawable(EntryViews.PAPER));
            window.setStatusBarColor(EntryViews.FOREST);
            window.setNavigationBarColor(EntryViews.PAPER);
        }
        dialog.show();
        if (window != null) window.setLayout(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT);
        load(dialog, body, document);
    }

    private static void load(Dialog dialog, LinearLayout body, Document document) {
        body.removeAllViews();
        TextView status = EntryViews.text(body, "Metin yükleniyor…", 15, MUTED, false);
        status.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
        LOADER.execute(() -> {
            String html;
            try {
                html = fetch(document);
            } catch (Exception error) {
                html = null;
            }
            final String result = html;
            body.post(() -> {
                if (!dialog.isShowing()) return;
                body.removeAllViews();
                if (result == null) {
                    EntryViews.text(body, "Metin yüklenemedi.", 16, EntryViews.FOREST, true);
                    EntryViews.gap(body, 8);
                    EntryViews.action(body, "Tekrar dene", false, () -> load(dialog, body, document));
                    return;
                }
                render(body, result);
            });
        });
    }

    private static String fetch(Document document) throws Exception {
        HttpURLConnection connection = (HttpURLConnection) new URL(API + document.id + "?_fields=content").openConnection();
        connection.setInstanceFollowRedirects(false);
        connection.setConnectTimeout(8000);
        connection.setReadTimeout(12000);
        connection.setRequestProperty("Accept", "application/json");
        try {
            if (connection.getResponseCode() != 200) throw new IOException("Belge yüklenemedi.");
            try (InputStream source = connection.getInputStream();
                    ByteArrayOutputStream buffer = new ByteArrayOutputStream()) {
                byte[] bytes = new byte[4096];
                int count;
                while ((count = source.read(bytes)) != -1) {
                    if (buffer.size() + count > MAX_BYTES) throw new IOException("Belge çok uzun.");
                    buffer.write(bytes, 0, count);
                }
                String html = new JSONObject(new String(buffer.toByteArray(), StandardCharsets.UTF_8))
                    .getJSONObject("content").getString("rendered");
                if (html.trim().isEmpty()) throw new IOException("Belge boş.");
                return html;
            }
        } finally {
            connection.disconnect();
        }
    }

    private static void render(LinearLayout body, String html) {
        Matcher headings = HEADING.matcher(html);
        String title = "";
        int position = 0;
        while (headings.find()) {
            addCard(body, title, html.substring(position, headings.start()));
            title = plain(headings.group(1));
            position = headings.end();
        }
        addCard(body, title, html.substring(position));
    }

    private static void addCard(LinearLayout body, String title, String html) {
        SpannableString copy = new SpannableString(Html.fromHtml(html.trim(), Html.FROM_HTML_MODE_COMPACT));
        int end = copy.length();
        while (end > 0 && Character.isWhitespace(copy.charAt(end - 1))) end--;
        if (title.isEmpty() && end == 0) return;
        LinearLayout card = EntryViews.panel(body);
        card.setBackground(EntryViews.surface(body.getContext(), CARD, 16));
        if (!title.isEmpty()) {
            TextView heading = EntryViews.text(card, title, 17, EntryViews.FOREST, true);
            if (android.os.Build.VERSION.SDK_INT >= 28) heading.setAccessibilityHeading(true);
            EntryViews.gap(card, 5);
        }
        for (URLSpan link : copy.getSpans(0, end, URLSpan.class)) {
            int start = copy.getSpanStart(link);
            int finish = copy.getSpanEnd(link);
            copy.removeSpan(link);
            Document target = Document.fromLink(Uri.parse(link.getURL()));
            if (target == null) continue;
            copy.setSpan(new ClickableSpan() {
                @Override public void onClick(View view) {
                    open(view.getContext(), target);
                }

                @Override public void updateDrawState(TextPaint paint) {
                    paint.setColor(EntryViews.FOREST);
                    paint.setUnderlineText(true);
                }
            }, start, Math.min(finish, end), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        }
        if (end > 0) {
            TextView paragraph = EntryViews.text(card, "", 15, MUTED, false);
            paragraph.setLineSpacing(EntryViews.dp(body.getContext(), 4), 1f);
            paragraph.setText(copy.subSequence(0, end));
            paragraph.setMovementMethod(LinkMovementMethod.getInstance());
        }
        EntryViews.gap(body, 8);
    }

    private static String plain(String html) {
        return Html.fromHtml(html, Html.FROM_HTML_MODE_COMPACT).toString().trim();
    }
}
