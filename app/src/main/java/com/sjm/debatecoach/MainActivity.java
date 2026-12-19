package com.sjm.debatecoach;

import android.content.Intent;
import android.content.res.ColorStateList;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextUtils;
import android.text.TextWatcher;
import android.util.TypedValue;
import android.view.LayoutInflater;
import android.view.MenuItem;
import android.view.View;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.chip.Chip;
import com.google.android.material.chip.ChipGroup;
import com.sjm.debatecoach.data.CoachDao;
import com.sjm.debatecoach.model.DebateSession;
import com.sjm.debatecoach.model.Topic;
import com.sjm.debatecoach.ui.TopicAdapter;
import com.sjm.debatecoach.util.Motion;
import com.sjm.debatecoach.util.RemoteAi;

import java.util.List;

/**
 * 首页：辩题库浏览、分类筛选、搜索、添加 / 删除自定义辩题；点一个辩题进入「开始辩论」。
 */
public class MainActivity extends AppCompatActivity {

    private static final String[] CATEGORIES = {"全部", "校园", "社会", "科技", "生活", "价值"};

    private CoachDao dao;
    private TopicAdapter adapter;
    private EditText etSearch;
    private View emptyView;
    private TextView emptyText;
    private LinearLayout llRecentItems;
    private TextView tvRecentEmpty;
    private TextView tvAiStatus;
    private boolean entered = false;
    private String category = "全部";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);
        if (!OnboardingActivity.isDone(this)) {
            startActivity(new Intent(this, OnboardingActivity.class));
            finish();
            return;
        }
        dao = new CoachDao(this);

        MaterialToolbar toolbar = findViewById(R.id.toolbar);
        toolbar.inflateMenu(R.menu.menu_main);
        toolbar.setOnMenuItemClickListener(this::onMenu);

        etSearch = findViewById(R.id.et_topic_search);
        emptyView = findViewById(R.id.empty_topics);
        emptyText = findViewById(R.id.tv_empty_topics);
        RecyclerView rv = findViewById(R.id.rv_topics);
        rv.setLayoutManager(new LinearLayoutManager(this));
        adapter = new TopicAdapter(new TopicAdapter.Listener() {
            @Override
            public void onTopicClick(Topic topic) {
                Intent i = new Intent(MainActivity.this, NewDebateActivity.class);
                i.putExtra(NewDebateActivity.EXTRA_TOPIC, topic.title);
                i.putExtra(NewDebateActivity.EXTRA_CATEGORY, topic.category);
                startActivity(i);
            }

            @Override
            public void onTopicLongClick(Topic topic) {
                confirmDeleteTopic(topic);
            }
        });
        rv.setAdapter(adapter);

        buildCategoryChips();
        etSearch.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
            }

            @Override
            public void afterTextChanged(Editable s) {
                reload();
            }
        });

        findViewById(R.id.fab_add_topic).setOnClickListener(v -> showAddTopicDialog());

        llRecentItems = findViewById(R.id.ll_recent_items);
        tvRecentEmpty = findViewById(R.id.tv_recent_empty);
        findViewById(R.id.btn_quick_history).setOnClickListener(v -> startActivity(new Intent(this, HistoryActivity.class)));
        findViewById(R.id.btn_quick_stats).setOnClickListener(v -> startActivity(new Intent(this, StatsActivity.class)));
        findViewById(R.id.btn_quick_handbook).setOnClickListener(v -> startActivity(new Intent(this, HandbookActivity.class)));
        findViewById(R.id.tv_view_all_history).setOnClickListener(v -> startActivity(new Intent(this, HistoryActivity.class)));

        EditText etHero = findViewById(R.id.et_hero_topic);
        findViewById(R.id.btn_hero_start).setOnClickListener(v -> {
            String text = etHero.getText() == null ? "" : etHero.getText().toString().trim();
            if (text.isEmpty()) {
                Toast.makeText(this, R.string.new_debate_need_topic, Toast.LENGTH_SHORT).show();
                return;
            }
            if (text.length() < 4) {
                Toast.makeText(this, R.string.new_debate_short_topic, Toast.LENGTH_SHORT).show();
                return;
            }
            Intent i = new Intent(this, NewDebateActivity.class);
            i.putExtra(NewDebateActivity.EXTRA_TOPIC, text);
            i.putExtra(NewDebateActivity.EXTRA_CATEGORY, "");
            startActivity(i);
        });
        findViewById(R.id.tv_random_topic).setOnClickListener(v -> showRandomTopic());

        tvAiStatus = findViewById(R.id.tv_ai_status);
        tvAiStatus.setOnClickListener(v -> startActivity(new Intent(this, AiSettingsActivity.class)));
        Motion.press(findViewById(R.id.btn_hero_start));
        Motion.press(findViewById(R.id.btn_quick_history));
        Motion.press(findViewById(R.id.btn_quick_stats));
        Motion.press(findViewById(R.id.btn_quick_handbook));

        reload();
    }

    /** 首次进入首页时的错峰入场：头部整体上浮，快捷入口依次出现，最近对局与搜索栏随后。 */
    private void playEntrance() {
        View header = findViewById(R.id.header_root);
        header.animate().cancel();
        header.setAlpha(0f);
        header.setTranslationY(-Motion.dp(header, 10f));
        header.animate().alpha(1f).translationY(0f).setDuration(380)
                .setInterpolator(new android.view.animation.DecelerateInterpolator(1.6f)).start();
        Motion.fadeUp(findViewById(R.id.btn_quick_history), 90, 14f);
        Motion.fadeUp(findViewById(R.id.btn_quick_stats), 150, 14f);
        Motion.fadeUp(findViewById(R.id.btn_quick_handbook), 210, 14f);
        Motion.fadeUp(llRecentItems.getParent() instanceof View ? (View) llRecentItems.getParent() : llRecentItems, 270, 16f);
        Motion.fadeUp(etSearch, 330, 16f);
        Motion.fadeUp(findViewById(R.id.chip_cats), 380, 14f);
    }

    private void refreshAiStatus() {
        RemoteAi.Config cfg = RemoteAi.load(this);
        if (cfg.ready()) {
            tvAiStatus.setText(getString(R.string.home_ai_on, cfg.model));
        } else {
            tvAiStatus.setText(R.string.home_ai_off);
        }
    }

    /** 随机抽题：从辩题库里摇一个辩题，可直接用它开始或再换一个。 */
    private void showRandomTopic() {
        final Topic t = dao.randomTopic();
        if (t == null) {
            Toast.makeText(this, R.string.random_empty, Toast.LENGTH_SHORT).show();
            return;
        }
        String msg = t.title + (t.hint == null || t.hint.isEmpty() ? "" : "\n\n" + t.hint);
        new AlertDialog.Builder(this)
                .setTitle(R.string.random_dialog_title)
                .setMessage(msg)
                .setPositiveButton(R.string.random_go, (d, w) -> {
                    Intent i = new Intent(this, NewDebateActivity.class);
                    i.putExtra(NewDebateActivity.EXTRA_TOPIC, t.title);
                    i.putExtra(NewDebateActivity.EXTRA_CATEGORY, t.category);
                    startActivity(i);
                })
                .setNeutralButton(R.string.random_again, (d, w) -> showRandomTopic())
                .setNegativeButton(R.string.cancel, null)
                .show();
    }

    @Override
    protected void onResume() {
        super.onResume();
        reload();
        renderRecent();
        refreshAiStatus();
        if (!entered) {
            entered = true;
            playEntrance();
        }
    }

    /** 首页「最近对局」：最多显示 2 场，点进行中的继续辩论，点已复盘的看回放。 */
    private void renderRecent() {
        List<DebateSession> recent = dao.recentSessions(2);
        llRecentItems.removeAllViews();
        tvRecentEmpty.setVisibility(recent.isEmpty() ? View.VISIBLE : View.GONE);
        float density = getResources().getDisplayMetrics().density;
        for (int idx = 0; idx < recent.size(); idx++) {
            final DebateSession s = recent.get(idx);
            TextView tv = new TextView(this);
            String status = s.isDone()
                    ? getString(R.string.history_done, s.totalScore < 0 ? 0 : s.totalScore)
                    : getString(R.string.history_ongoing);
            tv.setText(s.topic + "  ·  " + status);
            tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
            tv.setTextColor(getColor(R.color.text_primary));
            tv.setSingleLine(true);
            tv.setEllipsize(TextUtils.TruncateAt.END);
            tv.setPadding(0, Math.round(6 * density), 0, Math.round(6 * density));
            TypedValue tvAttr = new TypedValue();
            if (getTheme().resolveAttribute(android.R.attr.selectableItemBackground, tvAttr, true)) {
                tv.setBackgroundResource(tvAttr.resourceId);
            }
            tv.setClickable(true);
            tv.setOnClickListener(v -> {
                if (s.isDone()) {
                    Intent i = new Intent(this, SessionDetailActivity.class);
                    i.putExtra(SessionDetailActivity.EXTRA_SESSION_ID, s.id);
                    startActivity(i);
                } else {
                    Intent i = new Intent(this, DebateActivity.class);
                    i.putExtra(DebateActivity.EXTRA_SESSION_ID, s.id);
                    startActivity(i);
                }
            });
            llRecentItems.addView(tv);
            Motion.press(tv);
            Motion.fadeUp(tv, 300 + idx * 60L, 8f);
        }
    }

    private boolean onMenu(MenuItem item) {
        int id = item.getItemId();
        if (id == R.id.action_global_search) {
            startActivity(new Intent(this, SearchActivity.class));
            return true;
        }
        if (id == R.id.action_onboarding) {
            startActivity(new Intent(this, OnboardingActivity.class));
            return true;
        }
        if (id == R.id.action_history) {
            startActivity(new Intent(this, HistoryActivity.class));
            return true;
        }
        if (id == R.id.action_stats) {
            startActivity(new Intent(this, StatsActivity.class));
            return true;
        }
        if (id == R.id.action_handbook) {
            startActivity(new Intent(this, HandbookActivity.class));
            return true;
        }
        if (id == R.id.action_ai_settings) {
            startActivity(new Intent(this, AiSettingsActivity.class));
            return true;
        }
        if (id == R.id.action_about) {
            new AlertDialog.Builder(this)
                    .setTitle(R.string.about_title)
                    .setMessage(R.string.about_message)
                    .setPositiveButton(R.string.ai_ok_btn, null)
                    .show();
            return true;
        }
        return false;
    }

    private void buildCategoryChips() {
        ChipGroup group = findViewById(R.id.chip_cats);
        for (final String cat : CATEGORIES) {
            Chip chip = new Chip(this);
            chip.setText(cat);
            chip.setCheckable(true);
            chip.setCheckedIconVisible(false);
            chip.setChipBackgroundColor(new ColorStateList(
                    new int[][]{{android.R.attr.state_checked}, {}},
                    new int[]{getColor(R.color.primary), getColor(R.color.chip_bg)}));
            chip.setTextColor(new ColorStateList(
                    new int[][]{{android.R.attr.state_checked}, {}},
                    new int[]{getColor(R.color.white), getColor(R.color.primary)}));
            chip.setOnCheckedChangeListener((buttonView, isChecked) -> {
                if (isChecked) {
                    category = cat;
                    reload();
                }
            });
            group.addView(chip);
            if ("全部".equals(cat)) {
                chip.setChecked(true);
            }
        }
    }

    private void reload() {
        String kw = etSearch.getText() == null ? "" : etSearch.getText().toString().trim();
        List<Topic> list;
        if (kw.isEmpty()) {
            list = dao.topics(category);
            emptyText.setText(R.string.topics_empty);
        } else {
            list = dao.searchTopics(kw);
            emptyText.setText(R.string.search_empty);
        }
        adapter.setData(list);
        emptyView.setVisibility(list.isEmpty() ? View.VISIBLE : View.GONE);
    }

    private void confirmDeleteTopic(Topic t) {
        if (t.builtin) {
            Toast.makeText(this, R.string.topic_builtin_locked, Toast.LENGTH_SHORT).show();
            return;
        }
        new AlertDialog.Builder(this)
                .setTitle(R.string.topic_delete_title)
                .setMessage(getString(R.string.topic_delete_msg, t.title))
                .setPositiveButton(R.string.action_delete, (d, w) -> {
                    dao.deleteTopic(t.id);
                    Toast.makeText(this, R.string.topic_deleted, Toast.LENGTH_SHORT).show();
                    reload();
                })
                .setNegativeButton(R.string.cancel, null)
                .show();
    }

    private void showAddTopicDialog() {
        View view = LayoutInflater.from(this).inflate(R.layout.dialog_topic_add, null);
        EditText etTitle = view.findViewById(R.id.et_topic_title);
        EditText etHint = view.findViewById(R.id.et_topic_hint);
        ChipGroup chipGroup = view.findViewById(R.id.chip_new_topic_cat);
        final String[] picked = {"校园"};
        String[] cats = {"校园", "社会", "科技", "生活", "价值"};
        for (final String c : cats) {
            Chip chip = new Chip(this);
            chip.setText(c);
            chip.setCheckable(true);
            chip.setCheckedIconVisible(false);
            chip.setChipBackgroundColor(new ColorStateList(
                    new int[][]{{android.R.attr.state_checked}, {}},
                    new int[]{getColor(R.color.primary), getColor(R.color.chip_bg)}));
            chip.setTextColor(new ColorStateList(
                    new int[][]{{android.R.attr.state_checked}, {}},
                    new int[]{getColor(R.color.white), getColor(R.color.primary)}));
            chip.setOnCheckedChangeListener((b, checked) -> {
                if (checked) {
                    picked[0] = c;
                }
            });
            chipGroup.addView(chip);
            if ("校园".equals(c)) {
                chip.setChecked(true);
            }
        }

        AlertDialog dialog = new AlertDialog.Builder(this)
                .setTitle(R.string.topic_add_dialog_title)
                .setView(view)
                .setPositiveButton(R.string.confirm, null)
                .setNegativeButton(R.string.cancel, null)
                .create();
        dialog.show();
        dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
            String title = etTitle.getText() == null ? "" : etTitle.getText().toString().trim();
            if (title.length() < 4) {
                Toast.makeText(this, R.string.topic_add_need_title, Toast.LENGTH_SHORT).show();
                return;
            }
            if (dao.topicExists(title)) {
                Toast.makeText(this, R.string.topic_duplicate, Toast.LENGTH_SHORT).show();
                return;
            }
            String hint = etHint.getText() == null ? "" : etHint.getText().toString().trim();
            dao.addTopic(title, picked[0], hint);
            Toast.makeText(this, R.string.topic_added, Toast.LENGTH_SHORT).show();
            dialog.dismiss();
            reload();
        });
    }
}