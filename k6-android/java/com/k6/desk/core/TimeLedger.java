package com.k6.desk.core;

import android.content.Context;
import android.os.SystemClock;
import android.provider.Settings;
import android.security.keystore.KeyGenParameterSpec;
import android.security.keystore.KeyProperties;
import android.util.Base64;
import android.util.Log;

import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.nio.charset.StandardCharsets;
import java.security.KeyStore;
import java.util.Calendar;
import java.util.Locale;

import javax.crypto.KeyGenerator;
import javax.crypto.Mac;
import javax.crypto.SecretKey;

/**
 * 时长账本。
 * 目标：改系统时间、杀进程、重启设备，都不能让"已用时长"归零。
 * 实现：本地 JSON + Keystore HMAC 签名 + 双时钟（墙上时间 / 开机单调时间）交叉校验。
 */
public class TimeLedger {

    private static final String TAG = "K6Ledger";
    private static final String FILE = "ledger.dat";
    private static final String KEY_ALIAS = "k6_ledger_hmac";

    public String dayKey;
    public int quotaSec;
    public int consumedSec;
    public int freeSec;
    public int freeConsumedSec;
    public int answered;
    public int correct;
    public boolean lessonDone;
    public boolean tampered;

    private long lastWall;
    private long lastElapsed;
    private long seq;
    private int bootCount;

    private static TimeLedger INSTANCE;

    private final Context ctx;
    private final File file;

    private TimeLedger(Context c) {
        ctx = c.getApplicationContext();
        file = new File(ctx.getFilesDir(), FILE);
    }

    /** 进程内单例：Activity 与前台服务共用同一份账本，避免重复计时 */
    public static synchronized TimeLedger get(Context c, Prefs prefs) {
        if (INSTANCE == null) INSTANCE = load(c, prefs);
        return INSTANCE;
    }

    public static synchronized TimeLedger load(Context c, Prefs prefs) {
        TimeLedger l = new TimeLedger(c);
        boolean exists = l.file.exists();
        if (exists) {
            try {
                String raw = read(l.file);
                JSONObject o = new JSONObject(raw);
                String payload = o.getString("p");
                String sig = o.getString("s");
                if (!sign(payload).equals(sig)) {
                    l.tampered = true;
                    Log.w(TAG, "signature mismatch");
                }
                JSONObject p = new JSONObject(payload);
                l.dayKey = p.optString("day", "");
                l.quotaSec = p.optInt("quota", prefs.quotaMin() * 60);
                l.consumedSec = p.optInt("consumed", 0);
                l.freeSec = p.optInt("free", prefs.freeMin() * 60);
                l.freeConsumedSec = p.optInt("freeUsed", 0);
                l.answered = p.optInt("answered", 0);
                l.correct = p.optInt("correct", 0);
                l.lessonDone = p.optBoolean("lesson", false);
                l.lastWall = p.optLong("wall", 0);
                l.lastElapsed = p.optLong("elapsed", 0);
                l.seq = p.optLong("seq", 0);
                l.bootCount = p.optInt("boot", -1);
            } catch (Exception e) {
                Log.w(TAG, "ledger broken: " + e);
                l.tampered = true;
            }
        } else if (prefs.bound()) {
            // 曾经用过，但账本没了：清数据 / 恢复出厂
            l.tampered = true;
        }

        l.checkClock();
        l.rollDayIfNeeded(prefs);
        if (l.consumedSec > l.quotaSec) l.consumedSec = l.quotaSec;
        prefs.setBound(true);
        l.save();
        return l;
    }

    /** 双时钟校验：同一次开机内，墙上时间的增量应当等于单调时间的增量 */
    private void checkClock() {
        long wall = System.currentTimeMillis();
        long el = SystemClock.elapsedRealtime();
        int bc = bootCountOf(ctx);

        if (lastWall > 0) {
            if (bc == bootCount && lastElapsed > 0) {
                long dWall = wall - lastWall;
                long dEl = el - lastElapsed;
                if (Math.abs(dWall - dEl) > 120_000L) {
                    tampered = true;
                    Log.w(TAG, "clock jump same boot: wall=" + dWall + " mono=" + dEl);
                }
            } else if (wall < lastWall - 120_000L) {
                tampered = true;
                Log.w(TAG, "wall clock went backwards across boot");
            }
        }
        if (tampered) {
            // 保守结算：视为已用满，进入待校验锁定
            consumedSec = Math.max(consumedSec, quotaSec);
        }
        lastWall = wall;
        lastElapsed = el;
        bootCount = bc;
    }

    /** 04:00 为日切；跨天后重置当日进度 */
    private void rollDayIfNeeded(Prefs prefs) {
        String today = todayKey();
        if (today.equals(dayKey)) return;

        // 达标后的免答题时段内（自由时间未耗尽）：跨天不重置任务，
        // 孩子在这段时间里无需再答题即可使用平板（默认 2 天）。
        if (isCompleted(prefs) && freeSec > 0 && freeConsumedSec < freeSec) {
            dayKey = today;
            save();
            return;
        }

        boolean missed = dayKey != null && !dayKey.isEmpty() && !lessonDone
                && quotaSec > 0 && consumedSec >= quotaSec * 9 / 10;
        int q = prefs.quotaMin() * 60;
        if (missed) q = Math.max(20 * 60, q - 10 * 60); // 未完成且额度用尽：次日扣 10 分钟

        dayKey = today;
        quotaSec = q;
        consumedSec = 0;
        freeSec = prefs.freeMin() * 60;
        freeConsumedSec = 0;
        answered = 0;
        correct = 0;
        lessonDone = false;
        seq = 0;
        prefs.clearWrong();
    }

    /** 把秒数格式化为「X 天 X 小时」「X 小时 X 分」「X 分钟」，用于展示自由时长 */
    public static String fmtFree(int sec) {
        if (sec <= 0) return "0 分钟";
        int d = sec / 86400;
        int h = (sec % 86400) / 3600;
        int m = (sec % 3600) / 60;
        if (d > 0) return h > 0 ? d + " 天 " + h + " 小时" : d + " 天";
        if (h > 0) return m > 0 ? h + " 小时 " + m + " 分" : h + " 小时";
        return m + " 分钟";
    }

    public static String todayKey() {
        Calendar c = Calendar.getInstance();
        c.add(Calendar.HOUR_OF_DAY, -4);
        return String.format(Locale.US, "%04d%02d%02d",
                c.get(Calendar.YEAR), c.get(Calendar.MONTH) + 1, c.get(Calendar.DAY_OF_MONTH));
    }

    public int remainLearn() { return Math.max(0, quotaSec - consumedSec); }
    public int remainFree() { return Math.max(0, freeSec - freeConsumedSec); }

    public synchronized void addLearn(int sec) {
        consumedSec = Math.min(quotaSec, consumedSec + sec);
    }

    public synchronized void addFree(int sec) {
        freeConsumedSec = Math.min(freeSec, freeConsumedSec + sec);
    }

    public synchronized void recordAnswer(boolean ok) {
        answered++;
        if (ok) correct++;
    }

    public int accuracyPct() {
        return answered == 0 ? 0 : Math.round(correct * 100f / answered);
    }

    public boolean isCompleted(Prefs prefs) {
        return lessonDone && answered >= prefs.targetQ() && accuracyPct() >= prefs.accTarget();
    }

    /** 家长调整额度时同步到账本 */
    public void applyQuota(Prefs prefs) {
        quotaSec = prefs.quotaMin() * 60;
        freeSec = prefs.freeMin() * 60;
        if (consumedSec > quotaSec) consumedSec = quotaSec;
        save();
    }

    public void resetToday(Prefs prefs) {
        dayKey = todayKey();
        quotaSec = prefs.quotaMin() * 60;
        consumedSec = 0;
        freeSec = prefs.freeMin() * 60;
        freeConsumedSec = 0;
        answered = 0;
        correct = 0;
        lessonDone = false;
        tampered = false;
        save();
    }

    public synchronized void save() {
        try {
            seq++;
            JSONObject p = new JSONObject();
            p.put("day", dayKey == null ? "" : dayKey);
            p.put("quota", quotaSec);
            p.put("consumed", consumedSec);
            p.put("free", freeSec);
            p.put("freeUsed", freeConsumedSec);
            p.put("answered", answered);
            p.put("correct", correct);
            p.put("lesson", lessonDone);
            p.put("wall", lastWall);
            p.put("elapsed", lastElapsed);
            p.put("seq", seq);
            p.put("boot", bootCount);

            String payload = p.toString();
            JSONObject root = new JSONObject();
            root.put("p", payload);
            root.put("s", sign(payload));

            File tmp = new File(file.getParentFile(), FILE + ".tmp");
            FileOutputStream fos = new FileOutputStream(tmp);
            fos.write(root.toString().getBytes(StandardCharsets.UTF_8));
            fos.getFD().sync();
            fos.close();
            if (!tmp.renameTo(file)) {
                FileOutputStream fos2 = new FileOutputStream(file);
                fos2.write(root.toString().getBytes(StandardCharsets.UTF_8));
                fos2.close();
            }
        } catch (Exception e) {
            Log.e(TAG, "save failed", e);
        }
    }

    // ---------- crypto ----------

    private static SecretKey hmacKey() throws Exception {
        KeyStore ks = KeyStore.getInstance("AndroidKeyStore");
        ks.load(null);
        if (!ks.containsAlias(KEY_ALIAS)) {
            KeyGenerator kg = KeyGenerator.getInstance(
                    KeyProperties.KEY_ALGORITHM_HMAC_SHA256, "AndroidKeyStore");
            kg.init(new KeyGenParameterSpec.Builder(KEY_ALIAS, KeyProperties.PURPOSE_SIGN).build());
            kg.generateKey();
        }
        return (SecretKey) ks.getKey(KEY_ALIAS, null);
    }

    private static String sign(String payload) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(hmacKey());
            return Base64.encodeToString(mac.doFinal(payload.getBytes(StandardCharsets.UTF_8)),
                    Base64.NO_WRAP);
        } catch (Exception e) {
            Log.e(TAG, "sign failed", e);
            return "";
        }
    }

    private static String read(File f) throws Exception {
        FileInputStream in = new FileInputStream(f);
        ByteArrayOutputStream bos = new ByteArrayOutputStream();
        byte[] buf = new byte[4096];
        int n;
        while ((n = in.read(buf)) > 0) bos.write(buf, 0, n);
        in.close();
        return new String(bos.toByteArray(), StandardCharsets.UTF_8);
    }

    private static int bootCountOf(Context c) {
        try {
            return Settings.Global.getInt(c.getContentResolver(), Settings.Global.BOOT_COUNT, -1);
        } catch (Throwable t) {
            return -1;
        }
    }
}
