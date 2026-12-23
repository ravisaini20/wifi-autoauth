package app.gauth.wifi;

import android.Manifest;
import android.app.Activity;
import android.graphics.drawable.GradientDrawable;
import android.graphics.Typeface;
import android.graphics.Color;
import android.content.ClipboardManager;
import android.content.ClipData;
import android.content.ActivityNotFoundException;
import android.app.TimePickerDialog;
import android.content.Intent;
import android.content.SharedPreferences;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.PowerManager;
import android.provider.Settings;
import android.text.InputType;
import android.view.Gravity;
import android.widget.ImageView;
import android.view.View;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import java.util.Locale;

/** The single settings screen. */
public class MainActivity extends Activity {
    private static final String UPI_ID = "ravi0101@kotakbank";
    // Your PayPal.Me link. The PayPal button stays hidden while this is empty.
    private static final String PAYPAL_LINK = "https://paypal.me/ravisaini0101";

    private static final int BLUE = 0xFF2F71B2, INK = 0xFF1F2A37, PAGE = 0xFFF2F5FA;

    private LinearLayout column;
    private TextView log;
    private EditText portal;
    private int start, end;
    // Kept in a field: Android only holds a weak reference to preference listeners.
    private final SharedPreferences.OnSharedPreferenceChangeListener listener =
            (p, key) -> { if ("log".equals(key)) showLog(); };

    @Override
    protected void onCreate(Bundle saved) {
        super.onCreate(saved);
        SharedPreferences p = Prefs.get(this);
        start = p.getInt("start", 8 * 60);
        end = p.getInt("end", 22 * 60);

        column = new LinearLayout(this);
        column.setOrientation(LinearLayout.VERTICAL);
        column.setPadding(dp(16), dp(16), dp(16), dp(24));
        LinearLayout page = column;

        header();
        card("\uD83D\uDD10 Your login");
        label("Portal address (from your login page)");
        portal = field(p.getString("portal", ""), InputType.TYPE_CLASS_TEXT
                | InputType.TYPE_TEXT_VARIATION_URI);
        portal.setHint("Found automatically when signed out");
        button("\uD83D\uDD0E Find my portal", v -> findPortal(true));
        label("Wi-Fi username");
        EditText user = field(p.getString("user", ""), InputType.TYPE_CLASS_TEXT
                | InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD
                | InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);
        label("Password");
        EditText password = field("", InputType.TYPE_CLASS_TEXT
                | InputType.TYPE_TEXT_VARIATION_PASSWORD);
        if (p.contains("secret")) password.setHint("Saved (leave empty to keep)");

        label("Check every (minutes)");
        EditText interval = field(String.valueOf(p.getInt("interval", 5)),
                InputType.TYPE_CLASS_NUMBER);

        column = page;
        card("\u23F0 Schedule");
        CheckBox window = new CheckBox(this);
        window.setText("Only during these hours");
        window.setChecked(p.getBoolean("window", false));
        column.addView(window);
        timeButton("From", true);
        timeButton("Until", false);

        column = page;
        primary(button("\uD83D\uDE80 Save & start", v -> {
            String name = user.getText().toString().trim();
            String secret = password.getText().toString();
            String base = PortalPage.base(portal.getText().toString());
            if (base == null) {
                findPortal(true);
                return;
            }
            if (name.isEmpty() || (secret.isEmpty() && !p.contains("secret"))) {
                toast("Enter your username and password");
                return;
            }
            int minutes;
            try {
                minutes = Math.max(1, Math.min(1440, Integer.parseInt(interval.getText().toString())));
            } catch (NumberFormatException e) {
                minutes = 5;
            }
            try {
                if (!secret.isEmpty()) Prefs.setPassword(this, secret);
            } catch (Exception e) {
                toast("Could not save the password: " + e.getMessage());
                return;
            }
            p.edit().putString("portal", base).remove("keepalive").putString("user", name).putInt("interval", minutes)
                    .putBoolean("window", window.isChecked())
                    .putInt("start", start).putInt("end", end)
                    .putInt("rejections", 0).putBoolean("enabled", true).apply();
            portal.setText(base);
            password.setText("");
            password.setHint("Saved (leave empty to keep)");
            LoginService.start(this);
            toast("Started \u2705");
        }));
        button("\u23F9 Stop", v -> {
            p.edit().putBoolean("enabled", false).apply();
            LoginService.stop(this);
            Prefs.log(this, "Stopped");
        });
        button("\uD83D\uDD0B Allow running in background", v -> {
            if (getSystemService(PowerManager.class).isIgnoringBatteryOptimizations(getPackageName())) {
                toast("Already allowed");
                return;
            }
            startActivity(new Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS,
                    Uri.parse("package:" + getPackageName())));
        });

        column = page;
        card("\uD83D\uDCCB Activity");
        log = new TextView(this);
        log.setTextIsSelectable(true);
        log.setTextSize(13);
        log.setTextColor(INK);
        column.addView(log);

        column = page;
        card("\u2615 Like the app? Buy me a coffee!");
        label("If it saves you some logins, a small tip keeps it going \uD83D\uDE4F");
        ImageView qr = new ImageView(this);
        qr.setImageResource(R.drawable.upi_qr);
        qr.setAdjustViewBounds(true);
        qr.setContentDescription("UPI QR code to pay Ravi Saini");
        LinearLayout.LayoutParams size = new LinearLayout.LayoutParams(dp(220), dp(220));
        size.gravity = Gravity.CENTER_HORIZONTAL;
        size.topMargin = dp(12);
        column.addView(qr, size);
        label("Scan with any UPI app \u2022 Ravi Saini");
        primary(button("\uD83C\uDDEE\uD83C\uDDF3 Tip by UPI", v -> payByUpi()));
        button("\uD83D\uDCCB Copy UPI ID: " + UPI_ID, v -> copyUpi("UPI ID copied \uD83D\uDC9B"));
        if (!PAYPAL_LINK.isEmpty()) {
            button("\uD83C\uDF0D Tip by PayPal (outside India)", v -> open(PAYPAL_LINK));
        }
        column = page;

        ScrollView scroll = new ScrollView(this);
        scroll.setFitsSystemWindows(true);
        scroll.setBackgroundColor(PAGE);
        scroll.addView(column);
        setContentView(scroll);

        if (Build.VERSION.SDK_INT >= 33) {
            requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS}, 1);
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        Prefs.get(this).registerOnSharedPreferenceChangeListener(listener);
        showLog();
        if (portal.getText().length() == 0) findPortal(false);
        if (Prefs.get(this).getBoolean("enabled", false)) LoginService.start(this);
    }

    @Override
    protected void onPause() {
        Prefs.get(this).unregisterOnSharedPreferenceChangeListener(listener);
        super.onPause();
    }

    /** Fills in the address. The user still has to check it and press Save & start. */
    private void findPortal(boolean tellIfMissing) {
        new Thread(() -> {
            String found = Portal.detect(getApplicationContext());
            runOnUiThread(() -> {
                if (isDestroyed()) return;
                if (found != null) {
                    portal.setText(found);
                    toast("Found " + found + "\nCheck it is your institute's, then press Save & start");
                } else if (tellIfMissing) {
                    toast("No login page found. Connect to the Wi-Fi while signed out, or type the address");
                }
            });
        }).start();
    }

    private void showLog() {
        log.setText(Prefs.get(this).getString("log", "Nothing yet"));
    }

    private int dp(int value) {
        return (int) (value * getResources().getDisplayMetrics().density);
    }

    private GradientDrawable rounded(int radius, int... colors) {
        GradientDrawable d = new GradientDrawable();
        if (colors.length == 1) d.setColor(colors[0]);
        else {
            d.setOrientation(GradientDrawable.Orientation.TL_BR);
            d.setColors(colors);
        }
        d.setCornerRadius(dp(radius));
        return d;
    }

    private static LinearLayout.LayoutParams row(int top) {
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        p.topMargin = top;
        return p;
    }

    private TextView text(String value, int size, int color, String font) {
        TextView t = new TextView(this);
        t.setText(value);
        t.setTextSize(size);
        t.setTextColor(color);
        t.setTypeface(Typeface.create(font, Typeface.NORMAL));
        return t;
    }

    private void header() {
        LinearLayout h = new LinearLayout(this);
        h.setOrientation(LinearLayout.VERTICAL);
        h.setPadding(dp(20), dp(22), dp(20), dp(22));
        h.setBackground(rounded(24, 0xFF1E4F91, 0xFF2F9BD6));
        h.addView(text("\uD83D\uDCF6 WiFi AutoAuth", 28, Color.WHITE, "sans-serif-black"));
        h.addView(text("Sign in once. Stay online. \u2728", 15, 0xFFE3F2FD, "sans-serif-light"));
        column.addView(h, row(0));
    }

    /** Starts a white card; views added after this go inside it. */
    private void card(String title) {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(dp(16), dp(14), dp(16), dp(16));
        box.setBackground(rounded(18, Color.WHITE));
        box.setElevation(dp(2));
        column.addView(box, row(dp(14)));
        box.addView(text(title, 18, BLUE, "sans-serif-medium"));
        column = box;
    }

    private void label(String value) {
        TextView t = text(value, 14, 0xFF5F6B7A, "sans-serif");
        t.setPadding(0, dp(10), 0, 0);
        column.addView(t);
    }

    private void primary(Button b) {
        b.setBackground(rounded(14, BLUE));
        b.setTextColor(Color.WHITE);
    }

    private void payByUpi() {
        Uri uri = Uri.parse("upi://pay").buildUpon()
                .appendQueryParameter("pa", UPI_ID)
                .appendQueryParameter("pn", "Ravi Saini")
                .appendQueryParameter("tn", "Coffee")
                .appendQueryParameter("cu", "INR")
                .build();
        try {
            startActivity(new Intent(Intent.ACTION_VIEW, uri));
        } catch (ActivityNotFoundException e) {
            copyUpi("No UPI app found, so the UPI ID was copied");
        }
    }

    private void copyUpi(String message) {
        getSystemService(ClipboardManager.class)
                .setPrimaryClip(ClipData.newPlainText("UPI ID", UPI_ID));
        toast(message);
    }

    private void open(String link) {
        try {
            startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(link)));
        } catch (ActivityNotFoundException e) {
            toast("No browser found");
        }
    }

    private EditText field(String value, int type) {
        EditText e = new EditText(this);
        e.setInputType(type);
        e.setText(value);
        column.addView(e);
        return e;
    }

    private Button button(String text, View.OnClickListener action) {
        Button b = new Button(this);
        b.setText(text);
        b.setAllCaps(false);
        b.setTextSize(15);
        b.setTextColor(INK);
        b.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        b.setBackground(rounded(14, 0xFFE6EDF7));
        b.setOnClickListener(action);
        column.addView(b, row(dp(8)));
        return b;
    }

    private void timeButton(String name, boolean isStart) {
        Button b = button("", null);
        Runnable show = () -> {
            int t = isStart ? start : end;
            b.setText(String.format(Locale.US, "%s %02d:%02d", name, t / 60, t % 60));
        };
        show.run();
        b.setOnClickListener(v -> {
            int t = isStart ? start : end;
            new TimePickerDialog(this, (picker, h, m) -> {
                if (isStart) start = h * 60 + m;
                else end = h * 60 + m;
                show.run();
            }, t / 60, t % 60, true).show();
        });
    }

    private void toast(String text) {
        Toast.makeText(this, text, Toast.LENGTH_LONG).show();
    }
}
