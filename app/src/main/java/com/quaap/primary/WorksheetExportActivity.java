package com.quaap.primary;

import android.net.Uri;
import android.os.Bundle;
import android.widget.CheckBox;
import android.widget.RadioGroup;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.Nullable;

import com.google.android.material.appbar.MaterialToolbar;
import com.quaap.primary.base.CommonBaseActivity;
import com.quaap.primary.base.component.WorksheetPdfGenerator;
import com.quaap.primary.base.data.AppData;
import com.quaap.primary.math.MathProblemGenerator;

import java.io.OutputStream;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class WorksheetExportActivity extends CommonBaseActivity {

    private String mUsername;
    private List<MathProblemGenerator.Question> mPendingQuestions = new ArrayList<>();
    private boolean mPendingIncludeAnswers = true;

    private final ActivityResultLauncher<String> mSavePdfLauncher =
            registerForActivityResult(new ActivityResultContracts.CreateDocument("application/pdf"), this::handlePdfUri);

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_worksheet_export);

        mUsername = getIntent().getStringExtra(MainActivity.USERNAME);
        if (mUsername == null || mUsername.isEmpty()) {
            mUsername = AppData.getAppData(this).getLastSelectedUser(AppData.DEFAULT_USER_KEY);
        }

        MaterialToolbar toolbar = findViewById(R.id.toolbar);
        toolbar.setSubtitle(AppData.getDisplayName(this, mUsername));
        setupToolbarAndInsets(findViewById(R.id.pdf_root), toolbar, true);

        findViewById(R.id.btn_pdf_generate).setOnClickListener(v -> startPdfGeneration());
    }

    private void startPdfGeneration() {
        List<MathProblemGenerator.OpType> ops = new ArrayList<>();
        if (((CheckBox) findViewById(R.id.pdf_op_add)).isChecked()) ops.add(MathProblemGenerator.OpType.ADD);
        if (((CheckBox) findViewById(R.id.pdf_op_sub)).isChecked()) ops.add(MathProblemGenerator.OpType.SUB);
        if (((CheckBox) findViewById(R.id.pdf_op_mul)).isChecked()) ops.add(MathProblemGenerator.OpType.MUL);
        if (((CheckBox) findViewById(R.id.pdf_op_div)).isChecked()) ops.add(MathProblemGenerator.OpType.DIV);
        if (((CheckBox) findViewById(R.id.pdf_op_blank)).isChecked()) ops.add(MathProblemGenerator.OpType.BLANK);
        if (((CheckBox) findViewById(R.id.pdf_op_compare)).isChecked()) ops.add(MathProblemGenerator.OpType.COMPARE);

        if (ops.isEmpty()) {
            Toast.makeText(this, R.string.custom_select_one_op, Toast.LENGTH_SHORT).show();
            return;
        }

        int rangeId = ((RadioGroup) findViewById(R.id.rg_pdf_range)).getCheckedRadioButtonId();
        int range = (rangeId == R.id.rb_pdf_r10) ? 10 : (rangeId == R.id.rb_pdf_r50 ? 50 : (rangeId == R.id.rb_pdf_r100 ? 100 : 20));

        int countId = ((RadioGroup) findViewById(R.id.rg_pdf_count)).getCheckedRadioButtonId();
        int count = (countId == R.id.rb_pdf_c45) ? 45 : (countId == R.id.rb_pdf_c60 ? 60 : (countId == R.id.rb_pdf_c90 ? 90 : 30));

        boolean negs = ((CheckBox) findViewById(R.id.cb_pdf_negatives)).isChecked();
        mPendingIncludeAnswers = ((CheckBox) findViewById(R.id.cb_pdf_answers)).isChecked();

        mPendingQuestions = MathProblemGenerator.generateBatch(ops, range, negs, count);
        String stamp = new SimpleDateFormat("yyyyMMdd_HHmm", Locale.US).format(new Date());
        mSavePdfLauncher.launch("Primary_A4_" + count + "q_" + stamp + ".pdf");
    }

    private void handlePdfUri(@Nullable Uri uri) {
        if (uri == null || mPendingQuestions.isEmpty()) return;
        try (OutputStream out = getContentResolver().openOutputStream(uri)) {
            if (out == null) {
                Toast.makeText(this, R.string.pdf_saved_fail, Toast.LENGTH_LONG).show();
                return;
            }
            WorksheetPdfGenerator.writeWorksheetPdf(
                    this,
                    AppData.getDisplayName(this, mUsername),
                    mPendingQuestions,
                    mPendingIncludeAnswers,
                    out);
            Toast.makeText(this, getString(R.string.pdf_saved_ok, mPendingQuestions.size()), Toast.LENGTH_LONG).show();
        } catch (Exception e) {
            Toast.makeText(this, R.string.pdf_saved_fail, Toast.LENGTH_LONG).show();
        }
    }
}
