package com.sjm.debatecoach.ui;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.sjm.debatecoach.R;
import com.sjm.debatecoach.model.Topic;

import java.util.ArrayList;
import java.util.List;

/** 辩题列表适配器：点击进入 / 长按删除自定义辩题。 */
public class TopicAdapter extends RecyclerView.Adapter<TopicAdapter.VH> {

    public interface Listener {
        void onTopicClick(Topic topic);

        void onTopicLongClick(Topic topic);
    }

    private final List<Topic> data = new ArrayList<>();
    private final Listener listener;

    public TopicAdapter(Listener listener) {
        this.listener = listener;
    }

    public void setData(List<Topic> list) {
        data.clear();
        if (list != null) {
            data.addAll(list);
        }
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_topic, parent, false);
        return new VH(v);
    }

    @Override
    public void onBindViewHolder(@NonNull VH h, int position) {
        Topic t = data.get(position);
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