package net.ikomt.network;

import android.net.Uri;
import android.os.Handler;
import android.os.Looper;
import android.view.View;
import android.webkit.WebResourceError;
import android.webkit.WebResourceRequest;
import android.webkit.WebResourceResponse;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.FrameLayout;
import java.io.ByteArrayInputStream;
import java.util.ArrayList;
import java.util.List;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;
import org.json.JSONTokener;

final class LiveTherapistDirectory {
    private static final String HOST = "ikomt.net";
    private static final String PATH = "/fizyoterapist-bulmak-istiyorum/";
    private static final String READ_CARDS =
        "(function(){"
        + "var form=document.querySelector('#ikhs-directory-form');"
        + "var grid=document.querySelector('#ikhs-therapist-grid');"
        + "if(!form||!form.querySelector('select[name=ikhs_city]'))return null;"
        + "if(!grid)return [];"
        + "return Array.from(grid.querySelectorAll('article.ikomt-therapist-card')).map(function(card){"
        + "var link=card.querySelector('h3 a[href]');"
        + "var place=card.querySelector('.ikomt-therapist-card__body small');"
        + "var image=card.querySelector('.ikomt-therapist-card__photo img');"
        + "var role=card.querySelector('.ikomt-role-badge');"
        + "var courses=Array.from(card.querySelectorAll('.ikomt-therapist-card__education b'))"
        + ".map(function(item){return item.textContent.trim();});"
        + "return {name:link?link.textContent.trim():'',url:link?link.href:'',"
        + "place:place?place.textContent.trim():'',image:image?image.src:'',"
        + "role:role?role.textContent.trim():'',courses:courses.join(' · ')};});"
        + "})()";

    static final class Profile {
        final String name;
        final String place;
        final Uri url;
        final Uri image;
        final String role;
        final String courses;

        Profile(String name, String place, Uri url, Uri image, String role, String courses) {
            this.name = name;
            this.place = place;
            this.url = url;
            this.image = image;
            this.role = role;
            this.courses = courses;
        }
    }

    interface Result {
        void complete(List<Profile> profiles);
    }

    private final FrameLayout root;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private WebView reader;

    LiveTherapistDirectory(FrameLayout root) {
        this.root = root;
    }

    static Uri directoryUrl(String city) {
        Uri base = Uri.parse("https://" + HOST + PATH);
        return city.isEmpty() ? base : base.buildUpon().appendQueryParameter("ikhs_city", city).build();
    }

    private static boolean isOfficial(Uri address) {
        return address != null && "https".equals(address.getScheme()) && HOST.equals(address.getHost())
            && address.getUserInfo() == null && (address.getPort() == -1 || address.getPort() == 443);
    }

    void load(String city, Result result) {
        close();
        WebView view = new WebView(root.getContext());
        reader = view;
        view.setVisibility(View.INVISIBLE);
        view.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS);
        WebSettings settings = view.getSettings();
        settings.setAllowFileAccess(false);
        settings.setAllowContentAccess(false);
        settings.setBlockNetworkImage(true);
        settings.setMixedContentMode(WebSettings.MIXED_CONTENT_NEVER_ALLOW);
        settings.setJavaScriptEnabled(true);
        Runnable timeout = () -> finish(view, result, null);
        view.setWebViewClient(new WebViewClient() {
            @Override public boolean shouldOverrideUrlLoading(WebView client, WebResourceRequest request) {
                return !isOfficial(request.getUrl()) || !PATH.equals(request.getUrl().getPath());
            }

            @Override public boolean shouldOverrideUrlLoading(WebView client, String url) {
                Uri address = Uri.parse(url);
                return !isOfficial(address) || !PATH.equals(address.getPath());
            }

            @Override public WebResourceResponse shouldInterceptRequest(WebView client, WebResourceRequest request) {
                Uri address = request.getUrl();
                if (request.isForMainFrame() && isOfficial(address) && PATH.equals(address.getPath())) return null;
                return new WebResourceResponse("text/plain", "UTF-8", new ByteArrayInputStream(new byte[0]));
            }

            @Override public void onReceivedError(WebView client, WebResourceRequest request, WebResourceError error) {
                if (request.isForMainFrame()) complete(null);
            }

            @Override public void onReceivedHttpError(WebView client, WebResourceRequest request, WebResourceResponse error) {
                if (request.isForMainFrame()) complete(null);
            }

            @Override public void onPageFinished(WebView client, String url) {
                Uri address = Uri.parse(url);
                if (reader != view || !isOfficial(address) || !PATH.equals(address.getPath())) return;
                String requestedCity = address.getQueryParameter("ikhs_city");
                if (!city.equals(requestedCity == null ? "" : requestedCity)) {
                    complete(null);
                    return;
                }
                client.evaluateJavascript(READ_CARDS, response -> complete(decode(response)));
            }

            private void complete(List<Profile> profiles) {
                handler.removeCallbacks(timeout);
                finish(view, result, profiles);
            }
        });
        root.addView(view, new FrameLayout.LayoutParams(1, 1));
        handler.postDelayed(timeout, 15000);
        view.loadUrl(directoryUrl(city).toString());
    }

    private static List<Profile> decode(String response) {
        if (response == null || response.equals("null")) return null;
        try {
            Object value = new JSONTokener(response).nextValue();
            if (!(value instanceof JSONArray)) return null;
            JSONArray rows = (JSONArray) value;
            List<Profile> profiles = new ArrayList<>();
            for (int index = 0; index < rows.length(); index++) {
                JSONObject row = rows.getJSONObject(index);
                String name = row.optString("name");
                Uri link = Uri.parse(row.optString("url"));
                String path = link.getPath();
                if (name.isEmpty() || !isOfficial(link) || path == null || !path.startsWith("/terapist/")) continue;
                Uri photo = Uri.parse(row.optString("image"));
                String photoPath = photo.getPath();
                if (!isOfficial(photo) || photoPath == null || !photoPath.startsWith("/wp-content/uploads/")) photo = null;
                profiles.add(new Profile(name, row.optString("place"), link, photo,
                    row.optString("role"), row.optString("courses")));
            }
            return !profiles.isEmpty() || rows.length() == 0 ? profiles : null;
        } catch (JSONException e) {
            return null;
        }
    }

    private void finish(WebView view, Result result, List<Profile> profiles) {
        if (reader != view) return;
        close();
        result.complete(profiles);
    }

    void close() {
        handler.removeCallbacksAndMessages(null);
        if (reader == null) return;
        WebView previous = reader;
        reader = null;
        previous.stopLoading();
        root.removeView(previous);
        previous.destroy();
    }
}
