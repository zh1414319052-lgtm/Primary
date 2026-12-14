package com.quaap.primary;

import android.graphics.Typeface;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.Menu;
import android.view.MenuItem;
import android.view.View;
import android.view.ViewGroup;
import android.view.inputmethod.EditorInfo;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.GridLayout;
import android.widget.ProgressBar;
import android.widget.RadioGroup;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.core.content.ContextCompat;

import com.quaap.primary.base.CommonBaseActivity;
import com.quaap.primary.base.component.Keyboard;
import com.quaap.primary.base.component.ScratchpadHelper;
import com.quaap.primary.base.component.SoundEffects;
import com.quaap.primary.base.component.TactileMotion;
import com.quaap.primary.base.component.WorksheetPdfGenerator;
import com.quaap.primary.base.data.AppData;
import com.quaap.primary.base.data.DailyGoalManager;
import com.quaap.primary.base.data.MistakeBook;
import com.quaap.primary.math.MathProblemGenerator;

import java.io.OutputStream;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class CustomPracticeActivity extends CommonBaseActivity {

    private final Handler mHandler = new Handler(Looper.getMainLooper());
    private String mUsername;
    private MistakeBook mMistakeBook;
    private DailyGoalManager mDailyGoal;
    private SoundEffects mSound;
    private ScratchpadHelper mScratchpad;

    private List<MathProblemGenerator.Question> mQuestions = new ArrayList<>();
    private boolean mUseKeyboard = false;
    private int mIndex = 0;
    private int mCorrect = 0;
    private int mAttempts = 0;
    private long mDrillStartMs = 0L;
    private long mQuestionStartMs = 0L;
    private boolean mInDrill = false;

    private final ActivityResultLauncher<String> mPdfLauncher =
            registerForActivityResult(new ActivityResultContracts.CreateDocument("application/pdf"), this::writePdfToUri);

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_custom_practice);

        mUsername = getIntent().getStringExtra(MainActivity.USERNAME);
        if (mUsername == null || mUsername.isEmpty()) {
            mUsername = AppData.getAppData(this).getLastSelectedUser(AppData.DEFAULT_USER_KEY);
        }
        mMistakeBook = new MistakeBook(this, mUsername);
        mDailyGoal = new DailyGoalManager(this, mUsername);
        mSound = ((Primary) getApplicationContext()).getSoundEffects();
        mScratchpad = new ScratchpadHelper(this);

        setupTactileTopBar(findViewById(R.id.custom_root), getString(R.string.custom_title), true);

        View startBtn = findViewById(R.id.btn_custom_start);
        View pdfBtn = findViewById(R.id.btn_custom_export_pdf);
        TactileMotion.attachPressFeedback(startBtn);
        TactileMotion.attachPressFeedback(pdfBtn);
        startBtn.setOnClickListener(v -> startCustomDrill());
        pdfBtn.setOnClickListener(v -> triggerPdfExportFromConfig());

        EditText edit = findViewById(R.id.custom_edit_answer);
        edit.setOnEditorActionListener((v, actionId, event) -> {
            if ((event != null && event.getAction() == KeyEvent.ACTION_DOWN && event.getKeyCode() == KeyEvent.KEYCODE_ENTER)
                    || actionId == EditorInfo.IME_ACTION_DONE) {
                submitAnswer(edit.getText().toString());
                return true;
            }
            return false;
        });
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
        if (scratch != null) scratch.setVisible(mInDrill);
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

    private List<MathProblemGenerator.OpType> readSelectedOps() {
        List<MathProblemGenerator.OpType> ops = new ArrayList<>();
        if (((CheckBox) findViewById(R.id.cb_op_add)).isChecked()) ops.add(MathProblemGenerator.OpType.ADD);
        if (((CheckBox) findViewById(R.id.cb_op_sub)).isChecked()) ops.add(MathProblemGenerator.OpType.SUB);
        if (((CheckBox) findViewById(R.id.cb_op_mul)).isChecked()) ops.add(MathProblemGenerator.OpType.MUL);
        if (((CheckBox) findViewById(R.id.cb_op_div)).isChecked()) ops.add(MathProblemGenerator.OpType.DIV);
        if (((CheckBox) findViewById(R.id.cb_op_blank)).isChecked()) ops.add(MathProblemGenerator.OpType.BLANK);
        if (((CheckBox) findViewById(R.id.cb_op_compare)).isChecked()) ops.add(MathProblemGenerator.OpType.COMPARE);
        return ops;
    }

    private int readMaxRange() {
        int id = ((RadioGroup) findViewById(R.id.rg_range)).getCheckedRadioButtonId();
        if (id == R.id.rb_range_10) return 10;
        if (id == R.id.rb_range_50) return 50;
        if (id == R.id.rb_range_100) return 100;
        return 20;
    }

    private int readCount() {
        int id = ((RadioGroup) findViewById(R.id.rg_count)).getCheckedRadioButtonId();
        if (id == R.id.rb_count_10) return 10;
        if (id == R.id.rb_count_30) return 30;
        if (id == R.id.rb_count_50) return 50;
        return 20;
    }

    private void startCustomDrill() {
        List<MathProblemGenerator.OpType> ops = readSelectedOps();
        if (ops.isEmpty()) {
            Toast.makeText(this, R.string.custom_select_one_op, Toast.LENGTH_SHORT).show();
            return;
        }
        boolean allowNeg = ((CheckBox) findViewById(R.id.cb_negatives)).isChecked();
        int range = readMaxRange();
        int count = readCount();
        mUseKeyboard = ((RadioGroup) findViewById(R.id.rg_input_mode)).getCheckedRadioButtonId() == R.id.rb_mode_keyboard;

        mQuestions = MathProblemGenerator.generateBatch(ops, range, allowNeg, count);
        mIndex = 0;
        mCorrect = 0;
        mAttempts = 0;
        mDrillStartMs = System.currentTimeMillis();
        mInDrill = true;
        bindTopBarScratchpad(() -> {
            if (mScratchpad != null) mScratchpad.toggle();
        });

        findViewById(R.id.custom_config_panel).setVisibility(View.GONE);
        findViewById(R.id.custom_drill_panel).setVisibility(View.VISIBLE);
        showCurrentQuestion();
    }

    private void showCurrentQuestion() {
        if (mIndex >= mQuestions.size()) {
            showFinishedDialog();
            return;
        }
        if (mScratchpad != null) {
            mScratchpad.clear();
            mScratchpad.hide();
        }

        MathProblemGenerator.Question q = mQuestions.get(mIndex);
        TextView prog = findViewById(R.id.custom_progress_txt);
        ProgressBar pb = findViewById(R.id.custom_progress_bar);
        prog.setText(getString(R.string.custom_progress, mIndex + 1, mQuestions.size()));
        pb.setMax(mQuestions.size());
        pb.setProgress(mIndex);

        TextView qTxt = findViewById(R.id.custom_question_txt);
        qTxt.setText(q.prompt);

        TextView status = findViewById(R.id.custom_status_txt);
        status.setText("");
        status.setBackground(null);

        GridLayout choicesGrid = findViewById(R.id.custom_choices_grid);
        View inputArea = findViewById(R.id.custom_input_area);
        ViewGroup keypadArea = findViewById(R.id.custom_keypad_area);
        EditText edit = findViewById(R.id.custom_edit_answer);
        edit.setText("");

        if (mUseKeyboard && !q.isCompare) {
            choicesGrid.setVisibility(View.GONE);
            inputArea.setVisibility(View.VISIBLE);
            Keyboard.showNumberpad(this, edit, keypadArea);
        } else {
            inputArea.setVisibility(View.GONE);
            Keyboard.hideKeys(keypadArea);
            choicesGrid.setVisibility(View.VISIBLE);
            populateChoices(choicesGrid, q.choices, q.isCompare ? 3 : 2);
        }
        mQuestionStartMs = System.currentTimeMillis();
    }

    private void populateChoices(GridLayout grid, List<String> choices, int cols) {
        grid.removeAllViews();
        grid.setColumnCount(cols);
        int margin = dp(6);
        int minH = dp(72);
        for (String c : choices) {
            final Button btn = new Button(this);
            btn.setText(c);
            btn.setAllCaps(false);
            btn.setTypeface(Typeface.SANS_SERIF, Typeface.BOLD);
            btn.setTextSize(TypedValue.COMPLEX_UNIT_SP, 23);
            btn.setTextColor(ContextCompat.getColor(this, R.color.text_primary));
            btn.setBackgroundResource(R.drawable.bg_choice_button);
            btn.setStateListAnimator(null);
            btn.setMinHeight(minH);
            btn.setPadding(dp(10), dp(10), dp(10), dp(15));
            btn.setGravity(Gravity.CENTER);
            TactileMotion.attachPressFeedback(btn);

            GridLayout.LayoutParams glp = new GridLayout.LayoutParams(
                    GridLayout.spec(GridLayout.UNDEFINED),
                    GridLayout.spec(GridLayout.UNDEFINED, 1f));
            glp.width = 0;
            glp.height = ViewGroup.LayoutParams.WRAP_CONTENT;
            glp.setMargins(margin, margin, margin, margin);
            btn.setLayoutParams(glp);
            btn.setOnClickListener(v -> {
                boolean right = mIndex < mQuestions.size() && mQuestions.get(mIndex).answer.equals(c.trim());
                if (right) {
                    btn.setBackgroundResource(R.drawable.bg_choice_correct);
                    btn.setTextColor(ContextCompat.getColor(this, R.color.text_on_primary));
                    TactileMotion.popSuccess(btn);
                } else {
                    btn.setBackgroundResource(R.drawable.bg_choice_wrong);
                    btn.setTextColor(ContextCompat.getColor(this, R.color.text_on_primary));
                    TactileMotion.shakeWrong(btn);
                    mHandler.postDelayed(() -> {
                        if (!isFinishing() && !isDestroyed()) {
                            btn.setBackgroundResource(R.drawable.bg_choice_button);
                            btn.setTextColor(ContextCompat.getColor(this, R.color.text_primary));
                        }
                    }, 450);
                }
                submitAnswer(c);
            });
            grid.addView(btn);
        }
    }

    private void submitAnswer(String raw) {
        if (mIndex >= mQuestions.size() || raw == null || raw.trim().isEmpty()) {
            return;
        }
        MathProblemGenerator.Question q = mQuestions.get(mIndex);
        String ans = raw.trim();
        boolean isRight = q.answer.equals(ans);
        long elapsed = System.currentTimeMillis() - mQuestionStartMs;
        mAttempts++;
        mDailyGoal.recordAnswer("CUSTOM", isRight, elapsed);

        TextView status = findViewById(R.id.custom_status_txt);
        if (isRight) {
            mCorrect++;
            if (mSound != null) mSound.playGood();
            status.setText(R.string.correct);
            status.setTextColor(ContextCompat.getColor(this, R.color.status_correct));
            status.setBackgroundResource(R.drawable.bg_status_pill_correct);
            mIndex++;
            mHandler.postDelayed(() -> {
                if (!isFinishing() && !isDestroyed()) showCurrentQuestion();
            }, 450);
        } else {
            if (mSound != null) mSound.playBad();
            mMistakeBook.recordMistake("CUSTOM", q.prompt, q.answer, ans,
                    q.isCompare ? MistakeBook.INPUT_COMPARE : MistakeBook.INPUT_NUMBER);
            status.setText(R.string.try_again);
            status.setTextColor(ContextCompat.getColor(this, R.color.status_wrong));
            status.setBackgroundResource(R.drawable.bg_status_pill_wrong);
        }
    }

    private void showFinishedDialog() {
        ProgressBar pb = findViewById(R.id.custom_progress_bar);
        pb.setProgress(pb.getMax());
        if (mSound != null) mSound.playBaba();

        long secs = Math.max(1, (System.currentTimeMillis() - mDrillStartMs) / 1000L);
        int pct = mAttempts > 0 ? Math.round(100f * mCorrect / mAttempts) : 100;
        String msg = getString(R.string.custom_done_msg, mCorrect, mQuestions.size(), pct + "%", secs);

        showTactileDialog(new AlertDialog.Builder(this)
                .setTitle(R.string.custom_done_title)
                .setMessage(msg)
                .setCancelable(false)
                .setPositiveButton(R.string.custom_again, (d, w) -> {
                    mInDrill = false;
                    bindTopBarScratchpad(null);
                    findViewById(R.id.custom_drill_panel).setVisibility(View.GONE);
                    findViewById(R.id.custom_config_panel).setVisibility(View.VISIBLE);
                })
                .setNeutralButton(R.string.custom_export_pdf, (d, w) -> launchPdfSave())
                .setNegativeButton(R.string.back_to_home, (d, w) -> finish()));
    }

    private void triggerPdfExportFromConfig() {
        List<MathProblemGenerator.OpType> ops = readSelectedOps();
        if (ops.isEmpty()) {
            Toast.makeText(this, R.string.custom_select_one_op, Toast.LENGTH_SHORT).show();
            return;
        }
        mQuestions = MathProblemGenerator.generateBatch(
                ops,
                readMaxRange(),
                ((CheckBox) findViewById(R.id.cb_negatives)).isChecked(),
                readCount());
        launchPdfSave();
    }

    private void launchPdfSave() {
        String stamp = new SimpleDateFormat("yyyyMMdd_HHmm", Locale.US).format(new Date());
        mPdfLauncher.launch("Primary_Worksheet_" + stamp + ".pdf");
    }

    private void writePdfToUri(@Nullable Uri uri) {
        if (uri == null || mQuestions.isEmpty()) return;
        try (OutputStream out = getContentResolver().openOutputStream(uri)) {
            if (out == null) {
                Toast.makeText(this, R.string.pdf_saved_fail, Toast.LENGTH_LONG).show();
                return;
            }
            WorksheetPdfGenerator.writeWorksheetPdf(
                    this,
                    AppData.getDisplayName(this, mUsername),
                    mQuestions,
                    true,
                    out);
            Toast.makeText(this, getString(R.string.pdf_saved_ok, mQuestions.size()), Toast.LENGTH_LONG).show();
        } catch (Exception e) {
            Toast.makeText(this, R.string.pdf_saved_fail, Toast.LENGTH_LONG).show();
        }
    }

    private int dp(int v) {
        return Math.round(TypedValue.applyDimension(
                TypedValue.COMPLEX_UNIT_DIP, v, getResources().getDisplayMetrics()));
    }
}
