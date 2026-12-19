package com.sjm.debatecoach;

import android.content.Intent;
import android.content.res.ColorStateList;
import android.os.Bundle;
import android.text.TextUtils;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.card.MaterialCardView;
import com.google.android.material.chip.Chip;
import com.google.android.material.chip.ChipGroup;
import com.google.android.material.textfield.TextInputEditText;
import com.sjm.debatecoach.data.CoachDao;
import com.sjm.debatecoach.model.DebateSession;
import com.sjm.debatecoach.util.AiUi;

/**
 * 开始辩论：确认辩题、选立场与对手强度，创建一场对局后进入辩论场。
 */
public class NewDebateActivity extends AppCompatActivity {

    public static final String EXTRA_TOPIC = "extra_topic";
    public static final String EXTRA_CATEGORY = "extra_category";

    private TextInputEditText etTopic;
    private MaterialCardView cardPro;
    private MaterialCardView cardCon;
    private MaterialCardView cardModeDuel;
    private MaterialCardView cardModeSpar;
    private android.view.View llSide;
    private android.view.View llSideCards;
    private String mode = "duel";
    private String side = "pro";
    private String level = "standard";
    private CoachDao dao;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_new_debate);
        dao = new CoachDao(this);

        MaterialToolbar toolbar = findViewById(R.id.toolbar);
        toolbar.setTitle(R.string.title_new_debate);
        toolbar.setNavigationIcon(androidx.appcompat.R.drawable.abc_ic_ab_back_material);
        toolbar.setNavigationOnClickListener(v -> finish());

        etTopic = findViewById(R.id.et_new_topic);
        cardPro = findViewById(R.id.card_pro);
        cardCon = findViewById(R.id.card_con);

        String topic = getIntent().getStringExtra(EXTRA_TOPIC);
        if (!TextUtils.isEmpty(topic)) {
            etTopic.setText(topic);
            etTopic.setSelection(topic.length());
        }

        cardPro.setOnClickListener(v -> selectSide("pro"));
        cardCon.setOnClickListener(v -> selectSide("con"));
        selectSide("pro");

        cardModeDuel = findViewById(R.id.card_mode_duel);
        cardModeSpar = findViewById(R.id.card_mode_spar);
        llSide = findViewById(R.id.ll_side);
        llSideCards = findViewById(R.id.ll_side_cards);
        cardModeDuel.setOnClickListener(v -> selectMode("duel"));
        cardModeSpar.setOnClickListener(v -> selectMode("spar"));
        selectMode("duel");

        ChipGroup chipLevel = findViewById(R.id.chip_level);
        String[] levelNames = {"入门", "标准", "硬核"};
        String[] levelKeys = {"easy", "standard", "hard"};
        for (int i = 0; i < levelNames.length; i++) {
            final String key = levelKeys[i];
            Chip chip = new Chip(this);
            chip.setText(levelNames[i]);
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
                    level = key;
                }
            });
            chipLevel.addView(chip);
            if ("standard".equals(key)) {
                chip.setChecked(true);
            }
        }

        findViewById(R.id.btn_enter_debate).setOnClickListener(v -> start());
    }

    /** 对练模式：人机对战需要选立场；AI 互搏由 AI 轮流扮演正反方，隐藏立场选择。 */
    private void selectMode(String m) {
        mode = m;
        boolean duel = "duel".equals(m);
        style(cardModeDuel, duel, R.color.primary);
        style(cardModeSpar, !duel, R.color.primary);
        if (llSide != null) {
            llSide.setVisibility(duel ? android.view.View.VISIBLE : android.view.View.GONE);
        }
        if (llSideCards != null) {
            llSideCards.setVisibility(duel ? android.view.View.VISIBLE : android.view.View.GONE);
        }
    }

    private void selectSide(String s) {
        side = s;
        boolean pro = "pro".equals(s);
        style(cardPro, pro, R.color.pro);
        style(cardCon, !pro, R.color.con);
    }

    private void style(MaterialCardView card, boolean selected, int colorRes) {
        card.setStrokeColor(getColor(selected ? colorRes : R.color.divider));
        card.setStrokeWidth(dp(selected ? 2 : 1));
        card.setCardBackgroundColor(getColor(selected ? R.color.chip_bg : R.color.surface));
    }

    private int dp(int v) {
        return Math.round(v * getResources().getDisplayMetrics().density);
    }

    private void start() {
        String topic = etTopic.getText() == null ? "" : etTopic.getText().toString().trim();
        if (topic.isEmpty()) {
            Toast.makeText(this, R.string.new_debate_need_topic, Toast.LENGTH_SHORT).show();
            return;
        }
        if (topic.length() < 4) {
            Toast.makeText(this, R.string.new_debate_short_topic, Toast.LENGTH_SHORT).show();
            return;
        }
        if (!AiUi.ensureReady(this)) {
            return;
        }
        DebateSession s = new DebateSession();
        s.topic = topic;
        s.category = getIntent().getStringExtra(EXTRA_CATEGORY) == null ? "" : getIntent().getStringExtra(EXTRA_CATEGORY);
        s.mode = mode;
        s.userSide = side;
        s.level = level;
        long id = dao.createSession(s);
        Intent i = new Intent(this, DebateActivity.class);
        i.putExtra(DebateActivity.EXTRA_SESSION_ID, id);
        startActivity(i);
        finish();
    }
}