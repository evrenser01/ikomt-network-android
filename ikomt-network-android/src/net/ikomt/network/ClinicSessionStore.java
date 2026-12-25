package net.ikomt.network;

import android.content.Context;
import android.content.SharedPreferences;
import android.security.keystore.KeyGenParameterSpec;
import android.security.keystore.KeyProperties;
import android.util.Base64;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.KeyStore;

import javax.crypto.Cipher;
import javax.crypto.KeyGenerator;
import javax.crypto.SecretKey;
import javax.crypto.spec.GCMParameterSpec;

final class ClinicSessionStore {
    private static final String ALIAS = "ikomt.clinic.session";
    private static final String PREFS = "ikomt_clinic_session";
    private static final String TRANSFORMATION = "AES/GCM/NoPadding";

    private ClinicSessionStore() {}

    static boolean hasSession(Context context) {
        return preferences(context).contains("session");
    }

    static boolean isPreferred(Context context) {
        return hasSession(context) && preferences(context).getBoolean("preferred", false);
    }

    static void preferNetwork(Context context) {
        preferences(context).edit().putBoolean("preferred", false).apply();
    }

    static boolean save(Context context, String token) {
        try {
            Cipher cipher = Cipher.getInstance(TRANSFORMATION);
            cipher.init(Cipher.ENCRYPT_MODE, key());
            byte[] iv = cipher.getIV();
            byte[] encrypted = cipher.doFinal(token.getBytes(StandardCharsets.UTF_8));
            String value = Base64.encodeToString(iv, Base64.NO_WRAP) + "."
                + Base64.encodeToString(encrypted, Base64.NO_WRAP);
            return preferences(context).edit().putString("session", value).putBoolean("preferred", true).commit();
        } catch (GeneralSecurityException | IOException error) {
            clear(context);
            return false;
        }
    }

    static String load(Context context) {
        String saved = preferences(context).getString("session", "");
        if (saved.isEmpty()) return null;
        try {
            String[] parts = saved.split("\\.", 2);
            if (parts.length != 2) throw new IllegalArgumentException("Invalid session storage");
            Cipher cipher = Cipher.getInstance(TRANSFORMATION);
            cipher.init(Cipher.DECRYPT_MODE, key(), new GCMParameterSpec(128, Base64.decode(parts[0], Base64.NO_WRAP)));
            return new String(cipher.doFinal(Base64.decode(parts[1], Base64.NO_WRAP)), StandardCharsets.UTF_8);
        } catch (GeneralSecurityException | IOException | IllegalArgumentException error) {
            clear(context);
            return null;
        }
    }

    static void clear(Context context) {
        preferences(context).edit().clear().commit();
    }

    private static SharedPreferences preferences(Context context) {
        return context.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }

    private static synchronized SecretKey key() throws GeneralSecurityException, IOException {
        KeyStore keyStore = KeyStore.getInstance("AndroidKeyStore");
        keyStore.load(null);
        if (keyStore.containsAlias(ALIAS)) return (SecretKey) keyStore.getKey(ALIAS, null);
        KeyGenerator generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore");
        generator.init(new KeyGenParameterSpec.Builder(ALIAS,
            KeyProperties.PURPOSE_ENCRYPT | KeyProperties.PURPOSE_DECRYPT)
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .build());
        return generator.generateKey();
    }
}
