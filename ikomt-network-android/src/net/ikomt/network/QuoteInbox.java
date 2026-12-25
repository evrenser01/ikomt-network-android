package net.ikomt.network;

import android.app.NotificationManager;
import android.content.Context;
import android.net.Uri;
import android.util.Base64;
import android.webkit.CookieManager;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import android.content.SharedPreferences;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;
import java.util.ArrayList;
import java.util.Map;

final class QuoteInbox {
    private static final String PREFS = "ikomt_quote_inbox_v1";

    static SharedPreferences preferences(Context context) {
        return context.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }

    static synchronized boolean syncAccount(Context context) {
        String cookieHeader = CookieManager.getInstance().getCookie("https://ikomt.net/profilim/");
        String account = null;
        if (cookieHeader != null) {
            for (String field : cookieHeader.split(";")) {
                String cookie = field.trim();
                int equals = cookie.indexOf('=');
                if (!cookie.startsWith("wordpress_logged_in_") || equals < 0) continue;
                String value = Uri.decode(cookie.substring(equals + 1));
                int separator = value.indexOf('|');
                if (separator > 0) {
                    try {
                        byte[] login = value.substring(0, separator).getBytes(StandardCharsets.UTF_8);
                        account = Base64.encodeToString(MessageDigest.getInstance("SHA-256").digest(login),
                            Base64.NO_WRAP);
                    } catch (NoSuchAlgorithmException ignored) {
                        return false;
                    }
                    break;
                }
            }
        }

        SharedPreferences prefs = preferences(context);
        if (!java.util.Objects.equals(account, prefs.getString("account", null))) {
            SharedPreferences.Editor update = prefs.edit().clear();
            if (account != null) update.putString("account", account);
            update.apply();
            context.getSystemService(NotificationManager.class).cancelAll();
        }
        return account != null;
    }

    static synchronized void dismissAlerts(Context context, String id) {
        NotificationManager manager = context.getSystemService(NotificationManager.class);
        if ("all".equals(id)) {
            manager.cancel(2);
            for (String key : preferences(context).getAll().keySet()) {
                if (validId(key)) dismissAlerts(context, key);
            }
        } else if (validId(id)) {
            manager.cancel(id, id.hashCode());
            manager.cancel(id.hashCode());
        }
    }

    static boolean validId(String id) {
        return id != null && id.matches("(quote-[0-9a-f]{64}|question-[1-9][0-9]{0,17})");
    }

    static synchronized void receive(Context context, String id, Map<String, String> data) {
        if (!validId(id) || !syncAccount(context)) return;
        String title = data.get("title");
        String body = data.get("body");
        String source = data.get("source");
        boolean daily = "daily_quote".equals(data.get("type"));
        if (title == null || title.trim().isEmpty() || title.length() > 120
                || body == null || body.trim().isEmpty() || body.length() > 1200
                || (daily && (source == null || source.trim().isEmpty()))
                || (source != null && source.length() > 350)) return;
        SharedPreferences prefs = preferences(context);
        if (prefs.contains(id)) return;
        try {
            JSONObject quote = new JSONObject().put("id", id).put("title", title).put("body", body)
                .put("source", source == null ? "" : source)
                .put("type", data.get("type")).put("received", System.currentTimeMillis());
            if (prefs.edit().putString(id, quote.toString()).commit()) {
                AttendanceAlerts.post(context, id.hashCode(), title, body, 0, 0, id);
            }
        } catch (JSONException ignored) {
            // Do not show a notification that cannot be opened from the inbox.
        }
    }

    static synchronized String entries(Context context) {
        if (!syncAccount(context)) return "[]";
        ArrayList<JSONObject> items = new ArrayList<>();
        for (Map.Entry<String, ?> item : preferences(context).getAll().entrySet()) {
            if (validId(item.getKey()) && item.getValue() instanceof String) {
                try { items.add(new JSONObject((String) item.getValue())); }
                catch (JSONException ignored) { }
            }
        }
        items.sort((a, b) -> Long.compare(b.optLong("received"), a.optLong("received")));
        JSONArray output = new JSONArray();
        for (int i = 0; i < Math.min(items.size(), 100); i++) output.put(items.get(i));
        return output.toString();
    }
}
