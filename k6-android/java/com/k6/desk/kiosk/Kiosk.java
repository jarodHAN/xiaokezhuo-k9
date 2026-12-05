package com.k6.desk.kiosk;

import android.app.Activity;
import android.app.admin.DevicePolicyManager;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.util.Log;
import android.widget.Toast;

import com.k6.desk.MainActivity;
import com.k6.desk.core.Prefs;

import java.util.List;

/**
 * 设备管控封装。
 * 未取得 Device Owner 时，所有强管控调用都会静默跳过（演示模式），
 * 应用仍然可用，但无法阻止用户退出。
 */
public final class Kiosk {

    private static final String TAG = "K6Kiosk";

    private Kiosk() {}

    public static DevicePolicyManager dpm(Context c) {
        return (DevicePolicyManager) c.getSystemService(Context.DEVICE_POLICY_SERVICE);
    }

    public static ComponentName admin(Context c) {
        return new ComponentName(c, K6AdminReceiver.class);
    }

    public static boolean isOwner(Context c) {
        try {
            DevicePolicyManager d = dpm(c);
            return d != null && d.isDeviceOwnerApp(c.getPackageName());
        } catch (Throwable t) {
            return false;
        }
    }

    public static boolean isLocked(Activity a) {
        try {
            android.app.ActivityManager am =
                    (android.app.ActivityManager) a.getSystemService(Context.ACTIVITY_SERVICE);
            return am != null
                    && am.getLockTaskModeState() == android.app.ActivityManager.LOCK_TASK_MODE_LOCKED;
        } catch (Throwable t) {
            return false;
        }
    }

    /** 进入学习模式锁定 */
    public static void lock(Activity a) {
        if (!isOwner(a)) return;
        try {
            DevicePolicyManager d = dpm(a);
            d.setLockTaskPackages(admin(a), whitelist(a));
            takeHome(a);
            if (!isLocked(a)) a.startLockTask();
        } catch (Throwable t) {
            Log.w(TAG, "lock failed", t);
        }
    }

    /**
     * 构建 LockTask 白名单：本应用 + 网课应用 + 家长额外放行的应用。
     * <p>白名单里的应用可以在锁定态下被启动，且不会因为"非白名单应用"被系统拦下；
     * 按 Home 仍回到本应用（本应用持有默认桌面）。</p>
     */
    public static String[] whitelist(Context c) {
        java.util.LinkedHashSet<String> set = new java.util.LinkedHashSet<>();
        set.add(c.getPackageName());
        Prefs p = new Prefs(c);
        if (p.netClassOn()) {
            String net = p.netClassPkg();
            if (net != null && !net.isEmpty() && isInstalled(c, net)) set.add(net);
        }
        for (String extra : p.extraAllowed()) {
            if (extra != null && !extra.isEmpty() && isInstalled(c, extra)) set.add(extra);
        }
        return set.toArray(new String[0]);
    }

    /** 白名单变化后需重新下发，否则新加的应用在锁定态下打不开 */
    public static void applyWhitelist(Context c) {
        if (!isOwner(c)) return;
        try {
            dpm(c).setLockTaskPackages(admin(c), whitelist(c));
        } catch (Throwable t) {
            Log.w(TAG, "whitelist failed", t);
        }
    }

    public static boolean isInstalled(Context c, String pkg) {
        try {
            c.getPackageManager().getPackageInfo(pkg, 0);
            return true;
        } catch (Throwable t) {
            return false;
        }
    }

    /** 启动白名单内的应用；非白名单应用在锁定态下会被系统拒绝 */
    public static boolean launch(Context c, String pkg) {
        try {
            Intent i = c.getPackageManager().getLaunchIntentForPackage(pkg);
            if (i == null) return false;
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            c.startActivity(i);
            return true;
        } catch (Throwable t) {
            Log.w(TAG, "launch failed: " + pkg, t);
            return false;
        }
    }

    /** 该包是否在白名单内 */
    public static boolean allowed(Context c, String pkg) {
        if (pkg == null) return false;
        for (String s : whitelist(c)) if (s.equals(pkg)) return true;
        return false;
    }

    public static void unlock(Activity a) {
        try {
            if (isLocked(a)) a.stopLockTask();
        } catch (Throwable t) {
            Log.w(TAG, "unlock failed", t);
        }
        // 退出锁定后立刻把「默认桌面」还给系统，否则按 Home 仍回到本应用，
        // 孩子看到的就是「原来的桌面图标全没了」。
        releaseHome(a);
    }

    // ---------------- 桌面（Home）接管与恢复 ----------------

    /** 记下接管前的原桌面包名，只记一次 */
    public static void rememberHome(Context c) {
        Prefs p = new Prefs(c);
        String saved = p.origHome();
        if (saved != null && !saved.isEmpty() && isInstalled(c, saved)) return;
        String pkg = resolveHomePkg(c, c.getPackageName());
        if (pkg != null && !pkg.isEmpty()) p.setOrigHome(pkg);
    }

    /** 找到系统里除自己之外的一个桌面应用（优先系统应用） */
    public static String resolveHomePkg(Context c, String exclude) {
        try {
            Intent i = new Intent(Intent.ACTION_MAIN);
            i.addCategory(Intent.CATEGORY_HOME);
            List<ResolveInfo> list = c.getPackageManager()
                    .queryIntentActivities(i, PackageManager.MATCH_DEFAULT_ONLY);
            if (list == null || list.isEmpty()) {
                list = c.getPackageManager().queryIntentActivities(i, 0);
            }
            String fallback = null;
            for (ResolveInfo ri : list) {
                if (ri.activityInfo == null) continue;
                String pkg = ri.activityInfo.packageName;
                if (pkg == null || pkg.equals(exclude) || !isInstalled(c, pkg)) continue;
                boolean system = (ri.activityInfo.applicationInfo != null
                        && (ri.activityInfo.applicationInfo.flags
                        & android.content.pm.ApplicationInfo.FLAG_SYSTEM) != 0);
                if (system) return pkg;
                if (fallback == null) fallback = pkg;
            }
            return fallback;
        } catch (Throwable t) {
            Log.w(TAG, "resolve home failed", t);
            return null;
        }
    }

    /** 学习模式下把 Home 键接管到本应用 */
    public static void takeHome(Context c) {
        if (!isOwner(c)) return;
        rememberHome(c);
        try {
            IntentFilter f = new IntentFilter(Intent.ACTION_MAIN);
            f.addCategory(Intent.CATEGORY_HOME);
            f.addCategory(Intent.CATEGORY_DEFAULT);
            dpm(c).addPersistentPreferredActivity(admin(c), f,
                    new ComponentName(c, MainActivity.class));
        } catch (Throwable t) {
            Log.w(TAG, "take home failed", t);
        }
    }

    /** 放开 Home 键：撤掉本应用的默认桌面偏好，把原桌面设回默认 */
    public static void releaseHome(Context c) {
        if (isOwner(c)) {
            try {
                dpm(c).clearPackagePersistentPreferredActivities(admin(c), c.getPackageName());
            } catch (Throwable t) {
                Log.w(TAG, "release home (dpm) failed", t);
            }
        }
        try {
            c.getPackageManager().clearPackagePreferredActivities(c.getPackageName());
        } catch (Throwable t) {
            Log.w(TAG, "release home (pm) failed", t);
        }

        // 只清掉不够：清完就没有默认桌面，按 Home 会弹「选择桌面」。
        // 把接管前记下的原桌面重新设为默认，Home 才会直接回桌面。
        if (!isOwner(c)) return;
        String pkg = new Prefs(c).origHome();
        if (pkg == null || pkg.isEmpty() || pkg.equals(c.getPackageName())) {
            pkg = resolveHomePkg(c, c.getPackageName());
        }
        ComponentName home = homeComponent(c, pkg);
        if (home == null) return;
        try {
            IntentFilter f = new IntentFilter(Intent.ACTION_MAIN);
            f.addCategory(Intent.CATEGORY_HOME);
            f.addCategory(Intent.CATEGORY_DEFAULT);
            dpm(c).addPersistentPreferredActivity(admin(c), f, home);
        } catch (Throwable t) {
            Log.w(TAG, "restore default home failed", t);
        }
    }

    /** 某个桌面包里的 HOME Activity */
    private static ComponentName homeComponent(Context c, String pkg) {
        if (pkg == null || pkg.isEmpty()) return null;
        try {
            Intent i = new Intent(Intent.ACTION_MAIN);
            i.addCategory(Intent.CATEGORY_HOME);
            i.setPackage(pkg);
            ResolveInfo ri = c.getPackageManager().resolveActivity(i, PackageManager.MATCH_DEFAULT_ONLY);
            if (ri == null || ri.activityInfo == null) return null;
            return new ComponentName(ri.activityInfo.packageName, ri.activityInfo.name);
        } catch (Throwable t) {
            return null;
        }
    }

    /** 拉起系统原来的桌面 */
    public static boolean launchOriginalHome(Context c) {
        String pkg = new Prefs(c).origHome();
        if (pkg == null || pkg.isEmpty() || pkg.equals(c.getPackageName()) || !isInstalled(c, pkg)) {
            pkg = resolveHomePkg(c, c.getPackageName());
        }
        if (pkg == null || pkg.isEmpty()) return false;
        try {
            Intent i = new Intent(Intent.ACTION_MAIN);
            i.addCategory(Intent.CATEGORY_HOME);
            i.setPackage(pkg);
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            if (i.resolveActivity(c.getPackageManager()) == null) {
                i = c.getPackageManager().getLaunchIntentForPackage(pkg);
                if (i == null) return false;
                i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            }
            c.startActivity(i);
            return true;
        } catch (Throwable t) {
            Log.w(TAG, "launch home failed: " + pkg, t);
            return false;
        }
    }

    /** 打开系统的「默认桌面」选择页，作为兜底出口 */
    public static void openHomePicker(Activity a) {
        try {
            a.startActivity(new Intent(Settings.ACTION_HOME_SETTINGS));
            toast(a, "请在系统设置里把「桌面」改回原来的桌面");
        } catch (Throwable t) {
            toast(a, "请按 Home 键，在弹窗里选择原来的桌面");
        }
    }

    /** 退出管控 / 结束自由时间：恢复到平板原来的桌面 */
    public static void backToDesktop(Activity a) {
        releaseHome(a);
        if (!launchOriginalHome(a)) openHomePicker(a);
    }

    /** 解除设备所有者，让平板恢复成普通设备（家长出口，防止被永久锁死） */
    public static void clearOwner(Context c) {
        try {
            DevicePolicyManager d = dpm(c);
            if (d == null) return;
            ComponentName admin = admin(c);
            String pkg = c.getPackageName();
            try { d.setStatusBarDisabled(admin, false); } catch (Throwable ignored) {}
            try { d.setUninstallBlocked(admin, pkg, false); } catch (Throwable ignored) {}
            try { d.setLockTaskPackages(admin, new String[]{}); } catch (Throwable ignored) {}
            // 该重载在各版 SDK 的可见性不一致，走反射，避免被隐藏 API 卡住编译
            try {
                DevicePolicyManager.class
                        .getMethod("clearUserRestrictions", ComponentName.class, Bundle.class)
                        .invoke(d, admin, new Bundle());
            } catch (Throwable ignored) {}
            // 先撤掉「接管桌面」的偏好，否则解除后 Home 仍会回到本应用
            releaseHome(c);
            d.clearDeviceOwnerApp(pkg);
        } catch (Throwable t) {
            Log.w(TAG, "clearOwner failed", t);
        }
    }

    public static boolean harden(Context c) {
        if (!isOwner(c)) return false;
        DevicePolicyManager d = dpm(c);
        ComponentName admin = admin(c);
        rememberHome(c);
        try { d.setStatusBarDisabled(admin, true); } catch (Throwable t) { Log.w(TAG, "statusbar", t); }
        try { d.setUninstallBlocked(admin, c.getPackageName(), true); } catch (Throwable t) { Log.w(TAG, "uninstall", t); }
        // 不禁截屏：对孩子没有实际约束力，却会让家长无法截图求助、也让验收截图全黑
        try { d.setScreenCaptureDisabled(admin, false); } catch (Throwable t) { Log.w(TAG, "capture", t); }
        try {
            d.addUserRestriction(admin, android.os.UserManager.DISALLOW_SAFE_BOOT);
            d.addUserRestriction(admin, android.os.UserManager.DISALLOW_FACTORY_RESET);
            d.addUserRestriction(admin, android.os.UserManager.DISALLOW_INSTALL_UNKNOWN_SOURCES);
        } catch (Throwable t) { Log.w(TAG, "restriction", t); }
        // 默认桌面改为「学习时才接管」，见 lock()/unlock()；
        // 开机就永久接管会让平板的原桌面图标永远消失。
        return true;
    }

    public static void toast(Activity a, String msg) {
        try { Toast.makeText(a, msg, Toast.LENGTH_LONG).show(); } catch (Throwable ignored) {}
    }

    public static String describe(Activity a) {
        if (!isOwner(a)) return "未授权（演示模式）";
        StringBuilder sb = new StringBuilder("设备所有者已生效");
        if (Build.VERSION.SDK_INT >= 23) {
            try {
                if (dpm(a).isStatusBarDisabled()) sb.append(" · 状态栏已禁");
            } catch (Throwable ignored) {}
        }
        if (isLocked(a)) sb.append(" · 已锁定");
        return sb.toString();
    }
}
