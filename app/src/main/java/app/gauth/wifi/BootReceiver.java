package app.gauth.wifi;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

/** Starts again after a reboot or an app update. */
public class BootReceiver extends BroadcastReceiver {
    @Override
    public void onReceive(Context c, Intent intent) {
        if (Prefs.get(c).getBoolean("enabled", false)) LoginService.start(c);
    }
}
