package com.sjm.debatecoach;

import android.content.Intent;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.MenuItem;
import android.view.View;
import android.view.inputmethod.InputMethodManager;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.button.MaterialButton;
import com.sjm.debatecoach.data.CoachDao;
import com.sjm.debatecoach.model.DebateSession;
import com.sjm.debatecoach.model.Message;
import com.sjm.debatecoach.model.Report;
import com.sjm.debatecoach.model.TurnResult;
import com.sjm.debatecoach.ui.MessageAdapter;
import com.sjm.debatecoach.util.AiUi;
import com.sjm.debatecoach.util.CoachAi;
import com.sjm.debatecoach.util.Motion;
import com.sjm.debatecoach.util.RemoteAi;

import java.util.ArrayList;
import java.util.List;

/**
 * 辩论场：
 * - 人机对战：用户发言 → AI 换到对立立场反驳 + 指出用户发言的漏洞 + 一句教练提示；
 * - AI 互搏：点「下一回合」，AI 轮流以正方 / 反方发言并点评对方上一轮。
 * 每次 AI 调用失败都会撤回这条用户发言、把原话放回输入框并给出重试入口。
 */
public class DebateActivity extends AppCompatActivity {

    public static final String EXTRA_SESSION_ID = "session_id";

    private long sessionId;
    private DebateSession session;
    private CoachDao dao;

    private final List<Message> messages = new ArrayList<>();
    private MessageAdapter adapter;

    private RecyclerView rv;
    private EditText etMsg;
    private MaterialButton btnSend;
    private MaterialButton btnSparNext;
    private View llInput;
    private View llSpar;
    private View llLoading;
    private View llError;
    private TextView tvMeta;
    private TextView tvFirstHint;
    private TextView tvLoading;
    private TextView tvError;

    private boolean busy = false;
    private int turn = 0;
    private android.animation.Animator dotsAnim;
    private View[] dots;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_debate);

        sessionId = getIntent().getLongExtra(EXTRA_SESSION_ID, -1);
        dao = new CoachDao(this);
        session = sessionId > 0 ? dao.getSession(sessionId) : null;
        if (session == null) {
            Toast.makeText(this, R.string.history_empty, Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        MaterialToolbar toolbar = findViewById(R.id.toolbar);
        toolbar.setTitle(session.topic);
        toolbar.setNavigationIcon(androidx.appcompat.R.drawable.abc_ic_ab_back_material);
        toolbar.setNavigationOnClickListener(v -> finish());
        toolbar.inflateMenu(R.menu.menu_debate);
        toolbar.setOnMenuItemClickListener(this::onMenu);

        tvMeta = findViewById(R.id.tv_debate_meta);
        tvFirstHint = findViewById(R.id.tv_first_hint);
        llLoading = findViewById(R.id.ll_loading);
        tvLoading = findViewById(R.id.tv_loading);
        llError = findViewById(R.id.ll_error);
        tvError = findViewById(R.id.tv_error);
        llInput = findViewById(R.id.ll_input);
        llSpar = findViewById(R.id.ll_spar);
        etMsg = findViewById(R.id.et_msg);
        btnSend = findViewById(R.id.btn_send);
        btnSparNext = findViewById(R.id.btn_spar_next);

        rv = findViewById(R.id.rv_messages);
        LinearLayoutManager lm = new LinearLayoutManager(this);
        lm.setStackFromEnd(true);
        rv.setLayoutManager(lm);
        adapter = new MessageAdapter(this);
        adapter.setFlawClickListener(f -> HandbookActivity.openByName(this, dao, f.type));
        rv.setAdapter(adapter);

        dots = new View[]{findViewById(R.id.dot1), findViewById(R.id.dot2), findViewById(R.id.dot3)};
        dotsAnim = Motion.typingDots(dots);

        btnSend.setOnClickListener(v -> send());
        findViewById(R.id.btn_retry).setOnClickListener(v -> send());
        btnSparNext.setOnClickListener(v -> sparNext());

        boolean spar = session.isSpar();
        llInput.setVisibility(spar ? View.GONE : View.VISIBLE);
        llSpar.setVisibility(spar ? View.VISIBLE : View.GONE);
        tvFirstHint.setText(spar ? R.string.debate_spar_first : R.string.debate_first_hint);

        loadMessages();
        refreshUi();
    }

    private boolean onMenu(MenuItem item) {
        if (item.getItemId() == R.id.action_finish) {
            askFinish();
            return true;
        }
        return false;
    }

    private void loadMessages() {
        messages.clear();
        messages.addAll(dao.getMessages(sessionId));
        turn = 0;
        for (Message m : messages) {
            turn = Math.max(turn, m.turn);
        }
        adapter.setData(messages);
    }

    private String levelName() {
        if ("easy".equals(session.level)) {
            return getString(R.string.level_easy);
        }
        if ("hard".equals(session.level)) {
            return getString(R.string.level_hard);
        }
        return getString(R.string.level_standard);
    }

    private String sideName(String side) {
        return getString("pro".equals(side) ? R.string.debate_side_pro : R.string.debate_side_con);
    }

    private void refreshUi() {
        int shownTurn = Math.max(1, turn);
        if (session.isSpar()) {
            tvMeta.setText(getString(R.string.debate_meta_spar, levelName(), shownTurn));
            String nextSide = messages.isEmpty() ? "pro" : ("pro".equals(lastSide()) ? "con" : "pro");
            btnSparNext.setText(busy ? getString(R.string.debate_spar_busy)
                    : getString(R.string.debate_spar_next, sideName(nextSide)));
            btnSparNext.setEnabled(!busy);
        } else {
            tvMeta.setText(getString(R.string.debate_meta_duel, sideName(session.userSide), levelName(), shownTurn));
            btnSend.setEnabled(!busy);
            etMsg.setEnabled(!busy);
        }
        tvFirstHint.setVisibility(messages.isEmpty() ? View.VISIBLE : View.GONE);
        llLoading.setVisibility(busy ? View.VISIBLE : View.GONE);
        if (dotsAnim != null) {
            if (busy) {
                if (!dotsAnim.isStarted()) {
                    dotsAnim.start();
                }
            } else {
                dotsAnim.cancel();
                if (dots != null) {
                    for (View d : dots) {
                        d.setTranslationY(0f);
                    }
                }
            }
        }
        tvLoading.setText(session.isSpar() ? R.string.debate_spar_busy : R.string.debate_thinking);
    }

    private String lastSide() {
        if (messages.isEmpty()) {
            return "";
        }
        return messages.get(messages.size() - 1).side;
    }

    private void scrollToBottom() {
        if (messages.isEmpty()) {
            return;
        }
        rv.post(() -> rv.scrollToPosition(messages.size() - 1));
    }

    // ---------------- 人机对战：用户发言 ----------------

    private void send() {
        if (busy || session.isSpar()) {
            return;
        }
        final String text = etMsg.getText() == null ? "" : etMsg.getText().toString().trim();
        if (text.length() < 10) {
            Toast.makeText(this, R.string.debate_short_msg, Toast.LENGTH_SHORT).show();
            return;
        }
        if (!RemoteAi.online(this)) {
            AiUi.showOffline(this);
            return;
        }
        final RemoteAi.Config cfg = RemoteAi.load(this);
        if (!cfg.ready()) {
            AiUi.showUnconfigured(this);
            return;
        }
        hideKeyboard();
        llError.setVisibility(View.GONE);

        final int thisTurn = ++turn;
        final Message userMsg = new Message();
        userMsg.sessionId = sessionId;
        userMsg.turn = thisTurn;
        userMsg.role = "user";
        userMsg.side = session.userSide;
        userMsg.content = text;
        userMsg.id = dao.addMessage(userMsg);
        messages.add(userMsg);
        adapter.append(userMsg);
        scrollToBottom();

        etMsg.setText("");
        busy = true;
        refreshUi();

        final List<Message> prior = new ArrayList<>(messages.subList(0, messages.size() - 1));
        new Thread(() -> {
            try {
                final TurnResult result = CoachAi.duelTurn(cfg, session.topic, session.userSide, session.level, prior, text);
                runOnUiThread(() -> onTurnSuccess(thisTurn, result, userMsg, text));
            } catch (final Exception e) {
                runOnUiThread(() -> onTurnFailed(e, userMsg, text));
            }
        }).start();
    }

    private void onTurnSuccess(int thisTurn, TurnResult result, Message userMsg, String userText) {
        Message ai = new Message();
        ai.sessionId = sessionId;
        ai.turn = thisTurn;
        ai.role = "ai";
        ai.side = session.aiSide();
        ai.content = result.reply;
        ai.tip = result.tip;
        ai.id = dao.addMessage(ai);
        dao.addFlaws(sessionId, thisTurn, result.flaws);
        ai.flaws.addAll(result.flaws);
        messages.add(ai);
        adapter.append(ai);
        busy = false;
        refreshUi();
        scrollToBottom();
    }

    private void onTurnFailed(Exception e, Message userMsg, String userText) {
        // 撤回这条没得到回应的发言，把原话放回输入框，让用户直接重试或修改后再发
        dao.deleteMessage(userMsg.id);
        if (!messages.isEmpty() && messages.get(messages.size() - 1).id == userMsg.id) {
            messages.remove(messages.size() - 1);
        }
        turn = Math.max(0, turn - 1);
        adapter.removeById(userMsg.id);
        busy = false;
        refreshUi();
        etMsg.setText(userText);
        etMsg.setSelection(userText.length());
        String reason = e.getMessage() == null ? "未知原因" : e.getMessage();
        tvError.setText(getString(R.string.err_send_failed, reason) + "\n" + getString(R.string.debate_input_kept));
        llError.setVisibility(View.VISIBLE);
        Motion.fadeUp(llError, 0, 8f);
    }

    // ---------------- AI 互搏：AI 轮流发言 ----------------

    private void sparNext() {
        if (busy || !session.isSpar()) {
            return;
        }
        if (!RemoteAi.online(this)) {
            AiUi.showOffline(this);
            return;
        }
        final RemoteAi.Config cfg = RemoteAi.load(this);
        if (!cfg.ready()) {
            AiUi.showUnconfigured(this);
            return;
        }
        llError.setVisibility(View.GONE);
        final String side = messages.isEmpty() ? "pro" : ("pro".equals(lastSide()) ? "con" : "pro");
        final int thisTurn = ++turn;
        final List<Message> prior = new ArrayList<>(messages);
        busy = true;
        refreshUi();

        new Thread(() -> {
            try {
                final TurnResult result = CoachAi.sparTurn(cfg, session.topic, session.level, prior, side);
                runOnUiThread(() -> onSparSuccess(thisTurn, side, result));
            } catch (final Exception e) {
                runOnUiThread(() -> onSparFailed(e));
            }
        }).start();
    }

    private void onSparSuccess(int thisTurn, String side, TurnResult result) {
        Message ai = new Message();
        ai.sessionId = sessionId;
        ai.turn = thisTurn;
        ai.role = "ai";
        ai.side = side;
        ai.content = result.reply;
        ai.tip = result.tip;
        ai.id = dao.addMessage(ai);
        dao.addFlaws(sessionId, thisTurn, result.flaws);
        ai.flaws.addAll(result.flaws);
        messages.add(ai);
        adapter.append(ai);
        busy = false;
        refreshUi();
        scrollToBottom();
    }

    private void onSparFailed(Exception e) {
        turn = Math.max(0, turn - 1);
        busy = false;
        refreshUi();
        String reason = e.getMessage() == null ? "未知原因" : e.getMessage();
        tvError.setText(getString(R.string.err_send_failed, reason) + "\n" + getString(R.string.debate_input_kept));
        llError.setVisibility(View.VISIBLE);
        Motion.fadeUp(llError, 0, 8f);
    }

    // ---------------- 结束并复盘 ----------------

    private void askFinish() {
        if (busy) {
            return;
        }
        if (messages.isEmpty()) {
            Toast.makeText(this, R.string.debate_end_empty, Toast.LENGTH_SHORT).show();
            return;
        }
        new AlertDialog.Builder(this)
                .setTitle(R.string.debate_end_confirm_title)
                .setMessage(R.string.debate_end_confirm_msg)
                .setPositiveButton(R.string.debate_end_confirm_ok, (d, w) -> doReview())
                .setNegativeButton(R.string.cancel, null)
                .show();
    }

    private void doReview() {
        if (!RemoteAi.online(this)) {
            Toast.makeText(this, R.string.debate_review_offline, Toast.LENGTH_LONG).show();
            return;
        }
        final RemoteAi.Config cfg = RemoteAi.load(this);
        if (!cfg.ready()) {
            AiUi.showUnconfigured(this);
            return;
        }
        busy = true;
        refreshUi();
        tvLoading.setText(R.string.debate_reviewing);
        llLoading.setVisibility(View.VISIBLE);
        final List<Message> snapshot = new ArrayList<>(messages);
        new Thread(() -> {
            try {
                final Report report = CoachAi.review(cfg, session.topic, session.mode, session.userSide,
                        session.level, snapshot);
                runOnUiThread(() -> {
                    dao.finishSession(sessionId, report.toJson(), report.total);
                    busy = false;
                    Intent i = new Intent(this, ReportActivity.class);
                    i.putExtra(ReportActivity.EXTRA_SESSION_ID, sessionId);
                    startActivity(i);
                    finish();
                });
            } catch (final Exception e) {
                runOnUiThread(() -> {
                    busy = false;
                    refreshUi();
                    String reason = e.getMessage() == null ? "未知原因" : e.getMessage();
                    Toast.makeText(this, getString(R.string.report_failed, reason), Toast.LENGTH_LONG).show();
                });
            }
        }).start();
    }

    private void hideKeyboard() {
        View focus = getCurrentFocus();
        if (focus != null) {
            InputMethodManager imm = (InputMethodManager) getSystemService(INPUT_METHOD_SERVICE);
            if (imm != null) {
                imm.hideSoftInputFromWindow(focus.getWindowToken(), 0);
            }
        }
        etMsg.clearFocus();
    }
}