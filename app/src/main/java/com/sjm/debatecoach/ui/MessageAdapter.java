package com.sjm.debatecoach.ui;

import android.content.Context;
import android.graphics.Typeface;
import android.text.SpannableStringBuilder;
import android.text.Spanned;
import android.text.style.StyleSpan;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;

import com.sjm.debatecoach.R;
import com.sjm.debatecoach.model.Flaw;
import com.sjm.debatecoach.model.Message;
import com.sjm.debatecoach.util.Motion;

import java.util.ArrayList;
import java.util.List;

/**
 * 辩论场 / 对局回放的消息列表：用户气泡靠右、AI 气泡靠左；
 * AI 发言下方附「漏洞点评」卡片和教练提示。
 */
public class MessageAdapter extends RecyclerView.Adapter<MessageAdapter.VH> {

    public interface OnFlawClickListener {
        void onFlawClick(Flaw flaw);
    }

    private final List<Message> data = new ArrayList<>();
    private final int maxWidthPx;
    private final float density;
    private OnFlawClickListener flawClickListener;
    /** 已经播放过入场动画的最大位置：历史消息直接显示，新来的气泡才淡入上浮。 */
    private int animatedUpTo = 0;

    public MessageAdapter(Context context) {
        maxWidthPx = (int) (context.getResources().getDisplayMetrics().widthPixels * 0.76f);
        density = context.getResources().getDisplayMetrics().density;
    }

    public void setFlawClickListener(OnFlawClickListener l) {
        this.flawClickListener = l;
    }

    public void setData(List<Message> list) {
        data.clear();
        if (list != null) {
            data.addAll(list);
        }
        animatedUpTo = data.size();
        notifyDataSetChanged();
    }

    /** 追加一条新消息（用户发言 / AI 回应），只刷新这一条并播放入场动画。 */
    public void append(Message m) {
        data.add(m);
        notifyItemInserted(data.size() - 1);
    }

    /** 撤回指定消息（AI 调用失败时把刚发出的那条收回去）。 */
    public void removeById(long id) {
        for (int i = data.size() - 1; i >= 0; i--) {
            if (data.get(i).id == id) {
                data.remove(i);
                animatedUpTo = Math.max(0, animatedUpTo - 1);
                notifyItemRemoved(i);
                return;
            }
        }
    }

    @NonNull
    @Override
    public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_message, parent, false);
        return new VH(v);
    }

    @Override
    public void onBindViewHolder(@NonNull VH h, int position) {
        Message m = data.get(position);
        if (position >= animatedUpTo) {
            animatedUpTo = position + 1;
            Motion.fadeUp(h.itemView, 0, 16f);
        }
        Context ctx = h.itemView.getContext();
        boolean ai = m.isAi();
        boolean pro = "pro".equals(m.side);

        h.column.setGravity(ai ? Gravity.START : Gravity.END);

        if (ai) {
            h.tag.setText(ctx.getString(pro ? R.string.debate_tag_ai_pro : R.string.debate_tag_ai_con));
        } else {
            h.tag.setText(ctx.getString(pro ? R.string.debate_tag_user_pro : R.string.debate_tag_user_con));
        }

        h.content.setText(m.content);
        h.content.setMaxWidth(maxWidthPx);
        h.content.setBackgroundResource(ai ? R.drawable.bg_bubble_ai : R.drawable.bg_bubble_user);
        h.content.setTextColor(ContextCompat.getColor(ctx, ai ? R.color.text_primary : R.color.white));

        // 漏洞点评
        if (ai && m.flaws != null && !m.flaws.isEmpty()) {
            h.flawsBox.setVisibility(View.VISIBLE);
            h.flawItems.removeAllViews();
            for (final Flaw f : m.flaws) {
                h.flawItems.addView(buildFlawView(ctx, f));
            }
        } else {
            h.flawsBox.setVisibility(View.GONE);
            h.flawItems.removeAllViews();
        }

        // 教练提示
        if (ai && m.tip != null && !m.tip.trim().isEmpty()) {
            h.tip.setVisibility(View.VISIBLE);
            h.tip.setText(ctx.getString(R.string.tip_prefix, m.tip.trim()));
        } else {
            h.tip.setVisibility(View.GONE);
        }
    }

    private View buildFlawView(Context ctx, final Flaw f) {
        LinearLayout box = new LinearLayout(ctx);
        box.setOrientation(LinearLayout.VERTICAL);
        int pad = dp(ctx, 8);
        box.setPadding(0, pad, 0, 0);

        SpannableStringBuilder sb = new SpannableStringBuilder();
        int s = sb.length();
        sb.append("【").append(f.type).append("】");
        sb.setSpan(new StyleSpan(Typeface.BOLD), s, sb.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        if (f.quote != null && !f.quote.isEmpty()) {
            sb.append("「").append(f.quote).append("」");
        }
        TextView t1 = new TextView(ctx);
        t1.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f);
        t1.setTextColor(ContextCompat.getColor(ctx, R.color.danger));
        t1.setText(sb);
        box.addView(t1);

        if (f.reason != null && !f.reason.isEmpty()) {
            TextView t2 = new TextView(ctx);
            t2.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f);
            t2.setTextColor(ContextCompat.getColor(ctx, R.color.text_primary));
            t2.setText("为什么：" + f.reason);
            t2.setPadding(0, dp(ctx, 2), 0, 0);
            box.addView(t2);
        }
        if (f.fix != null && !f.fix.isEmpty()) {
            TextView t3 = new TextView(ctx);
            t3.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f);
            t3.setTextColor(ContextCompat.getColor(ctx, R.color.success));
            t3.setText("怎么改：" + f.fix);
            t3.setPadding(0, dp(ctx, 2), 0, 0);
            box.addView(t3);
        }
        if (flawClickListener != null) {
            TextView t4 = new TextView(ctx);
            t4.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11.5f);
            t4.setTextColor(ContextCompat.getColor(ctx, R.color.primary));
            t4.setText(ctx.getString(R.string.flaw_tap_hint, f.type));
            t4.setPadding(0, dp(ctx, 3), 0, 0);
            box.addView(t4);
            box.setClickable(true);
            box.setBackgroundResource(android.R.drawable.list_selector_background);
            box.setOnClickListener(v -> flawClickListener.onFlawClick(f));
        }
        return box;
    }

    private int dp(Context ctx, int v) {
        return Math.round(v * density);
    }

    @Override
    public int getItemCount() {
        return data.size();
    }

    static class VH extends RecyclerView.ViewHolder {
        final LinearLayout column;
        final TextView tag;
        final TextView content;
        final LinearLayout flawsBox;
        final LinearLayout flawItems;
        final TextView tip;

        VH(@NonNull View itemView) {
            super(itemView);
            column = itemView.findViewById(R.id.msg_column);
            tag = itemView.findViewById(R.id.tv_msg_tag);
            content = itemView.findViewById(R.id.tv_msg_content);
            flawsBox = itemView.findViewById(R.id.ll_flaws);
            flawItems = itemView.findViewById(R.id.ll_flaw_items);
            tip = itemView.findViewById(R.id.tv_msg_tip);
        }
    }
}