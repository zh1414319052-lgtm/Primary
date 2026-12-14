package com.quaap.primary;

import com.quaap.primary.base.AppLocaleHelper;
import com.quaap.primary.base.component.Keyboard;
import com.quaap.primary.base.data.MistakeBook;
import com.quaap.primary.math.BasicMathActivity;
import com.quaap.primary.math.ExtraMathActivity;
import com.quaap.primary.math.MathOp;
import com.quaap.primary.math.MathProblemGenerator;
import com.quaap.primary.spelling.SpellingActivity;
import com.quaap.primary.timemoney.TimeActivity;

import org.junit.Test;

import java.util.Arrays;
import java.util.HashSet;
import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class PrimaryCoreTest {

    @Test
    public void primaryLanguageMappingFollowsStrictFirstTag() {
        assertEquals(AppLocaleHelper.TAG_ZH, AppLocaleHelper.resolveTargetTagFromPrimary("zh"));
        assertEquals(AppLocaleHelper.TAG_ZH, AppLocaleHelper.resolveTargetTagFromPrimary("zh-CN"));
        assertEquals(AppLocaleHelper.TAG_ZH, AppLocaleHelper.resolveTargetTagFromPrimary("zh-SG"));
        assertEquals(AppLocaleHelper.TAG_ZH, AppLocaleHelper.resolveTargetTagFromPrimary("zh-TW"));
        assertEquals(AppLocaleHelper.TAG_ZH, AppLocaleHelper.resolveTargetTagFromPrimary("zh-HK"));
        assertEquals(AppLocaleHelper.TAG_ZH, AppLocaleHelper.resolveTargetTagFromPrimary("zh-Hant-TW"));
        assertEquals(AppLocaleHelper.TAG_ZH, AppLocaleHelper.resolveTargetTagFromPrimary("zh_Hans_CN"));

        assertEquals(AppLocaleHelper.TAG_EN, AppLocaleHelper.resolveTargetTagFromPrimary("en"));
        assertEquals(AppLocaleHelper.TAG_EN, AppLocaleHelper.resolveTargetTagFromPrimary("en-US"));
        assertEquals(AppLocaleHelper.TAG_EN, AppLocaleHelper.resolveTargetTagFromPrimary("ja-JP"));
        assertEquals(AppLocaleHelper.TAG_EN, AppLocaleHelper.resolveTargetTagFromPrimary("fr-FR"));
        assertEquals(AppLocaleHelper.TAG_EN, AppLocaleHelper.resolveTargetTagFromPrimary(""));
        assertEquals(AppLocaleHelper.TAG_EN, AppLocaleHelper.resolveTargetTagFromPrimary(null));
    }

    @Test
    public void spellingChoicesAlwaysContainExactAnswerForHeard() {
        String[] unspellPairs = {
                "a", "e",
                "ea", "ee",
                "d$", "t",
                "r", "rr"
        };
        for (int i = 0; i < 100; i++) {
            List<String> choices = SpellingActivity.buildAnswerChoices("heard", unspellPairs, 4);
            assertEquals(4, choices.size());
            assertTrue("Missing correct answer 'heard' in " + choices, choices.contains("heard"));
            assertEquals(4, new HashSet<>(choices).size());
        }
    }

    @Test
    public void keyboardColumnCountUsesCeilingDivision() {
        assertEquals(7, Keyboard.computeColumnCount(14, 2));
        assertEquals(10, Keyboard.computeColumnCount(30, 3));
        assertEquals(5, Keyboard.computeColumnCount(15, 3));
        assertEquals(4, Keyboard.computeColumnCount(11, 3));
    }

    @Test
    public void mathTimeRemainderAndGeneratorHelpers() {
        assertEquals(12, BasicMathActivity.getAnswer(7, 5, MathOp.Plus));
        assertEquals(-2, BasicMathActivity.getAnswer(5, 7, MathOp.Minus));
        assertEquals(-24, BasicMathActivity.getAnswer(-6, 4, MathOp.Times));
        assertEquals(5, BasicMathActivity.getAnswer(-10, -2, MathOp.Divide));

        assertEquals("9", TimeActivity.normalizeTypedTime("09:00"));
        assertEquals("9", TimeActivity.normalizeTypedTime(" 9 "));
        assertEquals("9:05", TimeActivity.normalizeTypedTime("09:05"));

        assertTrue(ExtraMathActivity.matchRemainderAnswer(3, 2, "3...2"));
        assertTrue(ExtraMathActivity.matchRemainderAnswer(3, 2, "3……2"));
        assertTrue(ExtraMathActivity.matchRemainderAnswer(3, 2, "3余2"));
        assertTrue(ExtraMathActivity.matchRemainderAnswer(3, 2, "3 r 2"));
        assertFalse(ExtraMathActivity.matchRemainderAnswer(3, 2, "3...1"));

        assertEquals(MistakeBook.INPUT_COMPARE, MistakeBook.inferInputType("<"));
        assertEquals(MistakeBook.INPUT_NUMBER, MistakeBook.inferInputType("-42"));
        assertEquals(MistakeBook.INPUT_TEXT, MistakeBook.inferInputType("children"));

        List<MathProblemGenerator.Question> batch = MathProblemGenerator.generateBatch(
                Arrays.asList(MathProblemGenerator.OpType.ADD, MathProblemGenerator.OpType.SUB,
                        MathProblemGenerator.OpType.MUL, MathProblemGenerator.OpType.DIV,
                        MathProblemGenerator.OpType.BLANK, MathProblemGenerator.OpType.COMPARE),
                50, true, 30);
        assertEquals(30, batch.size());
        for (MathProblemGenerator.Question q : batch) {
            assertTrue(q.choices.contains(q.answer));
        }
    }
}
