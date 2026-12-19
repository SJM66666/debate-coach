package com.sjm.debatecoach.util;

import android.app.Activity;
import android.content.Intent;

import androidx.appcompat.app.AlertDialog;

import com.sjm.debatecoach.AiSettingsActivity;
import com.sjm.debatecoach.R;

/** AI 调用前的统一检查与错误弹窗：断网、未配置、调用失败三种情况各有固定文案。 */
public final class AiUi {

    private AiUi() {
    }

    /** 联网 + 已配置才返回 true；否则弹窗说明原因并返回 false。 */
    public static boolean ensureReady(Activity activity) {
        if (!RemoteAi.online(activity)) {
            showOffline(activity);
            return false;
        }
        RemoteAi.Config cfg = RemoteAi.load(activity);
        if (!cfg.ready()) {
            showUnconfigured(activity);
            return false;
        }
        return true;
    }

    public static void showOffline(Activity activity) {
        new AlertDialog.Builder(activity)
                .setTitle(R.string.ai_offline_title)
                .setMessage(R.string.ai_offline_msg)
                .setPositiveButton(R.string.ai_ok_btn, null)
                .show();
    }

    public static void showUnconfigured(Activity activity) {
        new AlertDialog.Builder(activity)
                .setTitle(R.string.ai_unconfigured_title)
                .setMessage(R.string.ai_unconfigured_msg)
                .setPositiveButton(R.string.ai_unconfigured_go, (d, w) ->
                        activity.startActivity(new Intent(activity, AiSettingsActivity.class)))
                .setNegativeButton(R.string.cancel, null)
                .show();
    }

    public static void showError(Activity activity, String reason) {
        String msg = activity.getString(R.string.ai_failed_msg, reason == null ? "未知原因" : reason);
        new AlertDialog.Builder(activity)
                .setTitle(R.string.ai_failed_title)
                .setMessage(msg)
                .setPositiveButton(R.string.ai_ok_btn, null)
                .show();
    }
}