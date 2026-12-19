package com.sjm.debatecoach;

import android.content.Intent;
import android.content.res.ColorStateList;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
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
import com.sjm.debatecoach.model.DebateSession;
import com.sjm.debatecoach.ui.SessionAdapter;

import java.util.List;

/**
 * 历史记录：关键词搜索（辩题 / 发言内容 / 复盘文本）、状态筛选（全部 / 已复盘 / 进行中）。
 * 点进行中的对局 → 继续辩论；点已复盘的对局 → 回放；长按 → 删除（级联删除发言、漏洞与报告）。
 */
public class HistoryActivity extends AppCompatActivity {

    private static final String[] FILTER_KEYS = {"", "done", "ongoing"};

    private CoachDao dao;
    private SessionAdapter adapter;
    private EditText etSearch;
    private View emptyView;
    private TextView emptyText;
    private String statusFilter = "";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_history);
        dao = new CoachDao(this);

        MaterialToolbar toolbar = findViewById(R.id.toolbar);
        toolbar.setTitle(R.string.title_history);
        toolbar.setNavigationIcon(androidx.appcompat.R.drawable.abc_ic_ab_back_material);
        toolbar.setNavigationOnClickListener(v -> finish());

        etSearch = findViewById(R.id.et_history_search);
        emptyView = findViewById(R.id.empty_history);
        emptyText = findViewById(R.id.tv_empty_history);

        RecyclerView rv = findViewById(R.id.rv_history);
        rv.setLayoutManager(new LinearLayoutManager(this));
        adapter = new SessionAdapter(new SessionAdapter.Listener() {
            @Override
            public void onSessionClick(DebateSession s) {
                openSession(s);
            }

            @Override
            public void onSessionLongClick(DebateSession s) {
                confirmDelete(s);
            }
        });
        rv.setAdapter(adapter);

        buildFilterChips();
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
        reload();
    }

    @Override
    protected void onResume() {
        super.onResume();
        reload();
    }

    private void buildFilterChips() {
        ChipGroup group = findViewById(R.id.chip_history_filter);
        String[] names = {getString(R.string.history_filter_all), getString(R.string.history_filter_done), getString(R.string.history_filter_ongoing)};
        for (int i = 0; i < names.length; i++) {
            final String key = FILTER_KEYS[i];
            Chip chip = new Chip(this);
            chip.setText(names[i]);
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
                    statusFilter = key;
                    reload();
                }
            });
            group.addView(chip);
            if (i == 0) {
                chip.setChecked(true);
            }
        }
    }

    private void reload() {
        String kw = etSearch.getText() == null ? "" : etSearch.getText().toString().trim();
        List<DebateSession> list = dao.searchSessions(kw, statusFilter);
        adapter.setData(list);
        emptyView.setVisibility(list.isEmpty() ? View.VISIBLE : View.GONE);
        boolean hasAny = dao.countSessions() > 0;
        emptyText.setText(hasAny ? R.string.history_no_result : R.string.history_empty);
    }

    private void openSession(DebateSession s) {
        if (s.isDone()) {
            Intent i = new Intent(this, SessionDetailActivity.class);
            i.putExtra(SessionDetailActivity.EXTRA_SESSION_ID, s.id);
            startActivity(i);
        } else {
            Intent i = new Intent(this, DebateActivity.class);
            i.putExtra(DebateActivity.EXTRA_SESSION_ID, s.id);
            startActivity(i);
        }
    }

    private void confirmDelete(DebateSession s) {
        new AlertDialog.Builder(this)
                .setTitle(R.string.history_delete_title)
                .setMessage(s.topic + "\n" + getString(R.string.history_delete_msg))
                .setPositiveButton(R.string.action_delete, (d, w) -> {
                    dao.deleteSession(s.id);
                    Toast.makeText(this, R.string.history_deleted, Toast.LENGTH_SHORT).show();
                    reload();
                })
                .setNegativeButton(R.string.cancel, null)
                .show();
    }
}