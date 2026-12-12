package io.github.evga314.ctsredirect;

import android.app.SearchManager;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.os.Binder;
import android.os.Bundle;
import android.os.UserHandle;

import de.robv.android.xposed.IXposedHookLoadPackage;
import de.robv.android.xposed.XC_MethodHook;
import de.robv.android.xposed.XSharedPreferences;
import de.robv.android.xposed.XposedBridge;
import de.robv.android.xposed.XposedHelpers;
import de.robv.android.xposed.callbacks.XC_LoadPackage;

public class Hook implements IXposedHookLoadPackage {
    private static final String TAG = "CTSRedirect: ";

    @Override
    public void handleLoadPackage(XC_LoadPackage.LoadPackageParam lpparam) {
        if (!"android".equals(lpparam.packageName)) return;

        final ClassLoader cl = lpparam.classLoader;
        final XSharedPreferences prefs = new XSharedPreferences(Prefs.PKG, Prefs.PREFS_NAME);

        XC_MethodHook redirectHook = new XC_MethodHook() {
            @Override
            protected void beforeHookedMethod(MethodHookParam param) {
                prefs.reload();
                if (!prefs.getBoolean(Prefs.KEY_ENABLED, true)) return;

                param.setResult(null);

                Context ctx = getServiceContext(param.thisObject);
                if (ctx == null) {
                    XposedBridge.log(TAG + "failed to resolve Context");
                    return;
                }

                long token = Binder.clearCallingIdentity();
                try {
                    dispatch(ctx, cl, prefs);
                } catch (Throwable t) {
                    XposedBridge.log(TAG + "dispatch error: " + t);
                } finally {
                    Binder.restoreCallingIdentity(token);
                }
            }
        };

        int hooked = 0;
        Class<?> stub = XposedHelpers.findClassIfExists(
            "com.android.server.contextualsearch.ContextualSearchManagerService$ContextualSearchManagerStub",
            cl
        );
        if (stub != null) {
            hooked += XposedBridge.hookAllMethods(stub, "startContextualSearch", redirectHook).size();
            hooked += XposedBridge.hookAllMethods(stub, "startContextualSearchForActivity", redirectHook).size();
        }
        if (hooked == 0) {
            Class<?> svc = XposedHelpers.findClassIfExists(
                "com.android.server.contextualsearch.ContextualSearchManagerService",
                cl
            );
            if (svc != null) {
                hooked += XposedBridge.hookAllMethods(svc, "startContextualSearch", redirectHook).size();
                hooked += XposedBridge.hookAllMethods(svc, "startContextualSearchForActivity", redirectHook).size();
            }
        }
        XposedBridge.log(TAG + "hooked methods = " + hooked);
    }

    private static Context getServiceContext(Object target) {
        try {
            return (Context) XposedHelpers.callMethod(target, "getContext");
        } catch (Throwable ignored) {
            try {
                Object outer = XposedHelpers.getObjectField(target, "this$0");
                return (Context) XposedHelpers.callMethod(outer, "getContext");
            } catch (Throwable t) {
                return null;
            }
        }
    }

    private static void dispatch(Context ctx, ClassLoader cl, XSharedPreferences prefs) {
        Object currentUser = XposedHelpers.getStaticObjectField(UserHandle.class, "CURRENT");
        int mode = prefs.getInt(Prefs.KEY_MODE, Prefs.MODE_ASSIST);

        if (mode == Prefs.MODE_ASSIST) {
            launchSystemAssist(ctx, cl, currentUser);
        } else if (mode == Prefs.MODE_BROADCAST) {
            String action = prefs.getString(Prefs.KEY_BC_ACTION, "").trim();
            String pkg = prefs.getString(Prefs.KEY_BC_PKG, "").trim();
            if (action.isEmpty()) return;
            Intent i = new Intent(action);
            if (!pkg.isEmpty()) i.setPackage(pkg);
            i.addFlags(Intent.FLAG_RECEIVER_FOREGROUND | Intent.FLAG_INCLUDE_STOPPED_PACKAGES);
            XposedHelpers.callMethod(ctx, "sendBroadcastAsUser", i, currentUser);
        } else if (mode == Prefs.MODE_APP) {
            String target = prefs.getString(Prefs.KEY_APP_TARGET, "").trim();
            if (target.isEmpty()) return;
            Intent i = null;
            if (target.contains("/")) {
                ComponentName cn = ComponentName.unflattenFromString(target);
                if (cn != null) i = new Intent().setComponent(cn);
            } else {
                i = ctx.getPackageManager().getLaunchIntentForPackage(target);
            }
            if (i != null) {
                i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                XposedHelpers.callMethod(ctx, "startActivityAsUser", i, currentUser);
            }
        } else if (mode == Prefs.MODE_SHELL) {
            String cmd = prefs.getString(Prefs.KEY_SHELL_CMD, "").trim();
            if (cmd.isEmpty()) return;
            Intent i = new Intent(Prefs.ACTION_RUN_SHELL);
            i.setPackage(Prefs.PKG);
            i.addFlags(Intent.FLAG_RECEIVER_FOREGROUND | Intent.FLAG_INCLUDE_STOPPED_PACKAGES);
            XposedHelpers.callMethod(ctx, "sendBroadcastAsUser", i, currentUser);
        }
    }

    private static void launchSystemAssist(Context ctx, ClassLoader cl, Object currentUser) {
        Bundle args = new Bundle();

        try {
            Class<?> localServices = XposedHelpers.findClassIfExists("com.android.server.LocalServices", cl);
            Class<?> sbInternal = XposedHelpers.findClassIfExists("com.android.server.statusbar.StatusBarManagerInternal", cl);
            if (localServices != null && sbInternal != null) {
                Object sbm = XposedHelpers.callStaticMethod(
                    localServices, "getService", new Class<?>[] { Class.class }, sbInternal
                );
                if (sbm != null) {
                    XposedHelpers.callMethod(sbm, "startAssist", args);
                    return;
                }
            }
        } catch (Throwable t) {
            XposedBridge.log(TAG + "StatusBarManagerInternal.startAssist failed: " + t);
        }

        try {
            SearchManager sm = (SearchManager) ctx.getSystemService(Context.SEARCH_SERVICE);
            if (sm != null) {
                XposedHelpers.callMethod(sm, "launchAssist", args);
                return;
            }
        } catch (Throwable t) {
            XposedBridge.log(TAG + "SearchManager.launchAssist failed: " + t);
        }

        Intent i = new Intent(Intent.ACTION_ASSIST);
        i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        XposedHelpers.callMethod(ctx, "startActivityAsUser", i, currentUser);
    }
}
