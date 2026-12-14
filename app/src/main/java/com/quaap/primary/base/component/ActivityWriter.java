package com.quaap.primary.base.component;

import android.content.Context;
import android.os.Environment;
import android.util.Log;

import com.quaap.primary.R;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.io.OutputStreamWriter;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.text.SimpleDateFormat;
import java.util.Arrays;
import java.util.Comparator;
import java.util.Date;
import java.util.Locale;

/**
 * Created by tom on 12/15/16.
 * <p>
 * Copyright (C) 2016   Tom Kliethermes
 * Modified 2026 for Haoke Community Edition (scoped app-specific Documents storage, UTF-8 BOM, SAF export).
 * <p>
 * This program is free software; you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation; either version 3 of the License, or
 * (at your option) any later version.
 * <p>
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 */
public class ActivityWriter {

    private static final String STABLE_DIR_NAME = "Primary";
    private final SimpleDateFormat mDateFormat = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US);
    private final Writer mFw;

    public ActivityWriter(Context context, String username, String subject) throws IOException {
        String safeUser = sanitizeFilePart(username);
        String safeSubject = sanitizeFilePart(subject);

        SimpleDateFormat fileFormat = new SimpleDateFormat("yyyy-MM-dd", Locale.US);
        String fname = safeUser + "_" + safeSubject + "_" + fileFormat.format(new Date());
        File dir = getAppDocumentsDir(context);
        File f = new File(dir, fname + ".csv");
        boolean newfile = !f.exists() || f.length() == 0;
        mFw = new OutputStreamWriter(new FileOutputStream(f, true), StandardCharsets.UTF_8);
        if (newfile) {
            // UTF-8 BOM so spreadsheet software opens Chinese headers cleanly
            mFw.write('\uFEFF');
            writeRow(context.getString(R.string.csv_time), context.getString(R.string.csv_level),
                    context.getString(R.string.csv_problem), context.getString(R.string.csv_answer),
                    context.getString(R.string.csv_useranswer), context.getString(R.string.csv_correct),
                    context.getString(R.string.csv_tspent), context.getString(R.string.csv_run_percent),
                    context.getString(R.string.csv_points));
        }
    }

    private static String sanitizeFilePart(String input) {
        if (input == null || input.trim().isEmpty()) {
            return "user";
        }
        String cleaned = input.trim().replaceAll("[/\\\\:*?\"<>|\\s.]+", "_");
        return cleaned.isEmpty() ? "user" : cleaned;
    }

    private static String csvEscape(String value) {
        if (value == null) {
            return "";
        }
        if (value.isEmpty()) {
            return "\"\"";
        }
        if (value.matches("^-?(\\d+(\\.\\d+)?|\\.\\d+)$")) {
            return value;
        }
        return "\"" + value.replace("\"", "\"\"") + "\"";
    }

    public synchronized void close() throws IOException {
        mFw.close();
    }

    public static File getAppDocumentsDir(Context context) {
        File base = context.getExternalFilesDir(Environment.DIRECTORY_DOCUMENTS);
        if (base == null) {
            base = context.getFilesDir();
        }
        File file = new File(base, STABLE_DIR_NAME);
        if (!file.exists() && !file.mkdirs()) {
            Log.e("Primary", "Directory could not be created: " + file.getAbsolutePath());
        }
        return file;
    }

    public static File[] listCsvFiles(Context context) {
        File dir = getAppDocumentsDir(context);
        File[] files = dir.listFiles((d, name) -> name != null && name.toLowerCase(Locale.US).endsWith(".csv"));
        if (files == null) {
            return new File[0];
        }
        Arrays.sort(files, Comparator.comparing(File::getName));
        return files;
    }

    /**
     * Merges all local CSV files into a single UTF-8 (with BOM) stream for Storage Access Framework export.
     * Returns total exported data rows (excluding repeated headers).
     */
    public static int exportAllCsvToStream(Context context, OutputStream out) throws IOException {
        File[] files = listCsvFiles(context);
        if (files.length == 0) {
            return 0;
        }
        int rows = 0;
        try (Writer writer = new OutputStreamWriter(out, StandardCharsets.UTF_8)) {
            writer.write('\uFEFF');
            writer.write(csvEscape("File"));
            writer.write(",");
            writer.write(csvEscape(context.getString(R.string.csv_time)));
            writer.write(",");
            writer.write(csvEscape(context.getString(R.string.csv_level)));
            writer.write(",");
            writer.write(csvEscape(context.getString(R.string.csv_problem)));
            writer.write(",");
            writer.write(csvEscape(context.getString(R.string.csv_answer)));
            writer.write(",");
            writer.write(csvEscape(context.getString(R.string.csv_useranswer)));
            writer.write(",");
            writer.write(csvEscape(context.getString(R.string.csv_correct)));
            writer.write(",");
            writer.write(csvEscape(context.getString(R.string.csv_tspent)));
            writer.write(",");
            writer.write(csvEscape(context.getString(R.string.csv_run_percent)));
            writer.write(",");
            writer.write(csvEscape(context.getString(R.string.csv_points)));
            writer.write("\n");

            for (File f : files) {
                try (BufferedReader reader = new BufferedReader(new InputStreamReader(new FileInputStream(f), StandardCharsets.UTF_8))) {
                    String line;
                    boolean firstLine = true;
                    while ((line = reader.readLine()) != null) {
                        if (firstLine) {
                            firstLine = false;
                            continue;
                        }
                        if (line.trim().isEmpty()) {
                            continue;
                        }
                        writer.write(csvEscape(f.getName()));
                        writer.write(",");
                        writer.write(line);
                        writer.write("\n");
                        rows++;
                    }
                }
            }
            writer.flush();
        }
        return rows;
    }

    public synchronized void log(int level, String problem, String answer, String useranswer, boolean correct, long millis, float runningpercent, int points) {
        writeRow(mDateFormat.format(new Date()), level, problem, answer, useranswer, correct,
                millis, String.format(Locale.US, "%.1f", runningpercent), points);
    }

    private synchronized void writeRow(Object... items) {
        try {
            for (int i = 0; i < items.length; i++) {
                mFw.write(csvEscape(items[i] != null ? items[i].toString() : ""));
                if (i < items.length - 1) {
                    mFw.write(",");
                }
            }
            mFw.write("\n");
            mFw.flush();
        } catch (IOException e) {
            Log.e("Primary", "Could not write row.", e);
        }
    }
}
