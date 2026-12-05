package com.k6.desk.core;

import android.content.Context;
import android.util.Log;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 课程树：年级 → 学科 → 教材版本 → 单元 → 知识点。
 * 数据来自 assets/curriculum.json。
 *
 * <p>设计要点：<b>单元属于教材版本，知识点不属于</b>。同一知识点在人教版是第 3 章、
 * 在北师大版可能并到第 2 章，掌握度只记在知识点上，因此换版本、换年级都不会重算已学会的内容。</p>
 */
public class Curriculum {

    public static class Page {
        public String title;
        public String[] body;
    }

    public static class Unit {
        public String id;
        public String name;
        public String lessonKey;
        public String[] kp;
        public Edition edition;
        public Subject subject;
        public Grade grade;
        public List<Page> pages = new ArrayList<>();
    }

    public static class Edition {
        public String id;
        public String name;
        public String note;
        public List<Unit> units = new ArrayList<>();
        public Subject subject;
    }

    public static class Subject {
        public String id;
        public String name;
        public String glyph;
        public String color;
        public List<Edition> editions = new ArrayList<>();
        public Grade grade;

        public Edition edition(String eid) {
            for (Edition e : editions) if (e.id.equals(eid)) return e;
            return editions.isEmpty() ? null : editions.get(0);
        }
    }

    public static class Grade {
        public String id;
        public String name;
        public String stage;
        public String note;
        public List<Subject> subjects = new ArrayList<>();

        public Subject subject(String sid) {
            for (Subject s : subjects) if (s.id.equals(sid)) return s;
            return null;
        }
    }

    public final List<Grade> grades = new ArrayList<>();
    /** 最近一次加载失败的原因，供界面诊断显示 */
    public static String lastError = "";
    private final Map<String, List<Page>> lessons = new HashMap<>();
    private final Map<String, Unit> unitById = new HashMap<>();

    public static Curriculum load(Context c) {
        Curriculum cur = new Curriculum();
        try {
            JSONObject root = new JSONObject(read(c, "curriculum.json"));

            JSONObject ls = root.optJSONObject("lessons");
            if (ls != null) {
                java.util.Iterator<String> it = ls.keys();
                while (it.hasNext()) {
                    String k = it.next();
                    try {
                        JSONObject o = ls.getJSONObject(k);
                        JSONArray ps = o.optJSONArray("p");
                        List<Page> pages = new ArrayList<>();
                        if (ps != null) {
                            // 两种写法都要兼容：p 是「每页一个段落数组」，或 p 直接就是段落数组
                            if (ps.length() > 0 && ps.optJSONArray(0) != null) {
                                for (int i = 0; i < ps.length(); i++) {
                                    Page p = new Page();
                                    p.title = o.optString("t", "");
                                    JSONArray body = ps.getJSONArray(i);
                                    p.body = new String[body.length()];
                                    for (int j = 0; j < body.length(); j++) p.body[j] = body.getString(j);
                                    pages.add(p);
                                }
                            } else {
                                Page p = new Page();
                                p.title = o.optString("t", "");
                                p.body = new String[ps.length()];
                                for (int j = 0; j < ps.length(); j++) p.body[j] = ps.optString(j, "");
                                pages.add(p);
                            }
                        }
                        cur.lessons.put(k, pages);
                    } catch (Exception e) {
                        // 单个微课数据写坏了不应拖垮整个课程树（否则首页会只剩下空白）
                        Log.e("K6Curriculum", "lesson failed: " + k, e);
                    }
                }
            }

            JSONArray gs = root.getJSONArray("grades");
            for (int i = 0; i < gs.length(); i++) {
                JSONObject go = gs.getJSONObject(i);
                Grade g = new Grade();
                g.id = go.getString("id");
                g.name = go.getString("name");
                g.stage = go.optString("stage", "");
                g.note = go.optString("note", "");

                JSONArray ss = go.getJSONArray("subjects");
                for (int j = 0; j < ss.length(); j++) {
                    JSONObject so = ss.getJSONObject(j);
                    Subject s = new Subject();
                    s.id = so.getString("id");
                    s.name = so.getString("name");
                    s.glyph = so.optString("glyph", s.name.substring(0, 1));
                    s.color = so.optString("color", "brand");
                    s.grade = g;

                    JSONArray es = so.getJSONArray("editions");
                    for (int k = 0; k < es.length(); k++) {
                        JSONObject eo = es.getJSONObject(k);
                        Edition e = new Edition();
                        e.id = eo.getString("id");
                        e.name = eo.getString("name");
                        e.note = eo.optString("note", "");
                        e.subject = s;

                        JSONArray us = eo.getJSONArray("units");
                        for (int m = 0; m < us.length(); m++) {
                            JSONObject uo = us.getJSONObject(m);
                            Unit u = new Unit();
                            u.id = uo.getString("id");
                            u.name = uo.getString("name");
                            u.lessonKey = uo.optString("ls", "");
                            JSONArray kps = uo.getJSONArray("kp");
                            u.kp = new String[kps.length()];
                            for (int n = 0; n < kps.length(); n++) u.kp[n] = kps.getString(n);
                            u.edition = e;
                            u.subject = s;
                            u.grade = g;
                            List<Page> pages = cur.lessons.get(u.lessonKey);
                            if (pages != null) u.pages.addAll(pages);
                            e.units.add(u);
                            cur.unitById.put(u.id, u);
                        }
                        s.editions.add(e);
                    }
                    g.subjects.add(s);
                }
                cur.grades.add(g);
            }
        } catch (Exception ex) {
            lastError = String.valueOf(ex);
            Log.e("K6Curriculum", "load failed", ex);
        }
        return cur;
    }

    public Grade grade(String id) {
        for (Grade g : grades) if (g.id.equals(id)) return g;
        return grades.isEmpty() ? null : grades.get(0);
    }

    public Subject subject(String gid, String sid) {
        Grade g = grade(gid);
        if (g == null) return null;
        return g.subject(sid);
    }

    public Unit unit(String uid) {
        if (uid == null) return null;
        return unitById.get(uid);
    }

    public List<Page> pages(String lessonKey) {
        List<Page> p = lessons.get(lessonKey);
        return p == null ? new ArrayList<Page>() : p;
    }

    /** 某个学科的全部知识点（按首个版本去重），用于统计学科整体掌握度 */
    public List<String> kpsOf(Subject s) {
        List<String> out = new ArrayList<>();
        if (s == null || s.editions.isEmpty()) return out;
        Edition e = s.editions.get(0);
        for (Unit u : e.units) {
            for (String k : u.kp) if (!out.contains(k)) out.add(k);
        }
        return out;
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
