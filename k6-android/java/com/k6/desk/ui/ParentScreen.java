package com.k6.desk.ui;

import android.app.AlertDialog;
import android.content.DialogInterface;
import android.text.InputType;
import android.view.Gravity;
import android.view.View;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.k6.desk.MainActivity;
import com.k6.desk.kiosk.Kiosk;

/** 家长设置（进入前已通过家长码校验） */
public class ParentScreen extends LinearLayout {

    private final MainActivity a;

    public ParentScreen(MainActivity act) {
        super(act);
        a = act;
        setOrientation(VERTICAL);
        setBackgroundColor(Ui.BG);
        setPadding(Ui.dp(act, 40), Ui.dp(act, 26), Ui.dp(act, 40), Ui.dp(act, 26));

        addView(header());
        addView(planCard(), lpCard());
        addView(statusCard(), lpCard());
        addView(fontCard(), lpCard());
        addView(settingsCard(), lpCard());
        addView(emergencyCard(), lpCard());
        addView(netClassCard(), lpCard());
        addView(actions(), lpCard());
        addView(note());
    }

    private LinearLayout.LayoutParams lpCard() {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.topMargin = Ui.dp(getContext(), 14);
        return lp;
    }

    private View header() {
        LinearLayout bar = Ui.row(getContext());
        bar.setLayoutParams(new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, Ui.dp(getContext(), 44)));

        TextView title = Ui.text(getContext(), "家长设置", 20, Ui.INK, true);
        bar.addView(title);
        bar.addView(new View(getContext()), new LinearLayout.LayoutParams(0, 1, 1f));

        TextView done = Ui.ghostButton(getContext(), "完成");
        bar.addView(done, new LinearLayout.LayoutParams(Ui.dp(getContext(), 96),
                Ui.dp(getContext(), 38)));
        done.setOnClickListener(new OnClickListener() {
            @Override public void onClick(View v) { a.showHome(); }
        });
        return bar;
    }

    private View statusCard() {
        LinearLayout card = Ui.card(getContext(), 20);
        card.setOrientation(HORIZONTAL);

        LinearLayout left = Ui.col(getContext());
        card.addView(left, new LinearLayout.LayoutParams(0,
                LinearLayout.LayoutParams.WRAP_CONTENT, 1f));

        left.addView(Ui.text(getContext(), "设备管控", 11.5f, Ui.INK3, false));
        TextView st = Ui.text(getContext(), Kiosk.describe(a), 15, Ui.INK, true);
        st.setPadding(0, Ui.dp(getContext(), 4), 0, 0);
        left.addView(st);

        int used = a.ledger.consumedSec / 60;
        TextView detail = Ui.text(getContext(), "今日已用 " + used + " 分钟 · 剩余 "
                + (a.ledger.remainLearn() / 60) + " 分钟 · "
                + (a.ledger.tampered ? "账本异常" : "账本正常"), 12, Ui.INK2, false);
        detail.setPadding(0, Ui.dp(getContext(), 6), 0, 0);
        left.addView(detail);

        TextView chip = Ui.chip(getContext(), Kiosk.isOwner(a) ? "已授权" : "演示模式",
                Kiosk.isOwner(a) ? Ui.JADE_SOFT : Ui.AMBER_SOFT,
                Kiosk.isOwner(a) ? 0xFF0B7A58 : 0xFF8A5A00, 11);
        card.addView(chip);

        return card;
    }

    /** 字号：四档横排，改完立即生效 */
    private View fontCard() {
        LinearLayout card = Ui.card(getContext(), 6);
        card.setOrientation(VERTICAL);

        LinearLayout head = Ui.row(getContext());
        head.setPadding(Ui.dp(getContext(), 14), Ui.dp(getContext(), 12),
                Ui.dp(getContext(), 14), Ui.dp(getContext(), 4));
        LinearLayout hl = Ui.col(getContext());
        head.addView(hl, new LinearLayout.LayoutParams(0,
                LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        hl.addView(Ui.text(getContext(), "字号大小", 13.5f, Ui.INK, true));
        TextView sub = Ui.text(getContext(), "所有界面的文字，改完立即生效", 11, Ui.INK3, false);
        sub.setPadding(0, Ui.dp(getContext(), 2), 0, 0);
        hl.addView(sub);

        TextView cur = Ui.chip(getContext(), "当前 " + a.fontScaleName(),
                Ui.BRAND_SOFT, 0xFF2E4191, 11);
        head.addView(cur);
        card.addView(head);

        LinearLayout segs = Ui.row(getContext());
        LinearLayout.LayoutParams slp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, Ui.dp(getContext(), 40));
        slp.leftMargin = Ui.dp(getContext(), 14);
        slp.rightMargin = Ui.dp(getContext(), 14);
        slp.bottomMargin = Ui.dp(getContext(), 12);
        card.addView(segs, slp);

        int active = a.prefs.fontStep();
        for (int i = 0; i < Ui.SCALE_NAMES.length; i++) {
            final int step = i;
            boolean on = (i == active);
            TextView seg = Ui.text(getContext(), Ui.SCALE_NAMES[i], 12.5f,
                    on ? 0xFFFFFFFF : Ui.INK2, on);
            seg.setGravity(Gravity.CENTER);
            seg.setBackground(on
                    ? Ui.round(Ui.BRAND, Ui.dp(getContext(), 11), 0, 0)
                    : Ui.ripple(0xFFF4F6FB, Ui.dp(getContext(), 11), 0x223B5BFF));
            seg.setOnClickListener(new OnClickListener() {
                @Override public void onClick(View v) {
                    if (step == a.prefs.fontStep()) return;
                    a.setFontStep(step);
                }
            });
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0,
                    LinearLayout.LayoutParams.MATCH_PARENT, 1f);
            if (i > 0) lp.leftMargin = Ui.dp(getContext(), 8);
            segs.addView(seg, lp);
        }
        return card;
    }

    private View settingsCard() {
        LinearLayout card = Ui.card(getContext(), 6);

        card.addView(stepper("每日学习时长", "任务与练习可用的学习时间", a.prefs.quotaMin() + " 分钟",
                new Runnable() { @Override public void run() {
                    a.prefs.setQuotaMin(a.prefs.quotaMin() - 5); sync(); } },
                new Runnable() { @Override public void run() {
                    a.prefs.setQuotaMin(a.prefs.quotaMin() + 5); sync(); } }));

        card.addView(rowDivider());
        card.addView(freeStepper());

        card.addView(rowDivider());
        card.addView(stepper("每日题量", "练习环节需要完成的题数", a.prefs.targetQ() + " 题",
                new Runnable() { @Override public void run() {
                    a.prefs.setTargetQ(a.prefs.targetQ() - 1); sync(); } },
                new Runnable() { @Override public void run() {
                    a.prefs.setTargetQ(a.prefs.targetQ() + 1); sync(); } }));

        card.addView(rowDivider());
        card.addView(stepper("正确率要求", "低于该值不算达标", a.prefs.accTarget() + "%",
                new Runnable() { @Override public void run() {
                    a.prefs.setAccTarget(a.prefs.accTarget() - 5); sync(); } },
                new Runnable() { @Override public void run() {
                    a.prefs.setAccTarget(a.prefs.accTarget() + 5); sync(); } }));

        return card;
    }

    private void sync() {
        a.ledger.applyQuota(a.prefs);
        a.reRender();
    }

    /** 学习计划：年级 / 学科 / 教材版本，家长可直接改（不受通关限制） */
    private View planCard() {
        LinearLayout card = Ui.card(getContext(), 6);
        card.setOrientation(VERTICAL);

        com.k6.desk.core.Curriculum.Subject s = a.subject();
        com.k6.desk.core.Curriculum.Grade g = a.grade();
        com.k6.desk.core.Curriculum.Edition e = a.edition();

        LinearLayout head = Ui.row(getContext());
        head.setPadding(Ui.dp(getContext(), 14), Ui.dp(getContext(), 14),
                Ui.dp(getContext(), 14), 0);
        LinearLayout hl = Ui.col(getContext());
        head.addView(hl, new LinearLayout.LayoutParams(0,
                LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        hl.addView(Ui.text(getContext(), "学习计划", 13.5f, Ui.INK, true));
        TextView st = Ui.text(getContext(), g == null ? "未选择" : (g.name + " · "
                        + (s == null ? "" : s.name) + " · " + (e == null ? "" : e.name)),
                11, Ui.INK3, false);
        st.setPadding(0, Ui.dp(getContext(), 3), 0, 0);
        hl.addView(st);

        TextView chip = Ui.chip(getContext(),
                a.subjectPassed() ? "已通关" : "学习中",
                a.subjectPassed() ? Ui.JADE_SOFT : Ui.AMBER_SOFT,
                a.subjectPassed() ? 0xFF0B7A58 : 0xFF8A5A00, 10.5f);
        head.addView(chip);
        card.addView(head);

        if (s != null) {
            int[] ss = a.prog.subjectStats(s, a.cur);
            TextView d = Ui.text(getContext(),
                    "知识点 " + ss[2] + " 个 · 已掌握 " + ss[0] + " 个 · 初通 " + ss[1] + " 个\n"
                            + "题库 " + a.bank.ofSubject(s.grade.id, s.id).size()
                            + " 题 · 当前版本 " + (e == null ? 0 : e.units.size()) + " 个单元",
                    11, Ui.INK3, false);
            d.setLineSpacing(Ui.dp(getContext(), 4), 1f);
            d.setPadding(Ui.dp(getContext(), 14), Ui.dp(getContext(), 8),
                    Ui.dp(getContext(), 14), 0);
            card.addView(d);
        }

        TextView repick = Ui.text(getContext(), "重新走一次首次选择（保留已掌握的知识点）", 11,
                Ui.INK2, false);
        repick.setPadding(Ui.dp(getContext(), 14), Ui.dp(getContext(), 10),
                Ui.dp(getContext(), 14), 0);
        repick.setOnClickListener(new OnClickListener() {
            @Override public void onClick(View v) {
                new AlertDialog.Builder(a)
                        .setTitle("重新选择学习计划")
                        .setMessage("会回到「先选年级—再选学科—再选版本」的界面。"
                                + "已掌握的知识点和错题记录都会保留。")
                        .setPositiveButton("去选择", new DialogInterface.OnClickListener() {
                            @Override public void onClick(DialogInterface d, int w) { a.resetPlan(); }
                        })
                        .setNegativeButton("取消", null)
                        .show();
            }
        });
        card.addView(repick);

        LinearLayout btns = Ui.row(getContext());
        btns.setPadding(Ui.dp(getContext(), 14), Ui.dp(getContext(), 12),
                Ui.dp(getContext(), 14), Ui.dp(getContext(), 14));
        card.addView(btns);

        TextView b1 = Ui.ghostButton(getContext(), "换年级");
        btns.addView(b1, new LinearLayout.LayoutParams(0, Ui.dp(getContext(), 40), 1f));
        b1.setOnClickListener(new OnClickListener() {
            @Override public void onClick(View v) { a.pickGrade(true); }
        });

        TextView b2 = Ui.ghostButton(getContext(), "换学科");
        LinearLayout.LayoutParams l2 = new LinearLayout.LayoutParams(0,
                Ui.dp(getContext(), 40), 1f);
        l2.leftMargin = Ui.dp(getContext(), 8);
        btns.addView(b2, l2);
        b2.setOnClickListener(new OnClickListener() {
            @Override public void onClick(View v) { a.pickSubject(true); }
        });

        TextView b3 = Ui.ghostButton(getContext(), "换版本");
        LinearLayout.LayoutParams l3 = new LinearLayout.LayoutParams(0,
                Ui.dp(getContext(), 40), 1f);
        l3.leftMargin = Ui.dp(getContext(), 8);
        btns.addView(b3, l3);
        b3.setOnClickListener(new OnClickListener() {
            @Override public void onClick(View v) { a.pickEdition(); }
        });

        return card;
    }

    // ---------------- 应急口令 ----------------

    private View emergencyCard() {
        LinearLayout card = Ui.card(getContext(), 6);
        card.setOrientation(VERTICAL);

        LinearLayout head = Ui.row(getContext());
        head.setPadding(Ui.dp(getContext(), 14), Ui.dp(getContext(), 14),
                Ui.dp(getContext(), 14), 0);
        LinearLayout hl = Ui.col(getContext());
        head.addView(hl, new LinearLayout.LayoutParams(0,
                LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        hl.addView(Ui.text(getContext(), "应急口令", 13.5f, Ui.INK, true));
        TextView st = Ui.text(getContext(),
                com.k6.desk.core.Emergency.active(a.prefs)
                        ? "生效中 · 剩 " + com.k6.desk.core.Emergency.remainSec(a.prefs) / 60 + " 分钟"
                        : "未生成",
                11, com.k6.desk.core.Emergency.active(a.prefs) ? Ui.JADE : Ui.INK3, false);
        st.setPadding(0, Ui.dp(getContext(), 3), 0, 0);
        hl.addView(st);

        TextView gen = Ui.ghostButton(getContext(),
                com.k6.desk.core.Emergency.active(a.prefs) ? "重新生成" : "生成口令");
        head.addView(gen, new LinearLayout.LayoutParams(Ui.dp(getContext(), 110),
                Ui.dp(getContext(), 38)));
        gen.setOnClickListener(new OnClickListener() {
            @Override public void onClick(View v) { issueCode(); }
        });
        card.addView(head);

        TextView desc = Ui.text(getContext(),
                "给孩子平板临时解绑时用。每次生成 8 位随机码，20 分钟有效，用一次即作废；"
                        + "连错 3 次也会销毁。设备上只存摘要，不存明文。",
                11, Ui.INK3, false);
        desc.setLineSpacing(Ui.dp(getContext(), 4), 1f);
        desc.setPadding(Ui.dp(getContext(), 14), Ui.dp(getContext(), 8),
                Ui.dp(getContext(), 14), Ui.dp(getContext(), 14));
        card.addView(desc);
        return card;
    }

    private void issueCode() {
        final String code = com.k6.desk.core.Emergency.issue(a.prefs);

        LinearLayout box = Ui.col(a);
        box.setGravity(Gravity.CENTER);
        box.setPadding(Ui.dp(a, 8), Ui.dp(a, 18), Ui.dp(a, 8), Ui.dp(a, 6));

        TextView c = Ui.text(a, code.substring(0, 4) + " " + code.substring(4), 34, Ui.INK, true);
        c.setGravity(Gravity.CENTER);
        c.setLetterSpacing(0.12f);
        box.addView(c);

        TextView tip = Ui.text(a,
                "只显示这一次。请当场抄下或输入到手机上，不要截图留给孩子看到。\n"
                        + "20 分钟内有效，用过后立刻失效。",
                12, Ui.INK2, false);
        tip.setGravity(Gravity.CENTER);
        tip.setLineSpacing(Ui.dp(a, 4), 1f);
        tip.setPadding(0, Ui.dp(a, 14), 0, 0);
        box.addView(tip);

        new AlertDialog.Builder(a)
                .setTitle("一次性应急口令")
                .setView(box)
                .setPositiveButton("我已记下", new DialogInterface.OnClickListener() {
                    @Override public void onClick(DialogInterface d, int w) {
                        a.reRender();
                    }
                })
                .setCancelable(false)
                .show();
    }

    // ---------------- 网课放行 ----------------

    private View netClassCard() {
        LinearLayout card = Ui.card(getContext(), 6);
        card.setOrientation(VERTICAL);

        String pkg = a.prefs.netClassPkg();
        boolean installed = Kiosk.isInstalled(a, pkg);
        boolean on = a.prefs.netClassOn();
        boolean running = a.netClassActive();

        LinearLayout head = Ui.row(getContext());
        head.setPadding(Ui.dp(getContext(), 14), Ui.dp(getContext(), 14),
                Ui.dp(getContext(), 14), 0);
        LinearLayout hl = Ui.col(getContext());
        head.addView(hl, new LinearLayout.LayoutParams(0,
                LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        hl.addView(Ui.text(getContext(), "网课放行 · 知林智学", 13.5f, Ui.INK, true));
        TextView st = Ui.text(getContext(),
                running ? "网课中 · 剩 " + a.netClassRemainMin() + " 分钟，期间不计时"
                        : (installed ? (on ? "已放行，锁定后仍可打开" : "已关闭放行") : "未安装"),
                11, running ? Ui.JADE : (installed ? Ui.INK3 : Ui.RED), false);
        st.setPadding(0, Ui.dp(getContext(), 3), 0, 0);
        hl.addView(st);

        final TextView toggle = Ui.ghostButton(getContext(), on ? "关闭" : "开启");
        head.addView(toggle, new LinearLayout.LayoutParams(Ui.dp(getContext(), 84),
                Ui.dp(getContext(), 38)));
        toggle.setOnClickListener(new OnClickListener() {
            @Override public void onClick(View v) {
                a.prefs.setNetClassOn(!a.prefs.netClassOn());
                Kiosk.applyWhitelist(a);
                a.toast(a.prefs.netClassOn() ? "已放行网课应用" : "已取消网课放行");
                a.reRender();
            }
        });
        card.addView(head);

        TextView sub = Ui.text(getContext(),
                "包名 " + pkg + "\n被放行的应用在锁定态下仍能启动，按 Home 会回到小课桌。"
                        + "网课期间不扣学习/自由时间。",
                11, Ui.INK3, false);
        sub.setLineSpacing(Ui.dp(getContext(), 4), 1f);
        sub.setPadding(Ui.dp(getContext(), 14), Ui.dp(getContext(), 8),
                Ui.dp(getContext(), 14), 0);
        card.addView(sub);

        LinearLayout btns = Ui.row(getContext());
        btns.setPadding(Ui.dp(getContext(), 14), Ui.dp(getContext(), 12),
                Ui.dp(getContext(), 14), Ui.dp(getContext(), 14));
        card.addView(btns);

        TextView start = Ui.primaryButton(getContext(), running ? "延长 60 分钟" : "现在上网课 →");
        btns.addView(start, new LinearLayout.LayoutParams(0, Ui.dp(getContext(), 44), 1f));
        start.setOnClickListener(new OnClickListener() {
            @Override public void onClick(View v) { a.startNetClass(); }
        });

        if (running) {
            TextView stop = Ui.ghostButton(getContext(), "结束网课");
            LinearLayout.LayoutParams slp = new LinearLayout.LayoutParams(0,
                    Ui.dp(getContext(), 44), 1f);
            slp.leftMargin = Ui.dp(getContext(), 10);
            btns.addView(stop, slp);
            stop.setOnClickListener(new OnClickListener() {
                @Override public void onClick(View v) { a.stopNetClass(); }
            });
        }
        return card;
    }

    private View rowDivider() {
        LinearLayout wrap = Ui.col(getContext());
        wrap.setPadding(Ui.dp(getContext(), 14), 0, Ui.dp(getContext(), 14), 0);
        wrap.addView(Ui.divider(getContext()));
        return wrap;
    }

    private View stepper(String title, String sub, String value,
                         final Runnable minus, final Runnable plus) {
        LinearLayout row = Ui.row(getContext());
        row.setPadding(Ui.dp(getContext(), 14), Ui.dp(getContext(), 12),
                Ui.dp(getContext(), 14), Ui.dp(getContext(), 12));

        LinearLayout left = Ui.col(getContext());
        row.addView(left, new LinearLayout.LayoutParams(0,
                LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        left.addView(Ui.text(getContext(), title, 13.5f, Ui.INK, true));
        TextView s = Ui.text(getContext(), sub, 11, Ui.INK3, false);
        s.setPadding(0, Ui.dp(getContext(), 2), 0, 0);
        left.addView(s);

        row.addView(stepBtn("−", minus));
        TextView v = Ui.text(getContext(), value, 15, Ui.INK, true);
        v.setGravity(Gravity.CENTER);
        row.addView(v, new LinearLayout.LayoutParams(Ui.dp(getContext(), 76),
                Ui.dp(getContext(), 34)));
        row.addView(stepBtn("+", plus));

        return row;
    }

    private TextView stepBtn(String glyph, final Runnable action) {
        TextView b = Ui.text(getContext(), glyph, 18, Ui.INK, true);
        b.setGravity(Gravity.CENTER);
        b.setBackground(Ui.ripple(0xFFF4F6FB, Ui.dp(getContext(), 10), 0x223B5BFF));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(Ui.dp(getContext(), 34),
                Ui.dp(getContext(), 34));
        b.setLayoutParams(lp);
        b.setOnClickListener(new OnClickListener() {
            @Override public void onClick(View v) { action.run(); }
        });
        return b;
    }

    /** 达标解锁：按天 / 小时调整免答题时长 */
    private View freeStepper() {
        LinearLayout row = Ui.row(getContext());
        row.setPadding(Ui.dp(getContext(), 14), Ui.dp(getContext(), 12),
                Ui.dp(getContext(), 14), Ui.dp(getContext(), 12));

        LinearLayout left = Ui.col(getContext());
        row.addView(left, new LinearLayout.LayoutParams(0,
                LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        left.addView(Ui.text(getContext(), "达标解锁", 13.5f, Ui.INK, true));
        TextView s = Ui.text(getContext(), "完成后无需答题的时长", 11, Ui.INK3, false);
        s.setPadding(0, Ui.dp(getContext(), 2), 0, 0);
        left.addView(s);

        final TextView unit = Ui.text(getContext(), a.prefs.freeUnit().equals("d") ? "按天" : "按小时",
                11, 0xFF2E4191, true);
        unit.setGravity(Gravity.CENTER);
        int upx = Ui.dp(getContext(), 10), upy = Ui.dp(getContext(), 6);
        unit.setPadding(upx, upy, upx, upy);
        unit.setBackground(Ui.round(Ui.BRAND_SOFT, Ui.dp(getContext(), 99), 0, 0));
        unit.setOnClickListener(new OnClickListener() {
            @Override public void onClick(View v) {
                a.prefs.setFreeUnit(a.prefs.freeUnit().equals("d") ? "h" : "d");
                sync();
            }
        });
        LinearLayout.LayoutParams ulp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        ulp.rightMargin = Ui.dp(getContext(), 10);
        row.addView(unit, ulp);

        row.addView(stepBtn("−", new Runnable() {
            @Override public void run() {
                int step = a.prefs.freeUnit().equals("d") ? 1440 : 60;
                a.prefs.setFreeMin(Math.max(0, a.prefs.freeMin() - step));
                sync();
            }
        }));
        TextView v = Ui.text(getContext(), a.prefs.freeLabel(), 15, Ui.INK, true);
        v.setGravity(Gravity.CENTER);
        row.addView(v, new LinearLayout.LayoutParams(Ui.dp(getContext(), 88),
                Ui.dp(getContext(), 34)));
        row.addView(stepBtn("+", new Runnable() {
            @Override public void run() {
                int step = a.prefs.freeUnit().equals("d") ? 1440 : 60;
                a.prefs.setFreeMin(Math.min(43200, a.prefs.freeMin() + step));
                sync();
            }
        }));

        return row;
    }

    private View actions() {
        LinearLayout card = Ui.card(getContext(), 16);
        card.setOrientation(VERTICAL);

        LinearLayout r1 = Ui.row(getContext());
        card.addView(r1);

        TextView grant = Ui.ghostButton(getContext(), "加 10 分钟");
        r1.addView(grant, new LinearLayout.LayoutParams(0,
                Ui.dp(getContext(), 46), 1f));
        grant.setOnClickListener(new OnClickListener() {
            @Override public void onClick(View v) { a.grantMinutes(10); }
        });

        TextView reset = Ui.ghostButton(getContext(), "重置今日");
        LinearLayout.LayoutParams rlp = new LinearLayout.LayoutParams(0,
                Ui.dp(getContext(), 46), 1f);
        rlp.leftMargin = Ui.dp(getContext(), 10);
        r1.addView(reset, rlp);
        reset.setOnClickListener(new OnClickListener() {
            @Override public void onClick(View v) {
                new AlertDialog.Builder(a)
                        .setTitle("重置今日进度")
                        .setMessage("已用时长、答题记录都会清零，通常只在测试时使用。")
                        .setPositiveButton("确认重置", new DialogInterface.OnClickListener() {
                            @Override public void onClick(DialogInterface d, int w) { a.resetToday(); }
                        })
                        .setNegativeButton("取消", null)
                        .show();
            }
        });

        LinearLayout r2 = Ui.row(getContext());
        LinearLayout.LayoutParams r2lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, Ui.dp(getContext(), 46));
        r2lp.topMargin = Ui.dp(getContext(), 10);
        card.addView(r2, r2lp);

        TextView lock = Ui.ghostButton(getContext(), "立即锁定设备");
        r2.addView(lock, new LinearLayout.LayoutParams(0,
                LinearLayout.LayoutParams.MATCH_PARENT, 1f));
        lock.setOnClickListener(new OnClickListener() {
            @Override public void onClick(View v) {
                Kiosk.lock(a);
                a.showLock("家长已锁定设备");
            }
        });

        TextView report = Ui.primaryButton(getContext(), "查看学习报告 →");
        LinearLayout.LayoutParams relp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, Ui.dp(getContext(), 46));
        relp.topMargin = Ui.dp(getContext(), 10);
        card.addView(report, relp);
        report.setOnClickListener(new OnClickListener() {
            @Override public void onClick(View v) { a.showReport(); }
        });

        TextView release = Ui.ghostButton(getContext(), "结束并解锁");
        LinearLayout.LayoutParams l2 = new LinearLayout.LayoutParams(0,
                LinearLayout.LayoutParams.MATCH_PARENT, 1f);
        l2.leftMargin = Ui.dp(getContext(), 10);
        r2.addView(release, l2);
        release.setOnClickListener(new OnClickListener() {
            @Override public void onClick(View v) {
                Kiosk.unlock(a);
                Kiosk.backToDesktop(a);
                a.toast("已退出学习模式，回到平板桌面");
            }
        });

        // 桌面图标被接管后丢失时的恢复入口：把默认桌面还给系统并拉起原桌面
        TextView restoreHome = Ui.ghostButton(getContext(), "恢复平板原桌面图标");
        LinearLayout.LayoutParams rhlp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, Ui.dp(getContext(), 44));
        rhlp.topMargin = Ui.dp(getContext(), 10);
        card.addView(restoreHome, rhlp);
        restoreHome.setOnClickListener(new OnClickListener() {
            @Override public void onClick(View v) {
                if (Kiosk.isLocked(a)) {
                    a.toast("学习模式下桌面被临时接管，点「结束并解锁」即可恢复");
                    return;
                }
                Kiosk.releaseHome(a);
                if (!Kiosk.launchOriginalHome(a)) Kiosk.openHomePicker(a);
                a.toast("已把默认桌面还给系统");
            }
        });

        LinearLayout r3 = Ui.row(getContext());
        LinearLayout.LayoutParams r3lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, Ui.dp(getContext(), 46));
        r3lp.topMargin = Ui.dp(getContext(), 10);
        card.addView(r3, r3lp);

        TextView demo = Ui.ghostButton(getContext(), "验收演示：本学科标为已掌握");
        r3.addView(demo, new LinearLayout.LayoutParams(0,
                LinearLayout.LayoutParams.MATCH_PARENT, 1.4f));
        demo.setOnClickListener(new OnClickListener() {
            @Override public void onClick(View v) {
                new AlertDialog.Builder(a)
                        .setTitle("标记本学科已掌握")
                        .setMessage("用于验收「通关后换学科/换年级」这条流程，会直接写入掌握度，"
                                + "不是真实学习结果。确认继续？")
                        .setPositiveButton("确认标记", new DialogInterface.OnClickListener() {
                            @Override public void onClick(DialogInterface d, int w) {
                                com.k6.desk.core.Curriculum.Subject s = a.subject();
                                if (s == null) return;
                                a.prog.forceMaster(s, a.cur, a.subjectKey());
                                a.toast("已标记为已掌握，可去学习地图换学科/年级");
                                a.showSubject();
                            }
                        })
                        .setNegativeButton("取消", null)
                        .show();
            }
        });

        TextView wipe = Ui.ghostButton(getContext(), "清空学习进度");
        LinearLayout.LayoutParams wlp = new LinearLayout.LayoutParams(0,
                LinearLayout.LayoutParams.MATCH_PARENT, 1f);
        wlp.leftMargin = Ui.dp(getContext(), 10);
        r3.addView(wipe, wlp);
        wipe.setOnClickListener(new OnClickListener() {
            @Override public void onClick(View v) {
                new AlertDialog.Builder(a)
                        .setTitle("清空学习进度")
                        .setMessage("知识点掌握度、单元记录、综合测试结果都会清空。这个操作不可撤销。")
                        .setPositiveButton("确认清空", new DialogInterface.OnClickListener() {
                            @Override public void onClick(DialogInterface d, int w) { a.resetLearning(); }
                        })
                        .setNegativeButton("取消", null)
                        .show();
            }
        });

        if (Kiosk.isOwner(a)) {
            TextView cut = Ui.text(getContext(), "解除设备管控（恢复为普通平板）", 11.5f, 0xFFA6252A, false);
            cut.setGravity(Gravity.CENTER);
            LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, Ui.dp(getContext(), 40));
            clp.topMargin = Ui.dp(getContext(), 10);
            card.addView(cut, clp);
            cut.setOnClickListener(new OnClickListener() {
                @Override public void onClick(View v) {
                    // 二次校验：这一项一旦误触，平板就脱管了
                    a.askPin(new Runnable() {
                        @Override public void run() {
                            new AlertDialog.Builder(a)
                                    .setTitle("解除设备管控")
                                    .setMessage("解除后应用将不再锁定屏幕，也无法阻止卸载。"
                                            + "下次要恢复管控，需要重新执行 adb 命令配置。")
                                    .setPositiveButton("确认解除", new DialogInterface.OnClickListener() {
                                        @Override public void onClick(DialogInterface d, int w) {
                                            Kiosk.unlock(a);
                                            Kiosk.clearOwner(a);
                                            a.toast("已解除设备管控");
                                            Kiosk.backToDesktop(a);
                                        }
                                    })
                                    .setNegativeButton("取消", null)
                                    .show();
                        }
                    });
                }
            });
        }

        return card;
    }

    private View note() {
        LinearLayout card = Ui.card(getContext(), 16);
        card.addView(Ui.text(getContext(), "家长码", 11.5f, Ui.INK3, false));

        TextView pin = Ui.text(getContext(), "修改家长码（当前 " + mask(a.prefs.pin()) + "）", 14, Ui.INK, true);
        pin.setPadding(0, Ui.dp(getContext(), 4), 0, 0);
        pin.setOnClickListener(new OnClickListener() {
            @Override public void onClick(View v) { editPin(); }
        });
        card.addView(pin);

        TextView hint = Ui.text(getContext(),
                "长按首页右上角的时间胶囊可以再次进入这里。设备未授权为「设备所有者」时，"
                        + "应用只能做提醒，无法阻止退出。", 11, Ui.INK3, false);
        hint.setLineSpacing(Ui.dp(getContext(), 4), 1f);
        hint.setPadding(0, Ui.dp(getContext(), 8), 0, 0);
        card.addView(hint);

        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.topMargin = Ui.dp(getContext(), 12);
        card.setLayoutParams(lp);
        return card;
    }

    /** 家长码只显示位数，不显示内容——避免孩子从设置页直接读到 */
    private String mask(String pin) {
        if (pin == null || pin.isEmpty()) return "未设置";
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < pin.length(); i++) sb.append('·');
        return sb.toString();
    }

    private void editPin() {
        final EditText input = new EditText(a);
        input.setInputType(InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_VARIATION_PASSWORD);
        input.setHint("输入新家长码（4-6 位）");
        int p = Ui.dp(a, 20);
        input.setPadding(p, p, p, p);

        new AlertDialog.Builder(a)
                .setTitle("修改家长码")
                .setMessage("输入新的 4-6 位数字。为安全起见这里不回显旧码。")
                .setView(input)
                .setPositiveButton("保存", new DialogInterface.OnClickListener() {
                    @Override public void onClick(DialogInterface d, int w) {
                        String v = input.getText().toString().trim();
                        if (v.length() < 4 || v.length() > 6) {
                            a.toast("需要 4-6 位数字");
                            return;
                        }
                        a.prefs.setPin(v);
                        a.prefs.setPinFails(0);
                        a.prefs.setPinLockUntil(0L);
                        a.toast("家长码已更新");
                        a.reRender();
                    }
                })
                .setNegativeButton("取消", null)
                .show();
    }
}
