package com.sjm.debatecoach;

import android.content.Intent;
import android.os.Bundle;
import android.view.MenuItem;
import android.view.View;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.appbar.MaterialToolbar;
import com.sjm.debatecoach.data.CoachDao;
import com.sjm.debatecoach.model.DebateSession;
import com.sjm.debatecoach.model.Message;
import com.sjm.debatecoach.ui.MessageAdapter;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Locale;

/**
 * 对局回放：只读展示整场对话（气泡 + 漏洞点评 + 教练提示），已复盘的对局可从菜单回到复盘报告。
 */
public class SessionDetailActivity extends AppCompatActivity {

    public static final String EXTRA_SESSION_ID = "session_id";

    private CoachDao dao;
    private DebateSession session;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_session_detail);
        dao = new CoachDao(this);

        long sessionId = getIntent().getLongExtra(EXTRA_SESSION_ID, -1);
        session = sessionId > 0 ? dao.getSession(sessionId) : null;

        MaterialToolbar toolbar = findViewById(R.id.toolbar);
        toolbar.setTitle(R.string.title_session_detail);
        toolbar.setNavigationIcon(androidx.appcompat.R.drawable.abc_ic_ab_back_material);
        toolbar.setNavigationOnClickListener(v -> finish());

        if (session == null) {
            findViewById(R.id.tv_detail_topic).setVisibility(View.GONE);
            findViewById(R.id.tv_detail_empty).setVisibility(View.VISIBLE);
            return;
        }

        boolean hasReport = session.isDone() && session.report != null && !session.report.trim().isEmpty();
        if (hasReport) {
            toolbar.inflateMenu(R.menu.menu_detail);
            toolbar.setOnMenuItemClickListener(this::onMenu);
        }

        TextView tvTopic = findViewById(R.id.tv_detail_topic);
        TextView tvMeta = findViewById(R.id.tv_detail_meta);
        TextView tvStatus = findViewById(R.id.tv_detail_status);
        tvTopic.setText(session.topic);

        String mode = getString(session.isSpar() ? R.string.history_mode_spar : R.string.history_mode_duel);
        String side = "";
        if (!session.isSpar()) {
            side = " · " + getString("pro".equals(session.userSide) ? R.string.debate_tag_user_pro : R.string.debate_tag_user_con);
        }
        String level = getString("easy".equals(session.level) ? R.string.level_easy
                : ("hard".equals(session.level) ? R.string.level_hard : R.string.level_standard));
        String date = new SimpleDateFormat("yyyy年M月d日 HH:mm", Locale.CHINA).format(new Date(session.createdAt));
        tvMeta.setText(mode + side + " · " + level + " · " + date);

        List<Message> messages = dao.getMessages(session.id);
        if (session.isDone()) {
            tvStatus.setText(getString(R.string.history_done, session.totalScore < 0 ? 0 : session.totalScore)
                    + " · " + messages.size() + " 条发言");
        } else {
            tvStatus.setText(getString(R.string.history_ongoing) + " · " + messages.size() + " 条发言");
            tvStatus.setTextColor(getColor(R.color.accent_dark));
        }

        RecyclerView rv = findViewById(R.id.rv_detail_messages);
        rv.setLayoutManager(new LinearLayoutManager(this));
        MessageAdapter adapter = new MessageAdapter(this);
        adapter.setFlawClickListener(f -> HandbookActivity.openByName(this, dao, f.type));
        rv.setAdapter(adapter);
        adapter.setData(messages);

        View empty = findViewById(R.id.tv_detail_empty);
        empty.setVisibility(messages.isEmpty() ? View.VISIBLE : View.GONE);
    }

    private boolean onMenu(MenuItem item) {
        if (item.getItemId() == R.id.action_detail_report) {
            Intent i = new Intent(this, ReportActivity.class);
            i.putExtra(ReportActivity.EXTRA_SESSION_ID, session.id);
            startActivity(i);
            return true;
        }
        return false;
    }
}