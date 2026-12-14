package com.quaap.primary.base;

import android.content.Context;
import android.content.res.Configuration;
import android.content.res.Resources;
import android.os.Build;
import android.os.LocaleList;

import java.util.Locale;

/**
 * Resolves app UI language strictly from the FIRST entry of the true system locale list:
 * - Any primary "zh" subtag (zh, zh-CN, zh-SG, zh-Hans, zh-Hant, zh-HK, zh-TW, zh-MO...) -> Simplified Chinese
 * - "en" or any other non-"zh" primary language (e.g. [en-US, zh-CN], [ja-JP, zh-TW]) -> English
 *
 * Secondary fallback locales in the system preference list are never scanned.
 */
public final class AppLocaleHelper {

    public static final String TAG_ZH = "zh-CN";
    public static final String TAG_EN = "en-US";

    private AppLocaleHelper() {
    }

    /**
     * Pure helper for testing and deterministic resolution from a raw BCP-47 / POSIX language tag.
     */
    public static String resolveTargetTagFromPrimary(String firstLanguageTag) {
        if (firstLanguageTag == null) {
            return TAG_EN;
        }
        String normalized = firstLanguageTag.trim().toLowerCase(Locale.ROOT).replace('_', '-');
        if (normalized.isEmpty()) {
            return TAG_EN;
        }
        int sep = normalized.indexOf('-');
        String primarySubtag = sep >= 0 ? normalized.substring(0, sep) : normalized;
        if ("zh".equals(primarySubtag)) {
            return TAG_ZH;
        }
        return TAG_EN;
    }

    public static Locale getSystemFirstLocale() {
        Configuration sysConfig = Resources.getSystem().getConfiguration();
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            LocaleList list = sysConfig.getLocales();
            if (!list.isEmpty()) {
                return list.get(0);
            }
        }
        @SuppressWarnings("deprecation")
        Locale legacy = sysConfig.locale;
        return legacy != null ? legacy : Locale.US;
    }

    public static String resolveCurrentTargetTag() {
        Locale first = getSystemFirstLocale();
        if (first == null) {
            return TAG_EN;
        }
        String lang = first.getLanguage();
        if (lang == null || lang.isEmpty()) {
            return resolveTargetTagFromPrimary(first.toLanguageTag());
        }
        return resolveTargetTagFromPrimary(lang);
    }

    public static boolean isChinesePrimary() {
        return TAG_ZH.equals(resolveCurrentTargetTag());
    }

    public static Locale resolveTargetLocale() {
        return isChinesePrimary() ? Locale.SIMPLIFIED_CHINESE : Locale.US;
    }

    public static Context wrapContext(Context base) {
        if (base == null) {
            return null;
        }
        Locale target = resolveTargetLocale();
        Locale.setDefault(target);

        Configuration config = new Configuration(base.getResources().getConfiguration());
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            LocaleList singleList = new LocaleList(target);
            LocaleList.setDefault(singleList);
            config.setLocales(singleList);
        }
        config.setLocale(target);
        return base.createConfigurationContext(config);
    }

    public static void syncApplicationLocale(Context context) {
        if (context == null) {
            return;
        }
        Locale target = resolveTargetLocale();
        Locale.setDefault(target);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            LocaleList.setDefault(new LocaleList(target));
        }
    }
}
