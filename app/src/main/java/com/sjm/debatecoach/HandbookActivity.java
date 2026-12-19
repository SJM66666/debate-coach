package com.sjm.debatecoach;

import android.content.Context;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.appbar.MaterialToolbar;
import com.sjm.debatecoach.data.CoachDao;
import com.sjm.debatecoach.model.Phallacy;
import com.sjm.debatecoach.ui.PhallacyAdapter;

import java.util.List;

/** 谬误手册：16 种常见论证漏洞的离线词条，可搜索、查看定义 / 例子 / 反驳方法。 */
public class HandbookActivity extends AppCompatActivity {

    private CoachDao dao;
    private PhallacyAdapter adapter;
    private View emptyView;
    private TextView subView;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_handbook);
        dao = new CoachDao(this);

        MaterialToolbar toolbar = findViewById(R.id.toolbar);
        toolbar.setTitle(R.string.title_handbook);
        toolbar.setNavigationIcon(androidx.appcompat.R.drawable.abc_ic_ab_back_material);
        toolbar.setNavigationOnClickListener(v -> finish());

        subView = findViewById(R.id.tv_handbook_sub);
        emptyView = findViewById(R.id.empty_handbook);
        RecyclerView rv = findViewById(R.id.rv_handbook);
        rv.setLayoutManager(new LinearLayoutManager(this));
        adapter = new PhallacyAdapter(p -> showPhallacyDetail(this, p));
        rv.setAdapter(adapter);

        EditText search = findViewById(R.id.et_handbook_search);
        search.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
            }

            @Override
            public void afterTextChanged(Editable s) {
                reload(s.toString().trim());
            }
        });

        int total = dao.allPhallacies().size();
        subView.setText(getString(R.string.handbook_sub, total));
        reload("");
    }

    private void reload(String kw) {
        List<Phallacy> list = kw.isEmpty() ? dao.allPhallacies() : dao.searchPhallacies(kw);
        adapter.setData(list);
        emptyView.setVisibility(list.isEmpty() ? View.VISIBLE : View.GONE);
    }

    /** 按谬误名称打开手册词条：辩论场 / 回放 / 复盘报告里的漏洞点评共用。 */
    public static void openByName(Context context, CoachDao dao, String name) {
        Phallacy p = dao.phallacyByName(name);
        if (p != null) {
            showPhallacyDetail(context, p);
        } else {
            android.widget.Toast.makeText(context, context.getString(R.string.phallacy_not_found, name == null ? "" : name), android.widget.Toast.LENGTH_SHORT).show();
        }
    }

    /** 统一的谬误详情弹窗：对局复盘里的漏洞点评也复用它。 */
    public static AlertDialog showPhallacyDetail(Context context, Phallacy p) {
        String msg = "【" + context.getString(R.string.handbook_label_def) + "】\n" + p.definition
                + "\n\n【" + context.getString(R.string.handbook_label_example) + "】\n" + p.example
                + "\n\n【" + context.getString(R.string.handbook_label_counter) + "】\n" + p.counter;
        return new AlertDialog.Builder(context)
                .setTitle(p.name + (p.en == null || p.en.isEmpty() ? "" : " · " + p.en))
                .setMessage(msg)
                .setPositiveButton(R.string.handbook_close, null)
                .show();
    }
}