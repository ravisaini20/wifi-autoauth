package app.gauth.wifi;

import java.net.URI;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Reads the FortiGate pages. Plain Java, so it can be tested without a phone. */
public final class PortalPage {
    /**
     * Turns what the user typed or pasted (a host, host:port or the whole login page link)
     * into "https://host:port/". Returns null if it is not a usable HTTPS address.
     */
    public static String base(String typed) {
        String s = typed.trim();
        if (s.isEmpty()) return null;
        if (!s.contains("://")) s = "https://" + s;
        try {
            URI u = new URI(s);
            if (!"https".equalsIgnoreCase(u.getScheme()) || u.getHost() == null
                    || u.getRawUserInfo() != null) {
                return null;
            }
            int port = u.getPort() == -1 ? 1003 : u.getPort();
            return "https://" + u.getHost().toLowerCase(Locale.ROOT) + ":" + port + "/";
        } catch (java.net.URISyntaxException e) {
            return null;
        }
    }

    /** The portal named by a FortiGate redirect, as "https://host:port/", or null. */
    public static String detect(String text) {
        String link = first("https://[A-Za-z0-9.-]+(?::[0-9]{1,5})?/fgtauth\\?[0-9A-Za-z]+", text);
        return link == null ? null : base(link);
    }

    // Only the server the user entered is ever trusted with the password.
    public static String loginUrl(String base, String text) {
        return first(Pattern.quote(base) + "(?:fgtauth|login)\\?[0-9A-Za-z]*", text);
    }

    public static String keepaliveUrl(String base, String text) {
        return first(Pattern.quote(base) + "keepalive\\?[0-9A-Za-z]+", text);
    }

    /** Value of a hidden form field, or null. */
    public static String hidden(String html, String name) {
        Matcher m = Pattern.compile("name=\"" + Pattern.quote(name) + "\"\\s+value=\"([^\"]*)\"")
                .matcher(html);
        return m.find() ? m.group(1).replace("&amp;", "&") : null;
    }

    /** True if the answer to our POST says no, or shows the password box again. */
    public static boolean rejected(String html) {
        String s = html.toLowerCase(Locale.ROOT);
        return s.contains("authentication failed") || s.contains("name=\"password\"");
    }

    private static String first(String pattern, String text) {
        if (text == null) return null;
        Matcher m = Pattern.compile(pattern).matcher(text);
        return m.find() ? m.group() : null;
    }
}
