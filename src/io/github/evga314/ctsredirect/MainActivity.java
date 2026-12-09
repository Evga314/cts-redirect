package io.github.evga314.ctsredirect;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.graphics.Color;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.ScrollView;
import android.widget.Switch;
import android.widget.TextView;
import android.widget.Toast;

import java.util.Collections;
import java.util.List;

public class MainActivity extends Activity {
    private SharedPreferences prefs;
    private Switch swEnabled;
    private RadioGroup rgMode;
    private LinearLayout boxBroadcast, boxApp, boxShell;
    private EditText etBcAction, etBcPkg, etAppTarget, etShellCmd;
    private CheckBox cbShellRoot;

    @SuppressWarnings("deprecation")
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        boolean xposedActive = false;
        try {
            prefs = getSharedPreferences(Prefs.PREFS_NAME, Context.MODE_WORLD_READABLE);
            xposedActive = true;
        } catch (SecurityException e) {
            prefs = getSharedPreferences(Prefs.PREFS_NAME, Context.MODE_PRIVATE);
        }

        int pad = dp(16);
        ScrollView scroll = new ScrollView(this);
        scroll.setFitsSystemWindows(true);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(pad, pad, pad, pad);
        scroll.addView(root);

        TextView tvStatus = new TextView(this);
        tvStatus.setTextSize(14);
        tvStatus.setPadding(0, 0, 0, dp(12));
        if (xposedActive) {
            tvStatus.setText(R.string.status_active);
            tvStatus.setTextColor(Color.parseColor("#66BB6A"));
        } else {
            tvStatus.setText(R.string.status_inactive);
            tvStatus.setTextColor(Color.parseColor("#EF5350"));
        }
        root.addView(tvStatus);

        swEnabled = new Switch(this);
        swEnabled.setText(R.string.toggle_enabled);
        swEnabled.setTextSize(16);
        swEnabled.setChecked(prefs.getBoolean(Prefs.KEY_ENABLED, true));
        swEnabled.setPadding(0, dp(4), 0, dp(14));
        root.addView(swEnabled);

        TextView tvMode = new TextView(this);
        tvMode.setText(R.string.label_action);
        tvMode.setTextSize(15);
        root.addView(tvMode);

        rgMode = new RadioGroup(this);
        rgMode.setPadding(0, dp(4), 0, dp(12));
        int[] labelIds = {
            R.string.mode_assist,
            R.string.mode_broadcast,
            R.string.mode_app,
            R.string.mode_shell
        };
        for (int i = 0; i < labelIds.length; i++) {
            RadioButton rb = new RadioButton(this);
            rb.setId(i);
            rb.setText(labelIds[i]);
            rb.setPadding(dp(4), dp(6), 0, dp(6));
            rgMode.addView(rb);
        }
        int savedMode = prefs.getInt(Prefs.KEY_MODE, Prefs.MODE_ASSIST);
        rgMode.check(savedMode);
        root.addView(rgMode);

        boxBroadcast = makeBox();
        etBcAction = addInput(boxBroadcast, getString(R.string.hint_bc_action), prefs.getString(Prefs.KEY_BC_ACTION, ""));
        etBcPkg = addInput(boxBroadcast, getString(R.string.hint_bc_pkg), prefs.getString(Prefs.KEY_BC_PKG, ""));
        root.addView(boxBroadcast);

        boxApp = makeBox();
        etAppTarget = addInput(boxApp, getString(R.string.hint_app_target), prefs.getString(Prefs.KEY_APP_TARGET, ""));
        Button btnPick = new Button(this);
        btnPick.setText(R.string.btn_pick_app);
        btnPick.setOnClickListener(v -> openAppPicker());
        boxApp.addView(btnPick);
        root.addView(boxApp);

        boxShell = makeBox();
        etShellCmd = addInput(boxShell, getString(R.string.hint_shell_cmd), prefs.getString(Prefs.KEY_SHELL_CMD, ""));
        cbShellRoot = new CheckBox(this);
        cbShellRoot.setText(R.string.cb_shell_root);
        cbShellRoot.setChecked(prefs.getBoolean(Prefs.KEY_SHELL_ROOT, false));
        boxShell.addView(cbShellRoot);
        root.addView(boxShell);

        rgMode.setOnCheckedChangeListener((g, id) -> updateVisibility(id));
        updateVisibility(savedMode);

        LinearLayout btnRow = new LinearLayout(this);
        btnRow.setOrientation(LinearLayout.HORIZONTAL);
        btnRow.setPadding(0, dp(16), 0, 0);

        Button btnSave = new Button(this);
        btnSave.setText(R.string.btn_save);
        btnSave.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1));
        btnSave.setOnClickListener(v -> {
            savePrefs();
            Toast.makeText(this, R.string.toast_saved, Toast.LENGTH_SHORT).show();
        });

        Button btnHelp = new Button(this);
        btnHelp.setText(R.string.btn_help);
        btnHelp.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1));
        btnHelp.setOnClickListener(v -> showHelpDialog());

        btnRow.addView(btnSave);
        btnRow.addView(btnHelp);
        root.addView(btnRow);

        setContentView(scroll);
    }

    private LinearLayout makeBox() {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(0, dp(4), 0, dp(8));
        return box;
    }

    private EditText addInput(LinearLayout parent, String hint, String value) {
        EditText et = new EditText(this);
        et.setHint(hint);
        et.setText(value);
        et.setSingleLine(true);
        parent.addView(et);
        return et;
    }

    private void updateVisibility(int mode) {
        boxBroadcast.setVisibility(mode == Prefs.MODE_BROADCAST ? View.VISIBLE : View.GONE);
        boxApp.setVisibility(mode == Prefs.MODE_APP ? View.VISIBLE : View.GONE);
        boxShell.setVisibility(mode == Prefs.MODE_SHELL ? View.VISIBLE : View.GONE);
    }

    private void savePrefs() {
        prefs.edit()
            .putBoolean(Prefs.KEY_ENABLED, swEnabled.isChecked())
            .putInt(Prefs.KEY_MODE, rgMode.getCheckedRadioButtonId())
            .putString(Prefs.KEY_BC_ACTION, etBcAction.getText().toString().trim())
            .putString(Prefs.KEY_BC_PKG, etBcPkg.getText().toString().trim())
            .putString(Prefs.KEY_APP_TARGET, etAppTarget.getText().toString().trim())
            .putString(Prefs.KEY_SHELL_CMD, etShellCmd.getText().toString().trim())
            .putBoolean(Prefs.KEY_SHELL_ROOT, cbShellRoot.isChecked())
            .apply();
    }

    private void openAppPicker() {
        new Thread(() -> {
            PackageManager pm = getPackageManager();
            Intent main = new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER);
            List<ResolveInfo> apps = pm.queryIntentActivities(main, 0);
            Collections.sort(apps, new ResolveInfo.DisplayNameComparator(pm));

            final String[] names = new String[apps.size()];
            final String[] pkgs = new String[apps.size()];
            for (int i = 0; i < apps.size(); i++) {
                ResolveInfo ri = apps.get(i);
                names[i] = ri.loadLabel(pm) + " (" + ri.activityInfo.packageName + ")";
                pkgs[i] = ri.activityInfo.packageName;
            }

            runOnUiThread(() -> new AlertDialog.Builder(this)
                .setTitle(R.string.dialog_pick_app)
                .setItems(names, (d, which) -> etAppTarget.setText(pkgs[which]))
                .show());
        }).start();
    }

    private void showHelpDialog() {
        new AlertDialog.Builder(this)
            .setTitle(R.string.help_title)
            .setMessage(R.string.help_text)
            .setPositiveButton(R.string.btn_close, null)
            .show();
    }

    private int dp(int v) {
        return Math.round(v * getResources().getDisplayMetrics().density);
    }
}
