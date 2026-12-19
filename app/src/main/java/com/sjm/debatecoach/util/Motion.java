package com.sjm.debatecoach.util;

import android.animation.Animator;
import android.animation.AnimatorSet;
import android.animation.ObjectAnimator;
import android.animation.ValueAnimator;
import android.view.animation.AccelerateDecelerateInterpolator;
import android.view.animation.DecelerateInterpolator;
import android.view.MotionEvent;
import android.view.View;
import android.widget.ProgressBar;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.List;

/**
 * 统一的轻量动效工具（纯原生 View 动画，不引入第三方库）：
 * 入场淡入上浮、弹性缩放、按压回弹、数字滚动、进度条填充、打字指示点。
 * 思路参考 Material Design 运动规范（fast out / slow in、错峰入场）与开源项目里常见的数字滚动、加载圆点做法。
 */
public final class Motion {

    public static final long DUR_FADE = 340;
    public static final long DUR_POP = 300;

    private Motion() {
    }

    public static int dp(View v, float dp) {
        return Math.round(dp * v.getResources().getDisplayMetrics().density);
    }

    /** 从下方 22dp 淡入上浮；delay 用来做列表错峰入场。 */
    public static void fadeUp(View v, long delay) {
        fadeUp(v, delay, 22f);
    }

    public static void fadeUp(View v, long delay, float dyDp) {
        if (v == null) {
            return;
        }
        v.animate().cancel();
        v.setAlpha(0f);
        v.setTranslationY(dp(v, dyDp));
        v.animate()
                .alpha(1f)
                .translationY(0f)
                .setStartDelay(delay)
                .setDuration(DUR_FADE)
                .setInterpolator(new DecelerateInterpolator(1.6f))
                .start();
    }

    /** 从小到大弹性出现，用于聊天气泡、图标。 */
    public static void popIn(View v, long delay) {
        if (v == null) {
            return;
        }
        v.animate().cancel();
        v.setAlpha(0f);
        v.setScaleX(0.88f);
        v.setScaleY(0.88f);
        v.animate()
                .alpha(1f)
                .scaleX(1f)
                .scaleY(1f)
                .setStartDelay(delay)
                .setDuration(DUR_POP)
                .setInterpolator(new DecelerateInterpolator(1.8f))
                .start();
    }

    /** 给可点击的卡片绑定按压缩放回弹；返回 false 不拦截点击。 */
    public static void press(View v) {
        if (v == null) {
            return;
        }
        v.setOnTouchListener((view, event) -> {
            if (event.getAction() == MotionEvent.ACTION_DOWN) {
                view.animate().cancel();
                view.animate().scaleX(0.97f).scaleY(0.97f).setDuration(90)
                        .setInterpolator(new DecelerateInterpolator()).start();
            } else if (event.getAction() == MotionEvent.ACTION_UP || event.getAction() == MotionEvent.ACTION_CANCEL) {
                view.animate().cancel();
                view.animate().scaleX(1f).scaleY(1f).setDuration(180)
                        .setInterpolator(new AccelerateDecelerateInterpolator()).start();
            }
            return false;
        });
    }

    /** 数字从 0 滚动到 to。 */
    public static void countUp(TextView tv, int to, long duration) {
        countUp(tv, 0, to, duration, 0);
    }

    public static void countUp(TextView tv, int from, int to, long duration, long delay) {
        if (tv == null) {
            return;
        }
        ValueAnimator va = ValueAnimator.ofInt(from, to);
        va.setDuration(duration);
        va.setStartDelay(delay);
        va.setInterpolator(new DecelerateInterpolator(1.5f));
        va.addUpdateListener(anim -> tv.setText(String.valueOf(anim.getAnimatedValue())));
        va.start();
        tv.setText(String.valueOf(from));
    }

    /** 进度条从 0 平滑填充到 to（按 bar 的 max 截断）。 */
    public static void animateProgress(ProgressBar bar, int to, long duration, long delay) {
        if (bar == null) {
            return;
        }
        int target = Math.max(0, Math.min(to, bar.getMax()));
        bar.setProgress(0);
        ObjectAnimator anim = ObjectAnimator.ofInt(bar, "progress", 0, target);
        anim.setDuration(duration);
        anim.setStartDelay(delay);
        anim.setInterpolator(new DecelerateInterpolator(1.5f));
        anim.start();
    }

    /** 三个点的「正在输入」循环动画，调用方负责 start / cancel。 */
    public static Animator typingDots(View... dots) {
        List<Animator> list = new ArrayList<>();
        for (int i = 0; i < dots.length; i++) {
            View d = dots[i];
            if (d == null) {
                continue;
            }
            ObjectAnimator a = ObjectAnimator.ofFloat(d, "translationY", 0f, -dp(d, 5f), 0f, 0f);
            a.setDuration(900);
            a.setStartDelay(i * 150L);
            a.setRepeatCount(ValueAnimator.INFINITE);
            a.setInterpolator(new DecelerateInterpolator());
            list.add(a);
        }
        AnimatorSet set = new AnimatorSet();
        set.playTogether(list);
        return set;
    }
}