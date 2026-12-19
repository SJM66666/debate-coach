package com.sjm.debatecoach.ui;

import android.content.Context;
import android.content.res.ColorStateList;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;

import com.sjm.debatecoach.R;
import com.sjm.debatecoach.model.DebateSession;
import com.sjm.debatecoach.util.Motion;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

/** 历史记录 / 最近对局的对局卡片：辩题、状态徽章、模式与时间。 */
public class SessionAdapter extends RecyclerView.Adapter<SessionAdapter.VH> {

    public interface Listener {
        void onSessionClick(DebateSession s);

        void onSessionLongClick(DebateSession s);
    }

    private final List<DebateSession> data = new ArrayList<>();
    private final Listener listener;
    private final SimpleDateFormat fmt = new SimpleDateFormat("M月d日 HH:mm", Locale.CHINA);
    private int pendingAnimate = 0;

    public SessionAdapter(Listener listener) {
        this.listener = listener;
    }

    public void setData(List<DebateSession> list) {
        data.clear();
        if (list != null) {
            data.addAll(list);
        }
        pendingAnimate = data.size();
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_session, parent, false);
        VH vh = new VH(v);
        if (v instanceof ViewGroup && ((ViewGroup) v).getChildCount() > 0) {
            Motion.press(((ViewGroup) v).getChildAt(0));
        }
        return vh;
    }

    @Override
    public void onBindViewHolder(@NonNull VH h, int position) {
        final DebateSession s = data.get(position);
        if (pendingAnimate > 0) {
            pendingAnimate--;
            Motion.fadeUp(h.itemView, Math.min(position, 8) * 50L, 16f);
        }
        Context ctx = h.itemView.getContext();

        h.topic.setText(s.topic);
        if (s.isDone()) {
            h.badge.setText(ctx.getString(R.string.history_done, s.totalScore < 0 ? 0 : s.totalScore));
            h.badge.setTextColor(ContextCompat.getColor(ctx, R.color.primary));
            h.badge.setBackgroundTintList(ColorStateList.valueOf(ContextCompat.getColor(ctx, R.color.chip_bg)));
            h.continueHint.setVisibility(View.GONE);
        } else {
            h.badge.setText(R.string.history_ongoing);
            h.badge.setTextColor(ContextCompat.getColor(ctx, R.color.accent_dark));
            h.badge.setBackgroundTintList(ColorStateList.valueOf(ContextCompat.getColor(ctx, R.color.warning_bg)));
            h.continueHint.setVisibility(View.VISIBLE);
        }

        String mode = ctx.getString(s.isSpar() ? R.string.history_mode_spar : R.string.history_mode_duel);
        String side = "";
        if (!s.isSpar()) {
            side = " · " + ctx.getString("pro".equals(s.userSide) ? R.string.debate_tag_user_pro : R.string.debate_tag_user_con);
        }
        String level = ctx.getString("easy".equals(s.level) ? R.string.level_easy
                : ("hard".equals(s.level) ? R.string.level_hard : R.string.level_standard));
        String date = fmt.format(new Date(s.createdAt));
        h.meta.setText(mode + side + " · " + level + " · " + date);

        h.itemView.setOnClickListener(v -> {
            if (listener != null) {
                listener.onSessionClick(s);
            }
        });
        h.itemView.setOnLongClickListener(v -> {
            if (listener != null) {
                listener.onSessionLongClick(s);
            }
            return true;
        });
    }

    @Override
    public int getItemCount() {
        return data.size();
    }

    static class VH extends RecyclerView.ViewHolder {
        final TextView topic;
        final TextView badge;
        final TextView meta;
        final TextView continueHint;

        VH(@NonNull View itemView) {
            super(itemView);
            topic = itemView.findViewById(R.id.tv_session_topic);
            badge = itemView.findViewById(R.id.tv_session_badge);
            meta = itemView.findViewById(R.id.tv_session_meta);
            continueHint = itemView.findViewById(R.id.tv_session_continue);
        }
    }
}