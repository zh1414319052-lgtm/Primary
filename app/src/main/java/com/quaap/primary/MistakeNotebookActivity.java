package com.quaap.primary;

import android.content.Intent;
import android.graphics.Typeface;
import android.os.Bundle;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.ImageButton;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.appcompat.app.AlertDialog;
import androidx.core.content.ContextCompat;

import com.quaap.primary.base.CommonBaseActivity;
import com.quaap.primary.base.component.TactileMotion;
import com.quaap.primary.base.data.AppData;
import com.quaap.primary.base.data.MistakeBook;
import com.quaap.primary.base.data.Subjects;

import java.util.List;

public class MistakeNotebookActivity extends CommonBaseActivity {

    private String mUsername;
    private MistakeBook mMistakeBook;
    private Subjects mSubjects;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_mistake_notebook);

        mUsername = getIntent().getStringExtra(MainActivity.USERNAME);
        if (mUsername == null || mUsername.isEmpty()) {
            mUsername = AppData.getAppData(this).getLastSelectedUser(AppData.DEFAULT_USER_KEY);
        }
        mMistakeBook = new MistakeBook(this, mUsername);
        mSubjects = Subjects.getInstance(this);

        setupTactileTopBar(findViewById(R.id.mistake_root), getString(R.string.mistake_book_title), true);
        TextView rightPill = findViewById(R.id.topbar_right_pill);
        if (rightPill != null) {
            rightPill.setVisibility(View.VISIBLE);
            rightPill.setText(AppData.getDisplayName(this, mUsername));
        }

        View practiceBtn = findViewById(R.id.btn_practice_mistakes);
        TactileMotion.attachPressFeedback(practiceBtn);
        practiceBtn.setOnClickListener(v -> {
            if (mMistakeBook.getCount() > 0) {
                Intent intent = new Intent(this, MistakePracticeActivity.class);
                intent.putExtra(MainActivity.USERNAME, mUsername);
                startActivity(intent);
            }
        });

        View clearBtn = findViewById(R.id.btn_clear_mistakes);
        TactileMotion.attachPressFeedback(clearBtn);
        clearBtn.setOnClickListener(v -> {
            if (mMistakeBook.getCount() == 0) return;
            showTactileDialog(new AlertDialog.Builder(this)
                    .setTitle(R.string.mistake_clear_all)
                    .setMessage(R.string.mistake_clear_confirm)
                    .setPositiveButton(R.string.clear, (d, w) -> {
                        mMistakeBook.clearAll();
                        refreshList();
                    })
                    .setNegativeButton(R.string.cancel, null));
        });
    }

    @Override
    protected void onResume() {
        super.onResume();
        refreshList();
    }

    private void refreshList() {
        List<MistakeBook.MistakeItem> items = mMistakeBook.listMistakes();
        TextView summary = findViewById(R.id.mistake_summary_text);
        Button practiceBtn = findViewById(R.id.btn_practice_mistakes);
        View actionsRow = findViewById(R.id.mistake_actions_row);
        LinearLayout container = findViewById(R.id.mistake_list_container);
        container.removeAllViews();

        if (items.isEmpty()) {
            summary.setText(R.string.mistake_empty);
            actionsRow.setVisibility(View.GONE);
            return;
        }

        summary.setText(getString(R.string.mistake_summary, items.size()));
        practiceBtn.setText(getString(R.string.mistake_practice_btn, items.size()));
        actionsRow.setVisibility(View.VISIBLE);

        for (MistakeBook.MistakeItem item : items) {
            container.addView(buildMistakeCard(item));
        }
    }

    private View buildMistakeCard(final MistakeBook.MistakeItem item) {
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.HORIZONTAL);
        card.setGravity(Gravity.CENTER_VERTICAL);
        card.setBackgroundResource(R.drawable.bg_card);
        int pad = dp(14);
        card.setPadding(pad, pad, dp(8), pad);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.bottomMargin = dp(10);
        card.setLayoutParams(lp);

        LinearLayout info = new LinearLayout(this);
        info.setOrientation(LinearLayout.VERTICAL);
        info.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        Subjects.Desc desc = mSubjects.get(item.subjectCode);
        String subLabel = desc != null ? (item.subjectCode + " · " + desc.getName(this)) : item.subjectCode;

        TextView tag = new TextView(this);
        tag.setText(subLabel);
        tag.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11);
        tag.setTextColor(ContextCompat.getColor(this, R.color.colorPrimary));
        tag.setTypeface(null, Typeface.BOLD);
        info.addView(tag);

        TextView prob = new TextView(this);
        prob.setText(item.problem);
        prob.setTextSize(TypedValue.COMPLEX_UNIT_SP, 18);
        prob.setTypeface(Typeface.MONOSPACE, Typeface.BOLD);
        prob.setTextColor(ContextCompat.getColor(this, R.color.text_primary));
        prob.setPadding(0, dp(4), 0, dp(4));
        info.addView(prob);

        TextView meta = new TextView(this);
        meta.setText(getString(R.string.mistake_item_meta, item.answer, item.lastWrongAnswer, item.wrongCount, item.reviewStreak));
        meta.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
        meta.setTextColor(ContextCompat.getColor(this, R.color.text_secondary));
        info.addView(meta);

        card.addView(info);

        ImageButton del = new ImageButton(this);
        del.setImageResource(R.drawable.ic_delete);
        del.setBackground(null);
        del.setContentDescription(getString(R.string.delete));
        del.setLayoutParams(new LinearLayout.LayoutParams(dp(44), dp(44)));
        del.setOnClickListener(v -> {
            mMistakeBook.removeMistake(item.id);
            refreshList();
        });
        card.addView(del);

        return card;
    }

    private int dp(int v) {
        return Math.round(TypedValue.applyDimension(
                TypedValue.COMPLEX_UNIT_DIP, v, getResources().getDisplayMetrics()));
    }
}
