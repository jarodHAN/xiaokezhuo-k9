package com.k6.desk.core;

import android.content.Context;

import java.security.MessageDigest;
import java.security.SecureRandom;

/**
 * 一次性应急口令（家长紧急使用平板时的后门）。
 *
 * 设计约束：
 * 1. 不写死——没有硬编码常量，每个码由 SecureRandom 现场生成；
 * 2. 不被记住——明文只在生成瞬间显示一次，设备上只存 SHA-256 摘要；
 * 3. 不可复用——用掉即作废（{@link #verify} 成功立刻 clear），并在验证时重新签发前一律无效；
 * 4. 有时效——20 分钟后自动过期；
 * 5. 抗试错——连错 3 次立即销毁当前码，必须重新签发。
 *
 * 因此孩子即使偷看到家长输入的码，也无法再使用；家长每次要临时解锁都必须重新生成。
 */
public final class Emergency {

    /** 有效期 20 分钟 */
    public static final long TTL_MS = 20L * 60 * 1000;
    /** 连续输错上限 */
    public static final int MAX_TRIES = 3;

    private Emergency() {}

    /** 是否已签发且仍在有效期内 */
    public static boolean active(Prefs p) {
        String h = p.emgHash();
        if (h == null || h.isEmpty()) return false;
        return System.currentTimeMillis() < p.emgExpire();
    }

    /** 剩余有效秒数（未签发返回 0） */
    public static int remainSec(Prefs p) {
        if (!active(p)) return 0;
        long d = p.emgExpire() - System.currentTimeMillis();
        return (int) Math.max(0, d / 1000);
    }

    /**
     * 签发一枚新码。旧码（若有）立刻失效。
     *
     * @return 8 位明文字符串；只应展示给家长一次，调用方不得持久化
     */
    public static String issue(Prefs p) {
        SecureRandom r = new SecureRandom();
        StringBuilder sb = new StringBuilder(8);
        for (int i = 0; i < 8; i++) sb.append((char) ('0' + r.nextInt(10)));
        String code = sb.toString();
        long expire = System.currentTimeMillis() + TTL_MS;
        p.setEmgHash(digest(code, expire, p.emgSalt()));
        p.setEmgExpire(expire);
        p.setEmgTries(0);
        return code;
    }

    /**
     * 校验家长输入的码。
     *
     * @return 0=通过 1=码不对 2=已过期或未签发 3=尝试次数用尽
     */
    public static int verify(Prefs p, String input) {
        if (input == null) return 1;
        String code = input.trim();
        if (code.isEmpty()) return 1;

        String h = p.emgHash();
        if (h == null || h.isEmpty()) return 2;
        if (System.currentTimeMillis() >= p.emgExpire()) {
            clear(p);
            return 2;
        }

        String expect = digest(code, p.emgExpire(), p.emgSalt());
        if (!constantEquals(expect, h)) {
            int t = p.emgTries() + 1;
            p.setEmgTries(t);
            if (t >= MAX_TRIES) {
                clear(p);
                return 3;
            }
            return 1;
        }

        // 通过：立刻销毁，保证一次性
        clear(p);
        p.setEmgLastUsedAt(System.currentTimeMillis());
        return 0;
    }

    public static void clear(Prefs p) {
        p.setEmgHash("");
        p.setEmgExpire(0L);
        p.setEmgTries(0);
    }

    /** 家长还有几次机会（未签发时为 0） */
    public static int triesLeft(Prefs p) {
        if (!active(p)) return 0;
        return Math.max(0, MAX_TRIES - p.emgTries());
    }

    private static String digest(String code, long expire, String salt) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            byte[] out = md.digest((code + "|" + expire + "|" + salt).getBytes("UTF-8"));
            StringBuilder sb = new StringBuilder(out.length * 2);
            for (byte b : out) sb.append(String.format("%02x", b));
            return sb.toString();
        } catch (Exception e) {
            return "";
        }
    }

    private static boolean constantEquals(String a, String b) {
        if (a == null || b == null || a.length() != b.length()) return false;
        int diff = 0;
        for (int i = 0; i < a.length(); i++) diff |= a.charAt(i) ^ b.charAt(i);
        return diff == 0;
    }
}
