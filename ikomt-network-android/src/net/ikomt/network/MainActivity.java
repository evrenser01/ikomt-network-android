package net.ikomt.network;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.SystemClock;
import android.view.Gravity;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.text.InputType;
import android.text.InputFilter;
import android.text.method.DigitsKeyListener;
import android.widget.ArrayAdapter;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.Spinner;
import android.view.inputmethod.InputMethodManager;
import java.nio.charset.StandardCharsets;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import com.google.firebase.messaging.FirebaseMessaging;
import org.json.JSONObject;
import android.net.Uri;
import android.os.Bundle;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.view.View;
import android.view.WindowInsets;
import android.webkit.CookieManager;
import android.webkit.WebResourceRequest;
import android.webkit.WebResourceError;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.Toast;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;

public final class MainActivity extends Activity {
    private static final String HOST = "ikomt.net";
    private static final String PROFILE = "https://" + HOST + "/profilim/";
    private static final String HOME = "https://" + HOST + "/";
    private static final String LOGIN = HOME + "login-2/";
    private static final String ATTENDANCE = PROFILE + "?ikomt_panel=ders#yoklamalarim";
    static final String QUOTE_ID = "ikomt_quote_id";
    private static final String INBOX = PROFILE + "?ikomt_panel=ders&ikomt_android_inbox=1";
    static final String THREAD_ID = "ikomt_thread";
    static final String OPEN_ATTENDANCE = "net.ikomt.network.OPEN_ATTENDANCE";
    private static final int NOTIFICATION_PERMISSION = 1;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private final SharedPreferences.OnSharedPreferenceChangeListener inboxChanged =
        (preferences, key) -> handler.post(this::refreshInboxBadge);
    private final Runnable checkBadge = this::checkAttendance;
    private boolean foreground;
    private boolean pushActive;
    private WebView web;
    private FrameLayout entryChoice;
    private Button loginAction;
    private TextView loginStatus;
    private LoginSuccessAnimation loginAnimation;
    private boolean loginPending;
    private Runnable accountBack;
    private long nextPushRetry;
    private ImageView transitionCover;
    private String networkScript = "";
    private String destinationAfterSignIn;
    private boolean clearHistoryOnNextPage;
    private boolean loadFailed;
    private long pageGeneration;

    @Override
    public void onCreate(Bundle state) {
        super.onCreate(state);
        FrameLayout root = new FrameLayout(this);
        root.setBackgroundResource(R.drawable.launch_background);
        root.setOnApplyWindowInsetsListener((view, insets) -> {
            if (android.os.Build.VERSION.SDK_INT >= 30) {
                android.graphics.Insets safe = insets.getInsets(WindowInsets.Type.systemBars()
                    | WindowInsets.Type.displayCutout() | WindowInsets.Type.ime());
                view.setPadding(safe.left, safe.top, safe.right, safe.bottom);
            } else {
                view.setPadding(insets.getSystemWindowInsetLeft(), insets.getSystemWindowInsetTop(),
                    insets.getSystemWindowInsetRight(), insets.getSystemWindowInsetBottom());
            }
            return insets;
        });
        getWindow().setSoftInputMode(android.view.WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE);

        try (InputStream source = getAssets().open("network.js");
             ByteArrayOutputStream script = new ByteArrayOutputStream()) {
            byte[] buffer = new byte[4096];
            int count;
            while ((count = source.read(buffer)) != -1) {
                script.write(buffer, 0, count);
            }
            networkScript = script.toString("UTF-8");
        } catch (IOException ignored) {
            // Keep the original website available if the app assets cannot be read.
        }

        web = new WebView(this);
        web.setVisibility(View.INVISIBLE);
        web.setHorizontalScrollBarEnabled(false);
        isolateSession();
        web.setWebViewClient(new NetworkClient());
        web.setDownloadListener((url, agent, disposition, mimeType, size) -> {
            Uri destination = Uri.parse(url);
            if (openPresentation(destination, agent)) return;
            if ("https".equalsIgnoreCase(destination.getScheme())) {
                new AlertDialog.Builder(this)
                    .setMessage("Bu dosya tarayıcıda açılır. Tarayıcıda yeniden giriş gerekebilir.")
                    .setNegativeButton("Vazgeç", null)
                    .setPositiveButton("Tarayıcıda aç", (dialog, which) -> openExternal(destination))
                    .show();
            }
        });
        root.addView(web, new FrameLayout.LayoutParams(-1, -1));
        transitionCover = new ImageView(this);
        transitionCover.setScaleType(ImageView.ScaleType.FIT_XY);
        transitionCover.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        transitionCover.setClickable(true);
        transitionCover.setVisibility(View.GONE);
        root.addView(transitionCover, new FrameLayout.LayoutParams(-1, -1));
        setContentView(root);
        root.requestApplyInsets();
        AttendanceAlerts.createChannel(this);
        AttendanceJob.schedule(this);
        boolean notification = OPEN_ATTENDANCE.equals(getIntent().getAction());
        if (!notification && state == null && ClinicSessionStore.isPreferred(this)) {
            showEntryChoice(root);
            startActivity(new Intent(this, AdvisorActivity.class));
            return;
        }
        if (state != null) {
            destinationAfterSignIn = state.getString("destinationAfterSignIn");
            clearHistoryOnNextPage = state.getBoolean("clearHistoryOnNextPage");
            if (!notification && !state.getBoolean("choosingEntry")
                    && (destinationAfterSignIn != null || hasSessionCookie())
                    && web.restoreState(state) != null) return;
        }
        if (!notification && !hasSessionCookie()) {
            showEntryChoice(root);
            if (state == null) LaunchTransition.play(root, entryChoice);
            return;
        }
        openWithSession(notification ? notificationUrl(getIntent()) : PROFILE);
        if (!notification && state == null) LaunchTransition.play(root, web);
    }

    private void showEntryChoice(FrameLayout root) {
        entryChoice = new FrameLayout(this);
        entryChoice.setBackgroundColor(EntryViews.FOREST);
        LaunchTransition.addSettledGlow(entryChoice);

        ScrollView scroll = new ScrollView(this);
        LinearLayout content = EntryViews.column(this, scroll);
        EntryViews.brand(content);
        EntryViews.gap(content, 32);
        EntryViews.text(content, "Hoş geldiniz", 34, EntryViews.PAPER, true);
        EntryViews.text(content, "Devam etmek için giriş türünüzü seçin.", 16, EntryViews.MINT, false);
        EntryViews.gap(content, 24);
        LinearLayout options = EntryViews.panel(content);
        EntryViews.card(options, "Terapist girişi", "IKOMT Network · Eğitimler ve içerikler",
            R.drawable.ic_entry_therapist, false, () -> {
                ClinicSessionStore.preferNetwork(this);
                openWithSession(PROFILE);
            });
        EntryViews.gap(options, 12);
        EntryViews.card(options, "Danışan girişi", "IKOMT Clinic · Randevu ve egzersiz",
            R.drawable.ic_entry_advisor, false, () -> startActivity(new Intent(this, AdvisorActivity.class)));
        EntryViews.gap(options, 14);
        TextView privacy = EntryViews.text(options, "Gizlilik Politikası", 14, EntryViews.FOREST, true);
        privacy.setGravity(Gravity.CENTER);
        privacy.setMinHeight(EntryViews.dp(this, 44));
        privacy.setPaintFlags(privacy.getPaintFlags() | android.graphics.Paint.UNDERLINE_TEXT_FLAG);
        privacy.setFocusable(true);
        privacy.setOnClickListener(view -> LegalReader.open(this, LegalReader.Document.PRIVACY));
        content.setGravity(Gravity.CENTER_VERTICAL);
        entryChoice.addView(scroll, new FrameLayout.LayoutParams(-1, -1));
        root.addView(entryChoice, new FrameLayout.LayoutParams(-1, -1, Gravity.TOP));
    }

    private LinearLayout accountPanel(String title, String detail) {
        FrameLayout root = (FrameLayout) web.getParent();
        hideEntryChoice();
        entryChoice = new FrameLayout(this);
        entryChoice.setBackgroundColor(EntryViews.FOREST);
        LaunchTransition.addSettledGlow(entryChoice);
        ScrollView scroll = new ScrollView(this);
        LinearLayout content = EntryViews.column(this, scroll);
        EntryViews.brand(content);
        EntryViews.gap(content, 35);
        EntryViews.text(content, title, 31, EntryViews.PAPER, true);
        EntryViews.text(content, detail, 16, EntryViews.MINT, false);
        EntryViews.gap(content, 26);
        LinearLayout form = EntryViews.panel(content);
        entryChoice.addView(scroll, new FrameLayout.LayoutParams(-1, -1));
        root.addView(entryChoice, new FrameLayout.LayoutParams(-1, -1));
        form.setFocusableInTouchMode(true);
        form.requestFocus();
        return form;
    }

    private void showTherapistLogin() {
        LinearLayout form = accountPanel("Terapist girişi", "Fizyoterapistler için üst düzey eğitimler");
        loginAnimation = new LoginSuccessAnimation(form);
        EditText user = EntryViews.accountField(form, "E-posta veya kullanıcı adı", InputType.TYPE_CLASS_TEXT);
        user.setHint("ornek@ikomt.net");
        user.setCompoundDrawablesRelativeWithIntrinsicBounds(R.drawable.ic_input_mail, 0, 0, 0);
        user.setCompoundDrawablePadding(EntryViews.dp(this, 10));
        EditText password = EntryViews.accountField(form, "Şifre",
            InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD);
        password.setHint("Şifrenizi girin");
        password.setCompoundDrawablesRelativeWithIntrinsicBounds(R.drawable.ic_input_lock, 0, 0, 0);
        password.setCompoundDrawablePadding(EntryViews.dp(this, 10));
        if (Build.VERSION.SDK_INT >= 26) {
            user.setAutofillHints(View.AUTOFILL_HINT_USERNAME);
            password.setAutofillHints(View.AUTOFILL_HINT_PASSWORD);
        }
        TextView forgot = EntryViews.text(form, "Şifremi unuttum", 14, EntryViews.FOREST, true);
        forgot.setGravity(Gravity.END);
        forgot.setPadding(0, EntryViews.dp(this, 4), 0, EntryViews.dp(this, 14));
        forgot.setOnClickListener(v -> openExternal(Uri.parse(HOME + "wp-login.php?action=lostpassword")));

        loginAction = EntryViews.action(form, "Giriş yap", true, () -> {
            String identifier = user.getText().toString().trim();
            if (identifier.isEmpty()) {
                user.setError("E-posta veya kullanıcı adını gir.");
                return;
            }
            if (password.length() == 0) {
                password.setError("Şifreni gir.");
                return;
            }
            String body = new Uri.Builder().appendQueryParameter("log", identifier)
                .appendQueryParameter("pwd", password.getText().toString())
                .appendQueryParameter("wp-submit", "Giriş yap")
                .appendQueryParameter("redirect_to", PROFILE).build().getEncodedQuery();
            password.getText().clear();
            getSystemService(InputMethodManager.class).hideSoftInputFromWindow(password.getWindowToken(), 0);
            loginAnimation.show();
            loginPending = true;
            loginAction.setEnabled(false);
            loginStatus.setVisibility(View.GONE);
            loginAction.setText("Giriş yapılıyor…");
            web.postUrl(HOME + "wp-login.php", body.getBytes(StandardCharsets.UTF_8));
        });
        loginAction.setGravity(Gravity.CENTER);
        android.graphics.drawable.GradientDrawable activeBtn = new android.graphics.drawable.GradientDrawable();
        activeBtn.setColor(EntryViews.FOREST);
        activeBtn.setCornerRadius(EntryViews.dp(this, 14));
        android.graphics.drawable.GradientDrawable idleBtn = new android.graphics.drawable.GradientDrawable();
        idleBtn.setColor(0xffeaeee9);
        idleBtn.setCornerRadius(EntryViews.dp(this, 14));

        Runnable syncState = () -> {
            String u = user.getText().toString().trim();
            String p = password.getText().toString();
            float prog = 0f;
            if (!u.isEmpty()) prog += Math.min(0.5f, u.length() / 12f * 0.5f);
            if (!p.isEmpty()) prog += Math.min(0.5f, p.length() / 6f * 0.5f);
            if (!u.isEmpty() && !p.isEmpty()) prog = 1f;
            loginAnimation.setInputProgress(prog);
            boolean ready = !u.isEmpty() && !p.isEmpty();
            loginAction.setEnabled(ready);
            loginAction.setBackground(ready ? activeBtn : idleBtn);
            loginAction.setTextColor(ready ? 0xffffffff : 0xff8c9c94);
        };
        android.text.TextWatcher watcher = new android.text.TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) { syncState.run(); }
            @Override public void afterTextChanged(android.text.Editable s) {}
        };
        user.addTextChangedListener(watcher);
        password.addTextChangedListener(watcher);
        syncState.run();

        loginStatus = EntryViews.text(form, "", 14, EntryViews.FOREST, false);
        loginStatus.setVisibility(View.GONE);
        loginAction.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
        loginStatus.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);

        EntryViews.gap(form, 18);
        TextView registerLink = new TextView(this);
        android.text.SpannableString regText = new android.text.SpannableString("Hesabın yok mu? Kayıt ol");
        regText.setSpan(new android.text.style.UnderlineSpan(), 16, regText.length(), 0);
        regText.setSpan(new android.text.style.StyleSpan(android.graphics.Typeface.BOLD), 16, regText.length(), 0);
        registerLink.setText(regText);
        registerLink.setTextColor(EntryViews.FOREST);
        registerLink.setTextSize(14);
        registerLink.setGravity(Gravity.CENTER);
        registerLink.setPadding(0, EntryViews.dp(this, 6), 0, EntryViews.dp(this, 14));
        registerLink.setOnClickListener(v -> showTherapistRegistration());
        form.addView(registerLink, new LinearLayout.LayoutParams(-1, -2));

        Button backBtn = EntryViews.back(form, "Geri · Giriş seçimi", this::returnToEntry);
        android.graphics.drawable.GradientDrawable backBg = new android.graphics.drawable.GradientDrawable();
        backBg.setColor(0xfff1f4f0);
        backBg.setStroke(EntryViews.dp(this, 1), 0xffcfd9d3);
        backBg.setCornerRadius(EntryViews.dp(this, 14));
        backBtn.setBackground(backBg);
        backBtn.setTextColor(EntryViews.FOREST);
        backBtn.setGravity(Gravity.CENTER);
    }

    private void showTherapistRegistration() {
        LinearLayout form = accountPanel("Terapist kaydı", "IKOMT Network");
        accountBack = this::showTherapistLogin;
        if (Build.VERSION.SDK_INT >= 26) {
            form.setImportantForAutofill(View.IMPORTANT_FOR_AUTOFILL_NO_EXCLUDE_DESCENDANTS);
        }
        EditText fullName = EntryViews.accountField(form, "Ad soyad",
            InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_WORDS);
        EditText email = EntryViews.accountField(form, "E-posta",
            InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS);
        EditText password = EntryViews.accountField(form, "Şifre oluştur",
            InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD);
        password.setHint("En az 8 karakter");

        EntryViews.text(form, "Eğitim durumu", 17, EntryViews.FOREST, true);
        RadioGroup roles = new RadioGroup(this);
        roles.setOrientation(LinearLayout.VERTICAL);
        String[] labels = {"IKOMT öğrencisiyim", "IKOMT mezunuyum", "IKOMT öğrencisi veya mezunu değilim"};
        int externalRoleId = View.generateViewId();
        for (int i = 0; i < labels.length; i++) {
            RadioButton option = new RadioButton(this);
            option.setId(i == labels.length - 1 ? externalRoleId : View.generateViewId());
            option.setText(labels[i]);
            option.setTextColor(EntryViews.FOREST);
            option.setMinimumHeight(EntryViews.dp(this, 44));
            roles.addView(option, new RadioGroup.LayoutParams(-1, -2));
        }
        form.addView(roles);
        TextView roleError = EntryViews.text(form, "", 14, 0xffa02c22, false);
        roleError.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
        roleError.setVisibility(View.GONE);
        EntryViews.gap(form, 10);

        LinearLayout classField = new LinearLayout(this);
        classField.setOrientation(LinearLayout.VERTICAL);
        form.addView(classField);
        TextView classLabel = EntryViews.text(classField, "Sınıf", 15, EntryViews.FOREST, true);
        Spinner selectClass = new Spinner(this, Spinner.MODE_DROPDOWN);
        selectClass.setId(View.generateViewId());
        classLabel.setLabelFor(selectClass.getId());
        selectClass.setMinimumHeight(EntryViews.dp(this, 50));
        java.util.ArrayList<String> classes = new java.util.ArrayList<>();
        classes.add("Sınıf seç");
        for (String city : new String[]{"İstanbul", "Ankara", "Adana", "Mersin"}) {
            int count = "İstanbul".equals(city) ? 20 : 5;
            for (int i = 1; i <= count; i++) classes.add(city + " " + i);
        }
        ArrayAdapter<String> classChoices = new ArrayAdapter<>(this, android.R.layout.simple_spinner_item, classes);
        classChoices.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        selectClass.setAdapter(classChoices);
        selectClass.setEnabled(false);
        classField.addView(selectClass, new LinearLayout.LayoutParams(-1, -2));
        roles.setOnCheckedChangeListener((group, checkedId) -> {
            roleError.setVisibility(View.GONE);
            boolean needsClass = checkedId != externalRoleId;
            classField.setVisibility(needsClass ? View.VISIBLE : View.GONE);
            selectClass.setEnabled(needsClass);
            if (!needsClass) selectClass.setSelection(0);
        });
        EntryViews.gap(form, 12);

        RegistrationLegal legal = new RegistrationLegal(form, false);
        Button create = EntryViews.action(form, "Kaydımı oluştur", true, () -> {
            if (!legal.isAcknowledged()) return;
            if (fullName.getText().toString().trim().isEmpty()) {
                fullName.setError("Adını ve soyadını gir.");
                fullName.requestFocus();
                return;
            }
            String address = email.getText().toString().trim();
            if (!android.util.Patterns.EMAIL_ADDRESS.matcher(address).matches()) {
                email.setError("Geçerli bir e-posta adresi gir.");
                email.requestFocus();
                return;
            }
            if (password.length() < 8) {
                password.setError("En az 8 karakterli bir şifre oluştur.");
                password.requestFocus();
                return;
            }
            int education = roles.getCheckedRadioButtonId();
            if (education == -1 || (education != externalRoleId && selectClass.getSelectedItemPosition() == 0)) {
                roleError.setText(education == -1 ? "Eğitim durumunu seç." : "Sınıfını seç.");
                roleError.setVisibility(View.VISIBLE);
                return;
            }
            password.getText().clear();
            getSystemService(InputMethodManager.class).hideSoftInputFromWindow(form.getWindowToken(), 0);
            showRegistrationVerification(form, address);
        });
        create.setGravity(Gravity.CENTER);
        legal.bindCreateButton(create);
        EntryViews.gap(form, 10);
        EntryViews.text(form, "Test sürümünde örnek bilgiler kullan. Hesap oluşturulmaz ve e-posta gönderilmez.",
            14, EntryViews.FOREST, false);
        EntryViews.gap(form, 8);
        EntryViews.back(form, "Geri · Terapist girişi", this::showTherapistLogin);
    }

    private void showRegistrationVerification(LinearLayout form, String address) {
        LinearLayout parent = (LinearLayout) form.getParent();
        form.setVisibility(View.GONE);
        LinearLayout verification = EntryViews.panel(parent);
        Runnable edit = () -> {
            parent.removeView(verification);
            form.setVisibility(View.VISIBLE);
            accountBack = this::showTherapistLogin;
            ((ScrollView) parent.getParent()).post(() -> ((ScrollView) parent.getParent()).scrollTo(0, 0));
        };
        accountBack = edit;
        EntryViews.text(verification, "E-postanı doğrula", 24, EntryViews.FOREST, true);
        EntryViews.gap(verification, 8);
        EntryViews.text(verification, address, 16, EntryViews.FOREST, false);
        EntryViews.gap(verification, 8);
        EntryViews.text(verification, "Bu bir önizleme. Doğrulama e-postası gönderilmedi.",
            14, EntryViews.FOREST, false);
        EntryViews.gap(verification, 14);
        EditText code = EntryViews.accountField(verification, "6 haneli doğrulama kodu", InputType.TYPE_CLASS_NUMBER);
        code.setKeyListener(DigitsKeyListener.getInstance("0123456789"));
        code.setFilters(new InputFilter[]{new InputFilter.LengthFilter(6)});
        EntryViews.action(verification, "Kodu doğrula", true, () -> {
            if (code.length() != 6) {
                code.setError("6 haneli kodu gir.");
                code.requestFocus();
            } else {
                Toast.makeText(this, "Bu testte kod doğrulaması henüz bağlı değil.", Toast.LENGTH_LONG).show();
            }
        }).setGravity(Gravity.CENTER);
        EntryViews.gap(verification, 8);
        EntryViews.back(verification, "Geri · Bilgileri düzenle", edit);
        ScrollView scroll = (ScrollView) parent.getParent();
        scroll.post(() -> scroll.scrollTo(0, 0));
    }

    private void finishLogin(String message) {
        loginPending = false;
        if (loginAction != null) {
            loginAnimation.reset();
            loginAction.setEnabled(true);
            loginAction.setText("Giriş yap");
            loginStatus.setText(message);
            loginStatus.setVisibility(message.isEmpty() ? View.GONE : View.VISIBLE);
        }
    }

    private void returnToEntry() {
        finishLogin("");
        web.stopLoading();
        pageGeneration++;
        destinationAfterSignIn = null;
        hideEntryChoice();
        web.setVisibility(View.INVISIBLE);
        showEntryChoice((FrameLayout) web.getParent());
    }

    private void hideEntryChoice() {
        if (entryChoice == null) return;
        ((FrameLayout) entryChoice.getParent()).removeView(entryChoice);
        entryChoice = null;
        loginPending = false;
        loginAnimation = null;
        loginAction = null;
        loginStatus = null;
        accountBack = null;
    }

    @Override
    protected void onResume() {
        super.onResume();
        foreground = true;
        AttendanceJob.appVisible = true;
        QuoteInbox.preferences(this).registerOnSharedPreferenceChangeListener(inboxChanged);
        refreshInboxBadge();
        handler.post(checkBadge);
    }

    @Override
    protected void onPause() {
        foreground = false;
        AttendanceJob.appVisible = false;
        QuoteInbox.preferences(this).unregisterOnSharedPreferenceChangeListener(inboxChanged);
        handler.removeCallbacks(checkBadge);
        super.onPause();
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        if (OPEN_ATTENDANCE.equals(intent.getAction())) {
            setIntent(intent);
            hideEntryChoice();
            openWithSession(notificationUrl(intent));
        }
    }

    private boolean hasSessionCookie() {
        String cookies = CookieManager.getInstance().getCookie(PROFILE);
        if (cookies == null) return false;
        for (String cookie : cookies.split(";")) {
            if (cookie.trim().startsWith("wordpress_logged_in_")) return true;
        }
        return false;
    }

    private void openWithSession(String destination) {
        destinationAfterSignIn = destination;
        loadFailed = false;
        if (hasSessionCookie()) web.loadUrl(PROFILE);
        else showTherapistLogin();
    }

    private static String notificationUrl(Intent intent) {
        String quote = intent.getStringExtra(QUOTE_ID);
        if (QuoteInbox.validId(quote)) {
            if (quote.startsWith("question-")) return PROFILE + "?ikomt_android_profile=1#ikomt-sorular";
            return INBOX + "&ikomt_quote=" + quote;
        }
        int thread = intent.getIntExtra(THREAD_ID, 0);
        if (thread <= 0) return ATTENDANCE;
        return PROFILE + "?ikomt_panel=ders&ikomt_thread=" + thread + "#ikomt-question-thread";
    }

    private boolean notificationPermissionGranted() {
        return Build.VERSION.SDK_INT < 33
            || checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED;
    }

    private void requestNotificationPermission() {
        if (notificationPermissionGranted()
                || getPreferences(MODE_PRIVATE).getBoolean("notificationPermissionRequested", false)) return;
        getPreferences(MODE_PRIVATE).edit().putBoolean("notificationPermissionRequested", true).apply();
        requestPermissions(new String[]{android.Manifest.permission.POST_NOTIFICATIONS}, NOTIFICATION_PERMISSION);
    }

    @Override
    public void onRequestPermissionsResult(int request, String[] permissions, int[] results) {
        super.onRequestPermissionsResult(request, permissions, results);
        if (request == NOTIFICATION_PERMISSION && web.getUrl() != null) registerPushDevice(web, web.getUrl());
    }

    private void showPushStatus(WebView view, String status) {
        view.evaluateJavascript("if(location.origin==='https://ikomt.net')"
            + "document.querySelector('#ikomt-push-registration-status')?.replaceChildren("
            + JSONObject.quote(status) + ")", null);
    }

    private void refreshInboxBadge() {
        String url = web.getUrl();
        if (!foreground || url == null || !isTestSite(Uri.parse(url)) || !hasSessionCookie()) return;
        web.evaluateJavascript("if(location.origin==='https://ikomt.net')"
            + "window.ikomtRefreshInboxBadge?.(JSON.parse("
            + JSONObject.quote(QuoteInbox.entries(this)) + "))", null);
    }

    private void registerPushDevice(WebView view, String pageUrl) {
        if (!isTestSite(Uri.parse(pageUrl)) || !hasSessionCookie()) return;
        long generation = pageGeneration;
        nextPushRetry = SystemClock.elapsedRealtime() + 15000;
        view.evaluateJavascript(
            "document.body?.classList.contains('logged-in')"
                + " && document.documentElement.dataset.ikomtPushConfigured!=='1'"
                + " && !document.documentElement.dataset.ikomtPushRegistering"
                + " ? document.querySelector('meta[name=ikomt-push-nonce]')?.content || 'missing' : ''",
            nonce -> {
                if (generation != pageGeneration || !pageUrl.equals(view.getUrl()) || nonce == null) return;
                if (JSONObject.quote("missing").equals(nonce)) {
                    showPushStatus(view, "Sunucu bu oturum için cihaz kaydı bilgisi vermedi.");
                    return;
                }
                if (!nonce.matches("\"[a-f0-9]{10}\"")) return;
                if (!notificationPermissionGranted()) {
                    showPushStatus(view, "Android ayarlarında IKOMT Network bildirimlerine izin verin.");
                    if (foreground) requestNotificationPermission();
                    return;
                }
                showPushStatus(view, "Cihaz kaydı yapılıyor…");
                FirebaseMessaging.getInstance().getToken().addOnSuccessListener(this, token -> {
                    if (generation != pageGeneration || !pageUrl.equals(view.getUrl())) return;
                    view.evaluateJavascript(
                        "(async()=>{if(location.origin!=='https://ikomt.net'||!document.body?.classList.contains('logged-in'))return;"
                            + "const state=document.documentElement.dataset;"
                            + "if(state.ikomtPushConfigured==='1'||state.ikomtPushRegistering)return;"
                            + "state.ikomtPushRegistering='1';try{"
                            + "const params={_ajax_nonce:" + nonce + ",token:" + JSONObject.quote(token) + "};"
                            + "const submit=async action=>{const response=await fetch('/wp-admin/admin-ajax.php',"
                            + "{method:'POST',credentials:'same-origin',body:new URLSearchParams({...params,action})});"
                            + "if(!response.ok)throw Error('HTTP '+response.status);return response.json();};"
                            + "const registered=await submit('ikomt_push_register');"
                            + "if(!registered.success||!registered.data?.configured"
                            + "||!(await submit('ikomt_center_register_inbox')).success)throw Error();"
                            + "state.ikomtPushConfigured='1';"
                            + "document.querySelector('#ikomt-push-registration-status')?.replaceChildren('Bildirim cihazı kayıtlı.');"
                            + "}catch{document.querySelector('#ikomt-push-registration-status')"
                            + "?.replaceChildren('Sunucu cihaz kaydını tamamlayamadı. Yeniden denenecek.');}"
                            + "finally{delete state.ikomtPushRegistering;}})()", null);
                }).addOnFailureListener(this, error -> {
                    if (generation == pageGeneration && pageUrl.equals(view.getUrl())) {
                        showPushStatus(view, "Cihaz kaydı tamamlanamadı. Yeniden denenecek.");
                    }
                });
            });
    }

    private void checkAttendance() {
        String url = web.getUrl();
        if (url != null && isTestSite(Uri.parse(url))) {
            if (SystemClock.elapsedRealtime() >= nextPushRetry) registerPushDevice(web, url);
            web.evaluateJavascript(
                "document.documentElement.dataset.ikomtPushConfigured==='1' ? -2"
                    + " : !document.body ? -1 : document.body.classList.contains('logged-in')"
                    + " ? Number(document.documentElement.dataset.ikomtPendingAttendance ?? -1)"
                    + " : 0",
                value -> {
                    if (!foreground || !url.equals(web.getUrl()) || value == null) return;
                    if ("-2".equals(value)) {
                        if (!pushActive) {
                            AttendanceJob.cancel(this);
                            pushActive = true;
                        }
                        return;
                    }
                    if (!value.matches("[0-9]{1,8}")) return;
                    int count = Integer.parseInt(value);
                    if (count > 0) requestNotificationPermission();
                    AttendanceAlerts.observe(this, count);
                });
        }
        handler.postDelayed(checkBadge, 3000);
    }

    private void isolateSession() {
        WebSettings settings = web.getSettings();
        settings.setJavaScriptEnabled(true);
        settings.setDomStorageEnabled(true);
        settings.setAllowFileAccess(false);
        settings.setAllowContentAccess(false);
        settings.setMixedContentMode(WebSettings.MIXED_CONTENT_NEVER_ALLOW);
        settings.setJavaScriptCanOpenWindowsAutomatically(false);
        CookieManager.getInstance().setAcceptCookie(true);
        CookieManager.getInstance().setAcceptThirdPartyCookies(web, false);
    }

    private void coverPreviousPage() {
        int width = web.getWidth();
        int height = web.getHeight();
        if (web.getVisibility() != View.VISIBLE || transitionCover.getVisibility() == View.VISIBLE
                || width < 2 || height < 2) return;
        Bitmap frame = Bitmap.createBitmap(width / 2, height / 2, Bitmap.Config.RGB_565);
        Canvas canvas = new Canvas(frame);
        canvas.scale((float) frame.getWidth() / width, (float) frame.getHeight() / height);
        web.draw(canvas);
        transitionCover.setImageBitmap(frame);
        transitionCover.setVisibility(View.VISIBLE);
    }

    private void revealPage() {
        web.setVisibility(View.VISIBLE);
        transitionCover.setVisibility(View.GONE);
        transitionCover.setImageDrawable(null);
    }

    private final class NetworkClient extends WebViewClient {
        @Override
        public boolean shouldOverrideUrlLoading(WebView view, WebResourceRequest request) {
            Uri url = request.getUrl();
            if (request.isForMainFrame() && "GET".equals(request.getMethod())
                && LegalReader.openIfDocument(MainActivity.this, url)) return true;
            if (request.isForMainFrame() && "GET".equals(request.getMethod())
                    && AdvisorActivity.isTherapistDestination(url)) {
                startActivity(new Intent(MainActivity.this, AdvisorActivity.class)
                    .setAction(AdvisorActivity.OPEN_NETWORK_DIRECTORY).setData(url));
                return true;
            }
            if (request.isForMainFrame() && isTestSite(url) && "/profilim/".equals(url.getPath())
                    && "GET".equals(request.getMethod()) && hasSessionCookie()) {
                if (request.hasGesture() && "1".equals(url.getQueryParameter("ikomt_android_external_deletion"))) {
                    openExternal(Uri.parse(PROFILE + "?ikomt_silme_kodu=1#ikomt-silme-denemesi"));
                    return true;
                }
                String acknowledged = url.getQueryParameter("ikomt_android_ack_quote");
                if ("all".equals(acknowledged) || QuoteInbox.validId(acknowledged)) {
                    QuoteInbox.dismissAlerts(MainActivity.this, acknowledged);
                    return true;
                }
            }
            if (request.isForMainFrame() && openPresentation(url, view.getSettings().getUserAgentString())) return true;
            if (!request.isForMainFrame() || isTestSite(url)) {
                return false;
            }
            String scheme = url.getScheme();
            if (request.hasGesture() && ("https".equalsIgnoreCase(scheme)
                    || "whatsapp".equalsIgnoreCase(scheme))) {
                openExternal(url);
            }
            return true;
        }

        @Override
        public void onPageStarted(WebView view, String url, Bitmap favicon) {
            pageGeneration++;
            loadFailed = false;
            String path = Uri.parse(url).getPath();
            if ("/login-2/".equals(path) || "/uye-girisi/".equals(path)) {
                transitionCover.setVisibility(View.GONE);
                transitionCover.setImageDrawable(null);
                view.setVisibility(View.INVISIBLE);
            } else {
                coverPreviousPage();
            }
        }

        @Override
        public void onPageFinished(WebView view, String url) {
            Uri page = Uri.parse(url);
            if (!isTestSite(page) || !url.equals(view.getUrl()) || loadFailed) return;
            if (loginPending && "/wp-login.php".equals(page.getPath()) && !hasSessionCookie()) {
                finishLogin("Giriş tamamlanamadı. Bilgilerini kontrol edip yeniden dene.");
                return;
            }
            if (loginPending && !hasSessionCookie()) {
                finishLogin("Oturum açılamadı. Bilgilerini kontrol edip yeniden dene.");
                return;
            }
            if (!hasSessionCookie() && (LOGIN.equals(url) || "/uye-girisi/".equals(page.getPath()))) {
                if (entryChoice == null) showTherapistLogin();
                return;
            }
            QuoteInbox.syncAccount(MainActivity.this);
            if (clearHistoryOnNextPage) {
                clearHistoryOnNextPage = false;
                view.clearHistory();
            }
            long generation = pageGeneration;
            boolean homePage = "/".equals(page.getPath());
            boolean profilePage = "/profilim/".equals(page.getPath());
            if (loginPending || destinationAfterSignIn != null || homePage || profilePage) {
                view.evaluateJavascript(
                    "document.body ? document.body.classList.contains('logged-in') : null",
                    signedIn -> {
                        if (generation != pageGeneration || !url.equals(view.getUrl())) return;
                        if (loginPending && !"true".equals(signedIn)) {
                            finishLogin("Oturum açılamadı. Bilgilerini kontrol edip yeniden dene.");
                            return;
                        }
                        if ("true".equals(signedIn) && destinationAfterSignIn != null) {
                            String destination = destinationAfterSignIn;
                            destinationAfterSignIn = null;
                            if (!destination.equals(url)) {
                                clearHistoryOnNextPage = true;
                                view.loadUrl(destination);
                                return;
                            }
                            view.clearHistory();
                        } else if ("false".equals(signedIn) && (homePage || profilePage)) {
                            openWithSession(destinationAfterSignIn == null ? PROFILE : destinationAfterSignIn);
                            return;
                        }
                        showStyledPage(view, url, generation);
                    });
                return;
            }
            showStyledPage(view, url, generation);
        }

        private void showStyledPage(WebView view, String url, long generation) {
            boolean signedIn = hasSessionCookie();
            String script = networkScript.isEmpty() ? "void 0" : networkScript;
            if (signedIn) script = "window.ikomtAndroidQuotes=JSON.parse("
                + JSONObject.quote(QuoteInbox.entries(MainActivity.this)) + ");\n" + script;
            view.evaluateJavascript(script, ignored -> {
                if (generation != pageGeneration || !url.equals(view.getUrl()) || loadFailed) return;
                if (view.getVisibility() != View.VISIBLE || transitionCover.getVisibility() == View.VISIBLE) {
                    view.postVisualStateCallback(generation, new WebView.VisualStateCallback() {
                        @Override
                        public void onComplete(long requestId) {
                            if (requestId == pageGeneration && url.equals(view.getUrl()) && !loadFailed) {
                                revealPage();
                            }
                        }
                    });
                }
                if (loginPending) {
                    loginPending = false;
                    CookieManager.getInstance().flush();
                    loginAction.setText("Giriş doğrulandı");
                    loginAnimation.play(() -> {
                        hideEntryChoice();
                        if (generation == pageGeneration && url.equals(view.getUrl())) {
                            registerPushDevice(view, url);
                        }
                    });
                    return;
                }
                registerPushDevice(view, url);
            });
        }

        @Override
        public void onReceivedError(WebView view, WebResourceRequest request, WebResourceError error) {
            if (request.isForMainFrame() && !loadFailed) {
                loadFailed = true;
                if (loginPending) {
                    finishLogin("Bağlantı kurulamadı. İnternet bağlantını kontrol edip yeniden dene.");
                    return;
                }
                revealPage();
                new AlertDialog.Builder(MainActivity.this)
                    .setMessage("Test sitesine ulaşılamadı. Bağlantınızı kontrol edip Profilim’i açabilirsiniz.")
                    .setNegativeButton("Kapat", null)
                    .setPositiveButton("Profilim", (dialog, which) -> openProfile())
                    .show();
            }
        }
    }

    private boolean openPresentation(Uri url, String agent) {
        if (!PresentationActivity.isPresentation(url)) return false;
        Intent intent = new Intent(this, PresentationActivity.class)
            .setData(url).putExtra("user_agent", agent);
        startActivity(intent);
        return true;
    }

    private static boolean isTestSite(Uri url) {
        return "https".equalsIgnoreCase(url.getScheme()) && HOST.equalsIgnoreCase(url.getHost())
            && (url.getPort() == -1 || url.getPort() == 443) && url.getUserInfo() == null;
    }

    private void openProfile() {
        loadFailed = false;
        web.loadUrl(PROFILE);
    }

    private void openExternal(Uri url) {
        if (LegalReader.openIfDocument(this, url)) return;
        try {
            startActivity(new Intent(Intent.ACTION_VIEW, url));
        } catch (ActivityNotFoundException ignored) {
            Toast.makeText(this, "Bağlantıyı açacak uygulama bulunamadı.", Toast.LENGTH_SHORT).show();
        }
    }

    @Override
    protected void onSaveInstanceState(Bundle state) {
        state.putBoolean("choosingEntry", entryChoice != null);
        state.putString("destinationAfterSignIn", destinationAfterSignIn);
        state.putBoolean("clearHistoryOnNextPage", clearHistoryOnNextPage);
        web.saveState(state);
        super.onSaveInstanceState(state);
    }

    @Override
    public void onBackPressed() {
        if (accountBack != null) {
            accountBack.run();
        } else if (entryChoice != null && (loginAction != null || destinationAfterSignIn != null)) {
            returnToEntry();
        } else if (entryChoice == null && web.canGoBack()) {
            web.goBack();
        } else if (entryChoice == null && !hasSessionCookie()) {
            web.stopLoading();
            pageGeneration++;
            revealPage();
            web.setVisibility(View.INVISIBLE);
            showEntryChoice((FrameLayout) web.getParent());
        } else {
            super.onBackPressed();
        }
    }
}
