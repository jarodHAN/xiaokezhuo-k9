package com.k6.desk.core;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.Service;
import android.content.Intent;
import android.os.Build;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.util.Log;

import com.k6.desk.MainActivity;

/**
 * 自由时间守护。
 * 达标解锁后应用会退到后台，普通 Activity 的计时会随 onPause 停止，
 * 因此自由时间的倒计时必须交给前台服务；结束时把应用拉回前台并重新锁定。
 */
public class GuardService extends Service {

    private static final String TAG = "K6Guard";
    private static final String CHANNEL = "k6_guard";
    private static final int NID = 1001;

    private final Handler handler = new Handler(Looper.getMainLooper());

    private final Runnable ticker = new Runnable() {
        @Override public void run() { tick(); }
    };

    @Override public void onCreate() {
        super.onCreate();
        createChannel();
        startForeground(NID, buildNotification("自由时间管控中", ""));
        handler.postDelayed(ticker, 1000);
        Log.i(TAG, "started");
    }

    private void tick() {
        Prefs p = new Prefs(this);
        long now = System.currentTimeMillis();

        // 应急口令窗口：什么都不扣；窗口一到就把应用拉回来重新管控
        long grant = p.emgGrantUntil();
        if (grant > 0) {
            if (now < grant) {
                handler.postDelayed(ticker, 1000);
                return;
            }
            p.setEmgGrantUntil(0L);
            p.setMode(0);              // MODE_LEARN
            bringBack("emergency_over");
            return;
        }

        // 网课期间冻结自由时间：网课本身是学习行为，不该被扣时长
        if (now < p.netClassUntil()) {
            handler.postDelayed(ticker, 1000);
            return;
        }
        if (p.mode() != 1) {          // 1 == MODE_FREE
            stopSelf();
            return;
        }
        TimeLedger l = TimeLedger.get(this, p);
        l.addFree(1);
        int left = l.remainFree();

        if (left <= 0) {
            l.save();
            Log.i(TAG, "free time over, bringing app back");
            bringBack("free_over");
            return;
        }

        if (left % 15 == 0) l.save();
        if (left % 5 == 0) {
            NotificationManager nm = (NotificationManager) getSystemService(NOTIFICATION_SERVICE);
            if (nm != null) nm.notify(NID, buildNotification("免答题时间", TimeLedger.fmtFree(left)));
        }
        handler.postDelayed(ticker, 1000);
    }

    /** 把应用拉回前台并通知它切换到锁定页 */
    private void bringBack(String extra) {
        Intent i = new Intent(this, MainActivity.class);
        i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK
                | Intent.FLAG_ACTIVITY_CLEAR_TOP
                | Intent.FLAG_ACTIVITY_SINGLE_TOP);
        i.putExtra(extra, true);
        try {
            startActivity(i);
        } catch (Throwable t) {
            Log.w(TAG, "launch failed", t);
        }
        stopSelf();
    }

    private String clock(int sec) {
        return String.format(java.util.Locale.US, "%02d:%02d", sec / 60, sec % 60);
    }

    private void createChannel() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return;
        NotificationManager nm = (NotificationManager) getSystemService(NOTIFICATION_SERVICE);
        if (nm == null) return;
        NotificationChannel ch = new NotificationChannel(
                CHANNEL, "学习时间管控", NotificationManager.IMPORTANCE_LOW);
        ch.setDescription("自由时间的剩余提醒与到期锁定");
        ch.setShowBadge(false);
        nm.createNotificationChannel(ch);
    }

    private Notification buildNotification(String title, String text) {
        Notification.Builder b = Build.VERSION.SDK_INT >= Build.VERSION_CODES.O
                ? new Notification.Builder(this, CHANNEL)
                : new Notification.Builder(this);
        b.setContentTitle(title)
                .setContentText(text)
                .setSmallIcon(android.R.drawable.ic_lock_lock)
                .setOngoing(true)
                .setOnlyAlertOnce(true);
        return b.build();
    }

    @Override public int onStartCommand(Intent intent, int flags, int startId) {
        return START_STICKY;
    }

    @Override public void onDestroy() {
        handler.removeCallbacksAndMessages(null);
        Log.i(TAG, "stopped");
        super.onDestroy();
    }

    @Override public IBinder onBind(Intent intent) { return null; }
}
