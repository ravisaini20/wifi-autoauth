package app.gauth.wifi;

import android.Manifest;
import android.app.Activity;
import android.app.TimePickerDialog;
import android.content.Intent;
import android.content.SharedPreferences;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.PowerManager;
import android.provider.Settings;
import android.text.InputType;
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
        int pad = (int) (20 * getResources().getDisplayMetrics().density);
        column.setPadding(pad, pad, pad, pad);

        label("Portal address (from your login page)");
        portal = field(p.getString("portal", ""), InputType.TYPE_CLASS_TEXT
                | InputType.TYPE_TEXT_VARIATION_URI);
        portal.setHint("Found automatically when signed out");
        button("Find my portal", v -> findPortal(true));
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

        CheckBox window = new CheckBox(this);
        window.setText("Only during these hours");
        window.setChecked(p.getBoolean("window", false));
        column.addView(window);
        timeButton("From", true);
        timeButton("Until", false);

        button("Save & start", v -> {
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
            toast("Started");
        });
        button("Stop", v -> {
            p.edit().putBoolean("enabled", false).apply();
            LoginService.stop(this);
            Prefs.log(this, "Stopped");
        });
        button("Allow running in background", v -> {
            if (getSystemService(PowerManager.class).isIgnoringBatteryOptimizations(getPackageName())) {
                toast("Already allowed");
                return;
            }
            startActivity(new Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS,
                    Uri.parse("package:" + getPackageName())));
        });

        label("Activity");
        log = new TextView(this);
        log.setTextIsSelectable(true);
        column.addView(log);

        ScrollView scroll = new ScrollView(this);
        scroll.setFitsSystemWindows(true);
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

    private void label(String text) {
        TextView t = new TextView(this);
        t.setText(text);
        t.setPadding(0, 24, 0, 0);
        column.addView(t);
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
        b.setOnClickListener(action);
        column.addView(b);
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
