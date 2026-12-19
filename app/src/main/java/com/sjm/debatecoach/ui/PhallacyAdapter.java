package com.sjm.debatecoach.ui;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.sjm.debatecoach.R;
import com.sjm.debatecoach.model.Phallacy;

import java.util.ArrayList;
import java.util.List;

/** 谬误手册列表适配器。 */
public class PhallacyAdapter extends RecyclerView.Adapter<PhallacyAdapter.VH> {

    public interface Listener {
        void onPhallacyClick(Phallacy p);
    }

    private final List<Phallacy> data = new ArrayList<>();
    private final Listener listener;

    public PhallacyAdapter(Listener listener) {
        this.listener = listener;
    }

    public void setData(List<Phallacy> list) {
        data.clear();
        if (list != null) {
            data.addAll(list);
        }
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_phallacy, parent, false);
        return new VH(v);
    }

    @Override
    public void onBindViewHolder(@NonNull VH h, int position) {
        Phallacy p = data.get(position);
        h.name.setText(p.name);
        h.en.setText(p.en);
        h.def.setText(p.definition);
        h.itemView.setOnClickListener(v -> listener.onPhallacyClick(p));
    }

    @Override
    public int getItemCount() {
        return data.size();
    }

    static class VH extends RecyclerView.ViewHolder {
        final TextView name;
        final TextView en;
        final TextView def;

        VH(@NonNull View itemView) {
            super(itemView);
            name = itemView.findViewById(R.id.tv_phallacy_name);
            en = itemView.findViewById(R.id.tv_phallacy_en);
            def = itemView.findViewById(R.id.tv_phallacy_def);
        }
    }
}