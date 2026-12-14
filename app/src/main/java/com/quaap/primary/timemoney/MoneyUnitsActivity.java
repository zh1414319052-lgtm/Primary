package com.quaap.primary.timemoney;

import android.view.Gravity;
import android.widget.TextView;
import android.widget.Toast;

import com.quaap.primary.R;
import com.quaap.primary.base.AppLocaleHelper;
import com.quaap.primary.base.StdGameActivity;
import com.quaap.primary.base.SubjectBaseActivity;
import com.quaap.primary.base.component.InputMode;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * Currency (元角分 / Dollars & Cents) and Elementary Unit Conversions (Length, Time, Mass).
 */
public class MoneyUnitsActivity extends StdGameActivity
        implements SubjectBaseActivity.AnswerGivenListener<String>, SubjectBaseActivity.AnswerTypedListener {

    private String mQuestion = "";
    private String mExpectedDisplay = "";
    private int mNumericAnswer = 0;
    private boolean mDisplayIsNumeric = true;
    private List<String> mChoicePool = new ArrayList<>();

    public MoneyUnitsActivity() {
        super(R.layout.std_money_units_prob);
    }

    @Override
    protected void onShowProbImpl() {
        MoneyUnitsLevel level = (MoneyUnitsLevel) getLevel();
        TextView prompt = findViewById(R.id.mu_prompt);
        TextView question = findViewById(R.id.mu_question);
        TextView hint = findViewById(R.id.mu_hint);
        hint.setText("");

        boolean isMoney = level.getMode() == MoneyUnitsLevel.Mode.MONEY_CONVERT
                || level.getMode() == MoneyUnitsLevel.Mode.MONEY_CHANGE;
        prompt.setText(isMoney ? R.string.money_prompt : R.string.unit_prompt);

        generateProblem(level);
        question.setText(mQuestion);

        if (level.getInputMode() == InputMode.Buttons || !mDisplayIsNumeric) {
            setFasttimes(2000, 3500, 5500);
            makeChoiceButtons(getAnswerArea(), mChoicePool, this, dpToPx(18), null, Gravity.CENTER);
        } else {
            setFasttimes(2500, 4200, 6500);
            makeInputBox(getAnswerArea(), getKeysArea(), this, INPUTTYPE_NUMBER, 5, dpToPx(24));
            startHint(3);
        }
    }

    private void generateProblem(MoneyUnitsLevel level) {
        boolean zh = AppLocaleHelper.isChinesePrimary();
        MoneyUnitsLevel.Mode mode = level.getMode();
        if (mode == MoneyUnitsLevel.Mode.UNIT_MIXED) {
            MoneyUnitsLevel.Mode[] all = {
                    MoneyUnitsLevel.Mode.UNIT_LENGTH,
                    MoneyUnitsLevel.Mode.UNIT_TIME,
                    MoneyUnitsLevel.Mode.UNIT_MASS
            };
            mode = all[getRand(all.length - 1)];
        }

        int tries = 0;
        do {
            switch (mode) {
                case MONEY_CONVERT:
                    generateMoneyConvert(zh);
                    break;
                case MONEY_CHANGE:
                    generateMoneyChange(zh);
                    break;
                case UNIT_LENGTH:
                    generateLength(zh);
                    break;
                case UNIT_TIME:
                    generateTime(zh);
                    break;
                case UNIT_MASS:
                default:
                    generateMass(zh);
                    break;
            }
        } while (tries++ < 30 && seenProblem(mQuestion));
    }

    private void generateMoneyConvert(boolean zh) {
        mDisplayIsNumeric = true;
        if (zh) {
            int type = getRand(2);
            if (type == 0) {
                int yuan = getRand(1, 9);
                int jiao = getRand(1, 9);
                mNumericAnswer = yuan * 10 + jiao;
                mQuestion = yuan + "元" + jiao + "角 = ( ) 角";
            } else if (type == 1) {
                int jiao = getRand(1, 9);
                int fen = getRand(1, 9);
                mNumericAnswer = jiao * 10 + fen;
                mQuestion = jiao + "角" + fen + "分 = ( ) 分";
            } else {
                int yuan = getRand(1, 5);
                int fen = getRand(1, 9) * 10;
                mNumericAnswer = yuan * 100 + fen;
                mQuestion = yuan + "元" + (fen / 10) + "角 = ( ) 分";
            }
        } else {
            int type = getRand(1);
            if (type == 0) {
                int dollars = getRand(1, 8);
                int cents = getRand(1, 19) * 5;
                mNumericAnswer = dollars * 100 + cents;
                mQuestion = String.format(Locale.US, "$%d.%02d = ( ) cents", dollars, cents);
            } else {
                int quarters = getRand(1, 8);
                int dimes = getRand(1, 5);
                mNumericAnswer = quarters * 25 + dimes * 10;
                mQuestion = quarters + " quarters + " + dimes + " dimes = ( ) ¢";
            }
        }
        mExpectedDisplay = String.valueOf(mNumericAnswer);
        mChoicePool = buildIntChoices(mNumericAnswer, 10);
    }

    private void generateMoneyChange(boolean zh) {
        mDisplayIsNumeric = false;
        if (zh) {
            int[] pays = {10, 20, 50, 100};
            int paidYuan = pays[getRand(pays.length - 1)];
            int priceJiao = getRand(15, paidYuan * 10 - 5);
            int changeJiao = paidYuan * 10 - priceJiao;
            mQuestion = "商品 " + formatYuanJiao(priceJiao) + "\n实付 " + paidYuan + "元，找回？";
            mExpectedDisplay = formatYuanJiao(changeJiao);

            Set<String> choices = new LinkedHashSet<>();
            choices.add(mExpectedDisplay);
            int[] deltas = {5, -5, 10, -10, 1, -1, 15};
            for (int d : deltas) {
                if (choices.size() >= 4) break;
                int cand = changeJiao + d;
                if (cand > 0 && cand < paidYuan * 10) {
                    choices.add(formatYuanJiao(cand));
                }
            }
            mChoicePool = new ArrayList<>(choices);
            Collections.shuffle(mChoicePool);
        } else {
            int[] pays = {5, 10, 20};
            int paidDollars = pays[getRand(pays.length - 1)];
            int priceCents = getRand(5, paidDollars * 20 - 1) * 5;
            int changeCents = paidDollars * 100 - priceCents;
            mQuestion = String.format(Locale.US, "Item $%.2f\nPaid $%d.00, change?", priceCents / 100.0, paidDollars);
            mExpectedDisplay = String.format(Locale.US, "$%.2f", changeCents / 100.0);

            Set<String> choices = new LinkedHashSet<>();
            choices.add(mExpectedDisplay);
            int[] deltas = {25, -25, 50, -50, 100, -10, 10};
            for (int d : deltas) {
                if (choices.size() >= 4) break;
                int cand = changeCents + d;
                if (cand > 0 && cand < paidDollars * 100) {
                    choices.add(String.format(Locale.US, "$%.2f", cand / 100.0));
                }
            }
            mChoicePool = new ArrayList<>(choices);
            Collections.shuffle(mChoicePool);
        }
    }

    private String formatYuanJiao(int totalJiao) {
        int y = totalJiao / 10;
        int j = totalJiao % 10;
        if (j == 0) return y + "元";
        if (y == 0) return j + "角";
        return y + "元" + j + "角";
    }

    private void generateLength(boolean zh) {
        mDisplayIsNumeric = true;
        int type = getRand(3);
        if (type == 0) {
            int m = getRand(1, 9);
            int cm = getRand(1, 9) * 10;
            mNumericAnswer = m * 100 + cm;
            mQuestion = zh ? (m + "米" + cm + "厘米 = ( ) 厘米") : (m + " m " + cm + " cm = ( ) cm");
        } else if (type == 1) {
            int dm = getRand(1, 9);
            int cm = getRand(1, 9);
            mNumericAnswer = dm * 10 + cm;
            mQuestion = zh ? (dm + "分米" + cm + "厘米 = ( ) 厘米") : (dm + " dm " + cm + " cm = ( ) cm");
        } else if (type == 2) {
            int cm = getRand(1, 15);
            int mm = getRand(1, 9);
            mNumericAnswer = cm * 10 + mm;
            mQuestion = zh ? (cm + "厘米" + mm + "毫米 = ( ) 毫米") : (cm + " cm " + mm + " mm = ( ) mm");
        } else {
            int m = getRand(2, 9);
            mNumericAnswer = m;
            mQuestion = zh ? ((m * 100) + "厘米 = ( ) 米") : ((m * 100) + " cm = ( ) m");
        }
        mExpectedDisplay = String.valueOf(mNumericAnswer);
        mChoicePool = buildIntChoices(mNumericAnswer, mNumericAnswer >= 100 ? 100 : 10);
    }

    private void generateTime(boolean zh) {
        mDisplayIsNumeric = true;
        int type = getRand(2);
        if (type == 0) {
            int h = getRand(1, 4);
            int m = getRand(1, 11) * 5;
            mNumericAnswer = h * 60 + m;
            mQuestion = zh ? (h + "小时" + m + "分 = ( ) 分") : (h + " hr " + m + " min = ( ) min");
        } else if (type == 1) {
            int m = getRand(1, 5);
            int s = getRand(1, 5) * 10;
            mNumericAnswer = m * 60 + s;
            mQuestion = zh ? (m + "分" + s + "秒 = ( ) 秒") : (m + " min " + s + " sec = ( ) sec");
        } else {
            int h = getRand(2, 6);
            mNumericAnswer = h;
            mQuestion = zh ? ((h * 60) + "分钟 = ( ) 小时") : ((h * 60) + " min = ( ) hr");
        }
        mExpectedDisplay = String.valueOf(mNumericAnswer);
        mChoicePool = buildIntChoices(mNumericAnswer, mNumericAnswer >= 60 ? 60 : 2);
    }

    private void generateMass(boolean zh) {
        mDisplayIsNumeric = true;
        int type = getRand(1);
        if (type == 0) {
            int kg = getRand(1, 6);
            int g = getRand(1, 9) * 100;
            mNumericAnswer = kg * 1000 + g;
            mQuestion = zh ? (kg + "千克" + g + "克 = ( ) 克") : (kg + " kg " + g + " g = ( ) g");
        } else {
            int kg = getRand(2, 9);
            mNumericAnswer = kg;
            mQuestion = zh ? ((kg * 1000) + "克 = ( ) 千克") : ((kg * 1000) + " g = ( ) kg");
        }
        mExpectedDisplay = String.valueOf(mNumericAnswer);
        mChoicePool = buildIntChoices(mNumericAnswer, mNumericAnswer >= 1000 ? 1000 : 2);
    }

    private List<String> buildIntChoices(int correctVal, int stepHint) {
        Set<Integer> set = new LinkedHashSet<>();
        set.add(correctVal);
        int[] mults = {stepHint, -stepHint, 10, -10, 5, -5, 1, 2, -1};
        for (int d : mults) {
            if (set.size() >= 4) break;
            if (correctVal + d > 0) {
                set.add(correctVal + d);
            }
        }
        int extra = 1;
        while (set.size() < 4) {
            set.add(correctVal + extra++);
        }
        List<String> out = new ArrayList<>();
        for (int v : set) out.add(String.valueOf(v));
        Collections.shuffle(out);
        return out;
    }

    @Override
    protected void onPerformHint(int hintTick) {
        if (hintTick < mExpectedDisplay.length()) {
            TextView hint = findViewById(R.id.mu_hint);
            hint.setText(getString(R.string.hint_label, mExpectedDisplay.substring(0, hintTick + 1)));
        }
        super.onPerformHint(hintTick);
    }

    @Override
    public boolean onAnswerTyped(String answer) {
        if (answer == null || answer.trim().isEmpty()) {
            return false;
        }
        if (mDisplayIsNumeric) {
            try {
                Integer.parseInt(answer.trim());
            } catch (NumberFormatException e) {
                Toast.makeText(this, R.string.invalid_number, Toast.LENGTH_SHORT).show();
                return false;
            }
        }
        return onAnswerGiven(answer);
    }

    @Override
    public boolean onAnswerGiven(String answer) {
        String clean = answer != null ? answer.trim() : "";
        boolean isRight = mExpectedDisplay.equalsIgnoreCase(clean);
        answerDone(isRight, mQuestion.replace("\n", " "), mExpectedDisplay, clean);
        return isRight;
    }

    @Override
    protected int onCalculatePoints() {
        return super.onCalculatePoints() * 25;
    }
}
