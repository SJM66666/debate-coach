package com.sjm.debatecoach;

import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.sjm.debatecoach.data.DemoData;
import com.sjm.debatecoach.util.Motion;

/**
 * 首次使用引导：三步说明 + 「加载示例数据体验」/「开始使用」/「跳过」。
 * 结束后写入 onboarded 标记，之后启动直接进首页；首页菜单里也能手动再打开。
 */
public class OnboardingActivity extends AppCompatActivity {

    private static final String PREFS = "debate_prefs";
    private static final String KEY_ONBOARDED = "onboarded";

    public static boolean isDone(Context ctx) {
        SharedPreferences sp = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        return sp.getBoolean(KEY_ONBOARDED, false);
    }

    private void markDone() {
        getSharedPreferences(PREFS, MODE_PRIVATE).edit().putBoolean(KEY_ONBOARDED, true).apply();
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_onboarding);

        Motion.popIn(findViewById(R.id.iv_logo), 40);
        Motion.fadeUp(findViewById(R.id.btn_onboarding_demo), 180, 14f);
        Motion.fadeUp(findViewById(R.id.btn_onboarding_start), 240, 14f);

        findViewById(R.id.tv_onboarding_skip).setOnClickListener(v -> finishWithMain());
        findViewById(R.id.btn_onboarding_start).setOnClickListener(v -> finishWithMain());
        findViewById(R.id.btn_onboarding_demo).setOnClickListener(v -> {
            DemoData.seed(this);
            Toast.makeText(this, R.string.onboarding_demo_done, Toast.LENGTH_SHORT).show();
            finishWithMain();
        });
    }

    private void finishWithMain() {
        markDone();
        Intent i = new Intent(this, MainActivity.class);
        i.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
        startActivity(i);
        finish();
    }

    @Override
    public void onBackPressed() {
        markDone();
        super.onBackPressed();
    }
}