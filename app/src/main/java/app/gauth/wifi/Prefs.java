package app.gauth.wifi;

import android.content.Context;
import android.content.SharedPreferences;
import android.security.keystore.KeyGenParameterSpec;
import android.security.keystore.KeyProperties;
import android.util.Base64;

import java.security.KeyStore;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

import javax.crypto.Cipher;
import javax.crypto.KeyGenerator;
import javax.crypto.SecretKey;
import javax.crypto.spec.GCMParameterSpec;

/** Settings and log. The password is encrypted with a key that never leaves the phone. */
final class Prefs {
    private static final String ALIAS = "portal-password";

    static SharedPreferences get(Context c) {
        return c.getSharedPreferences("settings", Context.MODE_PRIVATE);
    }

    private static SecretKey key() throws Exception {
        KeyStore ks = KeyStore.getInstance("AndroidKeyStore");
        ks.load(null);
        if (!ks.containsAlias(ALIAS)) {
            KeyGenerator g = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore");
            g.init(new KeyGenParameterSpec.Builder(ALIAS,
                    KeyProperties.PURPOSE_ENCRYPT | KeyProperties.PURPOSE_DECRYPT)
                    .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                    .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                    .build());
            g.generateKey();
        }
        return (SecretKey) ks.getKey(ALIAS, null);
    }

    static void setPassword(Context c, String password) throws Exception {
        Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
        cipher.init(Cipher.ENCRYPT_MODE, key());
        get(c).edit()
                .putString("iv", Base64.encodeToString(cipher.getIV(), Base64.NO_WRAP))
                .putString("secret", Base64.encodeToString(
                        cipher.doFinal(password.getBytes("UTF-8")), Base64.NO_WRAP))
                .apply();
    }

    static String password(Context c) {
        try {
            SharedPreferences p = get(c);
            if (!p.contains("secret")) return null;
            Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
            cipher.init(Cipher.DECRYPT_MODE, key(), new GCMParameterSpec(128,
                    Base64.decode(p.getString("iv", ""), Base64.NO_WRAP)));
            return new String(cipher.doFinal(
                    Base64.decode(p.getString("secret", ""), Base64.NO_WRAP)), "UTF-8");
        } catch (Exception e) {
            return null;
        }
    }

    /** Newest first. A repeat of the last message only updates its time. */
    static synchronized void log(Context c, String message) {
        String[] old = get(c).getString("log", "").split("\n");
        StringBuilder out = new StringBuilder(
                new SimpleDateFormat("dd MMM HH:mm:ss", Locale.US).format(new Date()))
                .append("  ").append(message);
        int kept = 0;
        for (String line : old) {
            if (line.isEmpty()) continue;
            if (kept == 0 && line.endsWith("  " + message)) continue;
            out.append('\n').append(line);
            if (++kept >= 40) break;
        }
        get(c).edit().putString("log", out.toString()).apply();
    }
}
