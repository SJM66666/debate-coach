package com.sjm.debatecoach.ui;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.sjm.debatecoach.R;
import com.sjm.debatecoach.model.Topic;
import com.sjm.debatecoach.util.Motion;

import java.util.ArrayList;
import java.util.List;

/** 辩题列表适配器：点击进入 / 长按删除自定义辩题；换分类或搜索时列表错峰入场，卡片可点按回弹。 */
public class TopicAdapter extends RecyclerView.Adapter<TopicAdapter.VH> {

    public interface Listener {
        void onTopicClick(Topic topic);

        void onTopicLongClick(Topic topic);
    }

    private final List<Topic> data = new ArrayList<>();
    private final Listener listener;
    /** 还剩多少个位置需要播放入场动画（只在数据刷新后的第一轮绑定里生效，滑动复用不再重复播）。 */
    private int pendingAnimate = 0;

    public TopicAdapter(Listener listener) {
        this.listener = listener;
    }

    public void setData(List<Topic> list) {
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
        View v = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_topic, parent, false);
        VH vh = new VH(v);
        if (v instanceof ViewGroup && ((ViewGroup) v).getChildCount() > 0) {
            Motion.press(((ViewGroup) v).getChildAt(0));
        }
        return vh;
    }

    @Override
    public void onBindViewHolder(@NonNull VH h, int position) {
        Topic t = data.get(position);
        if (pendingAnimate > 0) {
            pendingAnimate--;
            Motion.fadeUp(h.itemView, Math.min(position, 9) * 45L, 16f);
        }
        h.title.setText(t.title);
        h.cat.setText(t.category);
        if (t.hint == null || t.hint.trim().isEmpty()) {
            h.hint.setVisibility(View.GONE);
        } else {
            h.hint.setVisibility(View.VISIBLE);
            h.hint.setText(t.hint);
        }
        h.mine.setVisibility(t.builtin ? View.GONE : View.VISIBLE);
        h.itemView.setOnClickListener(v -> listener.onTopicClick(t));
        h.itemView.setOnLongClickListener(v -> {
            listener.onTopicLongClick(t);
            return true;
        });
    }

    @Override
    public int getItemCount() {
        return data.size();
    }

    static class VH extends RecyclerView.ViewHolder {
        final TextView title;
        final TextView cat;
        final TextView hint;
        final TextView mine;

        VH(@NonNull View itemView) {
            super(itemView);
            title = itemView.findViewById(R.id.tv_topic_title);
            cat = itemView.findViewById(R.id.tv_topic_cat);
            hint = itemView.findViewById(R.id.tv_topic_hint);
            mine = itemView.findViewById(R.id.tv_topic_mine);
        }
    }
}