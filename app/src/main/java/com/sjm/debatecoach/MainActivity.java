package com.sjm.debatecoach;

import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.content.res.ColorStateList;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.MenuItem;
import android.view.View;
import android.widget.EditText;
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
import com.sjm.debatecoach.model.Topic;
import com.sjm.debatecoach.ui.TopicAdapter;

import java.util.List;

/**
 * 首页（v0.1）：辩题库浏览、分类筛选、搜索、添加 / 删除自定义辩题；其余模块从右上角菜单进入。
 */
public class MainActivity extends AppCompatActivity {

    private static final String[] CATEGORIES = {"全部", "校园", "社会", "科技", "生活", "价值"};

    private CoachDao dao;
    private TopicAdapter adapter;
    private EditText etSearch;
    private View emptyView;
    private TextView emptyText;
    private String category = "全部";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);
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
                showTopicDialog(topic);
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
        reload();
    }

    @Override
    protected void onResume() {
        super.onResume();
        reload();
    }

    private boolean onMenu(MenuItem item) {
        int id = item.getItemId();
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

    /** v0.1 点辩题先看详情与背景提示，可复制辩题。 */
    private void showTopicDialog(Topic t) {
        String msg = (t.hint == null || t.hint.isEmpty() ? "" : t.hint + "\n\n") + "类别：" + t.category
                + (t.builtin ? "" : "\n来源：我添加的辩题");
        new AlertDialog.Builder(this)
                .setTitle(t.title)
                .setMessage(msg)
                .setPositiveButton(R.string.topic_copy, (d, w) -> {
                    ClipboardManager cm = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
                    cm.setPrimaryClip(ClipData.newPlainText("topic", t.title));
                    Toast.makeText(this, R.string.topic_copied, Toast.LENGTH_SHORT).show();
                })
                .setNegativeButton(R.string.cancel, null)
                .show();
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