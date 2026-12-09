package io.github.evga314.ctsredirect;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;

public class ShellReceiver extends BroadcastReceiver {
    @SuppressWarnings("deprecation")
    @Override
    public void onReceive(Context context, Intent intent) {
        if (intent == null || !Prefs.ACTION_RUN_SHELL.equals(intent.getAction())) return;

        SharedPreferences prefs;
        try {
            prefs = context.getSharedPreferences(Prefs.PREFS_NAME, Context.MODE_WORLD_READABLE);
        } catch (SecurityException e) {
            prefs = context.getSharedPreferences(Prefs.PREFS_NAME, Context.MODE_PRIVATE);
        }

        if (!prefs.getBoolean(Prefs.KEY_ENABLED, true)) return;
        if (prefs.getInt(Prefs.KEY_MODE, Prefs.MODE_ASSIST) != Prefs.MODE_SHELL) return;

        final String cmd = prefs.getString(Prefs.KEY_SHELL_CMD, "").trim();
        final boolean useRoot = prefs.getBoolean(Prefs.KEY_SHELL_ROOT, false);
        if (cmd.isEmpty()) return;

        final PendingResult pending = goAsync();
        new Thread(() -> {
            try {
                ShellRunner.run(cmd, useRoot);
            } finally {
                pending.finish();
            }
        }).start();
    }
}
