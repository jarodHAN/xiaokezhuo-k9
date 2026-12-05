package com.k6.desk.core;

import android.content.Context;
import android.util.Log;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

/**
 * 本地题库。按 curriculum.json 里登记的 banks 列表逐个读取，
 * 每个文件是「一个年级一个学科」的题目数组。
 */
public class Bank {

    public static class Q {
        public String id;
        public String g;          // 年级 id，如 g6
        public String s;          // 学科 id，如 math
        public String kp;         // 知识点（跨教材版本通用）
        public String stem;
        public String type;       // choice | fill
        public String[] options;
        public int answer;        // choice 的正确答案下标
        public String answerText; // fill 的答案
        public String explain;
        public String passage;    // 阅读理解短文（可空）
        public String image;      // 看图题图片（assets 相对路径，可空）
    }

    private final List<Q> all = new ArrayList<>();
    /** 装载报告：每个题库文件读到多少题，失败的文件带 ✗（界面诊断用） */
    public String report = "";
    private final Map<String, Q> byId = new HashMap<>();
    private final Map<String, List<Q>> byKp = new LinkedHashMap<>();

    public static Bank load(Context c) {
        Bank b = new Bank();
        try {
            JSONObject cur = new JSONObject(read(c, "curriculum.json"));
            JSONArray banks = cur.optJSONArray("banks");
            for (int i = 0; banks != null && i < banks.length(); i++) {
                String file = banks.getString(i);
                try {
                    JSONArray arr = new JSONArray(read(c, file));
                    for (int j = 0; j < arr.length(); j++) b.put(arr.getJSONObject(j));
                    b.report += file.replace("banks/", "").replace(".json", "")
                            + ":" + arr.length() + " ";
                } catch (Exception e) {
                    b.report += "✗" + file + " ";
                    Log.e("K6Bank", "bank failed: " + file, e);
                }
            }
        } catch (Exception e) {
            Log.e("K6Bank", "curriculum failed", e);
        }
        return b;
    }

    private void put(JSONObject o) {
        Q q = new Q();
        q.id = o.optString("id");
        q.g = o.optString("g", "g6");
        q.s = o.optString("s", "math");
        q.kp = o.optString("kp");
        q.stem = o.optString("stem");
        q.type = o.optString("type", "choice");
        q.explain = o.optString("explain");
        q.answerText = o.optString("answerText", "");
        q.answer = o.optInt("answer", 0);
        q.passage = o.optString("passage", "");
        q.image = o.optString("image", "");
        JSONArray op = o.optJSONArray("options");
        if (op != null) {
            q.options = new String[op.length()];
            for (int k = 0; k < op.length(); k++) q.options[k] = op.optString(k, "");
        }
        if (q.id.isEmpty() || q.kp.isEmpty()) return;
        all.add(q);
        byId.put(q.id, q);
        List<Q> list = byKp.get(q.kp);
        if (list == null) {
            list = new ArrayList<>();
            byKp.put(q.kp, list);
        }
        list.add(q);
    }

    public int size() { return all.size(); }

    public List<Q> all() { return all; }

    public Q byId(String id) {
        return id == null ? null : byId.get(id);
    }

    public List<Q> ofKp(String kp) {
        List<Q> l = byKp.get(kp);
        return l == null ? new ArrayList<Q>() : l;
    }

    public int countOfKp(String kp) {
        List<Q> l = byKp.get(kp);
        return l == null ? 0 : l.size();
    }

    /** 单元题库：单元内各知识点的题合并，顺序按单元 id 固定打散（同一天进多次一致） */
    public List<Q> ofUnit(Curriculum.Unit u) {
        List<Q> out = new ArrayList<>();
        if (u == null) return out;
        for (String kp : u.kp) {
            for (Q q : ofKp(kp)) if (!out.contains(q)) out.add(q);
        }
        Collections.shuffle(out, new Random(u.id.hashCode() * 31L + 7));
        return out;
    }

    public List<Q> ofSubject(String gid, String sid) {
        List<Q> out = new ArrayList<>();
        for (Q q : all) if (q.g.equals(gid) && q.s.equals(sid)) out.add(q);
        Collections.shuffle(out, new Random((gid + sid).hashCode() * 17L + 3));
        return out;
    }

    public List<Q> ofSubjectKps(String gid, String sid, List<String> kps) {
        List<Q> out = new ArrayList<>();
        for (Q q : all) {
            if (q.g.equals(gid) && q.s.equals(sid) && kps.contains(q.kp)) out.add(q);
        }
        Collections.shuffle(out, new Random((gid + sid + kps.size()).hashCode() * 23L + 11));
        return out;
    }

    /** 同知识点的其他题目，用作错题变式重练 */
    public List<Q> variantsOf(Q q, int n) {
        List<Q> same = new ArrayList<>();
        if (q == null) return same;
        for (Q x : ofKp(q.kp)) if (!x.id.equals(q.id)) same.add(x);
        Collections.shuffle(same, new Random(q.id.hashCode() * 131L));
        if (same.size() > n) same = new ArrayList<>(same.subList(0, n));
        return same;
    }

    /** 兼容旧调用：按知识点模糊查一道题 */
    public Q findByKp(String contains) {
        for (Q q : all) if (q.kp.contains(contains)) return q;
        return all.isEmpty() ? null : all.get(0);
    }

    private static String read(Context c, String name) throws Exception {
        InputStream in = c.getAssets().open(name);
        ByteArrayOutputStream bos = new ByteArrayOutputStream();
        byte[] buf = new byte[8192];
        int n;
        while ((n = in.read(buf)) > 0) bos.write(buf, 0, n);
        in.close();
        return new String(bos.toByteArray(), "UTF-8");
    }
}
