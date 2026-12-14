package com.quaap.primary.base.component;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Typeface;
import android.graphics.pdf.PdfDocument;

import com.quaap.primary.R;
import com.quaap.primary.math.MathProblemGenerator;

import java.io.IOException;
import java.io.OutputStream;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Locale;

/**
 * Generates clean A4 (595 x 842 pt) printable arithmetic worksheets with optional Answer Key page
 * using Android's native PdfDocument API (zero external dependencies, zero storage permissions).
 */
public final class WorksheetPdfGenerator {

    private static final int PAGE_W = 595;
    private static final int PAGE_H = 842;
    private static final int MARGIN_X = 42;
    private static final int MARGIN_TOP = 48;
    private static final int MARGIN_BOTTOM = 44;
    private static final int COLS = 3;
    private static final int ROW_HEIGHT = 44;

    private WorksheetPdfGenerator() {
    }

    public static void writeWorksheetPdf(
            Context context,
            String learnerDisplayName,
            List<MathProblemGenerator.Question> questions,
            boolean includeAnswerKey,
            OutputStream out) throws IOException {

        PdfDocument doc = new PdfDocument();
        String dateStr = new SimpleDateFormat("yyyy-MM-dd", Locale.US).format(new Date());

        Paint titlePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        titlePaint.setColor(Color.rgb(29, 36, 43));
        titlePaint.setTextSize(18f);
        titlePaint.setTypeface(Typeface.create(Typeface.DEFAULT, Typeface.BOLD));

        Paint metaPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        metaPaint.setColor(Color.rgb(85, 95, 108));
        metaPaint.setTextSize(10.5f);

        Paint linePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        linePaint.setColor(Color.rgb(210, 205, 196));
        linePaint.setStrokeWidth(1f);

        Paint qNumPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        qNumPaint.setColor(Color.rgb(120, 128, 138));
        qNumPaint.setTextSize(10f);

        Paint qTextPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        qTextPaint.setColor(Color.rgb(25, 30, 36));
        qTextPaint.setTextSize(12.5f);
        qTextPaint.setTypeface(Typeface.MONOSPACE);

        Paint footerPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        footerPaint.setColor(Color.rgb(135, 142, 150));
        footerPaint.setTextSize(9f);
        footerPaint.setTextAlign(Paint.Align.CENTER);

        int pageNumber = 1;
        int colW = (PAGE_W - MARGIN_X * 2) / COLS;

        // 1. Render Question Pages
        int index = 0;
        while (index < questions.size()) {
            PdfDocument.PageInfo info = new PdfDocument.PageInfo.Builder(PAGE_W, PAGE_H, pageNumber).create();
            PdfDocument.Page page = doc.startPage(info);
            Canvas c = page.getCanvas();

            int y = drawHeader(c,
                    context.getString(R.string.pdf_doc_header),
                    context.getString(R.string.pdf_doc_meta, learnerDisplayName, dateStr, questions.size()),
                    titlePaint, metaPaint, linePaint);

            while (index < questions.size() && (y + ROW_HEIGHT) <= (PAGE_H - MARGIN_BOTTOM)) {
                for (int col = 0; col < COLS && index < questions.size(); col++) {
                    MathProblemGenerator.Question q = questions.get(index);
                    float x = MARGIN_X + col * colW;
                    String numPrefix = (index + 1) + ". ";
                    c.drawText(numPrefix, x, y + 18, qNumPaint);
                    c.drawText(q.worksheetText, x + 22, y + 18, qTextPaint);
                    index++;
                }
                y += ROW_HEIGHT;
            }

            c.drawText("Primary · " + dateStr + " · P" + pageNumber, PAGE_W / 2f, PAGE_H - 18, footerPaint);
            doc.finishPage(page);
            pageNumber++;
        }

        // 2. Render Answer Key Pages
        if (includeAnswerKey) {
            int ansIdx = 0;
            int ansRowH = 26;
            int ansCols = 4;
            int ansColW = (PAGE_W - MARGIN_X * 2) / ansCols;

            while (ansIdx < questions.size()) {
                PdfDocument.PageInfo info = new PdfDocument.PageInfo.Builder(PAGE_W, PAGE_H, pageNumber).create();
                PdfDocument.Page page = doc.startPage(info);
                Canvas c = page.getCanvas();

                int y = drawHeader(c,
                        context.getString(R.string.pdf_doc_answer_header),
                        learnerDisplayName + "  ·  " + dateStr,
                        titlePaint, metaPaint, linePaint);

                while (ansIdx < questions.size() && (y + ansRowH) <= (PAGE_H - MARGIN_BOTTOM)) {
                    for (int col = 0; col < ansCols && ansIdx < questions.size(); col++) {
                        MathProblemGenerator.Question q = questions.get(ansIdx);
                        float x = MARGIN_X + col * ansColW;
                        c.drawText((ansIdx + 1) + ". " + q.answer, x, y + 16, qTextPaint);
                        ansIdx++;
                    }
                    y += ansRowH;
                }

                c.drawText("Primary · Answer Key · P" + pageNumber, PAGE_W / 2f, PAGE_H - 18, footerPaint);
                doc.finishPage(page);
                pageNumber++;
            }
        }

        try {
            doc.writeTo(out);
            out.flush();
        } finally {
            doc.close();
        }
    }

    private static int drawHeader(Canvas c, String title, String meta, Paint titlePaint, Paint metaPaint, Paint linePaint) {
        int y = MARGIN_TOP;
        c.drawText(title, MARGIN_X, y, titlePaint);
        y += 22;
        c.drawText(meta, MARGIN_X, y, metaPaint);
        y += 12;
        c.drawLine(MARGIN_X, y, PAGE_W - MARGIN_X, y, linePaint);
        return y + 18;
    }
}
