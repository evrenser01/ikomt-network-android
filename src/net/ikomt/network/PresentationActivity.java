package net.ikomt.network;

import android.app.Activity;
import android.graphics.Bitmap;
import android.graphics.Color;
import android.graphics.pdf.PdfRenderer;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.ParcelFileDescriptor;
import android.view.Gravity;
import android.view.WindowInsets;
import android.view.WindowManager;
import android.webkit.CookieManager;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.io.BufferedInputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.URL;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import javax.net.ssl.HttpsURLConnection;

public final class PresentationActivity extends Activity {
    private static final long MAX_PDF_BYTES = 55L * 1024 * 1024;
    private final ExecutorService worker = Executors.newSingleThreadExecutor();
    private PdfRenderer renderer;
    private ImageView image;
    private TextView status;
    private Button previous;
    private Button next;
    private int pageIndex;
    private int pageCount;

    static boolean isPresentation(Uri uri) {
        return uri != null && "https".equals(uri.getScheme()) && "ikomt.net".equals(uri.getHost())
            && (uri.getPort() == -1 || uri.getPort() == 443) && uri.getUserInfo() == null
            && "/wp-admin/admin-post.php".equals(uri.getPath())
            && "ikomt_download_classroom_material".equals(uri.getQueryParameter("action"))
            && uri.getQueryParameter("material_id") != null
            && uri.getQueryParameter("material_id").matches("[1-9][0-9]{0,14}");
    }

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_SECURE);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(0xff0f2620);
        root.setOnApplyWindowInsetsListener((view, insets) -> {
            if (Build.VERSION.SDK_INT >= 30) {
                android.graphics.Insets safe = insets.getInsets(WindowInsets.Type.systemBars()
                    | WindowInsets.Type.displayCutout());
                view.setPadding(safe.left, safe.top, safe.right, safe.bottom);
            } else {
                view.setPadding(insets.getSystemWindowInsetLeft(), insets.getSystemWindowInsetTop(),
                    insets.getSystemWindowInsetRight(), insets.getSystemWindowInsetBottom());
            }
            return insets;
        });

        LinearLayout header = new LinearLayout(this);
        header.setGravity(Gravity.CENTER_VERTICAL);
        header.setPadding(dp(12), dp(8), dp(14), dp(8));
        header.setBackgroundColor(0xff173c2e);
        Button close = control("Geri");
        close.setContentDescription("Sunumu kapat");
        close.setOnClickListener(view -> finish());
        header.addView(close, new LinearLayout.LayoutParams(dp(72), dp(44)));
        TextView title = new TextView(this);
        title.setText("Ders sunumu");
        title.setGravity(Gravity.CENTER);
        title.setTextColor(Color.WHITE);
        title.setTextSize(17);
        title.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        header.addView(title, new LinearLayout.LayoutParams(0, -2, 1));
        header.addView(new android.view.View(this), new LinearLayout.LayoutParams(dp(72), 1));
        root.addView(header);

        image = new ImageView(this);
        image.setScaleType(ImageView.ScaleType.FIT_CENTER);
        image.setPadding(dp(10), dp(10), dp(10), dp(10));
        root.addView(image, new LinearLayout.LayoutParams(-1, 0, 1));

        LinearLayout pages = new LinearLayout(this);
        pages.setGravity(Gravity.CENTER_VERTICAL);
        pages.setPadding(dp(12), dp(8), dp(12), dp(8));
        pages.setBackgroundColor(0xff173c2e);
        previous = control("Önceki");
        previous.setContentDescription("Önceki sayfa");
        previous.setOnClickListener(view -> showPage(pageIndex - 1));
        next = control("Sonraki");
        next.setContentDescription("Sonraki sayfa");
        next.setOnClickListener(view -> showPage(pageIndex + 1));
        status = new TextView(this);
        status.setGravity(Gravity.CENTER);
        status.setTextColor(0xffdeefe2);
        status.setTextSize(13);
        status.setText("Sunum yükleniyor…");
        pages.addView(previous, new LinearLayout.LayoutParams(dp(82), dp(44)));
        pages.addView(status, new LinearLayout.LayoutParams(0, -2, 1));
        pages.addView(next, new LinearLayout.LayoutParams(dp(82), dp(44)));
        root.addView(pages);
        setContentView(root);
        root.requestApplyInsets();
        updateControls(false);

        Uri url = getIntent().getData();
        if (!isPresentation(url)) {
            status.setText("Sunum bağlantısı geçersiz.");
            return;
        }
        String cookies = CookieManager.getInstance().getCookie(url.toString());
        if (cookies == null || cookies.isEmpty()) {
            status.setText("Sunum için uygulamadaki oturumunuzu yenileyin.");
            return;
        }
        String agent = getIntent().getStringExtra("user_agent");
        worker.execute(() -> {
            try {
                renderer = fetchDocument(url, cookies, agent);
                int count = renderer.getPageCount();
                if (count < 1) throw new IOException("Empty PDF");
                runOnUiThread(() -> {
                    if (isFinishing() || isDestroyed()) return;
                    pageCount = count;
                    showPage(state == null ? 0 : Math.min(state.getInt("page"), count - 1));
                });
            } catch (IOException | RuntimeException exception) {
                runOnUiThread(() -> {
                    if (!isDestroyed()) {
                        status.setText("Sunum açılmadı. Dersi kapatıp yeniden açarak tekrar deneyin.");
                    }
                });
            }
        });
    }

    private PdfRenderer fetchDocument(Uri url, String cookies, String agent) throws IOException {
        File file = File.createTempFile("ikomt-slide-", ".pdf", getCacheDir());
        try {
            HttpsURLConnection request = (HttpsURLConnection) new URL(url.toString()).openConnection();
            try {
                request.setInstanceFollowRedirects(false);
                request.setUseCaches(false);
                request.setConnectTimeout(12000);
                request.setReadTimeout(15000);
                request.setRequestProperty("Cookie", cookies);
                request.setRequestProperty("Accept", "application/pdf");
                if (agent != null) request.setRequestProperty("User-Agent", agent);
                if (request.getResponseCode() != 200) throw new IOException("PDF unavailable");
                try (InputStream input = new BufferedInputStream(request.getInputStream());
                     FileOutputStream output = new FileOutputStream(file)) {
                    for (byte marker : new byte[]{'%', 'P', 'D', 'F', '-'}) {
                        if (input.read() != marker) throw new IOException("Not a PDF");
                        output.write(marker);
                    }
                    byte[] buffer = new byte[32768];
                    long bytes = 5;
                    int read;
                    while ((read = input.read(buffer)) != -1) {
                        if ((bytes += read) > MAX_PDF_BYTES || Thread.currentThread().isInterrupted()) {
                            throw new IOException("PDF download stopped");
                        }
                        output.write(buffer, 0, read);
                    }
                }
            } finally {
                request.disconnect();
            }
            ParcelFileDescriptor descriptor = ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY);
            try {
                return new PdfRenderer(descriptor);
            } catch (IOException | RuntimeException exception) {
                descriptor.close();
                throw exception;
            }
        } finally {
            if (!file.delete() && file.exists()) file.deleteOnExit();
        }
    }

    private void showPage(int index) {
        if (index < 0 || index >= pageCount) return;
        pageIndex = index;
        updateControls(false);
        status.setText((index + 1) + " / " + pageCount);
        int width = Math.min(getResources().getDisplayMetrics().widthPixels * 2, 2048);
        worker.execute(() -> {
            try (PdfRenderer.Page page = renderer.openPage(index)) {
                float scale = Math.min((float) width / page.getWidth(), 2500f / page.getHeight());
                Bitmap bitmap = Bitmap.createBitmap(Math.max(1, Math.round(page.getWidth() * scale)),
                    Math.max(1, Math.round(page.getHeight() * scale)), Bitmap.Config.ARGB_8888);
                bitmap.eraseColor(Color.WHITE);
                page.render(bitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY);
                runOnUiThread(() -> {
                    if (isFinishing() || isDestroyed()) {
                        bitmap.recycle();
                        return;
                    }
                    image.setImageBitmap(bitmap);
                    updateControls(true);
                });
            } catch (RuntimeException exception) {
                runOnUiThread(() -> {
                    if (!isDestroyed()) {
                        status.setText("Bu sayfa görüntülenemedi.");
                        updateControls(true);
                    }
                });
            }
        });
    }

    private int dp(float value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }

    private Button control(String label) {
        Button button = new Button(this);
        button.setText(label);
        button.setAllCaps(false);
        button.setTextSize(13);
        button.setTextColor(0xffe2f4e6);
        button.setPadding(0, 0, 0, 0);
        GradientDrawable background = new GradientDrawable();
        background.setColor(0xff245741);
        background.setCornerRadius(dp(10));
        button.setBackground(background);
        return button;
    }

    private void updateControls(boolean enabled) {
        previous.setEnabled(enabled && pageIndex > 0);
        next.setEnabled(enabled && pageIndex + 1 < pageCount);
        previous.setAlpha(previous.isEnabled() ? 1f : .45f);
        next.setAlpha(next.isEnabled() ? 1f : .45f);
    }

    @Override
    protected void onSaveInstanceState(Bundle state) {
        state.putInt("page", pageIndex);
        super.onSaveInstanceState(state);
    }

    @Override
    protected void onDestroy() {
        worker.execute(() -> {
            if (renderer != null) renderer.close();
        });
        worker.shutdown();
        super.onDestroy();
    }
}
