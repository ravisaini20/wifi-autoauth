package app.gauth.wifi;

import android.content.Context;
import android.content.SharedPreferences;
import android.net.ConnectivityManager;
import android.net.Network;
import android.net.NetworkCapabilities;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.Proxy;
import java.net.URL;
import java.net.URLEncoder;

/** One "check and, if needed, sign in" pass over Wi-Fi. */
final class Portal {
    private static final String PROBE = "http://connectivitycheck.gstatic.com/generate_204";

    private static final class Reply {
        int code;
        String location = "", body = "";
    }

    static synchronized String check(Context c) {
        Network wifi = wifi(c);
        if (wifi == null) return "Not on Wi-Fi";
        SharedPreferences p = Prefs.get(c);
        try {
            Reply probe = request(wifi, PROBE, null);
            if (probe.code == 204) {
                String keepalive = p.getString("keepalive", null);
                if (keepalive != null) {
                    try {
                        request(wifi, keepalive, null);
                    } catch (IOException ignored) {
                        // Not fatal: the next check signs in again if the session ended.
                    }
                }
                return "Online";
            }
            String base = PortalPage.base(p.getString("portal", ""));
            if (base == null) return "Enter your portal address and press Save & start";
            String login = PortalPage.loginUrl(base, probe.location + " " + probe.body);
            if (login == null) return "No internet, and this is not your login page";
            if (p.getInt("rejections", 0) >= 2) {
                return "Stopped: username or password rejected twice. Correct it and press Save & start";
            }
            String user = p.getString("user", "");
            String password = Prefs.password(c);
            if (user.isEmpty() || password == null) return "Enter your username and password";

            String page = request(wifi, login, null).body;
            String magic = PortalPage.hidden(page, "magic");
            if (magic == null) return "Login page has changed: no 'magic' field";
            String redirect = PortalPage.hidden(page, "4Tredir");
            String form = "4Tredir=" + encode(redirect == null ? PROBE : redirect)
                    + "&magic=" + encode(magic)
                    + "&username=" + encode(user)
                    + "&password=" + encode(password);
            Reply answer = request(wifi, base, form);

            p.edit().putString("keepalive",
                    PortalPage.keepaliveUrl(base, answer.location + " " + answer.body)).apply();
            if (request(wifi, PROBE, null).code == 204) {
                p.edit().putInt("rejections", 0).apply();
                return "Signed in";
            }
            if (PortalPage.rejected(answer.body)) {
                p.edit().putInt("rejections", p.getInt("rejections", 0) + 1).apply();
                return "The portal rejected the sign-in";
            }
            return "Sign-in sent, but still offline (HTTP " + answer.code + ")";
        } catch (IOException e) {
            return "Network error: " + e.getClass().getSimpleName();
        }
    }

    /** Reads the portal address from the redirect. Sends nothing; works only while signed out. */
    static String detect(Context c) {
        Network wifi = wifi(c);
        if (wifi == null) return null;
        try {
            Reply probe = request(wifi, PROBE, null);
            return PortalPage.detect(probe.location + " " + probe.body);
        } catch (IOException e) {
            return null;
        }
    }

    private static Network wifi(Context c) {
        ConnectivityManager cm = c.getSystemService(ConnectivityManager.class);
        for (Network n : cm.getAllNetworks()) {
            NetworkCapabilities caps = cm.getNetworkCapabilities(n);
            if (caps != null && caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)
                    && !caps.hasTransport(NetworkCapabilities.TRANSPORT_VPN)) {
                return n;
            }
        }
        return null;
    }

    /** Sent on the Wi-Fi network itself, even while Android prefers mobile data. */
    private static Reply request(Network net, String url, String form) throws IOException {
        HttpURLConnection h = (HttpURLConnection) net.openConnection(new URL(url), Proxy.NO_PROXY);
        try {
            h.setConnectTimeout(10000);
            h.setReadTimeout(10000);
            h.setInstanceFollowRedirects(false);
            h.setUseCaches(false);
            if (form != null) {
                h.setDoOutput(true);
                h.setRequestProperty("Content-Type", "application/x-www-form-urlencoded");
                try (OutputStream out = h.getOutputStream()) {
                    out.write(form.getBytes("UTF-8"));
                }
            }
            Reply r = new Reply();
            r.code = h.getResponseCode();
            String location = h.getHeaderField("Location");
            if (location != null) r.location = location;
            InputStream in = r.code >= 400 ? h.getErrorStream() : h.getInputStream();
            if (in != null) {
                ByteArrayOutputStream out = new ByteArrayOutputStream();
                byte[] buffer = new byte[4096];
                int n;
                while (out.size() < 65536 && (n = in.read(buffer)) > 0) out.write(buffer, 0, n);
                in.close();
                r.body = out.toString("UTF-8");
            }
            return r;
        } finally {
            h.disconnect();
        }
    }

    private static String encode(String s) throws IOException {
        return URLEncoder.encode(s, "UTF-8");
    }
}
