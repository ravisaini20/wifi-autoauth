import app.gauth.wifi.PortalPage;
import app.gauth.wifi.Schedule;

public class ParserTest {
    static void check(boolean ok, String what) {
        if (!ok) throw new AssertionError(what);
    }

    public static void main(String[] args) throws Exception {
        String page = new String(java.nio.file.Files.readAllBytes(java.nio.file.Paths.get(args[0])), "UTF-8");
        check(PortalPage.hidden(page, "magic").matches("[0-9a-f]+"), "magic");
        check(PortalPage.hidden(page, "4Tredir").startsWith("http"), "redirect");
        check(PortalPage.rejected(page), "password form counts as rejection");
        String base = PortalPage.base("https://Login.Example.edu:1003/fgtauth?77ab");
        check("https://login.example.edu:1003/".equals(base), "pasted link");
        check(base.equals(PortalPage.base(" login.example.edu ")), "bare host");
        check(PortalPage.base("http://login.example.edu:1003") == null, "plain http refused");
        check(PortalPage.base("https://a@evil.com") == null, "user info refused");
        check(PortalPage.loginUrl(base, "window.location=\"" + base + "fgtauth?77ab\";")
                .endsWith("fgtauth?77ab"), "login url");
        check(PortalPage.loginUrl(base, "https://login.example.edu.evil.com:1003/fgtauth?1") == null, "foreign host");
        check(PortalPage.keepaliveUrl(base, "x=\"" + base + "keepalive?0f1\"") != null, "keepalive");
        check("https://fw.example.org:1003/".equals(PortalPage.detect(
                "window.location=\"https://fw.example.org:1003/fgtauth?0a1b\";")), "detect");
        check(PortalPage.detect("http://fw.example.org:1003/fgtauth?0a") == null, "detect needs https");
        check(PortalPage.detect("<a href=\"https://example.org/\">") == null, "not a portal");
        check(Schedule.inside(600, 480, 1320) && !Schedule.inside(1380, 480, 1320), "day window");
        check(Schedule.inside(60, 1320, 360) && !Schedule.inside(720, 1320, 360), "night window");
        check(Schedule.minutesUntil(1380, 480) == 540, "minutes");
        System.out.println("All parser and schedule tests passed");
    }
}
