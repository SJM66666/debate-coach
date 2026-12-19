package com.sjm.debatecoach;

import android.content.Intent;
import android.graphics.Typeface;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.util.TypedValue;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.card.MaterialCardView;
import com.sjm.debatecoach.data.CoachDao;
import com.sjm.debatecoach.model.DebateSession;
import com.sjm.debatecoach.model.Phallacy;
import com.sjm.debatecoach.model.Topic;
import com.sjm.debatecoach.util.Motion;

import java.util.List;

/**
 * 全局搜索：一个关键词同时搜辩题、对局（辩题 / 发言 / 复盘）与谬误手册，每类最多显示 5 条。
 * 点辩题 → 开始辩论；点对局 → 进行中继续 / 已复盘回放；点谬误 → 弹出手册词条详情。
 */
public class SearchActivity extends AppCompatActivity {

    private static final int LIMIT = 5;

    private CoachDao dao;
    private LinearLayout container;
    private EditText etSearch;
    private int cardIndex = 0;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_search);
        dao = new CoachDao(this);

        MaterialToolbar toolbar = findViewById(R.id.toolbar);
        toolbar.setTitle(R.string.title_search);
        toolbar.setNavigationIcon(androidx.appcompat.R.drawable.abc_ic_ab_back_material);
        toolbar.setNavigationOnClickListener(v -> finish());

        container = findViewById(R.id.search_container);
        etSearch = findViewById(R.id.et_global_search);
        etSearch.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
            }

            @Override
            public void afterTextChanged(Editable s) {
                render(s == null ? "" : s.toString().trim());
            }
        });
        render("");
        etSearch.requestFocus();
    }

    private void render(String kw) {
        container.removeAllViews();
        cardIndex = 0;
        if (kw.isEmpty()) {
            View h = hint(getString(R.string.search_tip));
            container.addView(h);
            Motion.fadeUp(h, 40, 14f);
            return;
        }
        List<Topic> topics = dao.searchTopics(kw);
        List<DebateSession> sessions = dao.searchSessions(kw, "");
        List<Phallacy> phallacies = dao.searchPhallacies(kw);

        int total = Math.min(topics.size(), LIMIT) + Math.min(sessions.size(), LIMIT) + Math.min(phallacies.size(), LIMIT);
        if (total == 0) {
            View h = hint(getString(R.string.search_empty));
            container.addView(h);
            Motion.fadeUp(h, 40, 14f);
            return;
        }

        if (!topics.isEmpty()) {
            LinearLayout box = section(getString(R.string.search_topics), topics.size());
            for (int i = 0; i < Math.min(topics.size(), LIMIT); i++) {
                final Topic t = topics.get(i);
                TextView row = row(t.title + "  ·  " + t.category);
                row.setOnClickListener(v -> {
                    Intent i2 = new Intent(this, NewDebateActivity.class);
                    i2.putExtra(NewDebateActivity.EXTRA_TOPIC, t.title);
                    i2.putExtra(NewDebateActivity.EXTRA_CATEGORY, t.category);
                    startActivity(i2);
                });
                box.addView(row);
            }
            addCard(box);
        }

        if (!sessions.isEmpty()) {
            LinearLayout box = section(getString(R.string.search_sessions), sessions.size());
            for (int i = 0; i < Math.min(sessions.size(), LIMIT); i++) {
                final DebateSession s = sessions.get(i);
                String badge = s.isDone() ? getString(R.string.history_done, s.totalScore < 0 ? 0 : s.totalScore)
                        : getString(R.string.history_ongoing);
                TextView row = row(s.topic + "  ·  " + badge);
                row.setOnClickListener(v -> {
                    Intent i2 = new Intent(this, s.isDone() ? SessionDetailActivity.class : DebateActivity.class);
                    i2.putExtra(SessionDetailActivity.EXTRA_SESSION_ID, s.id);
                    startActivity(i2);
                });
                box.addView(row);
            }
            addCard(box);
        }

        if (!phallacies.isEmpty()) {
            LinearLayout box = section(getString(R.string.search_handbook), phallacies.size());
            for (int i = 0; i < Math.min(phallacies.size(), LIMIT); i++) {
                final Phallacy p = phallacies.get(i);
                TextView row = row(p.name + (p.en == null || p.en.isEmpty() ? "" : "  ·  " + p.en));
                row.setOnClickListener(v -> HandbookActivity.showPhallacyDetail(this, p));
                box.addView(row);
            }
            addCard(box);
        }
    }

    // ---------------- 小工具 ----------------

    private TextView hint(String text) {
        TextView tv = new TextView(this);
        tv.setText(text);
        tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14);
        tv.setTextColor(getColor(R.color.text_secondary));
        tv.setLineSpacing(dp(3), 1f);
        tv.setPadding(dp(4), dp(18), dp(4), dp(4));
        return tv;
    }

    private LinearLayout section(String title, int total) {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(dp(16), dp(14), dp(16), dp(10));

        TextView tvTitle = new TextView(this);
        tvTitle.setText(title + "（" + total + "）");
        tvTitle.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13.5f);
        tvTitle.setTextColor(getColor(R.color.primary));
        tvTitle.setTypeface(Typeface.DEFAULT_BOLD);
        box.addView(tvTitle);
        return box;
    }

    private TextView row(String text) {
        TextView tv = new TextView(this);
        tv.setText(text);
        tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14);
        tv.setTextColor(getColor(R.color.text_primary));
        tv.setSingleLine(true);
        tv.setEllipsize(android.text.TextUtils.TruncateAt.END);
        tv.setPadding(0, dp(10), 0, dp(10));
        TypedValue tvAttr = new TypedValue();
        if (getTheme().resolveAttribute(android.R.attr.selectableItemBackground, tvAttr, true)) {
            tv.setBackgroundResource(tvAttr.resourceId);
        }
        tv.setClickable(true);
        return tv;
    }

    private void addCard(LinearLayout content) {
        MaterialCardView card = new MaterialCardView(this);
        card.setCardBackgroundColor(getColor(R.color.surface));
        card.setRadius(dp(14));
        card.setCardElevation(0);
        card.setStrokeColor(getColor(R.color.divider));
        card.setStrokeWidth(dp(1));
        card.addView(content);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.bottomMargin = dp(12);
        container.addView(card, lp);
        Motion.fadeUp(card, 30 + (cardIndex++) * 70L, 18f);
    }

    private int dp(int v) {
        return Math.round(v * getResources().getDisplayMetrics().density);
    }
}