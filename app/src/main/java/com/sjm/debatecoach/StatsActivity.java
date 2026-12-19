package com.sjm.debatecoach;

import android.content.res.ColorStateList;
import android.graphics.Typeface;
import android.os.Bundle;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.card.MaterialCardView;
import com.sjm.debatecoach.data.CoachDao;
import com.sjm.debatecoach.model.DebateSession;
import com.sjm.debatecoach.model.Report;
import com.sjm.debatecoach.util.Motion;

import java.util.List;
import java.util.Locale;

/**
 * 数据统计：对局总数 / 已复盘 / 平均分、高频漏洞 TOP（全部对局里的 flaw 计数）、各维度平均分（来自已复盘对局的报告）。
 */
public class StatsActivity extends AppCompatActivity {

    private CoachDao dao;
    private LinearLayout container;
    private int cardIndex = 0;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_stats);
        dao = new CoachDao(this);

        MaterialToolbar toolbar = findViewById(R.id.toolbar);
        toolbar.setTitle(R.string.title_stats);
        toolbar.setNavigationIcon(androidx.appcompat.R.drawable.abc_ic_ab_back_material);
        toolbar.setNavigationOnClickListener(v -> finish());

        container = findViewById(R.id.stats_container);

        int total = dao.countSessions();
        List<DebateSession> done = dao.doneSessions();
        long scoreSum = 0;
        int scored = 0;
        double logic = 0, rebuttal = 0, evidence = 0, expression = 0;
        int reportCount = 0;
        for (DebateSession s : done) {
            if (s.totalScore >= 0) {
                scoreSum += s.totalScore;
                scored++;
            }
            Report r = Report.fromJson(s.report);
            if (r != null) {
                logic += r.logic;
                rebuttal += r.rebuttal;
                evidence += r.evidence;
                expression += r.expression;
                reportCount++;
            }
        }

        buildSummary(total, done.size(), scored == 0 ? null : (int) Math.round((double) scoreSum / scored));

        if (done.isEmpty()) {
            MaterialCardView empty = card();
            TextView tv = label(getString(R.string.stats_empty), 13.5f, R.color.text_secondary, false);
            tv.setLineSpacing(dp(3), 1f);
            tv.setPadding(dp(16), dp(16), dp(16), dp(16));
            empty.addView(tv);
            addCard(empty);
        }

        buildFlawTop(dao.topFlawTypes(5));

        if (reportCount > 0) {
            buildDims(logic / reportCount, rebuttal / reportCount, evidence / reportCount, expression / reportCount);
        }
    }

    // ---------------- 总览 ----------------

    private void buildSummary(int total, int done, Integer avg) {
        MaterialCardView card = card();
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setPadding(dp(8), dp(16), dp(8), dp(16));
        card.addView(row);

        addStat(row, total, getString(R.string.stats_total), R.color.primary, 0);
        addStat(row, done, getString(R.string.stats_done), R.color.success, 1);
        addStat(row, avg == null ? -1 : avg, getString(R.string.stats_avg), R.color.accent_dark, 2);
        addCard(card);
    }

    private void addStat(LinearLayout parent, int value, String name, int colorRes, int index) {
        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setGravity(Gravity.CENTER_HORIZONTAL);
        TextView tvValue = label(value < 0 ? getString(R.string.stats_score_none) : "0", 26, colorRes, true);
        tvValue.setIncludeFontPadding(false);
        if (value >= 0) {
            Motion.countUp(tvValue, 0, value, 950, 140 + index * 110L);
        }
        col.addView(tvValue);
        TextView tvName = label(name, 12, R.color.text_secondary, false);
        tvName.setPadding(0, dp(6), 0, 0);
        col.addView(tvName);
        parent.addView(col, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
    }

    // ---------------- 高频漏洞 TOP ----------------

    private void buildFlawTop(List<String[]> tops) {
        MaterialCardView card = card();
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(dp(16), dp(14), dp(16), dp(14));
        card.addView(box);

        TextView title = label(getString(R.string.stats_flaw_top), 14, R.color.warning, true);
        box.addView(title);

        if (tops == null || tops.isEmpty()) {
            TextView empty = label(getString(R.string.stats_flaws_none), 13, R.color.text_secondary, false);
            empty.setPadding(0, dp(8), 0, 0);
            box.addView(empty);
        } else {
            int max = 1;
            for (String[] t : tops) {
                try {
                    max = Math.max(max, Integer.parseInt(t[1]));
                } catch (Exception ignored) {
                }
            }
            for (int i = 0; i < tops.size(); i++) {
                String type = tops.get(i)[0];
                int count = 1;
                try {
                    count = Integer.parseInt(tops.get(i)[1]);
                } catch (Exception ignored) {
                }
                LinearLayout row = new LinearLayout(this);
                row.setOrientation(LinearLayout.HORIZONTAL);
                row.setGravity(Gravity.CENTER_VERTICAL);
                row.setPadding(0, dp(i == 0 ? 10 : 6), 0, dp(6));

                TextView tvName = label((i + 1) + ". " + type, 13, R.color.text_primary, i == 0);
                row.addView(tvName, new LinearLayout.LayoutParams(dp(112), ViewGroup.LayoutParams.WRAP_CONTENT));

                ProgressBar bar = new ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal);
                bar.setIndeterminate(false);
                bar.setMax(max);
                bar.setProgress(0);
                bar.setProgressTintList(ColorStateList.valueOf(getColor(R.color.accent)));
                bar.setProgressBackgroundTintList(ColorStateList.valueOf(getColor(R.color.divider)));
                LinearLayout.LayoutParams lpBar = new LinearLayout.LayoutParams(0, dp(8), 1f);
                lpBar.setMarginStart(dp(6));
                lpBar.setMarginEnd(dp(10));
                row.addView(bar, lpBar);
                Motion.animateProgress(bar, count, 720, 160 + i * 90L);

                TextView tvCount = label(getString(R.string.stats_flaw_times, count), 12.5f, R.color.text_secondary, false);
                tvCount.setGravity(Gravity.END);
                row.addView(tvCount, new LinearLayout.LayoutParams(dp(48), ViewGroup.LayoutParams.WRAP_CONTENT));

                box.addView(row);
            }
        }
        addCard(card);
    }

    // ---------------- 各维度平均分 ----------------

    private void buildDims(double logic, double rebuttal, double evidence, double expression) {
        MaterialCardView card = card();
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(dp(16), dp(14), dp(16), dp(6));
        card.addView(box);

        TextView title = label(getString(R.string.stats_dim_avg), 14, R.color.primary, true);
        title.setPadding(0, 0, 0, dp(4));
        box.addView(title);

        addDim(box, getString(R.string.report_dim_logic), (int) Math.round(logic), 0);
        addDim(box, getString(R.string.report_dim_rebuttal), (int) Math.round(rebuttal), 1);
        addDim(box, getString(R.string.report_dim_evidence), (int) Math.round(evidence), 2);
        addDim(box, getString(R.string.report_dim_expression), (int) Math.round(expression), 3);
        addCard(card);
    }

    private void addDim(LinearLayout parent, String name, int score, int index) {
        int clamped = Math.max(0, Math.min(100, score));
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(0, dp(6), 0, dp(6));

        TextView tvName = label(name, 13, R.color.text_primary, false);
        row.addView(tvName, new LinearLayout.LayoutParams(dp(76), ViewGroup.LayoutParams.WRAP_CONTENT));

        ProgressBar bar = new ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal);
        bar.setIndeterminate(false);
        bar.setMax(100);
        bar.setProgress(0);
        bar.setProgressTintList(ColorStateList.valueOf(getColor(scoreColor(clamped))));
        bar.setProgressBackgroundTintList(ColorStateList.valueOf(getColor(R.color.divider)));
        LinearLayout.LayoutParams lpBar = new LinearLayout.LayoutParams(0, dp(8), 1f);
        lpBar.setMarginStart(dp(6));
        lpBar.setMarginEnd(dp(10));
        row.addView(bar, lpBar);
        long delay = 240 + index * 100L;
        Motion.animateProgress(bar, clamped, 760, delay);

        TextView tvScore = label("0", 13, scoreColor(clamped), true);
        Motion.countUp(tvScore, 0, clamped, 760, delay);
        tvScore.setGravity(Gravity.END);
        row.addView(tvScore, new LinearLayout.LayoutParams(dp(34), ViewGroup.LayoutParams.WRAP_CONTENT));

        parent.addView(row);
    }

    // ---------------- 小工具 ----------------

    private int scoreColor(int score) {
        if (score >= 80) {
            return R.color.success;
        }
        if (score >= 60) {
            return R.color.primary;
        }
        return R.color.accent_dark;
    }

    private int dp(int v) {
        return Math.round(v * getResources().getDisplayMetrics().density);
    }

    private TextView label(String text, float sp, int colorRes, boolean bold) {
        TextView tv = new TextView(this);
        tv.setText(text);
        tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, sp);
        tv.setTextColor(getColor(colorRes));
        if (bold) {
            tv.setTypeface(Typeface.DEFAULT_BOLD);
        }
        return tv;
    }

    private MaterialCardView card() {
        MaterialCardView c = new MaterialCardView(this);
        c.setCardBackgroundColor(getColor(R.color.surface));
        c.setRadius(dp(14));
        c.setCardElevation(0);
        c.setStrokeColor(getColor(R.color.divider));
        c.setStrokeWidth(dp(1));
        return c;
    }

    private void addCard(MaterialCardView card) {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.bottomMargin = dp(12);
        container.addView(card, lp);
        Motion.fadeUp(card, 50 + (cardIndex++) * 90L, 20f);
    }
}