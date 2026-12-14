package com.quaap.primary;

import android.graphics.Typeface;
import android.os.Bundle;
import android.os.CountDownTimer;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.Menu;
import android.view.MenuItem;
import android.view.View;
import android.view.ViewGroup;
import android.view.inputmethod.EditorInfo;
import android.widget.Button;
import android.widget.EditText;
import android.widget.GridLayout;
import android.widget.ProgressBar;
import android.widget.RadioGroup;
import android.widget.TextView;

import androidx.appcompat.app.AlertDialog;
import androidx.core.content.ContextCompat;

import com.quaap.primary.base.CommonBaseActivity;
import com.quaap.primary.base.component.Keyboard;
import com.quaap.primary.base.component.ScratchpadHelper;
import com.quaap.primary.base.component.SoundEffects;
import com.quaap.primary.base.component.TactileMotion;
import com.quaap.primary.base.data.AppData;
import com.quaap.primary.base.data.DailyGoalManager;
import com.quaap.primary.base.data.MistakeBook;
import com.quaap.primary.math.MathProblemGenerator;

import java.util.Arrays;
import java.util.List;
import java.util.Random;

public class SprintActivity extends CommonBaseActivity {

    private String mUsername;
    private DailyGoalManager mDailyGoal;
    private MistakeBook mMistakeBook;
    private SoundEffects mSound;
    private ScratchpadHelper mScratchpad;

    private final Random mRnd = new Random();
    private CountDownTimer mTimer;
    private boolean mRunning = false;
    private boolean mUseKeyboard = false;
    private int mDurationSec = 60;
    private String mPresetKey = "add20";
    private List<MathProblemGenerator.OpType> mOps;
    private int mMaxNum = 20;

    private MathProblemGenerator.Question mCurrentQ;
    private long mQuestionStartMs = 0L;
    private int mRightCount = 0;
    private int mWrongCount = 0;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_sprint);

        mUsername = getIntent().getStringExtra(MainActivity.USERNAME);
        if (mUsername == null || mUsername.isEmpty()) {
            mUsername = AppData.getAppData(this).getLastSelectedUser(AppData.DEFAULT_USER_KEY);
        }
        mDailyGoal = new DailyGoalManager(this, mUsername);
        mMistakeBook = new MistakeBook(this, mUsername);
        mSound = ((Primary) getApplicationContext()).getSoundEffects();
        mScratchpad = new ScratchpadHelper(this);

        setupTactileTopBar(findViewById(R.id.sprint_root), getString(R.string.sprint_title), true);

        RadioGroup rgDur = findViewById(R.id.rg_sprint_duration);
        RadioGroup rgPreset = findViewById(R.id.rg_sprint_preset);
        rgDur.setOnCheckedChangeListener((g, id) -> refreshBestBanner());
        rgPreset.setOnCheckedChangeListener((g, id) -> refreshBestBanner());
        refreshBestBanner();

        View startBtn = findViewById(R.id.btn_sprint_start);
        TactileMotion.attachPressFeedback(startBtn);
        startBtn.setOnClickListener(v -> startSprint());

        EditText edit = findViewById(R.id.sprint_edit_answer);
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
    protected void onPause() {
        stopTimer();
        super.onPause();
    }

    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        super.onCreateOptionsMenu(menu);
        MenuItem scratch = menu.findItem(R.id.menu_scratchpad);
        if (scratch != null) scratch.setVisible(mRunning);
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

    private void readConfig() {
        int durId = ((RadioGroup) findViewById(R.id.rg_sprint_duration)).getCheckedRadioButtonId();
        mDurationSec = (durId == R.id.rb_sprint_120) ? 120 : 60;

        int presetId = ((RadioGroup) findViewById(R.id.rg_sprint_preset)).getCheckedRadioButtonId();
        if (presetId == R.id.rb_preset_add100) {
            mPresetKey = "add100";
            mOps = Arrays.asList(MathProblemGenerator.OpType.ADD, MathProblemGenerator.OpType.SUB);
            mMaxNum = 100;
        } else if (presetId == R.id.rb_preset_mul12) {
            mPresetKey = "mul12";
            mOps = Arrays.asList(MathProblemGenerator.OpType.MUL, MathProblemGenerator.OpType.DIV);
            mMaxNum = 24;
        } else if (presetId == R.id.rb_preset_mixed) {
            mPresetKey = "mixed";
            mOps = Arrays.asList(
                    MathProblemGenerator.OpType.ADD,
                    MathProblemGenerator.OpType.SUB,
                    MathProblemGenerator.OpType.MUL,
                    MathProblemGenerator.OpType.DIV);
            mMaxNum = 30;
        } else {
            mPresetKey = "add20";
            mOps = Arrays.asList(MathProblemGenerator.OpType.ADD, MathProblemGenerator.OpType.SUB);
            mMaxNum = 20;
        }

        mUseKeyboard = ((RadioGroup) findViewById(R.id.rg_sprint_mode)).getCheckedRadioButtonId() == R.id.rb_sprint_keyboard;
    }

    private void refreshBestBanner() {
        readConfig();
        int best = mDailyGoal.getSprintBest(mPresetKey, mDurationSec);
        TextView bestTxt = findViewById(R.id.sprint_best_txt);
        if (best > 0) {
            float qpm = best * 60f / mDurationSec;
            bestTxt.setText(getString(R.string.sprint_best_record, best, qpm));
        } else {
            bestTxt.setText(R.string.sprint_no_record);
        }
    }

    private void startSprint() {
        readConfig();
        mRightCount = 0;
        mWrongCount = 0;
        mRunning = true;
        bindTopBarScratchpad(() -> {
            if (mScratchpad != null) mScratchpad.toggle();
        });

        findViewById(R.id.sprint_config_panel).setVisibility(View.GONE);
        findViewById(R.id.sprint_live_panel).setVisibility(View.VISIBLE);

        ProgressBar timeBar = findViewById(R.id.sprint_time_bar);
        timeBar.setMax(mDurationSec * 10);
        timeBar.setProgress(mDurationSec * 10);
        updateLiveScore();
        nextQuestion();

        stopTimer();
        mTimer = new CountDownTimer(mDurationSec * 1000L, 100L) {
            @Override
            public void onTick(long millisUntilFinished) {
                int secLeft = (int) Math.ceil(millisUntilFinished / 1000.0);
                TextView timerTxt = findViewById(R.id.sprint_timer_txt);
                timerTxt.setText(getString(R.string.sprint_time_left, secLeft));
                timeBar.setProgress((int) (millisUntilFinished / 100L));
            }

            @Override
            public void onFinish() {
                timeBar.setProgress(0);
                finishSprint();
            }
        }.start();
    }

    private void stopTimer() {
        if (mTimer != null) {
            mTimer.cancel();
            mTimer = null;
        }
    }

    private void nextQuestion() {
        if (!mRunning) return;
        MathProblemGenerator.OpType op = mOps.get(mRnd.nextInt(mOps.size()));
        mCurrentQ = MathProblemGenerator.generateOne(mRnd, op, mMaxNum, false);

        TextView qTxt = findViewById(R.id.sprint_question_txt);
        qTxt.setText(mCurrentQ.prompt);

        GridLayout choicesGrid = findViewById(R.id.sprint_choices_grid);
        EditText edit = findViewById(R.id.sprint_edit_answer);
        ViewGroup keypadArea = findViewById(R.id.sprint_keypad_area);
        edit.setText("");

        if (mUseKeyboard) {
            choicesGrid.setVisibility(View.GONE);
            edit.setVisibility(View.VISIBLE);
            Keyboard.showNumberpad(this, edit, keypadArea);
        } else {
            edit.setVisibility(View.GONE);
            Keyboard.hideKeys(keypadArea);
            choicesGrid.setVisibility(View.VISIBLE);
            populateChoices(choicesGrid, mCurrentQ.choices);
        }
        mQuestionStartMs = System.currentTimeMillis();
    }

    private void populateChoices(GridLayout grid, List<String> choices) {
        grid.removeAllViews();
        grid.setColumnCount(2);
        int margin = dp(6);
        int minH = dp(72);
        for (String c : choices) {
            Button btn = new Button(this);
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
            btn.setOnClickListener(v -> submitAnswer(c));
            grid.addView(btn);
        }
    }

    private void submitAnswer(String raw) {
        if (!mRunning || mCurrentQ == null || raw == null || raw.trim().isEmpty()) {
            return;
        }
        String ans = raw.trim();
        boolean isRight = mCurrentQ.answer.equals(ans);
        long elapsed = System.currentTimeMillis() - mQuestionStartMs;
        mDailyGoal.recordAnswer("SPRINT", isRight, elapsed);

        TextView fb = findViewById(R.id.sprint_feedback_txt);
        if (isRight) {
            mRightCount++;
            if (mSound != null) mSound.playHit1();
            fb.setText(R.string.correct);
            fb.setTextColor(ContextCompat.getColor(this, R.color.status_correct));
            fb.setBackgroundResource(R.drawable.bg_status_pill_correct);
        } else {
            mWrongCount++;
            if (mSound != null) mSound.playBad();
            mMistakeBook.recordMistake("SPRINT", mCurrentQ.prompt, mCurrentQ.answer, ans, MistakeBook.INPUT_NUMBER);
            fb.setText(getString(R.string.try_again) + " (" + mCurrentQ.answer + ")");
            fb.setTextColor(ContextCompat.getColor(this, R.color.status_wrong));
            fb.setBackgroundResource(R.drawable.bg_status_pill_wrong);
        }
        updateLiveScore();
        nextQuestion();
    }

    private void updateLiveScore() {
        TextView scoreTxt = findViewById(R.id.sprint_score_txt);
        scoreTxt.setText(getString(R.string.sprint_score_live, mRightCount, mWrongCount));
    }

    private void finishSprint() {
        mRunning = false;
        stopTimer();
        bindTopBarScratchpad(null);
        if (mSound != null) mSound.playBaba();
        if (mScratchpad != null) mScratchpad.hide();

        boolean isNewBest = mDailyGoal.updateSprintBestIfHigher(mPresetKey, mDurationSec, mRightCount);
        int total = mRightCount + mWrongCount;
        int pct = total > 0 ? Math.round(100f * mRightCount / total) : 0;
        float qpm = mRightCount * 60f / mDurationSec;

        String title = isNewBest ? getString(R.string.sprint_new_record) : getString(R.string.sprint_done_title);
        String msg = getString(R.string.sprint_done_msg, mRightCount, pct + "%", qpm);

        if (isFinishing() || isDestroyed()) return;
        showTactileDialog(new AlertDialog.Builder(this)
                .setTitle(title)
                .setMessage(msg)
                .setCancelable(false)
                .setPositiveButton(R.string.custom_again, (d, w) -> {
                    findViewById(R.id.sprint_live_panel).setVisibility(View.GONE);
                    findViewById(R.id.sprint_config_panel).setVisibility(View.VISIBLE);
                    refreshBestBanner();
                })
                .setNegativeButton(R.string.back_to_home, (d, w) -> finish()));
    }

    private int dp(int v) {
        return Math.round(TypedValue.applyDimension(
                TypedValue.COMPLEX_UNIT_DIP, v, getResources().getDisplayMetrics()));
    }
}
