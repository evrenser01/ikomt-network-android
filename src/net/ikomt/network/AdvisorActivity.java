package net.ikomt.network;

import android.app.Activity;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.text.InputType;
import android.text.TextUtils;
import android.text.InputFilter;
import android.text.method.DigitsKeyListener;
import org.json.JSONObject;
import org.json.JSONException;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import android.view.Gravity;
import android.widget.EditText;
import android.widget.Button;
import android.view.View;
import android.widget.ImageView;
import java.io.InputStream;
import java.net.URL;
import java.net.HttpURLConnection;
import java.util.concurrent.Executors;
import java.util.concurrent.ExecutorService;
import android.app.AlertDialog;
import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.net.Uri;
import android.webkit.WebResourceError;
import android.webkit.WebResourceRequest;
import android.webkit.WebResourceResponse;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.os.Bundle;
import android.view.WindowInsets;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import static net.ikomt.network.EntryViews.*;

public final class AdvisorActivity extends Activity {
    static final String OPEN_NETWORK_DIRECTORY = "net.ikomt.network.OPEN_NETWORK_DIRECTORY";
    private static final String DIRECTORY_PATH = "/fizyoterapist-bulmak-istiyorum/";
    private static final Uri PODCAST = Uri.parse("https://ikomt.net/podcast/");
    private static final String BOOKING_TAP = "/ikomt-app/clinic-booking/";
    private static final String BOOKING_FORM = "#ikcap-randevu .ikcap-public";
    private static final String EMBEDDED_STYLE = "(()=>{"
        + "if(location.origin!=='https://ikomt.net')return false;"
        + "const style=document.createElement('style');"
        + "style.textContent='#main-header,#mobile-header,#masthead,#site-header,#colophon,"
        + "header.site-header,footer.site-footer,[role=banner],.site-branding,.site-logo,"
        + "#ikomt-panel-nav,#ikomt-android-topbar,.chaty-widget,.chaty-widget-container"
        + "{display:none!important}html,body{margin:0!important;padding:0!important;"
        + "background:#faf7ef!important}.site{padding-top:0!important}';"
        + "if(/^[/]podcast(?:[/]|$)/.test(location.pathname)){"
        + "document.documentElement.classList.add('ikp-app');"
        + "document.querySelectorAll('#ikomt-podcast .pod-player').forEach(card=>{"
        + "if(card.querySelector('.ikp-list .ikp-card'))card.classList.add('ikomt-mobile-episodes')});"
        + "style.textContent+='#ikomt-podcast{max-width:100%!important;margin:12px auto!important;"
        + "padding:0 12px!important}#ikomt-podcast .pod-intro{display:none!important}"
        + "#ikomt-podcast .pod-grid{display:grid!important;grid-template-columns:minmax(0,1fr)!important;"
        + "gap:14px!important;margin:0!important}#ikomt-podcast .pod-player{min-width:0!important;"
        + "padding:15px!important;border-radius:18px!important;box-shadow:none!important}"
        + "#ikomt-podcast .ikomt-mobile-episodes>iframe,"
        + "#ikomt-podcast .ikomt-mobile-episodes>.pod-latest,"
        + "#ikomt-podcast .ikomt-mobile-episodes>.pod-external{display:none!important}"
        + "#ikomt-podcast .ikp-actions>*{min-width:0!important}';}"
        + "document.head.append(style);return true})()";
    private static final String[] PROVINCES = {
        "Adana", "Adıyaman", "Afyonkarahisar", "Ağrı", "Aksaray", "Amasya", "Ankara",
        "Antalya", "Ardahan", "Artvin", "Aydın", "Balıkesir", "Bartın", "Batman",
        "Bayburt", "Bilecik", "Bingöl", "Bitlis", "Bolu", "Burdur", "Bursa",
        "Çanakkale", "Çankırı", "Çorum", "Denizli", "Diyarbakır", "Düzce", "Edirne",
        "Elazığ", "Erzincan", "Erzurum", "Eskişehir", "Gaziantep", "Giresun",
        "Gümüşhane", "Hakkâri", "Hatay", "Iğdır", "Isparta", "İstanbul", "İzmir",
        "Kahramanmaraş", "Karabük", "Karaman", "Kars", "Kastamonu", "Kayseri",
        "Kırıkkale", "Kırklareli", "Kırşehir", "Kilis", "Kocaeli", "Konya", "Kütahya",
        "Malatya", "Manisa", "Mardin", "Mersin", "Muğla", "Muş", "Nevşehir", "Niğde",
        "Ordu", "Osmaniye", "Rize", "Sakarya", "Samsun", "Siirt", "Sinop", "Sivas",
        "Şanlıurfa", "Şırnak", "Tekirdağ", "Tokat", "Trabzon", "Tunceli", "Uşak",
        "Van", "Yalova", "Yozgat", "Zonguldak"
    };
    private LiveTherapistDirectory directory;
    private FrameLayout registrationGlow;
    private FrameLayout root;
    private LinearLayout content;
    private String city;
    private ScrollView scroll;
    private LinearLayout shell;
    private FrameLayout body;
    private View header;
    private View footer;
    private WebView inlinePage;
    private Runnable pageBack;
    private Runnable detailsBack;
    private boolean fromNetwork;
    private String screen;
    private String sessionToken;
    private String displayName;
    private final ExecutorService registration = Executors.newSingleThreadExecutor();
    private final ExecutorService photos = Executors.newFixedThreadPool(3);

    @Override
    public void onCreate(Bundle state) {
        super.onCreate(state);
        root = new FrameLayout(this);
        root.setBackgroundColor(PAPER);
        root.setOnApplyWindowInsetsListener((view, insets) -> {
            if (android.os.Build.VERSION.SDK_INT >= 30) {
                android.graphics.Insets safe = insets.getInsets(WindowInsets.Type.systemBars()
                    | WindowInsets.Type.displayCutout());
                view.setPadding(safe.left, safe.top, safe.right, safe.bottom);
            } else {
                view.setPadding(insets.getSystemWindowInsetLeft(), insets.getSystemWindowInsetTop(),
                    insets.getSystemWindowInsetRight(), insets.getSystemWindowInsetBottom());
            }
            return insets;
        });
        scroll = new ScrollView(this);
        content = column(this, scroll);
        registrationGlow = new FrameLayout(this);
        LaunchTransition.addSettledGlow(registrationGlow);
        root.addView(registrationGlow, new FrameLayout.LayoutParams(-1, -1));
        shell = new LinearLayout(this);
        shell.setOrientation(LinearLayout.VERTICAL);
        body = new FrameLayout(this);
        body.addView(scroll, new FrameLayout.LayoutParams(-1, -1));
        shell.addView(body, new LinearLayout.LayoutParams(-1, 0, 1));
        root.addView(shell, new FrameLayout.LayoutParams(-1, -1));
        setContentView(root);
        root.requestApplyInsets();
        directory = new LiveTherapistDirectory(root);
        city = getPreferences(MODE_PRIVATE).getString("city", "");
        Uri destination = getIntent().getData();
        fromNetwork = OPEN_NETWORK_DIRECTORY.equals(getIntent().getAction())
            && isTherapistDestination(destination);
        if (fromNetwork) {
            String requestedCity = destination.getQueryParameter("ikhs_city");
            if (requestedCity != null && java.util.Arrays.asList(PROVINCES).contains(requestedCity)) saveCity(requestedCity);
            if (isTherapistProfile(destination)) {
                openInline(destination, "Terapist profili", this::finish);
            } else {
                showDirectory();
            }
        } else if (ClinicSessionStore.hasSession(this)) {
            restoreClinicSession();
        } else if (state != null && "registration".equals(state.getString("screen"))) {
            showRegistration();
        } else {
            showAdvisorLogin();
        }
    }

    private void changeScreen(String view, boolean dark) {
        directory.close();
        closeInline();
        clearChrome();
        screen = view;
        int barColor = dark ? FOREST : PAPER;
        root.setBackgroundColor(barColor);
        getWindow().setStatusBarColor(barColor);
        getWindow().setNavigationBarColor(barColor);
        int flags = dark ? 0 : View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR;
        if (!dark && android.os.Build.VERSION.SDK_INT >= 26) flags |= View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR;
        getWindow().getDecorView().setSystemUiVisibility(flags);
        registrationGlow.setVisibility(dark ? View.VISIBLE : View.GONE);
        content.removeAllViews();
        scroll.scrollTo(0, 0);
    }

    private LinearLayout accountPanel(String title, String detail) {
        content.setFocusableInTouchMode(true);
        content.requestFocus();
        brand(content);
        gap(content, 34);
        text(content, title, 31, PAPER, true);
        text(content, "IKOMT Clinic", 16, MINT, false);
        gap(content, 22);
        LinearLayout form = panel(content);
        if (detail != null) {
            text(form, detail, 21, FOREST, true);
            gap(form, 12);
        }
        return form;
    }

    private void showAdvisorLogin() {
        changeScreen("login", true);
        LinearLayout form = accountPanel("Danışan girişi", null);
        LoginSuccessAnimation loginAnimation = new LoginSuccessAnimation(form);
        EditText identifier = accountField(form, "Kullanıcı adı veya e-posta",
            InputType.TYPE_CLASS_TEXT);
        identifier.setHint("ornek@eposta.com");
        identifier.setCompoundDrawablesRelativeWithIntrinsicBounds(R.drawable.ic_input_user, 0, 0, 0);
        identifier.setCompoundDrawablePadding(EntryViews.dp(this, 10));
        EditText password = accountField(form, "Şifre",
            InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD);
        password.setHint("Şifrenizi girin");
        password.setCompoundDrawablesRelativeWithIntrinsicBounds(R.drawable.ic_input_lock, 0, 0, 0);
        password.setCompoundDrawablePadding(EntryViews.dp(this, 10));
        if (android.os.Build.VERSION.SDK_INT >= 26) {
            identifier.setAutofillHints(View.AUTOFILL_HINT_USERNAME, View.AUTOFILL_HINT_EMAIL_ADDRESS);
            password.setImportantForAutofill(View.IMPORTANT_FOR_AUTOFILL_NO);
        }
        TextView forgot = text(form, "Şifremi unuttum", 14, FOREST, true);
        forgot.setGravity(Gravity.END);
        forgot.setPadding(0, EntryViews.dp(this, 4), 0, EntryViews.dp(this, 14));
        forgot.setOnClickListener(v -> showPasswordReset(identifier.getText().toString().trim()));

        TextView status = new TextView(this);
        status.setTextColor(FOREST);
        status.setTextSize(14);
        status.setVisibility(View.GONE);
        status.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
        Button login = action(form, "Giriş yap", true, () -> {});
        login.setGravity(Gravity.CENTER);
        login.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);

        android.graphics.drawable.GradientDrawable activeBtn = new android.graphics.drawable.GradientDrawable();
        activeBtn.setColor(FOREST);
        activeBtn.setCornerRadius(EntryViews.dp(this, 14));
        android.graphics.drawable.GradientDrawable idleBtn = new android.graphics.drawable.GradientDrawable();
        idleBtn.setColor(0xffeaeee9);
        idleBtn.setCornerRadius(EntryViews.dp(this, 14));

        Runnable syncState = () -> {
            String u = identifier.getText().toString().trim();
            String p = password.getText().toString();
            float prog = 0f;
            if (!u.isEmpty()) prog += Math.min(0.5f, u.length() / 12f * 0.5f);
            if (!p.isEmpty()) prog += Math.min(0.5f, p.length() / 6f * 0.5f);
            if (!u.isEmpty() && !p.isEmpty()) prog = 1f;
            loginAnimation.setInputProgress(prog);
            boolean ready = !u.isEmpty() && !p.isEmpty();
            login.setEnabled(ready);
            login.setBackground(ready ? activeBtn : idleBtn);
            login.setTextColor(ready ? 0xffffffff : 0xff8c9c94);
        };
        android.text.TextWatcher watcher = new android.text.TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) { syncState.run(); }
            @Override public void afterTextChanged(android.text.Editable s) {}
        };
        identifier.addTextChangedListener(watcher);
        password.addTextChangedListener(watcher);
        syncState.run();

        login.setOnClickListener(view -> {
            String identity = identifier.getText().toString().trim();
            if (identity.isEmpty()) {
                identifier.setError("Adınızı, kullanıcı adınızı veya e-posta adresinizi girin.");
                identifier.requestFocus();
                return;
            }
            String secret = password.getText().toString();
            if (secret.isEmpty()) {
                password.setError("Şifrenizi girin.");
                password.requestFocus();
                return;
            }
            getSystemService(android.view.inputmethod.InputMethodManager.class)
                .hideSoftInputFromWindow(form.getWindowToken(), 0);
            login.setEnabled(false);
            loginAnimation.show();
            status.setVisibility(View.GONE);
            login.setText("Giriş yapılıyor…");
            registration.execute(() -> {
                JSONObject response = registry("session/login", fields("identity", identity, "password", secret));
                runOnUiThread(() -> {
                    if (isFinishing() || isDestroyed() || !login.isAttachedToWindow()) return;
                    if (openClinicSession(response, showPanel -> {
                        password.getText().clear();
                        login.setText("Giriş doğrulandı");
                        loginAnimation.play(showPanel);
                    })) return;
                    loginAnimation.reset();
                    syncState.run();
                    login.setText("Giriş yap");
                    status.setText(response.optString("message", "Giriş tamamlanamadı."));
                    status.setVisibility(View.VISIBLE);
                });
            });
        });
        form.addView(status);
        gap(form, 18);
        TextView registerLink = new TextView(this);
        android.text.SpannableString regText = new android.text.SpannableString("Hesabım yok, kayıt ol");
        regText.setSpan(new android.text.style.UnderlineSpan(), 13, regText.length(), 0);
        regText.setSpan(new android.text.style.StyleSpan(android.graphics.Typeface.BOLD), 13, regText.length(), 0);
        registerLink.setText(regText);
        registerLink.setTextColor(FOREST);
        registerLink.setTextSize(14);
        registerLink.setGravity(Gravity.CENTER);
        registerLink.setPadding(0, EntryViews.dp(this, 6), 0, EntryViews.dp(this, 14));
        registerLink.setOnClickListener(v -> showRegistration());
        form.addView(registerLink, new LinearLayout.LayoutParams(-1, -2));

        Button backBtn = EntryViews.back(form, "Geri · Giriş seçimi", this::finish);
        android.graphics.drawable.GradientDrawable backBg = new android.graphics.drawable.GradientDrawable();
        backBg.setColor(0xfff1f4f0);
        backBg.setStroke(EntryViews.dp(this, 1), 0xffcfd9d3);
        backBg.setCornerRadius(EntryViews.dp(this, 14));
        backBtn.setBackground(backBg);
        backBtn.setTextColor(FOREST);
        backBtn.setGravity(Gravity.CENTER);
    }

    private void showPasswordReset(String initialEmail) {
        changeScreen("reset-password", true);
        LinearLayout form = accountPanel("Şifremi unuttum", null);
        EditText email = accountField(form, "E-posta adresiniz",
            InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS);
        if (android.util.Patterns.EMAIL_ADDRESS.matcher(initialEmail).matches()) email.setText(initialEmail);
        TextView status = text(form, "", 14, FOREST, false);
        status.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
        Button send = action(form, "Sıfırlama bağlantısı iste", true, () -> {});
        send.setGravity(Gravity.CENTER);
        send.setOnClickListener(view -> {
            String address = email.getText().toString().trim();
            if (address.length() > 254 || !android.util.Patterns.EMAIL_ADDRESS.matcher(address).matches()) {
                email.setError("Geçerli bir e-posta adresi girin.");
                email.requestFocus();
                return;
            }
            send.setEnabled(false);
            getSystemService(android.view.inputmethod.InputMethodManager.class)
                .hideSoftInputFromWindow(form.getWindowToken(), 0);
            status.setText("İstek gönderiliyor…");
            registration.execute(() -> {
                JSONObject response = registry("session/reset-password", fields("email", address));
                runOnUiThread(() -> {
                    if (!send.isAttachedToWindow()) return;
                    send.setEnabled(true);
                    status.setText(response.optBoolean("accepted")
                        ? "Bu adres bir danışan hesabına kayıtlıysa şifre sıfırlama bağlantısı e-postanıza gelir."
                        : response.optString("message", "Sıfırlama isteği tamamlanamadı."));
                });
            });
        });
        gap(form, 8);
        EntryViews.back(form, "Geri · Danışan girişi", this::showAdvisorLogin);
    }

    private void showRegistration() {
        changeScreen("registration", true);
        LinearLayout form = accountPanel("Danışan kaydı", "Hesap bilgileri");
        EditText name = accountField(form, "Ad soyad", InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_WORDS);
        EditText email = accountField(form, "E-posta", InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS);
        EditText password = accountField(form, "Şifre oluştur", InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD);
        password.setHint("En az 8 karakter");
        if (android.os.Build.VERSION.SDK_INT >= 26) {
            form.setImportantForAutofill(View.IMPORTANT_FOR_AUTOFILL_NO_EXCLUDE_DESCENDANTS);
        }
        RegistrationLegal legal = new RegistrationLegal(form, true);
        TextView status = text(form, "", 14, FOREST, false);
        status.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
        Button create = action(form, "Hesabımı oluştur", true, () -> {});
        create.setGravity(Gravity.CENTER);
        legal.bindCreateButton(create);
        create.setOnClickListener(view -> {
            if (!legal.isAcknowledged()) return;
            String fullName = name.getText().toString().trim();
            String address = email.getText().toString().trim();
            String secret = password.getText().toString();
            if (fullName.isEmpty() || fullName.getBytes(StandardCharsets.UTF_8).length > 160) {
                name.setError("Adınızı ve soyadınızı kontrol edin.");
                return;
            }
            if (address.length() > 254 || !android.util.Patterns.EMAIL_ADDRESS.matcher(address).matches()) {
                email.setError("Geçerli bir e-posta adresi girin.");
                return;
            }
            int bytes = secret.getBytes(StandardCharsets.UTF_8).length;
            if (secret.length() < 8 || bytes > 72) {
                password.setError("En az 8 karakterli ve en çok 72 baytlık bir şifre girin.");
                return;
            }
            getSystemService(android.view.inputmethod.InputMethodManager.class)
                .hideSoftInputFromWindow(form.getWindowToken(), 0);
            legal.setEnabled(false, create);
            status.setText("Doğrulama kodu isteniyor…");
            registration.execute(() -> {
                JSONObject response = registry("registration/start-with-legal", fields(
                    "email", address, "legal_version", RegistrationLegal.VERSION,
                    "notice_acknowledged", "1", "privacy_acknowledged", "1", "terms_accepted", "1",
                    "marketing_email_requested", "0"));
                runOnUiThread(() -> {
                    if (!create.isAttachedToWindow()) return;
                    legal.setEnabled(true, create);
                    String challenge = response.optString("challenge");
                    if (!challenge.matches("[a-f0-9]{48}")) {
                        status.setText(response.optString("message", "Doğrulama kodu gönderilemedi."));
                        return;
                    }
                    password.getText().clear();
                    showRegistrationVerification(fullName, address, secret, challenge);
                });
            });
        });
        gap(form, 8);
        EntryViews.back(form, "Geri · Danışan girişi", this::showAdvisorLogin);
    }

    private void showRegistrationVerification(String name, String email, String password, String challenge) {
        changeScreen("verify", true);
        LinearLayout form = accountPanel("Danışan kaydı", "E-postanızı doğrulayın");
        text(form, email, 15, FOREST, true);
        text(form, "E-posta adresinizi doğrulamak ve kaydı tamamlamak için size gönderilen 6 haneli kodu girin.", 14, FOREST, false);
        gap(form, 12);
        EditText code = accountField(form, "Doğrulama kodu", InputType.TYPE_CLASS_NUMBER);
        code.setKeyListener(DigitsKeyListener.getInstance("0123456789"));
        code.setFilters(new InputFilter[]{new InputFilter.LengthFilter(6)});
        TextView status = text(form, "", 14, FOREST, false);
        status.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
        Button verify = action(form, "Kodu doğrula", true, () -> {});
        verify.setGravity(Gravity.CENTER);
        verify.setOnClickListener(view -> {
            String value = code.getText().toString();
            if (value.length() != 6) {
                code.setError("6 haneli kodu girin.");
                return;
            }
            verify.setEnabled(false);
            status.setText("Kod doğrulanıyor…");
            registration.execute(() -> {
                JSONObject response = registry("registration/verify", fields(
                    "challenge", challenge, "code", value, "name", name, "password", password));
                JSONObject session = response.optBoolean("created")
                    ? registry("session/login", fields("identity", email, "password", password))
                    : new JSONObject();
                runOnUiThread(() -> {
                    if (!verify.isAttachedToWindow()) return;
                    verify.setEnabled(true);
                    if (!response.optBoolean("created")) {
                        status.setText(response.optString("message", "Kod doğrulanamadı."));
                        return;
                    }
                    getSystemService(android.view.inputmethod.InputMethodManager.class)
                        .hideSoftInputFromWindow(form.getWindowToken(), 0);
                    if (!openClinicSession(session)) {
                        showAdvisorLogin();
                        Toast.makeText(this, "Hesabınız oluşturuldu. E-posta adresinizle giriş yapabilirsiniz.",
                            Toast.LENGTH_LONG).show();
                    }
                });
            });
        });
        gap(form, 8);
        EntryViews.back(form, "Geri · Hesap bilgileri", this::showRegistration);
    }

    private static JSONObject fields(String... values) {
        JSONObject json = new JSONObject();
        try {
            for (int i = 0; i < values.length; i += 2) json.put(values[i], values[i + 1]);
        } catch (JSONException error) {
            throw new IllegalArgumentException("Kayıt alanı geçersiz.", error);
        }
        return json;
    }

    private JSONObject registry(String actionName, JSONObject payload) {
        HttpURLConnection request = null;
        try {
            URL endpoint = new URL("https://ikomt.net/wp-json/ikomt-clinic/v1/" + actionName);
            request = (HttpURLConnection) endpoint.openConnection();
            request.setInstanceFollowRedirects(false);
            request.setRequestMethod("POST");
            request.setConnectTimeout(8000);
            request.setReadTimeout(14000);
            request.setRequestProperty("Content-Type", "application/json; charset=UTF-8");
            request.setRequestProperty("Accept", "application/json");
            request.setDoOutput(true);
            byte[] bytes = payload.toString().getBytes(StandardCharsets.UTF_8);
            request.setFixedLengthStreamingMode(bytes.length);
            try (java.io.OutputStream output = request.getOutputStream()) {
                output.write(bytes);
            }
            int status = request.getResponseCode();
            if (status == 404) return fields("message", "Bu işlem sunucuda henüz etkin değil.");
            InputStream stream = status >= 400 ? request.getErrorStream() : request.getInputStream();
            if (stream == null) return fields("message", "Sunucudan yanıt alınamadı.");
            try (InputStream input = stream; ByteArrayOutputStream data = new ByteArrayOutputStream()) {
                byte[] buffer = new byte[1024];
                int count;
                while ((count = input.read(buffer)) != -1) {
                    if (data.size() + count > 16_384) throw new IOException("Yanıt çok uzun.");
                    data.write(buffer, 0, count);
                }
                JSONObject response = new JSONObject(data.toString("UTF-8"));
                if (status >= 200 && status < 300) return response;
                if ("session/login".equals(actionName) && status == 401
                        && !"ikomt_clinic_session".equals(response.optString("code"))) {
                    return fields("message", "Giriş yapılamadı. E-posta adresinizi ve şifrenizi kontrol edin.");
                }
                if ("ikomt_clinic_registration".equals(response.optString("code"))
                        || "ikomt_clinic_session".equals(response.optString("code"))) {
                    return fields("message", response.optString("message", "İstek tamamlanamadı."),
                        "status", Integer.toString(status));
                }
                return fields("message", "İşlem tamamlanamadı. Tekrar deneyin.");
            }
        } catch (IOException | JSONException error) {
            return fields("message", "Bağlantı kurulamadı. Biraz sonra tekrar deneyin.");
        } finally {
            if (request != null) request.disconnect();
        }
    }

    private void saveCity(String selectedCity) {
        city = selectedCity;
        getPreferences(MODE_PRIVATE).edit().putString("city", city).apply();
    }

    private void restoreClinicSession() {
        String token = ClinicSessionStore.load(this);
        if (token == null) {
            showAdvisorLogin();
            return;
        }
        changeScreen("resume-session", true);
        Runnable releaseLogo = LaunchTransition.holdForClinic(root);
        registration.execute(() -> {
            JSONObject saved = registry("account/profile", fields("session", token));
            runOnUiThread(() -> {
                if (isFinishing() || isDestroyed() || !"resume-session".equals(screen)) {
                    releaseLogo.run();
                    return;
                }
                if (saved.optBoolean("active")) {
                    sessionToken = token;
                    displayName = saved.optString("name");
                    showClinic();
                } else if ("401".equals(saved.optString("status"))) {
                    ClinicSessionStore.clear(this);
                    showAdvisorLogin();
                } else {
                    LinearLayout form = accountPanel("Danışan girişi", null);
                    text(form, saved.optString("message", "Bağlantı kurulamadı."), 15, FOREST, false);
                    gap(form, 12);
                    action(form, "Yeniden dene", true, this::restoreClinicSession);
                    gap(form, 8);
                    EntryViews.back(form, "Geri · Giriş seçimi", this::finish);
                }
                releaseLogo.run();
            });
        });
    }

    private boolean openClinicSession(JSONObject response) {
        return openClinicSession(response, Runnable::run);
    }

    private boolean openClinicSession(JSONObject response, java.util.function.Consumer<Runnable> transition) {
        String token = response.optString("session");
        if (!token.matches("[a-f0-9]{64}")) return false;
        sessionToken = token;
        displayName = response.optString("name");
        boolean saved = ClinicSessionStore.save(this, token);
        transition.accept(() -> {
            if (isFinishing() || isDestroyed()) return;
            showClinic();
            if (!saved) Toast.makeText(this, "Oturum cihazda saklanamadı.", Toast.LENGTH_SHORT).show();
        });
        return true;
    }

    private void signOut() {
        String token = sessionToken;
        sessionToken = null;
        displayName = null;
        ClinicSessionStore.clear(this);
        if (token != null) registration.execute(() -> registry("session/logout", fields("session", token)));
        showAdvisorLogin();
    }

    private void clearChrome() {
        if (header != null) shell.removeView(header);
        if (footer != null) shell.removeView(footer);
        header = null;
        footer = null;
    }

    private void addChrome(int tab) {
        header = ClinicChrome.header(this, fromNetwork, this::showNotifications, this::signOut);
        shell.addView(header, 0, new LinearLayout.LayoutParams(-1, dp(this, 67)));
        if (fromNetwork) return;
        footer = ClinicChrome.tabs(this, tab, this::showClinic, this::showModules, this::showAdvisorProfile);
        shell.addView(footer, new LinearLayout.LayoutParams(-1, dp(this, 67)));
    }

    private boolean openClinicScreen(String screenName, int tab) {
        if (sessionToken == null) {
            showAdvisorLogin();
            return false;
        }
        changeScreen(screenName, false);
        addChrome(tab);
        return true;
    }

    private void showClinic() {
        if (!openClinicScreen("clinic", 0)) return;
        LinearLayout welcome = panel(content);
        welcome.setBackground(surface(this, 0xffedf3e8, 22));
        text(welcome, "Danışan alanı", 14, 0xff4d665d, true);
        gap(welcome, 4);
        text(welcome, "Merhaba, " + displayName, 30, FOREST, true);
        gap(welcome, 12);
        ClinicChrome.city(welcome, city, () -> chooseCity(this::showClinic));
        gap(content, 22);
        text(content, "Bugün", 22, FOREST, true);
        gap(content, 10);
        addCareTiles(true, this::showClinic);
    }

    private void addCareTiles(boolean home, Runnable backTo) {
        ClinicChrome.tile(content, "Bugünkü randevularım", "Randevu detaylarını görüntüle",
            R.drawable.ic_clinic_calendar, home, false, () -> clinicAccount("Bugünkü randevularım", home, backTo));
        gap(content, 12);
        ClinicChrome.tile(content, "Egzersizlerim", "Egzersiz programına ulaş",
            R.drawable.ic_clinic_exercise, false, home, () -> clinicAccount("Egzersizlerim", home, backTo));
    }

    private void showModules() {
        if (!openClinicScreen("modules", 1)) return;
        text(content, "Modüller", 31, FOREST, true);
        gap(content, 20);
        addCareTiles(false, this::showModules);
        gap(content, 12);
        ClinicChrome.tile(content, "Terapist Bul", "Şehrindeki fizyoterapistleri keşfet",
            R.drawable.ic_clinic_search, false, false, this::showDirectory);
        gap(content, 12);
        ClinicChrome.tile(content, "Paketlerim", "Terapistlere göre paketler",
            R.drawable.ic_clinic_packages, false, false, this::showPackages);
        gap(content, 12);
        ClinicChrome.tile(content, "Podcast", "IKOMT podcast’lerini dinle",
            R.drawable.ic_clinic_headphones, false, false,
            () -> openInline(PODCAST, "Podcast", this::showModules));
    }

    private void showPackages() {
        if (!openClinicScreen("packages", 1)) return;
        back("Modüller", this::showModules);
        text(content, "Paketlerim", 31, FOREST, true);
        gap(content, 18);
        LinearLayout state = panel(content);
        text(state, "Paket bilgileri henüz bağlı değil", 18, FOREST, true);
        gap(state, 7);
        text(state, "Clinic kaydınız hesabınızla eşleştirildiğinde, terapistlerinize ait paketleri burada görebileceksiniz.",
            15, FOREST, false);
    }

    private void showAdvisorProfile() {
        if (!openClinicScreen("advisor-profile", 2)) return;
        text(content, "Profilim", 31, FOREST, true);
        gap(content, 14);
        LinearLayout profile = panel(content);
        profile.setBackground(EntryViews.surface(this, MINT, 22));
        text(profile, displayName, 23, FOREST, true);
        TextView email = text(profile, "", 14, 0xff4d665d, false);
        email.setVisibility(View.GONE);
        gap(profile, 10);
        ClinicChrome.city(profile, city, () -> chooseCity(this::showAdvisorProfile));
        String token = sessionToken;
        registration.execute(() -> {
            JSONObject profileInfo = registry("account/profile", fields("session", token));
            runOnUiThread(() -> {
                if (!email.isAttachedToWindow() || !token.equals(sessionToken)) return;
                if (profileInfo.optBoolean("active") && !profileInfo.optString("email").isEmpty()) {
                    email.setText(profileInfo.optString("email"));
                    email.setVisibility(View.VISIBLE);
                }
            });
        });

        gap(content, 18);
        text(content, "Hesap ayarları", 21, FOREST, true);
        gap(content, 8);
        LinearLayout settings = panel(content);
        ClinicChrome.profileRow(settings, "Kişisel bilgiler ve bildirimler", R.drawable.ic_entry_advisor,
            this::showAccountSettings, true);
        ClinicChrome.profileRow(settings, "Şifre değiştir", R.drawable.ic_clinic_lock,
            this::showChangePassword, false);

        gap(content, 18);
        text(content, "Üyelik ve gizlilik", 21, FOREST, true);
        gap(content, 8);
        LinearLayout legal = panel(content);
        addProfileDocument(legal, LegalReader.Document.PRIVACY, R.drawable.ic_clinic_shield, true);
        addProfileDocument(legal, LegalReader.Document.CLINIC, R.drawable.ic_clinic_doc, true);
        addProfileDocument(legal, LegalReader.Document.TERMS, R.drawable.ic_clinic_doc, true);
        addProfileDocument(legal, LegalReader.Document.COMMUNICATIONS, R.drawable.ic_clinic_bell, false);
        gap(content, 9);
        addProfileDocument(content, LegalReader.Document.SUPPORT, R.drawable.ic_clinic_headphones, false);
        gap(content, 8);
    }

    private void addProfileDocument(LinearLayout section, LegalReader.Document document, int icon, boolean divider) {
        ClinicChrome.profileRow(section, document.title, icon, () -> LegalReader.open(this, document), divider);
    }

    private void showAccountSettings() {
        if (!openClinicScreen("account-settings", 2)) return;
        back("Profilim", this::showAdvisorProfile);
        text(content, "Hesap Ayarları", 29, FOREST, true);
        gap(content, 18);
        LinearLayout form = panel(content);
        TextView status = text(form, "Hesap bilgileri yükleniyor…", 15, FOREST, false);
        status.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
        String token = sessionToken;
        registration.execute(() -> {
            JSONObject settings = registry("account/settings", fields("session", token));
            runOnUiThread(() -> {
                if (!status.isAttachedToWindow() || !token.equals(sessionToken)) return;
                if (!settings.has("first_name")) {
                    status.setText(settings.optString("message", "Hesap bilgileri yüklenemedi."));
                    gap(form, 10);
                    action(form, "Yeniden dene", false, this::showAccountSettings);
                    return;
                }
                form.removeView(status);
                renderAccountSettings(form, settings, token);
            });
        });
    }

    private void renderAccountSettings(LinearLayout form, JSONObject settings, String token) {
        text(form, "Kişisel bilgiler", 20, FOREST, true);
        gap(form, 10);
        int nameType = InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_WORDS;
        EditText first = accountField(form, "Ad", nameType);
        EditText last = accountField(form, "Soyad", nameType);
        first.setText(settings.optString("first_name"));
        last.setText(settings.optString("last_name"));
        String[] birthday = {settings.optString("birthday")};
        text(form, "Doğum tarihi", 15, FOREST, false);
        Button pick = action(form, birthdayLabel(birthday[0]), false, () -> {});
        pick.setOnClickListener(view -> {
            java.util.Calendar now = java.util.Calendar.getInstance();
            java.util.Calendar initial = (java.util.Calendar) now.clone();
            if (birthday[0].matches("[0-9]{4}-[0-9]{2}-[0-9]{2}")) {
                String[] parts = birthday[0].split("-");
                initial.set(Integer.parseInt(parts[0]), Integer.parseInt(parts[1]) - 1, Integer.parseInt(parts[2]));
            }
            android.app.DatePickerDialog dialog = new android.app.DatePickerDialog(this, (datepicker, year, month, day) -> {
                birthday[0] = String.format(java.util.Locale.ROOT, "%04d-%02d-%02d", year, month + 1, day);
                pick.setText(birthdayLabel(birthday[0]));
            }, initial.get(java.util.Calendar.YEAR), initial.get(java.util.Calendar.MONTH),
                initial.get(java.util.Calendar.DAY_OF_MONTH));
            java.util.Calendar minimum = java.util.Calendar.getInstance();
            minimum.clear();
            minimum.set(1900, java.util.Calendar.JANUARY, 1);
            dialog.getDatePicker().setMinDate(minimum.getTimeInMillis());
            dialog.getDatePicker().setMaxDate(now.getTimeInMillis());
            dialog.setButton(android.app.AlertDialog.BUTTON_NEUTRAL, "Tarihi kaldır", (sheet, button) -> {
                birthday[0] = "";
                pick.setText(birthdayLabel(""));
            });
            dialog.show();
        });
        gap(form, 14);
        text(form, "E-posta adresi", 15, FOREST, true);
        text(form, settings.optString("email"), 15, FOREST, false);
        gap(form, 22);
        text(form, "Bildirim ayarları", 20, FOREST, true);
        android.widget.Switch push = notificationSwitch(form, "Uygulama bildirimleri", settings.optBoolean("push"));
        android.widget.Switch mail = notificationSwitch(form, "E-posta bildirimleri", settings.optBoolean("email_notifications"));
        gap(form, 8);
        TextView status = text(form, "", 14, FOREST, false);
        status.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
        Button save = action(form, "Değişiklikleri kaydet", true, () -> {});
        save.setGravity(Gravity.CENTER);
        save.setOnClickListener(view -> {
            String givenName = first.getText().toString().trim();
            String familyName = last.getText().toString().trim();
            if (givenName.isEmpty()) {
                first.setError("Adınızı girin.");
                return;
            }
            JSONObject payload = fields("session", token, "first_name", givenName, "last_name", familyName,
                "birthday", birthday[0], "push", push.isChecked() ? "1" : "0",
                "email_notifications", mail.isChecked() ? "1" : "0");
            status.setText("Kaydediliyor…");
            save.setEnabled(false);
            registration.execute(() -> {
                JSONObject result = registry("account/settings/save", payload);
                runOnUiThread(() -> {
                    if (!token.equals(sessionToken)) return;
                    if (result.has("name")) displayName = result.optString("name");
                    if (!status.isAttachedToWindow()) return;
                    save.setEnabled(true);
                    status.setText(result.has("name") ? "Değişiklikler kaydedildi."
                        : result.optString("message", "Değişiklikler kaydedilemedi."));
                });
            });
        });
    }

    private android.widget.Switch notificationSwitch(LinearLayout form, String label, boolean checked) {
        android.widget.Switch toggle = new android.widget.Switch(this);
        toggle.setText(label);
        toggle.setTextColor(FOREST);
        toggle.setTextSize(15);
        toggle.setMinHeight(dp(this, 50));
        toggle.setChecked(checked);
        form.addView(toggle, new LinearLayout.LayoutParams(-1, -2));
        return toggle;
    }

    private static String birthdayLabel(String value) {
        String[] parts = value.split("-");
        return parts.length == 3 ? parts[2] + "." + parts[1] + "." + parts[0] : "Doğum tarihi seç";
    }

    private void showChangePassword() {
        if (!openClinicScreen("change-password", 2)) return;
        back("Profilim", this::showAdvisorProfile);
        text(content, "Şifre değiştir", 29, FOREST, true);
        gap(content, 18);
        LinearLayout form = panel(content);
        int passwordType = InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD;
        EditText current = accountField(form, "Mevcut şifre", passwordType);
        EditText next = accountField(form, "Yeni şifre", passwordType);
        EditText again = accountField(form, "Yeni şifre tekrar", passwordType);
        TextView status = text(form, "", 14, FOREST, false);
        status.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
        Button save = action(form, "Şifreyi değiştir", true, () -> {});
        save.setGravity(Gravity.CENTER);
        save.setOnClickListener(view -> {
            String previous = current.getText().toString();
            String replacement = next.getText().toString();
            if (previous.isEmpty()) {
                current.setError("Mevcut şifrenizi girin.");
                return;
            }
            if (replacement.length() < 8 || replacement.getBytes(StandardCharsets.UTF_8).length > 72
                    || !replacement.equals(replacement.trim())) {
                next.setError("En az 8 karakter girin. Başta ve sonda boşluk bırakmayın.");
                return;
            }
            if (!replacement.contentEquals(again.getText())) {
                again.setError("Yeni şifreler eşleşmiyor.");
                return;
            }
            String token = sessionToken;
            if (token == null) return;
            save.setEnabled(false);
            status.setText("Şifre değiştiriliyor…");
            registration.execute(() -> {
                JSONObject response = registry("account/password", fields("session", token,
                    "current_password", previous, "new_password", replacement));
                if (response.optBoolean("changed")) ClinicSessionStore.clear(this);
                runOnUiThread(() -> {
                    if (!token.equals(sessionToken)) return;
                    if (response.optBoolean("changed") || "401".equals(response.optString("status"))) {
                        signOut();
                        Toast.makeText(this, response.optBoolean("changed")
                            ? "Şifreniz değişti. Yeni şifrenizle giriş yapın."
                            : "Oturumunuz sona erdi. Yeniden giriş yapın.", Toast.LENGTH_LONG).show();
                    } else if (save.isAttachedToWindow()) {
                        save.setEnabled(true);
                        status.setText(response.optString("message", "Şifre değiştirilemedi."));
                    }
                });
            });
        });
    }

    private void showNotifications() {
        if (!openClinicScreen("notifications", -1)) return;
        back("Ana panel", this::showClinic);
        text(content, "Bildirimlerim", 29, FOREST, true);
        gap(content, 18);
        text(panel(content), "Danışan bildirimleri bu test sürümünde henüz etkin değil.", 16, FOREST, false);
    }

    private void clinicAccount(String title, boolean home, Runnable returnTo) {
        if (!openClinicScreen("clinic-account", home ? 0 : 1)) return;
        detailsBack = returnTo;
        back("Danışan alanı", returnTo);
        text(content, title, 26, FOREST, true);
        gap(content, 18);
        text(panel(content), "Bu bölüm henüz kişisel Clinic kayıtlarınızla eşleştirilmedi.",
            16, FOREST, false);
    }

    private void back(String label, Runnable run) {
        EntryViews.back(content, "Geri · " + label, run);
        gap(content, 18);
    }

    @Override
    protected void onSaveInstanceState(Bundle state) {
        state.putString("screen", screen);
        super.onSaveInstanceState(state);
    }

    @Override
    public void onBackPressed() {
        if ("inline".equals(screen)) {
            if (inlinePage != null && inlinePage.canGoBack()) inlinePage.goBack();
            else if (pageBack != null) pageBack.run();
        } else if (fromNetwork || "login".equals(screen) || "clinic".equals(screen) || "resume-session".equals(screen)) {
            super.onBackPressed();
        } else if ("directory".equals(screen) || "packages".equals(screen)) showModules();
        else if ("change-password".equals(screen) || "account-settings".equals(screen)) showAdvisorProfile();
        else if ("clinic-account".equals(screen) && detailsBack != null) detailsBack.run();
        else if ("registration".equals(screen) || "reset-password".equals(screen)) showAdvisorLogin();
        else if ("verify".equals(screen)) showRegistration();
        else showClinic();
    }

    private void chooseCity(Runnable next) {
        new AlertDialog.Builder(this).setTitle("Hangi ilde ikamet ediyorsunuz?")
            .setItems(PROVINCES, (dialog, item) -> {
                saveCity(PROVINCES[item]);
                next.run();
            })
            .setNegativeButton("Vazgeç", null).show();
    }

    private void showDirectory() {
        if (fromNetwork) {
            changeScreen("directory", false);
            addChrome(-1);
        } else if (!openClinicScreen("directory", 1)) {
            return;
        }
        back(fromNetwork ? "Network" : "Modüller", fromNetwork ? this::finish : this::showModules);
        text(content, "Terapist Bul", 29, FOREST, true);
        gap(content, 10);
        ClinicChrome.city(content, city, () -> chooseCity(this::showDirectory));
        gap(content, 16);
        if (city.isEmpty()) {
            text(content, "Şehrindeki fizyoterapistleri görmek için ilini seç.", 17, FOREST, false);
            return;
        }
        text(content, city + " fizyoterapistleri", 19, FOREST, true);
        gap(content, 10);
        TextView status = text(content, "Liste yükleniyor…", 16, FOREST, false);
        directory.load(city, profiles -> {
            if (isFinishing() || isDestroyed() || !status.isAttachedToWindow()) return;
            if (profiles == null) {
                status.setText("Listeye şu anda ulaşılamadı.");
                gap(content, 10);
                action(content, "Yeniden dene", false, this::showDirectory);
                return;
            }
            if (profiles.isEmpty()) {
                status.setText("Bu ilde listelenen fizyoterapist bulunamadı.");
                return;
            }
            content.removeView(status);
            for (LiveTherapistDirectory.Profile profile : profiles) {
                therapistCard(profile);
                gap(content, 8);
            }
        });
    }

    private void therapistCard(LiveTherapistDirectory.Profile profile) {
        LinearLayout row = new LinearLayout(this);
        row.setGravity(Gravity.CENTER_VERTICAL);
        int inset = dp(this, 10);
        row.setPadding(inset, inset, inset, inset);
        android.graphics.drawable.GradientDrawable shape = surface(this, 0xfffbfcf8, 14);
        shape.setStroke(dp(this, 1), 0xffd5e1d9);
        row.setBackground(new android.graphics.drawable.RippleDrawable(
            android.content.res.ColorStateList.valueOf(0x2420654f), shape, null));
        content.addView(row, new LinearLayout.LayoutParams(-1, -2));
        row.setFocusable(true);
        row.setOnClickListener(view -> openProfile(profile.url));

        ImageView portrait = new ImageView(this);
        portrait.setScaleType(ImageView.ScaleType.CENTER_CROP);
        portrait.setImageResource(R.drawable.ic_entry_advisor);
        portrait.setBackground(surface(this, MINT, 10));
        portrait.setClipToOutline(true);
        portrait.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        row.addView(portrait, dp(this, 55), dp(this, 64));
        if (profile.image != null) photos.execute(() -> {
            Bitmap bitmap = readPortrait(profile.image);
            if (bitmap != null) runOnUiThread(() -> {
                if (portrait.isAttachedToWindow()) portrait.setImageBitmap(bitmap);
            });
        });

        LinearLayout copy = new LinearLayout(this);
        copy.setOrientation(LinearLayout.VERTICAL);
        copy.setPaddingRelative(dp(this, 10), 0, dp(this, 8), 0);
        row.addView(copy, new LinearLayout.LayoutParams(0, -2, 1));
        text(copy, profile.name, 16, FOREST, true);
        if (!profile.role.isEmpty()) text(copy, profile.role, 12, 0xff256451, true);
        if (!profile.place.isEmpty()) compactLabel(copy, profile.place);
        if (!profile.courses.isEmpty()) compactLabel(copy, profile.courses);
        TextView arrow = text(row, "›", 22, FOREST, false);
        arrow.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
    }

    private void compactLabel(LinearLayout box, String label) {
        TextView line = text(box, label, 12, 0xff4d665d, false);
        line.setMaxLines(1);
        line.setEllipsize(TextUtils.TruncateAt.END);
    }

    private Bitmap readPortrait(Uri photo) {
        HttpURLConnection connection = null;
        try {
            connection = (HttpURLConnection) new URL(photo.toString()).openConnection();
            connection.setInstanceFollowRedirects(false);
            connection.setConnectTimeout(4500);
            connection.setReadTimeout(4500);
            String media = connection.getContentType();
            if (connection.getResponseCode() != 200 || media == null || !media.startsWith("image/")) return null;
            try (InputStream stream = connection.getInputStream();
                    java.io.ByteArrayOutputStream bytes = new java.io.ByteArrayOutputStream()) {
                byte[] chunk = new byte[8192];
                int count;
                while ((count = stream.read(chunk)) != -1) {
                    if (Thread.currentThread().isInterrupted() || bytes.size() + count > 4_000_000) return null;
                    bytes.write(chunk, 0, count);
                }
                byte[] encoded = bytes.toByteArray();
                BitmapFactory.Options options = new BitmapFactory.Options();
                options.inJustDecodeBounds = true;
                BitmapFactory.decodeByteArray(encoded, 0, encoded.length, options);
                if (options.outWidth < 1 || options.outHeight < 1) return null;
                options.inSampleSize = 1;
                while (Math.max(options.outWidth, options.outHeight) / options.inSampleSize > 480)
                    options.inSampleSize *= 2;
                options.inJustDecodeBounds = false;
                return BitmapFactory.decodeByteArray(encoded, 0, encoded.length, options);
            }
        } catch (java.io.IOException ignored) {
            return null;
        } finally {
            if (connection != null) connection.disconnect();
        }
    }

    static boolean isTherapistDestination(Uri url) {
        return isTherapistProfile(url) || (isOfficial(url) && DIRECTORY_PATH.equals(url.getPath()));
    }

    private static boolean isTherapistProfile(Uri url) {
        if (!isOfficial(url)) return false;
        String route = url.getPath();
        return route != null && route.matches("/terapist/[^/]+/?");
    }

    private static boolean isOfficial(Uri url) {
        return url != null && "https".equalsIgnoreCase(url.getScheme())
            && "ikomt.net".equalsIgnoreCase(url.getHost()) && url.getUserInfo() == null
            && (url.getPort() == -1 || url.getPort() == 443);
    }

    private static boolean isInlineDestination(Uri url) {
        if (isTherapistProfile(url)) return true;
        return isOfficial(url) && url.getPath() != null && url.getPath().startsWith("/podcast/");
    }

    private void openProfile(Uri url) {
        openInline(url, "Terapist profili", this::showDirectory);
    }

    private void openInline(Uri url, String title, Runnable goBack) {
        if (!isInlineDestination(url)) return;
        if (!fromNetwork && sessionToken == null) {
            showAdvisorLogin();
            return;
        }
        changeScreen("inline", false);
        addChrome(1);
        pageBack = goBack;
        LinearLayout container = new LinearLayout(this);
        container.setOrientation(LinearLayout.VERTICAL);
        container.setBackgroundColor(PAPER);
        LinearLayout pageHeader = new LinearLayout(this);
        pageHeader.setOrientation(LinearLayout.VERTICAL);
        int side = dp(this, 14);
        pageHeader.setPadding(side, dp(this, 6), side, 0);
        EntryViews.back(pageHeader, "Geri · " + title, goBack);
        TextView loading = text(pageHeader, "Yükleniyor…", 14, FOREST, false);
        container.addView(pageHeader, new LinearLayout.LayoutParams(-1, -2));
        WebView web = new WebView(this);
        inlinePage = web;
        web.setBackgroundColor(PAPER);
        web.setVisibility(View.INVISIBLE);
        WebSettings settings = web.getSettings();
        settings.setJavaScriptEnabled(true);
        settings.setDomStorageEnabled(true);
        if (url.getPath().startsWith("/podcast/")) {
            settings.setUserAgentString(settings.getUserAgentString() + " IKOMT App");
            settings.setUseWideViewPort(true);
        }
        settings.setAllowFileAccess(false);
        settings.setAllowContentAccess(false);
        settings.setMixedContentMode(WebSettings.MIXED_CONTENT_NEVER_ALLOW);
        android.webkit.CookieManager.getInstance().setAcceptThirdPartyCookies(web, false);
        container.addView(web, new LinearLayout.LayoutParams(-1, 0, 1));
        body.addView(container, new FrameLayout.LayoutParams(-1, -1));
        web.setWebViewClient(new WebViewClient() {
            private boolean failed;

            @Override public boolean shouldOverrideUrlLoading(WebView view, WebResourceRequest request) {
                if (!request.isForMainFrame()) return false;
                Uri target = request.getUrl();
                if ("GET".equals(request.getMethod()) && LegalReader.openIfDocument(AdvisorActivity.this, target)) {
                    return true;
                }
                if (!fromNetwork && isOfficial(target) && BOOKING_TAP.equals(target.getPath())) {
                    openBooking(view);
                    return true;
                }
                if (isInlineDestination(target)) return false;
                if (request.hasGesture() && isOfficial(target) && DIRECTORY_PATH.equals(target.getPath())) {
                    showDirectory();
                    return true;
                }
                if (request.hasGesture() && !isOfficial(target) && ("https".equalsIgnoreCase(target.getScheme())
                        || "tel".equalsIgnoreCase(target.getScheme()) || "mailto".equalsIgnoreCase(target.getScheme()))) {
                    try {
                        startActivity(new Intent(Intent.ACTION_VIEW, target));
                    } catch (ActivityNotFoundException ignored) {
                        Toast.makeText(AdvisorActivity.this, "Bağlantı açılamadı.", Toast.LENGTH_SHORT).show();
                    }
                }
                return true;
            }

            @Override public void onPageStarted(WebView view, String address, Bitmap favicon) {
                failed = false;
                view.setVisibility(View.INVISIBLE);
                loading.setVisibility(View.VISIBLE);
                loading.setOnClickListener(null);
                loading.setText("Yükleniyor…");
            }

            @Override public void onPageFinished(WebView view, String address) {
                if (failed || inlinePage != view || !address.equals(view.getUrl()) || !isInlineDestination(Uri.parse(address))) return;
                view.evaluateJavascript(EMBEDDED_STYLE, result -> {
                    if (!"true".equals(result) || inlinePage != view || !address.equals(view.getUrl())) return;
                    view.postVisualStateCallback(1, new WebView.VisualStateCallback() {
                        @Override public void onComplete(long requestId) {
                            if (!failed && inlinePage == view && address.equals(view.getUrl())) {
                                loading.setVisibility(View.GONE);
                                view.setVisibility(View.VISIBLE);
                                if (!fromNetwork && isTherapistProfile(Uri.parse(address))) {
                                    view.evaluateJavascript(
                                        "(()=>{if(location.origin!=='https://ikomt.net'||window.ikomtClinicBookingTap)return;"
                                        + "window.ikomtClinicBookingTap=true;"
                                        + "document.addEventListener('click',event=>{const link=event.target.closest('a');"
                                        + "if(!link||link.hash!=='#ikcap-randevu'||link.origin!==location.origin"
                                        + "||link.pathname.replace(/[/]$/,'')!==location.pathname.replace(/[/]$/,''))return;"
                                        + "if(!document.querySelector(" + JSONObject.quote(BOOKING_FORM) + "))return;"
                                        + "location.assign(" + JSONObject.quote(BOOKING_TAP) + ");"
                                        + "document.getElementById('ikcap-randevu')?.scrollIntoView({block:'start'});"
                                        + "event.preventDefault();},true);})()", null);
                                }
                            }
                        }
                    });
                });
            }

            @Override public void onReceivedError(WebView view, WebResourceRequest request, WebResourceError error) {
                if (request.isForMainFrame() && inlinePage == view) {
                    failed = true;
                    loading.setText("Bu sayfa yüklenemedi. Yeniden denemek için dokunun.");
                    loading.setPadding(0, 0, 0, dp(AdvisorActivity.this, 12));
                    loading.setOnClickListener(button -> view.reload());
                }
            }

            @Override public void onReceivedHttpError(WebView view, WebResourceRequest request, WebResourceResponse error) {
                if (request.isForMainFrame() && inlinePage == view) {
                    failed = true;
                    loading.setText("Bu sayfa şu anda açılamadı. Yeniden denemek için dokunun.");
                    loading.setOnClickListener(button -> view.reload());
                }
            }
        });
        web.loadUrl(url.toString());
    }

    private void openBooking(WebView web) {
        String address = web.getUrl();
        String token = sessionToken;
        if (inlinePage != web || address == null || token == null
                || !isTherapistProfile(Uri.parse(address))) return;
        web.evaluateJavascript(
            "location.origin==='https://ikomt.net' ? document.querySelector("
                + JSONObject.quote(BOOKING_FORM) + ")?.dataset.therapist : null",
            result -> {
                if (inlinePage != web || !address.equals(web.getUrl()) || !token.equals(sessionToken)) return;
                if (result == null || !result.matches("\"[1-9][0-9]{0,18}\"")) {
                    return;
                }
                String therapist = result.substring(1, result.length() - 1);
                registration.execute(() -> {
                    JSONObject response = registry("appointments/app-pass",
                        fields("session", token, "therapist_id", therapist));
                    boolean registered = response.optString("booking_pass").matches("[a-f0-9]{48}");
                    JSONObject details = registered ? response
                        : registry("account/profile", fields("session", token));
                    runOnUiThread(() -> {
                        if (inlinePage != web || !address.equals(web.getUrl())
                                || !token.equals(sessionToken) || isFinishing()) return;
                            if (!registered) {
                            Toast.makeText(this, "Uygulama kaydı doğrulanamadı. Formu normal randevu talebi olarak kullanabilirsiniz.",
                                Toast.LENGTH_LONG).show();
                        }
                        fillBooking(web, therapist, details, registered);
                    });
                });
            });
    }

    private void fillBooking(WebView web, String therapist, JSONObject details, boolean registered) {
        String values = JSONObject.quote(details.toString());
        web.evaluateJavascript("(()=>{if(location.origin!=='https://ikomt.net')return;"
            + "const wrap=document.querySelector(" + JSONObject.quote(BOOKING_FORM) + ");"
            + "if(wrap?.dataset.therapist!==" + JSONObject.quote(therapist) + ")return;"
            + "const form=wrap.querySelector('.ikcap-public-form');if(!form)return;"
            + "const data=JSON.parse(" + values + ");const verified=" + registered + ";"
            + "if(!verified&&form.elements.namedItem('clinic_app_pass')){"
            + "form.elements.namedItem('clinic_app_pass').remove();"
            + "form.querySelectorAll('[data-ikomt-app-locked]').forEach(input=>{input.readOnly=false;"
            + "delete input.dataset.ikomtAppLocked;});"
            + "const tc=form.elements.namedItem('tc');if(tc){tc.disabled=false;tc.closest('label').hidden=false;}"
            + "wrap.querySelector('.ikomt-clinic-account-note')?.remove();}"
            + "for(const [key,value] of [['full_name',data.name],['email',data.email],['phone',data.phone]]){"
            + "const input=form.elements.namedItem(key);if(!input||!value)continue;"
            + "const locked=verified&&key!=='phone';if(locked||!input.value.trim())input.value=value;"
            + "if(locked){input.readOnly=true;input.dataset.ikomtAppLocked='1';}}"
            + "if(verified){let pass=form.elements.namedItem('clinic_app_pass');"
            + "if(!pass){pass=document.createElement('input');pass.type='hidden';pass.name='clinic_app_pass';form.append(pass);}"
            + "pass.value=data.booking_pass;"
            + "const tc=form.elements.namedItem('tc');if(tc){tc.disabled=true;tc.value='';tc.closest('label').hidden=true;}"
            + "if(!wrap.querySelector('.ikomt-clinic-account-note')){"
            + "const note=document.createElement('p');note.className='ikcap-muted ikomt-clinic-account-note';"
            + "note.textContent='Kayıtlı danışan · IKOMT Clinic';form.before(note);}}"
            + "wrap.closest('#ikcap-randevu')?.scrollIntoView({block:'start'});})()", null);
    }

    private void closeInline() {
        if (inlinePage == null) return;
        WebView previous = inlinePage;
        inlinePage = null;
        pageBack = null;
        if (body.getChildCount() > 1) body.removeViewAt(body.getChildCount() - 1);
        previous.stopLoading();
        ((android.view.ViewGroup) previous.getParent()).removeView(previous);
        previous.destroy();
    }

    @Override
    protected void onDestroy() {
        closeInline();
        directory.close();
        photos.shutdownNow();
        registration.shutdownNow();
        super.onDestroy();
    }
}
