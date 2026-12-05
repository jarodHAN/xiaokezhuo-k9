package com.k6.desk.core;

import android.content.Context;
import android.content.SharedPreferences;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.HashSet;
import java.util.Set;

/** 家长配置项与当日错题集合（不涉及计时数据） */
public class Prefs {

    private final SharedPreferences sp;

    public Prefs(Context c) {
        sp = c.getSharedPreferences("k6_prefs", Context.MODE_PRIVATE);
    }

    public int quotaMin() { return sp.getInt("quota_min", 60); }
    public void setQuotaMin(int v) { sp.edit().putInt("quota_min", clamp(v, 10, 120)).apply(); }

    /** 达标解锁时长（分钟）。默认 2 天 = 2880 分钟；上限 30 天 */
    public int freeMin() { return sp.getInt("free_min", 2880); }
    public void setFreeMin(int v) { sp.edit().putInt("free_min", clamp(v, 0, 43200)).apply(); }

    /** 家长页调整单位：天 / 小时 */
    public String freeUnit() { return sp.getString("free_unit", "d"); }
    public void setFreeUnit(String v) { sp.edit().putString("free_unit", "d".equals(v) ? "d" : "h").apply(); }

    /** 达标解锁时长的人类可读标签，如「2 天」「1 天 2 小时」「12 小时」 */
    public String freeLabel() {
        int m = freeMin();
        if (m >= 1440) {
            int d = m / 1440, h = (m % 1440) / 60;
            if (h == 0) return d + " 天";
            return d + " 天 " + h + " 小时";
        }
        if (m > 0 && m % 60 == 0) return (m / 60) + " 小时";
        return m + " 分钟";
    }

    public int targetQ() { return sp.getInt("target_q", 15); }
    public void setTargetQ(int v) { sp.edit().putInt("target_q", clamp(v, 5, 30)).apply(); }

    public int accTarget() { return sp.getInt("acc_target", 70); }
    public void setAccTarget(int v) { sp.edit().putInt("acc_target", clamp(v, 50, 100)).apply(); }

    /** 字号档位 0..3，取值见 {@code Ui.SCALES}；默认 1（标准） */
    public int fontStep() { return sp.getInt("font_step", 1); }
    public void setFontStep(int v) { sp.edit().putInt("font_step", clamp(v, 0, 3)).apply(); }

    // ---- 家长码 ----

    /**
     * 家长码。<b>没有默认值</b>——首次启动必须由家长设置，
     * 避免出现「1234」这类人人皆知的出厂码。
     */
    public String pin() { return sp.getString("pin", ""); }
    public void setPin(String v) { sp.edit().putString("pin", v).apply(); }
    public boolean pinSet() { return pin() != null && pin().length() >= 4; }

    // ---- 一次性应急口令（见 Emergency） ----

    /** 设备本地随机盐，只用于摘要计算，泄出也无法反推口令 */
    public String emgSalt() {
        String s = sp.getString("emg_salt", "");
        if (s == null || s.isEmpty()) {
            byte[] b = new byte[16];
            new java.security.SecureRandom().nextBytes(b);
            StringBuilder sb = new StringBuilder();
            for (byte x : b) sb.append(String.format("%02x", x));
            s = sb.toString();
            sp.edit().putString("emg_salt", s).apply();
        }
        return s;
    }

    public String emgHash() { return sp.getString("emg_hash", ""); }
    public void setEmgHash(String v) { sp.edit().putString("emg_hash", v == null ? "" : v).apply(); }

    public long emgExpire() { return sp.getLong("emg_expire", 0L); }
    public void setEmgExpire(long v) { sp.edit().putLong("emg_expire", v).apply(); }

    public int emgTries() { return sp.getInt("emg_tries", 0); }
    public void setEmgTries(int v) { sp.edit().putInt("emg_tries", v).apply(); }

    public long emgLastUsedAt() { return sp.getLong("emg_used_at", 0L); }
    public void setEmgLastUsedAt(long v) { sp.edit().putLong("emg_used_at", v).apply(); }

    /** 应急口令核销后开放的时间窗（到期自动收回管控） */
    public long emgGrantUntil() { return sp.getLong("emg_grant", 0L); }
    public void setEmgGrantUntil(long v) { sp.edit().putLong("emg_grant", v).apply(); }

    // ---- 网课（LockTask 白名单 + 不计自由时间） ----

    /** 网课应用包名，默认知林智学 */
    public String netClassPkg() { return sp.getString("net_pkg", "com.zhilinzhixue"); }
    public void setNetClassPkg(String v) { sp.edit().putString("net_pkg", v).apply(); }

    public boolean netClassOn() { return sp.getBoolean("net_on", true); }
    public void setNetClassOn(boolean v) { sp.edit().putBoolean("net_on", v).apply(); }

    /** 网课结束后计时恢复的时刻 */
    public long netClassUntil() { return sp.getLong("net_until", 0L); }
    public void setNetClassUntil(long v) { sp.edit().putLong("net_until", v).apply(); }

    /** 额外放行的应用（除本应用与网课应用） */
    public Set<String> extraAllowed() {
        return new HashSet<>(sp.getStringSet("extra_pkgs", new HashSet<String>()));
    }

    public void setExtraAllowed(Set<String> s) {
        sp.edit().putStringSet("extra_pkgs", s == null ? new HashSet<String>() : s).apply();
    }

    /** 是否已经历过首次运行（用于识别账本被删除） */
    public boolean bound() { return sp.getBoolean("bound", false); }
    public void setBound(boolean v) { sp.edit().putBoolean("bound", v).apply(); }

    public String childName() { return sp.getString("child", "小宇"); }
    public void setChildName(String v) { sp.edit().putString("child", v).apply(); }

    // ---- 学习计划（年级 / 学科 / 教材版本） ----

    /** 是否已完成首次选择（年级→学科→版本） */
    public boolean onboarded() { return sp.getBoolean("onboarded", false); }
    public void setOnboarded(boolean v) { sp.edit().putBoolean("onboarded", v).apply(); }

    public String gradeId() { return sp.getString("plan_grade", ""); }
    public String subjectId() { return sp.getString("plan_subject", ""); }
    public String editionId() { return sp.getString("plan_edition", ""); }

    public void setPlan(String grade, String subject, String edition) {
        sp.edit().putString("plan_grade", grade == null ? "" : grade)
                .putString("plan_subject", subject == null ? "" : subject)
                .putString("plan_edition", edition == null ? "" : edition)
                .apply();
    }

    /** 当前单元 id（切换版本或换学科时清空，由 MainActivity 重新推导） */
    public String unitId() { return sp.getString("plan_unit", ""); }
    public void setUnit(String v) { sp.edit().putString("plan_unit", v == null ? "" : v).apply(); }

    /** 掌握度账本（Progress 自己序列化，这里只负责存取字符串） */
    public String learnJson() { return sp.getString("learn_v1", ""); }
    public void setLearnJson(String v) { sp.edit().putString("learn_v1", v == null ? "" : v).apply(); }

    /** 0=学习中 1=自由时间 2=锁定。前台服务据此决定是否计时。 */
    public int mode() { return sp.getInt("mode", 0); }
    public void setMode(int m) { sp.edit().putInt("mode", m).apply(); }

    // ---- 原桌面（接管 Home 前记下来，恢复时用） ----

    public String origHome() { return sp.getString("orig_home", ""); }
    public void setOrigHome(String v) { sp.edit().putString("orig_home", v == null ? "" : v).apply(); }

    // ---- 当日错题 ----

    public Set<String> wrongIds() {
        return new HashSet<>(sp.getStringSet("wrong_ids", new HashSet<String>()));
    }

    public void addWrong(String id) {
        if (id == null || id.isEmpty()) return;
        Set<String> s = wrongIds();
        if (s.add(id)) sp.edit().putStringSet("wrong_ids", s).apply();
    }

    public void removeWrong(String id) {
        Set<String> s = wrongIds();
        if (s.remove(id)) sp.edit().putStringSet("wrong_ids", s).apply();
    }

    public void clearWrong() { sp.edit().remove("wrong_ids").apply(); }

    public int wrongCount() { return wrongIds().size(); }

    /** 家长码连续输错后的锁定截止时间 */
    public long pinLockUntil() { return sp.getLong("pin_lock_until", 0L); }
    public void setPinLockUntil(long v) { sp.edit().putLong("pin_lock_until", v).apply(); }

    // ---- 当日已出过的题（避免同一天反复抽到同一道） ----

    public Set<String> servedIds(String day) {
        if (day == null || day.isEmpty() || !day.equals(sp.getString("served_day", ""))) {
            return new HashSet<>();
        }
        return new HashSet<>(sp.getStringSet("served_ids", new HashSet<String>()));
    }

    public void markServed(String day, Set<String> ids) {
        if (day == null || day.isEmpty() || ids == null || ids.isEmpty()) return;
        Set<String> s = servedIds(day);
        s.addAll(ids);
        // 一天最多几百道题，加个上限防止无限膨胀
        if (s.size() > 600) {
            Set<String> cut = new HashSet<>();
            int i = 0;
            for (String x : s) {
                if (i++ >= 600) break;
                cut.add(x);
            }
            s = cut;
        }
        sp.edit().putString("served_day", day).putStringSet("served_ids", s).apply();
    }

    public int pinFails() { return sp.getInt("pin_fails", 0); }
    public void setPinFails(int v) { sp.edit().putInt("pin_fails", v).apply(); }

    // ---- 每日历史（近 14 天） ----

    public JSONArray history() {
        try {
            return new JSONArray(sp.getString("hist", "[]"));
        } catch (Exception e) {
            return new JSONArray();
        }
    }

    /** 写回当日记录；同一业务日覆盖，保留最近 14 天 */
    public void recordDay(String day, int minutes, int answered, int correct, boolean done) {
        if (day == null || day.isEmpty()) return;
        JSONArray src = history();
        JSONArray out = new JSONArray();
        try {
            for (int i = 0; i < src.length(); i++) {
                JSONObject o = src.getJSONObject(i);
                if (!day.equals(o.optString("d"))) out.put(o);
            }
            JSONObject me = new JSONObject();
            me.put("d", day);
            me.put("m", minutes);
            me.put("a", answered);
            me.put("c", correct);
            me.put("ok", done ? 1 : 0);
            out.put(me);
            while (out.length() > 14) out.remove(0);
            sp.edit().putString("hist", out.toString()).apply();
        } catch (Exception ignored) {
        }
    }

    private static int clamp(int v, int lo, int hi) { return Math.max(lo, Math.min(hi, v)); }
}
