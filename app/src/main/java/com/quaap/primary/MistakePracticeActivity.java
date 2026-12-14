package com.quaap.primary;

import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.InputType;
import android.view.KeyEvent;
import android.view.Menu;
import android.view.MenuItem;
import android.view.View;
import android.view.ViewGroup;
import android.view.inputmethod.EditorInfo;
import android.widget.EditText;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.core.content.ContextCompat;

import com.google.android.material.appbar.MaterialToolbar;
import com.quaap.primary.base.CommonBaseActivity;
import com.quaap.primary.base.component.Keyboard;
import com.quaap.primary.base.component.ScratchpadHelper;
import com.quaap.primary.base.component.SoundEffects;
import com.quaap.primary.base.data.AppData;
import com.quaap.primary.base.data.DailyGoalManager;
import com.quaap.primary.base.data.MistakeBook;
import com.quaap.primary.base.data.Subjects;
import com.quaap.primary.timemoney.TimeActivity;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;

public class MistakePracticeActivity extends CommonBaseActivity {

    private final Handler mHandler = new Handler(Looper.getMainLooper());
    private MistakeBook mMistakeBook;
    private DailyGoalManager mDailyGoal;
    private SoundEffects mSound;
    private ScratchpadHelper mScratchpad;
    private Subjects mSubjects;

    private List<MistakeBook.MistakeItem> mQueue = new ArrayList<>();
    private int mIndex = 0;
    private int mCorrectCount = 0;
    private int mMasteredCount = 0;
    private long mQuestionStartMs = 0L;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_mistake_practice);

        String username = getIntent().getStringExtra(MainActivity.USERNAME);
        if (username == null || username.isEmpty()) {
            username = AppData.getAppData(this).getLastSelectedUser(AppData.DEFAULT_USER_KEY);
        }

        mMistakeBook = new MistakeBook(this, username);
        mDailyGoal = new DailyGoalManager(this, username);
        mSound = ((Primary) getApplicationContext()).getSoundEffects();
        mSubjects = Subjects.getInstance(this);
        mScratchpad = new ScratchpadHelper(this);

        MaterialToolbar toolbar = findViewById(R.id.toolbar);
        toolbar.setSubtitle(AppData.getDisplayName(this, username));
        setupToolbarAndInsets(findViewById(R.id.mistake_practice_root), toolbar, true);

        mQueue = new ArrayList<>(mMistakeBook.listMistakes());
        if (mQueue.isEmpty()) {
            finish();
            return;
        }
        Collections.shuffle(mQueue);

        findViewById(R.id.mp_btn_lt).setOnClickListener(v -> submitAnswer("<"));
        findViewById(R.id.mp_btn_eq).setOnClickListener(v -> submitAnswer("="));
        findViewById(R.id.mp_btn_gt).setOnClickListener(v -> submitAnswer(">"));

        EditText edit = findViewById(R.id.mp_answer_edit);
        edit.setOnEditorActionListener((v, actionId, event) -> {
            if ((event != null && event.getAction() == KeyEvent.ACTION_DOWN && event.getKeyCode() == KeyEvent.KEYCODE_ENTER)
                    || actionId == EditorInfo.IME_ACTION_DONE) {
                submitAnswer(edit.getText().toString());
                return true;
            }
            return false;
        });

        findViewById(R.id.mp_submit_btn).setOnClickListener(v -> submitAnswer(edit.getText().toString()));

        showCurrentQuestion();
    }

    @Override
    protected void onDestroy() {
        mHandler.removeCallbacksAndMessages(null);
        super.onDestroy();
    }

    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        super.onCreateOptionsMenu(menu);
        MenuItem scratch = menu.findItem(R.id.menu_scratchpad);
        if (scratch != null) scratch.setVisible(true);
        return true;
    }

    @Override
    public boolean onOptionsItemSelected(MenuItem item) {
        if (item.getItemId() == R.id.menu_scratchpad) {
            if (mScratchpad != null) mScratchpad.toggle();
            return true;
        }
        return super.onOptionsItemSelected(item);
    }

    private void showCurrentQuestion() {
        if (mIndex >= mQueue.size()) {
            showCompletionDialog();
            return;
        }
        if (mScratchpad != null) {
            mScratchpad.clear();
            mScratchpad.hide();
        }

        MistakeBook.MistakeItem item = mQueue.get(mIndex);
        TextView progTxt = findViewById(R.id.mp_progress_text);
        ProgressBar pb = findViewById(R.id.mp_progress_bar);
        progTxt.setText(getString(R.string.custom_progress, mIndex + 1, mQueue.size()));
        pb.setMax(mQueue.size());
        pb.setProgress(mIndex);

        Subjects.Desc desc = mSubjects.get(item.subjectCode);
        TextView tag = findViewById(R.id.mp_subject_tag);
        tag.setText(desc != null ? (item.subjectCode + " · " + desc.getName(this)) : item.subjectCode);

        TextView probTxt = findViewById(R.id.mp_problem_text);
        probTxt.setText(item.problem);

        TextView status = findViewById(R.id.mp_status);
        status.setText("");
        status.setBackground(null);

        View compareRow = findViewById(R.id.mp_compare_row);
        View inputBox = findViewById(R.id.mp_input_container);
        ViewGroup keypadArea = findViewById(R.id.mp_keypad_area);
        EditText edit = findViewById(R.id.mp_answer_edit);
        edit.setText("");

        if (MistakeBook.INPUT_COMPARE.equals(item.inputType)) {
            compareRow.setVisibility(View.VISIBLE);
            inputBox.setVisibility(View.GONE);
            Keyboard.hideKeys(keypadArea);
        } else {
            compareRow.setVisibility(View.GONE);
            inputBox.setVisibility(View.VISIBLE);
            if (MistakeBook.INPUT_NUMBER.equals(item.inputType)) {
                edit.setInputType(InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_SIGNED);
                Keyboard.showNumberpad(this, edit, keypadArea);
            } else {
                edit.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);
                Keyboard.hideKeys(keypadArea);
            }
        }
        mQuestionStartMs = System.currentTimeMillis();
    }

    private void submitAnswer(String raw) {
        if (mIndex >= mQueue.size() || raw == null || raw.trim().isEmpty()) {
            return;
        }
        MistakeBook.MistakeItem item = mQueue.get(mIndex);
        String userAns = raw.trim();
        boolean isRight = isAnswerMatch(item.answer, userAns);
        long elapsed = System.currentTimeMillis() - mQuestionStartMs;

        mDailyGoal.recordAnswer(item.subjectCode, isRight, elapsed);
        boolean mastered = mMistakeBook.recordReviewResult(item.id, isRight, userAns);

        TextView status = findViewById(R.id.mp_status);
        if (isRight) {
            mCorrectCount++;
            if (mSound != null) mSound.playGood();
            status.setTextColor(ContextCompat.getColor(this, R.color.status_correct));
            status.setBackgroundResource(R.drawable.bg_status_pill_correct);
            if (mastered) {
                mMasteredCount++;
                status.setText(R.string.mistake_mastered_toast);
            } else {
                status.setText(R.string.correct);
            }
            mIndex++;
            mHandler.postDelayed(() -> {
                if (!isFinishing() && !isDestroyed()) {
                    showCurrentQuestion();
                }
            }, 700);
        } else {
            if (mSound != null) mSound.playBad();
            status.setTextColor(ContextCompat.getColor(this, R.color.status_wrong));
            status.setBackgroundResource(R.drawable.bg_status_pill_wrong);
            status.setText(getString(R.string.try_again) + " (" + item.answer + ")");
            Toast.makeText(this, getString(R.string.try_again), Toast.LENGTH_SHORT).show();
        }
    }

    private boolean isAnswerMatch(String expected, String actual) {
        if (expected == null || actual == null) return false;
        String e = expected.trim();
        String a = actual.trim();
        if (e.equalsIgnoreCase(a)) return true;
        if (e.contains(":")) {
            return TimeActivity.normalizeTypedTime(e).equals(TimeActivity.normalizeTypedTime(a));
        }
        // Support flexible remainder separators (e.g. "3...2", "3……2", "3余2", "3 r 2", "3 2")
        String normE = e.replaceAll("[…\\.rR余\\s]+", "...");
        String normA = a.replaceAll("[…\\.rR余\\s]+", "...");
        return normE.toLowerCase(Locale.US).equals(normA.toLowerCase(Locale.US));
    }

    private void showCompletionDialog() {
        ProgressBar pb = findViewById(R.id.mp_progress_bar);
        pb.setProgress(pb.getMax());
        if (mSound != null) mSound.playBaba();
        new AlertDialog.Builder(this)
                .setTitle(R.string.mistake_review_done_title)
                .setMessage(getString(R.string.mistake_review_done_msg, mCorrectCount, mQueue.size(), mMasteredCount))
                .setCancelable(false)
                .setPositiveButton(R.string.back_to_home, (d, w) -> finish())
                .show();
    }
}
