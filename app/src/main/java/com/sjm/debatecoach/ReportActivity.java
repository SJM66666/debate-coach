package com.sjm.debatecoach;

import android.content.Intent;
import android.content.res.ColorStateList;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.text.SpannableStringBuilder;
import android.text.Spanned;
import android.text.style.StyleSpan;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.card.MaterialCardView;
import com.sjm.debatecoach.data.CoachDao;
import com.sjm.debatecoach.model.DebateSession;
import com.sjm.debatecoach.model.Flaw;
import com.sjm.debatecoach.model.Report;
import com.sjm.debatecoach.util.Motion;

import java.util.List;

/**
 * 复盘报告：总分、四维评分条、亮点、改进建议、本场漏洞清单，以及「再来一局 / 返回首页」。
 * 页面内容由 Java 按报告数据动态拼出，方便后续迭代增删板块。
 */
public class ReportActivity extends AppCompatActivity {

    public static final String EXTRA_SESSION_ID = "session_id";

    private CoachDao dao;
    private LinearLayout container;
    private long sessionId;
    private DebateSession session;
    private int cardIndex = 0;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_report);
        dao = new CoachDao(this);
        sessionId = getIntent().getLongExtra(EXTRA_SESSION_ID, -1);
        session = sessionId > 0 ? dao.getSession(sessionId) : null;

        MaterialToolbar toolbar = findViewById(R.id.toolbar);
        toolbar.setTitle(R.string.title_report);
        toolbar.setNavigationIcon(androidx.appcompat.R.drawable.abc_ic_ab_back_material);
        toolbar.setNavigationOnClickListener(v -> finish());
        toolbar.inflateMenu(R.menu.menu_report);
        toolbar.setOnMenuItemClickListener(item -> {
            if (item.getItemId() == R.id.action_transcript && session != null) {
                Intent i = new Intent(this, SessionDetailActivity.class);
                i.putExtra(SessionDetailActivity.EXTRA_SESSION_ID, sessionId);
                startActivity(i);
                return true;
            }
            return false;
        });

        container = findViewById(R.id.report_container);
        if (session == null) {
            container.addView(label(getString(R.string.history_no_result), 14, R.color.text_secondary, false));
            return;
        }
        Report report = Report.fromJson(session.report);
        buildHeader();
        if (report == null) {
            container.addView(label("这一场还没有生成复盘报告。", 14, R.color.text_secondary, false));
            addBottomButtons();
            return;
        }
        buildScore(report);
        buildDimensions(report);
        buildListCard(session.isSpar() ? R.string.report_spar_strengths : R.string.report_strengths, report.strengths);
        buildListCard(session.isSpar() ? R.string.report_spar_improve : R.string.report_improve, report.improvements);
        buildFlaws(dao.getFlaws(sessionId));
        addBottomButtons();
    }

    // ---------------- 顶部 ----------------

    private void buildHeader() {
        TextView topic = label(session.topic, 19, R.color.text_primary, true);
        topic.setLineSpacing(dp(2), 1f);
        container.addView(topic);

        String mode = getString(session.isSpar() ? R.string.history_mode_spar : R.string.history_mode_duel);
        String meta;
        if (session.isSpar()) {
            meta = mode + " · " + levelName();
        } else {
            String side = getString("pro".equals(session.userSide) ? R.string.debate_side_pro : R.string.debate_side_con);
            meta = mode + " · 你持" + side + " · " + levelName();
        }
        TextView tvMeta = label(meta, 12, R.color.text_secondary, false);
        tvMeta.setPadding(0, dp(6), 0, 0);
        container.addView(tvMeta);

        if (session.isSpar()) {
            TextView note = label(getString(R.string.report_spar_note), 12, R.color.accent_dark, false);
            note.setPadding(0, dp(6), 0, 0);
            container.addView(note);
        }
        addGap(14);
    }

    // ---------------- 总分卡 ----------------

    private void buildScore(Report r) {
        MaterialCardView card = card();
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(dp(16), dp(16), dp(16), dp(16));
        card.addView(row);

        LinearLayout left = new LinearLayout(this);
        left.setOrientation(LinearLayout.VERTICAL);
        left.setGravity(Gravity.CENTER_HORIZONTAL);
        TextView score = label("0", 44, scoreColor(r.total), true);
        score.setIncludeFontPadding(false);
        left.addView(score);
        Motion.countUp(score, 0, r.total, 900, 180);
        TextView tag = label(getString(R.string.report_total), 12, R.color.text_secondary, false);
        tag.setPadding(0, dp(4), 0, 0);
        left.addView(tag);
        LinearLayout.LayoutParams lpLeft = new LinearLayout.LayoutParams(dp(88), ViewGroup.LayoutParams.WRAP_CONTENT);
        row.addView(left, lpLeft);

        TextView verdict = label(r.verdict == null || r.verdict.isEmpty() ? "—" : r.verdict, 15, R.color.text_primary, false);
        verdict.setLineSpacing(dp(3), 1f);
        LinearLayout.LayoutParams lpV = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        lpV.setMarginStart(dp(12));
        row.addView(verdict, lpV);

        addCard(card);
    }

    // ---------------- 四维评分 ----------------

    private void buildDimensions(Report r) {
        MaterialCardView card = card();
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(dp(16), dp(14), dp(16), dp(6));
        card.addView(box);

        addDim(box, getString(R.string.report_dim_logic), r.logic, 0);
        addDim(box, getString(R.string.report_dim_rebuttal), r.rebuttal, 1);
        addDim(box, getString(R.string.report_dim_evidence), r.evidence, 2);
        addDim(box, getString(R.string.report_dim_expression), r.expression, 3);
        addCard(card);
    }

    private void addDim(LinearLayout parent, String name, int score, int index) {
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
        bar.setProgressTintList(ColorStateList.valueOf(getColor(scoreColor(Math.max(0, Math.min(100, score))))));
        bar.setProgressBackgroundTintList(ColorStateList.valueOf(getColor(R.color.divider)));
        LinearLayout.LayoutParams lpBar = new LinearLayout.LayoutParams(0, dp(8), 1f);
        lpBar.setMarginStart(dp(6));
        lpBar.setMarginEnd(dp(10));
        row.addView(bar, lpBar);
        long delay = 260 + index * 110L;
        Motion.animateProgress(bar, Math.max(0, Math.min(100, score)), 780, delay);

        final TextView tvScore = label("0", 13, scoreColor(score), true);
        Motion.countUp(tvScore, 0, score, 780, delay);
        tvScore.setGravity(Gravity.END);
        row.addView(tvScore, new LinearLayout.LayoutParams(dp(34), ViewGroup.LayoutParams.WRAP_CONTENT));

        parent.addView(row);
    }

    // ---------------- 亮点 / 改进 ----------------

    private void buildListCard(int titleRes, List<String> items) {
        MaterialCardView card = card();
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(dp(16), dp(14), dp(16), dp(14));
        card.addView(box);

        TextView title = label(getString(titleRes), 14, R.color.primary, true);
        box.addView(title);

        if (items == null || items.isEmpty()) {
            TextView empty = label("—", 13, R.color.text_secondary, false);
            empty.setPadding(0, dp(8), 0, 0);
            box.addView(empty);
        } else {
            for (int i = 0; i < items.size(); i++) {
                TextView tv = label((i + 1) + ". " + items.get(i), 13.5f, R.color.text_primary, false);
                tv.setLineSpacing(dp(3), 1f);
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
                lp.topMargin = dp(8);
                box.addView(tv, lp);
            }
        }
        addCard(card);
    }

    // ---------------- 漏洞清单 ----------------

    private void buildFlaws(List<Flaw> flaws) {
        MaterialCardView card = card();
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(dp(16), dp(14), dp(16), dp(14));
        card.addView(box);

        TextView title = label(getString(R.string.report_flaws), 14, R.color.warning, true);
        box.addView(title);

        if (flaws == null || flaws.isEmpty()) {
            TextView empty = label(getString(R.string.report_no_flaws), 13, R.color.text_secondary, false);
            empty.setLineSpacing(dp(3), 1f);
            empty.setPadding(0, dp(8), 0, 0);
            box.addView(empty);
        } else {
            TextView hint = label(getString(R.string.report_tap_flaw_hint), 11.5f, R.color.text_secondary, false);
            hint.setPadding(0, dp(4), 0, 0);
            box.addView(hint);
            for (int i = 0; i < flaws.size(); i++) {
                final Flaw f = flaws.get(i);
                LinearLayout item = new LinearLayout(this);
                item.setOrientation(LinearLayout.VERTICAL);
                item.setClickable(true);
                TypedValue tvAttr = new TypedValue();
                if (getTheme().resolveAttribute(android.R.attr.selectableItemBackground, tvAttr, true)) {
                    item.setBackgroundResource(tvAttr.resourceId);
                }
                item.setPadding(dp(4), dp(4), dp(4), dp(4));
                item.setOnClickListener(v -> HandbookActivity.openByName(this, dao, f.type));
                LinearLayout.LayoutParams lpItem = new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
                lpItem.topMargin = dp(i == 0 ? 6 : 8);
                box.addView(item, lpItem);

                SpannableStringBuilder sb = new SpannableStringBuilder();
                String who = "pro".equals(f.speaker) ? "正方" : "反方";
                String head = "第" + f.turn + "轮 · " + who + " · " + f.type;
                int s = sb.length();
                sb.append("【").append(head).append("】");
                sb.setSpan(new StyleSpan(Typeface.BOLD), s, sb.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
                if (f.quote != null && !f.quote.isEmpty()) {
                    sb.append("「").append(f.quote).append("」");
                }
                TextView t1 = label("", 13, R.color.danger, false);
                t1.setText(sb);
                t1.setLineSpacing(dp(2), 1f);
                item.addView(t1);

                if (f.reason != null && !f.reason.isEmpty()) {
                    TextView t2 = label("为什么：" + f.reason, 13, R.color.text_primary, false);
                    t2.setPadding(0, dp(3), 0, 0);
                    t2.setLineSpacing(dp(2), 1f);
                    item.addView(t2);
                }
                if (f.fix != null && !f.fix.isEmpty()) {
                    TextView t3 = label("怎么改：" + f.fix, 13, R.color.success, false);
                    t3.setPadding(0, dp(3), 0, 0);
                    t3.setLineSpacing(dp(2), 1f);
                    item.addView(t3);
                }
            }
        }
        addCard(card);
    }

    // ---------------- 底部按钮 ----------------

    private void addBottomButtons() {
        addGap(18);

        MaterialButton again = new MaterialButton(this);
        again.setText(R.string.report_again);
        again.setTextColor(getColor(R.color.white));
        again.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15);
        again.setBackgroundTintList(ColorStateList.valueOf(getColor(R.color.primary)));
        again.setCornerRadius(dp(10));
        again.setOnClickListener(v -> {
            Intent i = new Intent(this, NewDebateActivity.class);
            i.putExtra(NewDebateActivity.EXTRA_TOPIC, session.topic);
            i.putExtra(NewDebateActivity.EXTRA_CATEGORY, session.category);
            startActivity(i);
            finish();
        });
        container.addView(again, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(50)));
        Motion.fadeUp(again, 520, 14f);

        MaterialButton home = new MaterialButton(this);
        home.setText(R.string.report_home);
        home.setTextColor(getColor(R.color.primary));
        home.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15);
        home.setBackgroundTintList(ColorStateList.valueOf(getColor(R.color.surface)));
        home.setStrokeColor(ColorStateList.valueOf(getColor(R.color.primary)));
        home.setStrokeWidth(dp(1));
        home.setCornerRadius(dp(10));
        home.setOnClickListener(v -> goHome());
        LinearLayout.LayoutParams lpHome = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(48));
        lpHome.topMargin = dp(10);
        container.addView(home, lpHome);
        Motion.fadeUp(home, 580, 14f);
    }

    private void goHome() {
        Intent i = new Intent(this, MainActivity.class);
        i.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
        startActivity(i);
        finish();
    }

    // ---------------- 小工具 ----------------

    private String levelName() {
        if ("easy".equals(session.level)) {
            return getString(R.string.level_easy);
        }
        if ("hard".equals(session.level)) {
            return getString(R.string.level_hard);
        }
        return getString(R.string.level_standard);
    }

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
        Motion.fadeUp(card, 60 + (cardIndex++) * 80L, 20f);
    }

    private void addGap(int dpVal) {
        View v = new View(this);
        container.addView(v, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(dpVal)));
    }
}