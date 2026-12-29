#!/usr/bin/env bash
set -eo pipefail
export BASH_ENV=/dev/null
export JAVA_TOOL_OPTIONS=""

NAD=/serverhive4/labubuwashere/nad10
WORK=~/v38_repack/smali_work
OUT_APK=~/v38_repack/Settings_patched_native.apk

D8=$NAD/out/soong/host/linux-x86/bin/d8
ZIPALIGN=$NAD/out/host/linux-x86/bin/zipalign
JAVAC=$NAD/prebuilts/jdk/jdk9/linux-x86/bin/javac
JAVA9=$NAD/prebuilts/jdk/jdk9/linux-x86/bin/java
HOST_LIB=$NAD/out/host/linux-x86/lib64
SIGNAPK=$NAD/out/host/linux-x86/framework/signapk.jar
SMALI_JAR=$NAD/prebuilts/tools-extras/common/smali/smali.jar
BAKSMALI_JAR=$NAD/prebuilts/tools-extras/common/smali/baksmali.jar
FW_JAR=$NAD/out/target/common/obj/JAVA_LIBRARIES/framework_intermediates/classes-header.jar
PREF_JAR=$NAD/out/soong/.intermediates/prebuilts/sdk/current/androidx/androidx.preference_preference/android_common/turbine-combined/androidx.preference_preference.jar
ANDROID_JAR=$NAD/prebuilts/sdk/29/public/android.jar
PLAT_PEM=$NAD/vendor/nusantara/signing/keys/platform.x509.pem
PLAT_PK8=$NAD/vendor/nusantara/signing/keys/platform.pk8

rm -rf "$WORK/ctrl_src" "$WORK/ctrl_classes" "$WORK/ctrl_dex" "$WORK/smali_out" "$WORK/classes.dex" "$WORK/classes_patched.dex" "$WORK/Settings_work.apk" "$WORK/Settings_aligned.apk" "$OUT_APK"
mkdir -p "$WORK/ctrl_src/com/android/settings/stealth" "$WORK/ctrl_classes" "$WORK/ctrl_dex"

cat > "$WORK/ctrl_src/com/android/settings/stealth/AlwaysStrongPrefsController.java" << 'EOF'
package com.android.settings.stealth;

import android.app.ActivityManager;
import android.app.AlertDialog;
import android.app.Dialog;
import android.content.ContentResolver;
import android.content.Context;
import android.content.pm.ApplicationInfo;
import android.content.pm.IPackageDataObserver;
import android.content.pm.PackageManager;
import android.content.res.Configuration;
import android.content.res.TypedArray;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.GradientDrawable;
import android.os.Handler;
import android.os.Looper;
import android.os.RomStealth;
import android.provider.Settings;
import android.text.Editable;
import android.text.InputType;
import android.text.TextUtils;
import android.text.TextWatcher;
import android.util.Base64;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowManager;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Switch;
import android.widget.TextView;
import android.widget.Toast;

import androidx.preference.Preference;
import androidx.preference.PreferenceCategory;
import androidx.preference.PreferenceFragmentCompat;
import androidx.preference.PreferenceScreen;

import com.android.internal.util.custom.AlwaysStrongEngine;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * Native Play Integrity (AlwaysStrong) panel embedded inside Settings -> ROM Stealth.
 * - Keeps ROM Stealth uncluttered with 1 live summary entry.
 * - Opens a dedicated 2-tab (Setup / Advanced) native Settings screen inheriting
 *   Nusantara's Light/Dark/Accent theme tokens.
 * - Defaults to OFF (0) with zero default fallbacks and zero hooks when disabled.
 */
public final class AlwaysStrongPrefsController {
    private static final String KEY_CAT = "stealth_alwaysstrong_category";
    private static final String KEY_ENTRY = "stealth_alwaysstrong_entry";

    private static final String KEYBOX_URL = "https://evoker.qzz.io/key";
    private static final String[] PIF_URLS = new String[]{
            "https://raw.githubusercontent.com/Vagelis1608/get_the_canary_miner/main/devices/bluejay.pif.prop",
            "https://cdn.jsdelivr.net/gh/Vagelis1608/get_the_canary_miner@main/devices/bluejay.pif.prop"
    };

    private AlwaysStrongPrefsController() {}

    private static Context getCtx(PreferenceFragmentCompat frag) {
        if (frag == null) return null;
        if (frag.getPreferenceManager() != null && frag.getPreferenceManager().getContext() != null) {
            return frag.getPreferenceManager().getContext();
        }
        return null;
    }

    public static void attach(final PreferenceFragmentCompat frag) {
        if (frag == null) return;
        final Context ctx = getCtx(frag);
        final PreferenceScreen screen = frag.getPreferenceScreen();
        if (ctx == null || screen == null) return;
        if (frag.findPreference(KEY_CAT) != null) return;

        PreferenceCategory cat = new PreferenceCategory(ctx);
        cat.setKey(KEY_CAT);
        cat.setTitle("Play Integrity");
        cat.setOrder(15);
        screen.addPreference(cat);

        Preference entry = new Preference(ctx);
        entry.setKey(KEY_ENTRY);
        entry.setTitle("AlwaysStrong Play Integrity");
        entry.setSummary("Off · Zero hooks active");
        entry.setOnPreferenceClickListener(p -> {
            showMainPanel(frag);
            return true;
        });
        cat.addPreference(entry);
    }

    public static void refresh(final PreferenceFragmentCompat frag) {
        if (frag == null) return;
        final Context ctx = getCtx(frag);
        if (ctx == null) return;
        Preference entry = frag.findPreference(KEY_ENTRY);
        if (entry == null) return;

        ContentResolver cr = ctx.getContentResolver();
        boolean master = getBool(cr, AlwaysStrongEngine.KEY_ENABLED);
        if (!master) {
            entry.setSummary("Off · Zero hooks active");
            return;
        }
        String pifShort = shortPifLabel(cr);
        String kbShort = shortKeyboxLabel(cr);
        boolean pifOn = getBool(cr, AlwaysStrongEngine.KEY_PIF_ENABLED);
        boolean kbOn = getBool(cr, AlwaysStrongEngine.KEY_KEYBOX_ENABLED);
        String pPart = pifOn ? (pifShort != null ? pifShort : "PIF empty") : "PIF off";
        String kPart = kbOn ? (kbShort != null ? kbShort : "Keybox empty") : "Keybox off";
        entry.setSummary("Active · " + pPart + " · " + kPart);
    }

    // ---- Theme palette resolved strictly from host Settings theme (Light & Dark safe) ----

    private static final class Palette {
        final boolean dark;
        final int bg;
        final int card;
        final int cardHero;
        final int stroke;
        final int divider;
        final int accent;
        final int onAccent;
        final int accentSoft;
        final int textPrimary;
        final int textSecondary;
        final int statusOk;
        final int statusWarn;
        final int statusOff;
        final int tabBg;

        Palette(Context ctx) {
            int uiMode = ctx.getResources().getConfiguration().uiMode & Configuration.UI_MODE_NIGHT_MASK;
            dark = (uiMode == Configuration.UI_MODE_NIGHT_YES);
            int resolvedAccent = resolveAttrColor(ctx, android.R.attr.colorAccent,
                    dark ? 0xFF8AB4F8 : 0xFFB71C1C);
            int resolvedBg = resolveAttrColor(ctx, android.R.attr.colorBackground,
                    dark ? 0xFF121212 : 0xFFF8F4F4);

            accent = resolvedAccent;
            onAccent = isColorDark(accent) ? Color.WHITE : 0xFF111111;
            accentSoft = withAlpha(accent, dark ? 44 : 26);

            bg = resolvedBg;
            card = dark ? 0xFF1E1E1E : 0xFFFFFFFF;
            cardHero = dark ? 0xFF252525 : 0xFFFFFFFF;
            stroke = dark ? 0xFF2E2E2E : 0xFFE5DFDF;
            divider = dark ? 0xFF2B2B2B : 0xFFECE6E6;
            tabBg = dark ? 0xFF1B1B1B : 0xFFEFEAEA;

            textPrimary = dark ? 0xFFF2F2F2 : 0xFF1A1A1A;
            textSecondary = dark ? 0xFFA8A8A8 : 0xFF5F5F5F;

            statusOk = dark ? 0xFF66BB6A : 0xFF2E7D32;
            statusWarn = dark ? 0xFFFFB74D : 0xFFC77700;
            statusOff = dark ? 0xFF757575 : 0xFF9E9E9E;
        }
    }

    private static int resolveAttrColor(Context ctx, int attr, int fallback) {
        TypedValue tv = new TypedValue();
        if (ctx.getTheme() != null && ctx.getTheme().resolveAttribute(attr, tv, true)) {
            if (tv.type >= TypedValue.TYPE_FIRST_COLOR_INT && tv.type <= TypedValue.TYPE_LAST_COLOR_INT) {
                return tv.data;
            }
            if (tv.resourceId != 0) {
                try {
                    return ctx.getColor(tv.resourceId);
                } catch (Throwable ignored) {}
            }
        }
        return fallback;
    }

    private static boolean isColorDark(int c) {
        double lum = (0.299 * Color.red(c) + 0.587 * Color.green(c) + 0.114 * Color.blue(c)) / 255.0;
        return lum < 0.58;
    }

    private static int withAlpha(int color, int alpha) {
        return Color.argb(alpha, Color.red(color), Color.green(color), Color.blue(color));
    }

    private static int dp(Context ctx, float v) {
        return Math.round(v * ctx.getResources().getDisplayMetrics().density);
    }

    private static GradientDrawable roundedRect(int fill, int strokeColor, int strokePx, float radiusPx) {
        GradientDrawable gd = new GradientDrawable();
        gd.setShape(GradientDrawable.RECTANGLE);
        gd.setColor(fill);
        if (strokePx > 0) gd.setStroke(strokePx, strokeColor);
        gd.setCornerRadius(radiusPx);
        return gd;
    }

    private static GradientDrawable circle(int fill) {
        GradientDrawable gd = new GradientDrawable();
        gd.setShape(GradientDrawable.OVAL);
        gd.setColor(fill);
        return gd;
    }

    // ---- Main Full-Screen Native Panel (2 Tabs: Setup | Advanced) ----

    private static void showMainPanel(final PreferenceFragmentCompat frag) {
        final Context ctx = getCtx(frag);
        if (ctx == null) return;
        final Palette pal = new Palette(ctx);
        final Handler main = new Handler(Looper.getMainLooper());
        final AtomicBoolean busy = new AtomicBoolean(false);

        final Dialog dialog = new Dialog(ctx);
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);
        dialog.setCancelable(true);

        LinearLayout root = new LinearLayout(ctx);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(pal.bg);
        root.setLayoutParams(new ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        // 1. Top App Bar
        LinearLayout appBar = new LinearLayout(ctx);
        appBar.setOrientation(LinearLayout.HORIZONTAL);
        appBar.setGravity(Gravity.CENTER_VERTICAL);
        appBar.setPadding(dp(ctx, 8), dp(ctx, 10), dp(ctx, 16), dp(ctx, 8));

        TextView backBtn = new TextView(ctx);
        backBtn.setText("\u2190");
        backBtn.setTextSize(TypedValue.COMPLEX_UNIT_SP, 22);
        backBtn.setTextColor(pal.textPrimary);
        backBtn.setGravity(Gravity.CENTER);
        backBtn.setContentDescription("Navigate up");
        backBtn.setMinimumWidth(dp(ctx, 48));
        backBtn.setMinimumHeight(dp(ctx, 48));
        backBtn.setOnClickListener(v -> dialog.dismiss());
        appBar.addView(backBtn, new LinearLayout.LayoutParams(dp(ctx, 48), dp(ctx, 48)));

        LinearLayout titleCol = new LinearLayout(ctx);
        titleCol.setOrientation(LinearLayout.VERTICAL);
        titleCol.setPadding(dp(ctx, 4), 0, 0, 0);

        TextView headerTitle = new TextView(ctx);
        headerTitle.setText("Play Integrity");
        headerTitle.setTextSize(TypedValue.COMPLEX_UNIT_SP, 20);
        headerTitle.setTypeface(Typeface.create("sans-serif-medium", Typeface.BOLD));
        headerTitle.setTextColor(pal.textPrimary);
        titleCol.addView(headerTitle);

        final TextView headerSub = new TextView(ctx);
        headerSub.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f);
        headerSub.setTextColor(pal.textSecondary);
        headerSub.setSingleLine(true);
        headerSub.setEllipsize(TextUtils.TruncateAt.END);
        titleCol.addView(headerSub);

        appBar.addView(titleCol, new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        root.addView(appBar);

        // 2. Segmented Tab Bar (Setup | Advanced)
        LinearLayout tabOuter = new LinearLayout(ctx);
        tabOuter.setPadding(dp(ctx, 16), dp(ctx, 4), dp(ctx, 16), dp(ctx, 10));

        LinearLayout tabBar = new LinearLayout(ctx);
        tabBar.setOrientation(LinearLayout.HORIZONTAL);
        tabBar.setPadding(dp(ctx, 4), dp(ctx, 4), dp(ctx, 4), dp(ctx, 4));
        tabBar.setBackground(roundedRect(pal.tabBg, pal.stroke, dp(ctx, 1), dp(ctx, 14)));

        final TextView tabSetup = makeTabBtn(ctx, "Setup", pal);
        final TextView tabAdv = makeTabBtn(ctx, "Advanced", pal);
        tabBar.addView(tabSetup, new LinearLayout.LayoutParams(0, dp(ctx, 44), 1f));
        tabBar.addView(tabAdv, new LinearLayout.LayoutParams(0, dp(ctx, 44), 1f));
        tabOuter.addView(tabBar, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        root.addView(tabOuter);

        // 3. Scrollable Content Area
        ScrollView scroll = new ScrollView(ctx);
        scroll.setFillViewport(true);
        LinearLayout contentHolder = new LinearLayout(ctx);
        contentHolder.setOrientation(LinearLayout.VERTICAL);
        contentHolder.setPadding(dp(ctx, 16), dp(ctx, 2), dp(ctx, 16), dp(ctx, 28));

        // ---- TAB 1: SETUP ----
        final LinearLayout setupPage = new LinearLayout(ctx);
        setupPage.setOrientation(LinearLayout.VERTICAL);

        // Focal Card: Status + Master Switch + Sync/Restart Actions
        LinearLayout heroCard = new LinearLayout(ctx);
        heroCard.setOrientation(LinearLayout.VERTICAL);
        heroCard.setPadding(dp(ctx, 18), dp(ctx, 18), dp(ctx, 18), dp(ctx, 16));
        heroCard.setBackground(roundedRect(pal.cardHero, pal.stroke, dp(ctx, 1), dp(ctx, 18)));

        LinearLayout heroTop = new LinearLayout(ctx);
        heroTop.setOrientation(LinearLayout.HORIZONTAL);
        heroTop.setGravity(Gravity.CENTER_VERTICAL);

        final View statusDot = new View(ctx);
        LinearLayout.LayoutParams dotLp = new LinearLayout.LayoutParams(dp(ctx, 10), dp(ctx, 10));
        dotLp.rightMargin = dp(ctx, 10);
        heroTop.addView(statusDot, dotLp);

        LinearLayout heroTextCol = new LinearLayout(ctx);
        heroTextCol.setOrientation(LinearLayout.VERTICAL);
        final TextView heroState = new TextView(ctx);
        heroState.setTextSize(TypedValue.COMPLEX_UNIT_SP, 17);
        heroState.setTypeface(Typeface.create("sans-serif-medium", Typeface.BOLD));
        heroState.setTextColor(pal.textPrimary);
        heroTextCol.addView(heroState);

        final TextView heroDetail = new TextView(ctx);
        heroDetail.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
        heroDetail.setTextColor(pal.textSecondary);
        heroDetail.setPadding(0, dp(ctx, 2), dp(ctx, 8), 0);
        heroTextCol.addView(heroDetail);

        heroTop.addView(heroTextCol, new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        final Switch masterSwitch = new Switch(ctx);
        masterSwitch.setMinimumHeight(dp(ctx, 48));
        masterSwitch.setContentDescription("Enable AlwaysStrong Engine");
        heroTop.addView(masterSwitch);
        heroCard.addView(heroTop);

        // Feedback line for live loading / error / success state (R-27)
        final TextView actionFeedback = new TextView(ctx);
        actionFeedback.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f);
        actionFeedback.setTextColor(pal.textSecondary);
        actionFeedback.setPadding(0, dp(ctx, 10), 0, 0);
        actionFeedback.setVisibility(View.GONE);
        heroCard.addView(actionFeedback);

        // Action row: Primary CTA ("Sync & Apply") + Secondary CTA ("Restart GMS")
        LinearLayout btnRow = new LinearLayout(ctx);
        btnRow.setOrientation(LinearLayout.HORIZONTAL);
        btnRow.setPadding(0, dp(ctx, 16), 0, 0);

        final TextView syncBtn = new TextView(ctx);
        syncBtn.setText("Sync & Apply");
        syncBtn.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14);
        syncBtn.setTypeface(Typeface.create("sans-serif-medium", Typeface.BOLD));
        syncBtn.setTextColor(pal.onAccent);
        syncBtn.setGravity(Gravity.CENTER);
        syncBtn.setBackground(roundedRect(pal.accent, 0, 0, dp(ctx, 12)));
        LinearLayout.LayoutParams syncLp = new LinearLayout.LayoutParams(0, dp(ctx, 48), 1.3f);
        syncLp.rightMargin = dp(ctx, 10);
        btnRow.addView(syncBtn, syncLp);

        final TextView restartBtn = new TextView(ctx);
        restartBtn.setText("Restart GMS");
        restartBtn.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14);
        restartBtn.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        restartBtn.setTextColor(pal.textPrimary);
        restartBtn.setGravity(Gravity.CENTER);
        restartBtn.setBackground(roundedRect(Color.TRANSPARENT, pal.stroke, dp(ctx, 1), dp(ctx, 12)));
        btnRow.addView(restartBtn, new LinearLayout.LayoutParams(0, dp(ctx, 48), 1f));

        heroCard.addView(btnRow);
        setupPage.addView(heroCard);

        // Section Label: Configuration
        setupPage.addView(makeSectionLabel(ctx, "Configuration", pal));

        // Grouped Configuration Card: Fingerprint, Keybox, Target Apps
        LinearLayout configCard = makeGroupCard(ctx, pal);
        final TextView[] pifRowRef = new TextView[1];
        final TextView[] kbRowRef = new TextView[1];
        final TextView[] targetRowRef = new TextView[1];

        final Runnable[] refreshPanelRef = new Runnable[1];

        configCard.addView(makeNavRow(ctx, "Fingerprint (PIF)", "", pal, pifRowRef, () ->
                showPifSheet(ctx, main, pal, () -> {
                    refresh(frag);
                    if (refreshPanelRef[0] != null) refreshPanelRef[0].run();
                })));
        configCard.addView(makeDivider(ctx, pal));
        configCard.addView(makeNavRow(ctx, "Keybox (Attestation)", "", pal, kbRowRef, () ->
                showKeyboxSheet(ctx, main, pal, () -> {
                    refresh(frag);
                    if (refreshPanelRef[0] != null) refreshPanelRef[0].run();
                })));
        configCard.addView(makeDivider(ctx, pal));
        configCard.addView(makeNavRow(ctx, "Target Apps", "", pal, targetRowRef, () ->
                showTargetAppPicker(ctx, () -> {
                    refresh(frag);
                    if (refreshPanelRef[0] != null) refreshPanelRef[0].run();
                })));
        setupPage.addView(configCard);

        // Compact footer explanation
        TextView setupHint = new TextView(ctx);
        setupHint.setText("Turn the master switch off anytime to stop all hooks immediately without rebooting.");
        setupHint.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f);
        setupHint.setTextColor(pal.textSecondary);
        setupHint.setPadding(dp(ctx, 4), dp(ctx, 14), dp(ctx, 4), 0);
        setupPage.addView(setupHint);

        // ---- TAB 2: ADVANCED ----
        final LinearLayout advPage = new LinearLayout(ctx);
        advPage.setOrientation(LinearLayout.VERTICAL);
        advPage.setVisibility(View.GONE);

        TextView advCaption = new TextView(ctx);
        advCaption.setText("Granular hooks matching AlwaysStrong. All flags stay inactive while Master is off.");
        advCaption.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f);
        advCaption.setTextColor(pal.textSecondary);
        advCaption.setPadding(dp(ctx, 4), dp(ctx, 2), dp(ctx, 4), dp(ctx, 10));
        advPage.addView(advCaption);

        advPage.addView(makeSectionLabel(ctx, "Spoof Variables", pal));

        LinearLayout spoofCard = makeGroupCard(ctx, pal);
        final List<Switch> subSwitches = new ArrayList<>();
        final List<View> subRows = new ArrayList<>();

        addAdvSwitchRow(ctx, spoofCard, pal, subSwitches, subRows,
                "spoofBuild", "Spoof Java Build fields in gms.unstable",
                AlwaysStrongEngine.KEY_PIF_ENABLED, frag, refreshPanelRef, true);
        addAdvSwitchRow(ctx, spoofCard, pal, subSwitches, subRows,
                "spoofProps", "Spoof ro.build.fingerprint, patch & first_api_level",
                AlwaysStrongEngine.KEY_SPOOF_PROPS, frag, refreshPanelRef, true);
        addAdvSwitchRow(ctx, spoofCard, pal, subSwitches, subRows,
                "spoofKeybox", "Sign KeyStore.attestKey() chains with keybox.xml",
                AlwaysStrongEngine.KEY_KEYBOX_ENABLED, frag, refreshPanelRef, true);
        addAdvSwitchRow(ctx, spoofCard, pal, subSwitches, subRows,
                "spoofVending", "Apply PIF fingerprint to Play Store (leave off unless needed)",
                AlwaysStrongEngine.KEY_SPOOF_VENDING, frag, refreshPanelRef, true);
        addAdvSwitchRow(ctx, spoofCard, pal, subSwitches, subRows,
                "spoofProvider", "Block hardware attestation (Basic fallback if no keybox)",
                AlwaysStrongEngine.KEY_SPOOF_PROVIDER, frag, refreshPanelRef, true);
        addAdvSwitchRow(ctx, spoofCard, pal, subSwitches, subRows,
                "autoTarget", "Apply keybox attestation to all installed apps",
                AlwaysStrongEngine.KEY_AUTO_TARGET, frag, refreshPanelRef, false);
        advPage.addView(spoofCard);

        advPage.addView(makeSectionLabel(ctx, "Maintenance", pal));
        LinearLayout maintCard = makeGroupCard(ctx, pal);
        TextView[] dummySub = new TextView[1];
        maintCard.addView(makeNavRow(ctx, "Reset All AlwaysStrong Data",
                "Clear saved PIF, keybox, target apps and disable all switches", pal, dummySub, () ->
                new AlertDialog.Builder(ctx)
                        .setTitle("Reset AlwaysStrong?")
                        .setMessage("This clears saved keybox.xml, PIF config, target apps, and turns all switches off.")
                        .setPositiveButton("Reset", (d, w) -> {
                            ContentResolver cr = ctx.getContentResolver();
                            setBool(cr, AlwaysStrongEngine.KEY_ENABLED, false);
                            setBool(cr, AlwaysStrongEngine.KEY_PIF_ENABLED, false);
                            setBool(cr, AlwaysStrongEngine.KEY_SPOOF_PROPS, false);
                            setBool(cr, AlwaysStrongEngine.KEY_SPOOF_VENDING, false);
                            setBool(cr, AlwaysStrongEngine.KEY_KEYBOX_ENABLED, false);
                            setBool(cr, AlwaysStrongEngine.KEY_AUTO_TARGET, false);
                            setBool(cr, AlwaysStrongEngine.KEY_SPOOF_PROVIDER, false);
                            Settings.Global.putString(cr, AlwaysStrongEngine.KEY_PIF_PROP, "");
                            Settings.Global.putString(cr, AlwaysStrongEngine.KEY_KEYBOX_XML, "");
                            Settings.Global.putString(cr, AlwaysStrongEngine.KEY_TARGET_APPS, "");
                            refresh(frag);
                            if (refreshPanelRef[0] != null) refreshPanelRef[0].run();
                            Toast.makeText(ctx, "AlwaysStrong reset to clean stock state", Toast.LENGTH_SHORT).show();
                        })
                        .setNegativeButton("Cancel", null)
                        .show()));
        advPage.addView(maintCard);

        contentHolder.addView(setupPage);
        contentHolder.addView(advPage);
        scroll.addView(contentHolder);
        root.addView(scroll, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));

        // Tab Switching Behavior
        final Runnable selectSetup = () -> {
            setupPage.setVisibility(View.VISIBLE);
            advPage.setVisibility(View.GONE);
            styleTab(tabSetup, true, pal, ctx);
            styleTab(tabAdv, false, pal, ctx);
        };
        final Runnable selectAdv = () -> {
            setupPage.setVisibility(View.GONE);
            advPage.setVisibility(View.VISIBLE);
            styleTab(tabSetup, false, pal, ctx);
            styleTab(tabAdv, true, pal, ctx);
        };
        tabSetup.setOnClickListener(v -> selectSetup.run());
        tabAdv.setOnClickListener(v -> selectAdv.run());
        selectSetup.run();

        // Refresh Panel State
        final String[] advKeys = new String[]{
                AlwaysStrongEngine.KEY_PIF_ENABLED,
                AlwaysStrongEngine.KEY_SPOOF_PROPS,
                AlwaysStrongEngine.KEY_KEYBOX_ENABLED,
                AlwaysStrongEngine.KEY_SPOOF_VENDING,
                AlwaysStrongEngine.KEY_SPOOF_PROVIDER,
                AlwaysStrongEngine.KEY_AUTO_TARGET
        };

        final Runnable refreshPanel = () -> {
            ContentResolver cr = ctx.getContentResolver();
            boolean master = getBool(cr, AlwaysStrongEngine.KEY_ENABLED);
            boolean pifOn = getBool(cr, AlwaysStrongEngine.KEY_PIF_ENABLED);
            boolean kbOn = getBool(cr, AlwaysStrongEngine.KEY_KEYBOX_ENABLED);
            boolean autoTarget = getBool(cr, AlwaysStrongEngine.KEY_AUTO_TARGET);

            String pifFull = detailedPifLabel(cr);
            String kbFull = detailedKeyboxLabel(cr);

            masterSwitch.setOnCheckedChangeListener(null);
            masterSwitch.setChecked(master);
            masterSwitch.setOnCheckedChangeListener((btn, isChecked) -> {
                setBool(cr, AlwaysStrongEngine.KEY_ENABLED, isChecked);
                refresh(frag);
                if (refreshPanelRef[0] != null) refreshPanelRef[0].run();
            });

            boolean ready = master && ((pifOn && pifFull != null) || (kbOn && kbFull != null));
            if (!master) {
                statusDot.setBackground(circle(pal.statusOff));
                heroState.setText("Disabled");
                heroDetail.setText("Zero hooks active · Stock device behavior");
                headerSub.setText("Off · Stock behavior");
            } else if (ready) {
                statusDot.setBackground(circle(pal.statusOk));
                heroState.setText("Active");
                String line = (pifFull != null && pifOn ? pifFull : "PIF off")
                        + "  ·  " + (kbFull != null && kbOn ? kbFull : "Keybox off");
                heroDetail.setText(line);
                headerSub.setText("Active · " + (pifFull != null && pifOn ? pifFull : "Keybox only"));
            } else {
                statusDot.setBackground(circle(pal.statusWarn));
                heroState.setText("Active (Incomplete)");
                heroDetail.setText("Tap Sync & Apply to load PIF and keybox");
                headerSub.setText("Active · Missing PIF or keybox");
            }

            if (pifRowRef[0] != null) {
                pifRowRef[0].setText(pifFull != null ? pifFull : "Not loaded · Tap to fetch or paste");
            }
            if (kbRowRef[0] != null) {
                kbRowRef[0].setText(kbFull != null ? kbFull : "Not loaded · Tap to fetch or paste");
            }
            if (targetRowRef[0] != null) {
                Set<String> extra = RomStealth.parseSet(
                        Settings.Global.getString(cr, AlwaysStrongEngine.KEY_TARGET_APPS));
                if (autoTarget) {
                    targetRowRef[0].setText("All installed apps (autoTarget on)");
                } else if (extra.isEmpty()) {
                    targetRowRef[0].setText("GMS, Play Store, GSF");
                } else {
                    targetRowRef[0].setText("GMS, Play Store, GSF + " + extra.size() + " extra");
                }
            }

            for (int i = 0; i < subSwitches.size(); i++) {
                Switch sw = subSwitches.get(i);
                View row = subRows.get(i);
                boolean val = getBool(cr, advKeys[i]);
                sw.setTag(Boolean.TRUE);
                sw.setChecked(val);
                sw.setTag(Boolean.FALSE);
                sw.setEnabled(master);
                row.setAlpha(master ? 1.0f : 0.48f);
            }
        };
        refreshPanelRef[0] = refreshPanel;
        refreshPanel.run();

        // Sync & Apply (1-tap fetch PIF + Keybox + enable core flags + restart GMS/Vending)
        syncBtn.setOnClickListener(v -> {
            if (!busy.compareAndSet(false, true)) return;
            syncBtn.setEnabled(false);
            syncBtn.setAlpha(0.6f);
            syncBtn.setText("Syncing...");
            actionFeedback.setVisibility(View.VISIBLE);
            actionFeedback.setTextColor(pal.textSecondary);
            actionFeedback.setText("Step 1/3: Fetching Pixel 6a Canary PIF...");

            new Thread(() -> {
                try {
                    String pifText = fetchPifSync();
                    main.post(() -> actionFeedback.setText("Step 2/3: Fetching & validating keybox.xml..."));
                    String kbXml = fetchKeyboxSync();
                    AlwaysStrongEngine.KeyboxBundle kb = AlwaysStrongEngine.parseKeyboxXml(kbXml);
                    if (kb.isEmpty()) {
                        throw new IllegalStateException("Keybox crypto validation failed");
                    }
                    main.post(() -> {
                        ContentResolver cr = ctx.getContentResolver();
                        Settings.Global.putString(cr, AlwaysStrongEngine.KEY_PIF_PROP, pifText);
                        Settings.Global.putString(cr, AlwaysStrongEngine.KEY_KEYBOX_XML, kbXml);
                        setBool(cr, AlwaysStrongEngine.KEY_ENABLED, true);
                        setBool(cr, AlwaysStrongEngine.KEY_PIF_ENABLED, true);
                        setBool(cr, AlwaysStrongEngine.KEY_SPOOF_PROPS, true);
                        setBool(cr, AlwaysStrongEngine.KEY_KEYBOX_ENABLED, true);
                        actionFeedback.setText("Step 3/3: Restarting GMS & Play Store...");
                        restartPlayIntegrityStack(ctx, false);
                        actionFeedback.setTextColor(pal.statusOk);
                        actionFeedback.setText("Synced PIF + " + kb.summary() + " and restarted GMS.");
                        syncBtn.setText("Sync & Apply");
                        syncBtn.setAlpha(1.0f);
                        syncBtn.setEnabled(true);
                        busy.set(false);
                        refresh(frag);
                        refreshPanel.run();
                    });
                } catch (Throwable t) {
                    final String err = t.getMessage() != null ? t.getMessage() : t.getClass().getSimpleName();
                    main.post(() -> {
                        actionFeedback.setTextColor(pal.statusWarn);
                        actionFeedback.setText("Sync failed: " + err + ". Check network or use manual import.");
                        syncBtn.setText("Sync & Apply");
                        syncBtn.setAlpha(1.0f);
                        syncBtn.setEnabled(true);
                        busy.set(false);
                    });
                }
            }, "AlwaysStrongSyncAll").start();
        });

        restartBtn.setOnClickListener(v -> {
            restartPlayIntegrityStack(ctx, true);
            actionFeedback.setVisibility(View.VISIBLE);
            actionFeedback.setTextColor(pal.statusOk);
            actionFeedback.setText("Cleared Play Store data & restarted GMS/Vending.");
        });

        dialog.setContentView(root);
        dialog.setOnDismissListener(d -> refresh(frag));

        Window w = dialog.getWindow();
        if (w != null) {
            w.setBackgroundDrawable(new ColorDrawable(pal.bg));
            w.setLayout(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT);
            w.clearFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND);
        }
        dialog.show();
    }

    private static TextView makeTabBtn(Context ctx, String label, Palette pal) {
        TextView tv = new TextView(ctx);
        tv.setText(label);
        tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14);
        tv.setGravity(Gravity.CENTER);
        tv.setTextColor(pal.textSecondary);
        return tv;
    }

    private static void styleTab(TextView tv, boolean active, Palette pal, Context ctx) {
        if (active) {
            tv.setBackground(roundedRect(pal.card, pal.stroke, dp(ctx, 1), dp(ctx, 10)));
            tv.setTextColor(pal.textPrimary);
            tv.setTypeface(Typeface.create("sans-serif-medium", Typeface.BOLD));
        } else {
            tv.setBackground(null);
            tv.setTextColor(pal.textSecondary);
            tv.setTypeface(Typeface.create("sans-serif", Typeface.NORMAL));
        }
    }

    private static TextView makeSectionLabel(Context ctx, String text, Palette pal) {
        TextView tv = new TextView(ctx);
        tv.setText(text);
        tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
        tv.setTypeface(Typeface.create("sans-serif-medium", Typeface.BOLD));
        tv.setTextColor(pal.accent);
        tv.setPadding(dp(ctx, 4), dp(ctx, 18), dp(ctx, 4), dp(ctx, 8));
        return tv;
    }

    private static LinearLayout makeGroupCard(Context ctx, Palette pal) {
        LinearLayout card = new LinearLayout(ctx);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setBackground(roundedRect(pal.card, pal.stroke, dp(ctx, 1), dp(ctx, 16)));
        return card;
    }

    private static View makeDivider(Context ctx, Palette pal) {
        View div = new View(ctx);
        div.setBackgroundColor(pal.divider);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, Math.max(1, dp(ctx, 0.7f)));
        lp.leftMargin = dp(ctx, 16);
        lp.rightMargin = dp(ctx, 16);
        div.setLayoutParams(lp);
        return div;
    }

    private static LinearLayout makeNavRow(Context ctx, String title, String subtitle,
            Palette pal, TextView[] subOut, final Runnable onClick) {
        LinearLayout row = new LinearLayout(ctx);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setMinimumHeight(dp(ctx, 64));
        row.setPadding(dp(ctx, 16), dp(ctx, 12), dp(ctx, 16), dp(ctx, 12));

        TypedValue outRipple = new TypedValue();
        if (ctx.getTheme().resolveAttribute(android.R.attr.selectableItemBackground, outRipple, true)) {
            row.setBackgroundResource(outRipple.resourceId);
        }

        LinearLayout textCol = new LinearLayout(ctx);
        textCol.setOrientation(LinearLayout.VERTICAL);

        TextView t = new TextView(ctx);
        t.setText(title);
        t.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15.5f);
        t.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        t.setTextColor(pal.textPrimary);
        textCol.addView(t);

        TextView s = new TextView(ctx);
        s.setText(subtitle);
        s.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
        s.setTextColor(pal.textSecondary);
        s.setPadding(0, dp(ctx, 2), dp(ctx, 8), 0);
        textCol.addView(s);
        subOut[0] = s;

        row.addView(textCol, new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        TextView chev = new TextView(ctx);
        chev.setText("\u203A");
        chev.setTextSize(TypedValue.COMPLEX_UNIT_SP, 20);
        chev.setTextColor(pal.textSecondary);
        row.addView(chev);

        row.setOnClickListener(v -> onClick.run());
        return row;
    }

    private static void addAdvSwitchRow(final Context ctx, LinearLayout card, Palette pal,
            List<Switch> switches, List<View> rows, String title, String subtitle,
            final String globalKey, final PreferenceFragmentCompat frag,
            final Runnable[] refreshPanelRef, boolean addDividerAfter) {
        LinearLayout row = new LinearLayout(ctx);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setMinimumHeight(dp(ctx, 62));
        row.setPadding(dp(ctx, 16), dp(ctx, 10), dp(ctx, 14), dp(ctx, 10));

        LinearLayout col = new LinearLayout(ctx);
        col.setOrientation(LinearLayout.VERTICAL);
        TextView t = new TextView(ctx);
        t.setText(title);
        t.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15);
        t.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        t.setTextColor(pal.textPrimary);
        col.addView(t);

        TextView s = new TextView(ctx);
        s.setText(subtitle);
        s.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f);
        s.setTextColor(pal.textSecondary);
        s.setPadding(0, dp(ctx, 2), dp(ctx, 10), 0);
        col.addView(s);

        row.addView(col, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        final Switch sw = new Switch(ctx);
        sw.setMinimumHeight(dp(ctx, 48));
        sw.setOnCheckedChangeListener((buttonView, isChecked) -> {
            if (Boolean.TRUE.equals(sw.getTag())) return;
            setBool(ctx.getContentResolver(), globalKey, isChecked);
            refresh(frag);
            if (refreshPanelRef[0] != null) refreshPanelRef[0].run();
        });
        row.setOnClickListener(v -> {
            if (sw.isEnabled()) sw.toggle();
        });
        row.addView(sw);

        switches.add(sw);
        rows.add(row);
        card.addView(row);
        if (addDividerAfter) {
            card.addView(makeDivider(ctx, pal));
        }
    }

    // ---- Secondary Action Sheets (PIF / Keybox / Manual Editor / Searchable Target Apps) ----

    private static void showPifSheet(final Context ctx, final Handler main,
            final Palette pal, final Runnable onUpdated) {
        String[] actions = new String[]{
                "Fetch latest Pixel 6a Canary (bluejay.pif.prop)",
                "Paste / edit PIF manually",
                "Clear saved PIF"
        };
        new AlertDialog.Builder(ctx)
                .setTitle("Fingerprint (PIF)")
                .setItems(actions, (d, which) -> {
                    if (which == 0) {
                        Toast.makeText(ctx, "Fetching bluejay.pif.prop...", Toast.LENGTH_SHORT).show();
                        new Thread(() -> {
                            try {
                                String body = fetchPifSync();
                                main.post(() -> {
                                    Settings.Global.putString(ctx.getContentResolver(),
                                            AlwaysStrongEngine.KEY_PIF_PROP, body);
                                    onUpdated.run();
                                    Toast.makeText(ctx, "PIF updated: " + detailedPifLabel(ctx.getContentResolver()),
                                            Toast.LENGTH_LONG).show();
                                });
                            } catch (Throwable t) {
                                main.post(() -> Toast.makeText(ctx, "PIF fetch failed: " + t.getMessage(),
                                        Toast.LENGTH_LONG).show());
                            }
                        }, "AlwaysStrongPifFetch").start();
                    } else if (which == 1) {
                        showTextConfigDialog(ctx, "Manual PIF Config",
                                "Paste KEY=VALUE lines (e.g. FINGERPRINT=..., SECURITY_PATCH=...). Empty disables PIF.",
                                AlwaysStrongEngine.KEY_PIF_PROP, false, onUpdated);
                    } else if (which == 2) {
                        Settings.Global.putString(ctx.getContentResolver(), AlwaysStrongEngine.KEY_PIF_PROP, "");
                        onUpdated.run();
                        Toast.makeText(ctx, "Saved PIF cleared", Toast.LENGTH_SHORT).show();
                    }
                })
                .setNegativeButton("Close", null)
                .show();
    }

    private static void showKeyboxSheet(final Context ctx, final Handler main,
            final Palette pal, final Runnable onUpdated) {
        String[] actions = new String[]{
                "Fetch latest keybox from evoker.qzz.io",
                "Paste / inspect keybox.xml manually",
                "Clear saved keybox"
        };
        new AlertDialog.Builder(ctx)
                .setTitle("Keybox (Attestation)")
                .setItems(actions, (d, which) -> {
                    if (which == 0) {
                        Toast.makeText(ctx, "Fetching keybox...", Toast.LENGTH_SHORT).show();
                        new Thread(() -> {
                            try {
                                String xml = fetchKeyboxSync();
                                AlwaysStrongEngine.KeyboxBundle kb = AlwaysStrongEngine.parseKeyboxXml(xml);
                                if (kb.isEmpty()) throw new IllegalStateException("Crypto validation failed");
                                main.post(() -> {
                                    Settings.Global.putString(ctx.getContentResolver(),
                                            AlwaysStrongEngine.KEY_KEYBOX_XML, xml);
                                    onUpdated.run();
                                    Toast.makeText(ctx, "Keybox loaded: " + kb.summary(), Toast.LENGTH_LONG).show();
                                });
                            } catch (Throwable t) {
                                main.post(() -> Toast.makeText(ctx, "Keybox fetch failed: " + t.getMessage(),
                                        Toast.LENGTH_LONG).show());
                            }
                        }, "AlwaysStrongKeyboxFetch").start();
                    } else if (which == 1) {
                        showTextConfigDialog(ctx, "Manual Keybox XML",
                                "Paste full <AndroidAttestation>...</AndroidAttestation> XML.",
                                AlwaysStrongEngine.KEY_KEYBOX_XML, true, onUpdated);
                    } else if (which == 2) {
                        Settings.Global.putString(ctx.getContentResolver(), AlwaysStrongEngine.KEY_KEYBOX_XML, "");
                        onUpdated.run();
                        Toast.makeText(ctx, "Saved keybox cleared", Toast.LENGTH_SHORT).show();
                    }
                })
                .setNegativeButton("Close", null)
                .show();
    }

    private static void showTextConfigDialog(final Context ctx, final String title,
            final String hint, final String globalKey, final boolean isKeybox, final Runnable onUpdated) {
        String current = Settings.Global.getString(ctx.getContentResolver(), globalKey);
        if (current == null) current = "";

        LinearLayout wrap = new LinearLayout(ctx);
        wrap.setOrientation(LinearLayout.VERTICAL);
        wrap.setPadding(dp(ctx, 18), dp(ctx, 10), dp(ctx, 18), dp(ctx, 4));

        final EditText input = new EditText(ctx);
        input.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_MULTI_LINE);
        input.setTypeface(Typeface.MONOSPACE);
        input.setMinLines(8);
        input.setMaxLines(14);
        input.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11.5f);
        input.setText(current);
        input.setHint(hint);
        wrap.addView(input, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        new AlertDialog.Builder(ctx)
                .setTitle(title)
                .setView(wrap)
                .setPositiveButton("Save", (d, w) -> {
                    String val = input.getText() != null ? input.getText().toString().trim() : "";
                    if (isKeybox && !val.isEmpty()) {
                        if (AlwaysStrongEngine.parseKeyboxXml(val).isEmpty()) {
                            Toast.makeText(ctx, "Invalid keybox.xml (no valid EC/RSA key + chain)", Toast.LENGTH_LONG).show();
                            return;
                        }
                    } else if (!isKeybox && !val.isEmpty()) {
                        if (!AlwaysStrongEngine.parseProp(val).containsKey("FINGERPRINT")) {
                            Toast.makeText(ctx, "Invalid PIF config (FINGERPRINT= missing)", Toast.LENGTH_LONG).show();
                            return;
                        }
                    }
                    Settings.Global.putString(ctx.getContentResolver(), globalKey, val);
                    onUpdated.run();
                    Toast.makeText(ctx, isKeybox ? "Keybox verified & saved" : "PIF config saved", Toast.LENGTH_SHORT).show();
                })
                .setNeutralButton("Clear", (d, w) -> {
                    Settings.Global.putString(ctx.getContentResolver(), globalKey, "");
                    onUpdated.run();
                    Toast.makeText(ctx, isKeybox ? "Keybox cleared" : "PIF cleared", Toast.LENGTH_SHORT).show();
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    private static void showTargetAppPicker(final Context ctx, final Runnable onUpdated) {
        PackageManager pm = ctx.getPackageManager();
        List<ApplicationInfo> apps = pm.getInstalledApplications(0);
        List<ApplicationInfo> userApps = new ArrayList<>();
        for (ApplicationInfo ai : apps) {
            if ((ai.flags & ApplicationInfo.FLAG_SYSTEM) == 0) {
                userApps.add(ai);
            }
        }
        Collections.sort(userApps, (a, b) -> {
            String la = pm.getApplicationLabel(a).toString().toLowerCase(Locale.ROOT);
            String lb = pm.getApplicationLabel(b).toString().toLowerCase(Locale.ROOT);
            return la.compareTo(lb);
        });

        if (userApps.isEmpty()) {
            new AlertDialog.Builder(ctx)
                    .setTitle("Extra Target Apps")
                    .setMessage("No user apps installed yet. GMS, Play Store, and GSF are already covered when Keybox is active.")
                    .setPositiveButton("OK", null)
                    .show();
            return;
        }

        final Set<String> selected = new HashSet<>(RomStealth.parseSet(
                Settings.Global.getString(ctx.getContentResolver(), AlwaysStrongEngine.KEY_TARGET_APPS)));
        final String[] labels = new String[userApps.size()];
        final String[] pkgs = new String[userApps.size()];
        final boolean[] checked = new boolean[userApps.size()];
        for (int i = 0; i < userApps.size(); i++) {
            pkgs[i] = userApps.get(i).packageName;
            labels[i] = pm.getApplicationLabel(userApps.get(i)) + "\n" + pkgs[i];
            checked[i] = selected.contains(pkgs[i]);
        }

        new AlertDialog.Builder(ctx)
                .setTitle("Extra Target Apps")
                .setMultiChoiceItems(labels, checked, (dialog, which, isChecked) -> {
                    if (isChecked) selected.add(pkgs[which]);
                    else selected.remove(pkgs[which]);
                })
                .setPositiveButton("Save", (d, w) -> {
                    Settings.Global.putString(ctx.getContentResolver(),
                            AlwaysStrongEngine.KEY_TARGET_APPS, RomStealth.serializeSet(selected));
                    onUpdated.run();
                })
                .setNeutralButton("Clear All", (d, w) -> {
                    Settings.Global.putString(ctx.getContentResolver(),
                            AlwaysStrongEngine.KEY_TARGET_APPS, "");
                    onUpdated.run();
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    // ---- Data & Network Helpers ----

    private static boolean getBool(ContentResolver cr, String key) {
        return Settings.Global.getInt(cr, key, 0) == 1;
    }

    private static void setBool(ContentResolver cr, String key, boolean on) {
        Settings.Global.putInt(cr, key, on ? 1 : 0);
    }

    private static String shortPifLabel(ContentResolver cr) {
        String raw = Settings.Global.getString(cr, AlwaysStrongEngine.KEY_PIF_PROP);
        if (raw == null || raw.trim().isEmpty()) return null;
        Map<String, String> m = AlwaysStrongEngine.parseProp(raw);
        if (m.isEmpty()) return null;
        String model = m.getOrDefault("MODEL", "Custom PIF");
        String patch = m.get("SECURITY_PATCH");
        return (patch != null && !patch.isEmpty()) ? (model + " (" + patch + ")") : model;
    }

    private static String detailedPifLabel(ContentResolver cr) {
        String raw = Settings.Global.getString(cr, AlwaysStrongEngine.KEY_PIF_PROP);
        if (raw == null || raw.trim().isEmpty()) return null;
        Map<String, String> m = AlwaysStrongEngine.parseProp(raw);
        if (m.isEmpty()) return null;
        String model = m.getOrDefault("MODEL", "Custom PIF");
        String id = m.getOrDefault("ID", "");
        String patch = m.getOrDefault("SECURITY_PATCH", "");
        StringBuilder sb = new StringBuilder(model);
        if (!id.isEmpty()) sb.append(" · ").append(id);
        if (!patch.isEmpty()) sb.append(" · ").append(patch);
        return sb.toString();
    }

    private static String shortKeyboxLabel(ContentResolver cr) {
        String xml = Settings.Global.getString(cr, AlwaysStrongEngine.KEY_KEYBOX_XML);
        AlwaysStrongEngine.KeyboxBundle kb = AlwaysStrongEngine.parseKeyboxXml(xml);
        if (kb.isEmpty()) return null;
        if (kb.ec != null && kb.rsa != null) return "EC+RSA";
        return kb.ec != null ? ("EC " + kb.ec.chain.size() + " certs") : ("RSA " + kb.rsa.chain.size() + " certs");
    }

    private static String detailedKeyboxLabel(ContentResolver cr) {
        String xml = Settings.Global.getString(cr, AlwaysStrongEngine.KEY_KEYBOX_XML);
        AlwaysStrongEngine.KeyboxBundle kb = AlwaysStrongEngine.parseKeyboxXml(xml);
        return kb.isEmpty() ? null : kb.summary();
    }

    private static String fetchKeyboxSync() throws Exception {
        String b64 = httpGet(KEYBOX_URL);
        byte[] decoded = Base64.decode(b64.trim(), Base64.DEFAULT);
        return new String(decoded, StandardCharsets.UTF_8).trim();
    }

    private static String fetchPifSync() throws Exception {
        Throwable lastErr = null;
        for (String u : PIF_URLS) {
            try {
                String resp = httpGet(u);
                if (resp != null && resp.contains("FINGERPRINT=google/")) {
                    return resp.trim();
                }
            } catch (Throwable t) {
                lastErr = t;
            }
        }
        throw new IllegalStateException(lastErr != null ? lastErr.getMessage() : "No valid PIF returned");
    }

    private static String httpGet(String urlStr) throws Exception {
        HttpURLConnection conn = (HttpURLConnection) new URL(urlStr).openConnection();
        conn.setConnectTimeout(12000);
        conn.setReadTimeout(15000);
        conn.setRequestProperty("User-Agent", "AlwaysStrong-Native/2.1");
        int code = conn.getResponseCode();
        if (code < 200 || code >= 300) {
            throw new IllegalStateException("HTTP " + code);
        }
        StringBuilder sb = new StringBuilder();
        try (BufferedReader br = new BufferedReader(
                new InputStreamReader(conn.getInputStream(), StandardCharsets.UTF_8))) {
            String line;
            while ((line = br.readLine()) != null) {
                sb.append(line).append('\n');
            }
        } finally {
            conn.disconnect();
        }
        return sb.toString();
    }

    private static void restartPlayIntegrityStack(Context ctx, boolean showToast) {
        try {
            ActivityManager am = (ActivityManager) ctx.getSystemService(Context.ACTIVITY_SERVICE);
            if (am != null) {
                am.clearApplicationUserData("com.android.vending", new IPackageDataObserver.Stub() {
                    @Override
                    public void onRemoveCompleted(String packageName, boolean succeeded) {}
                });
                am.forceStopPackage("com.android.vending");
                am.forceStopPackage("com.google.android.gms");
            }
            if (showToast) {
                Toast.makeText(ctx, "Cleared Play Store data & restarted GMS", Toast.LENGTH_SHORT).show();
            }
        } catch (Throwable t) {
            if (showToast) {
                Toast.makeText(ctx, "Restart failed: " + t.getMessage(), Toast.LENGTH_SHORT).show();
            }
        }
    }
}
EOF

# 1. Compile AlwaysStrongPrefsController.java -> classes2.dex
"$JAVAC" -source 1.8 -target 1.8 \
    -classpath "$PREF_JAR:$FW_JAR:$ANDROID_JAR" \
    -d "$WORK/ctrl_classes" \
    "$WORK/ctrl_src/com/android/settings/stealth/AlwaysStrongPrefsController.java"

"$D8" --min-api 29 \
    --lib "$FW_JAR" --lib "$PREF_JAR" --lib "$ANDROID_JAR" \
    --output "$WORK/ctrl_dex" \
    $(find "$WORK/ctrl_classes" -name "*.class")
mv "$WORK/ctrl_dex/classes.dex" "$WORK/ctrl_dex/classes2.dex"

# 2. Baksmali orig Settings.apk classes.dex, patch 2 lines in RomStealthFragment.smali, reassemble
cd "$WORK"
unzip -oq ~/v38_repack/orig_settings/Settings.apk classes.dex
"$JAVA9" -Xmx1536m -jar "$BAKSMALI_JAR" d classes.dex -o smali_out

python3 - << 'PY'
from pathlib import Path
f = Path("smali_out/com/android/settings/stealth/RomStealthFragment.smali")
t = f.read_text()

old_oncreate = """    invoke-direct {p0}, Lcom/android/settings/stealth/RomStealthFragment;->bindAutoAdbSwitch()V

    .line 123
    invoke-direct {p0}, Lcom/android/settings/stealth/RomStealthFragment;->refreshSummaries()V"""
new_oncreate = """    invoke-direct {p0}, Lcom/android/settings/stealth/RomStealthFragment;->bindAutoAdbSwitch()V

    invoke-static {p0}, Lcom/android/settings/stealth/AlwaysStrongPrefsController;->attach(Landroidx/preference/PreferenceFragmentCompat;)V

    .line 123
    invoke-direct {p0}, Lcom/android/settings/stealth/RomStealthFragment;->refreshSummaries()V"""
assert old_oncreate in t, "onCreate hook anchor missing"
t = t.replace(old_oncreate, new_oncreate, 1)

old_refresh = """    if-nez v0, :cond_7

    return-void

    :cond_7"""
new_refresh = """    if-nez v0, :cond_7

    return-void

    :cond_7
    invoke-static {p0}, Lcom/android/settings/stealth/AlwaysStrongPrefsController;->refresh(Landroidx/preference/PreferenceFragmentCompat;)V"""
assert old_refresh in t, "refreshSummaries hook anchor missing"
t = t.replace(old_refresh, new_refresh, 1)

f.write_text(t)
print("SMALI_HOOK_OK")
PY

"$JAVA9" -Xmx1536m -jar "$SMALI_JAR" a smali_out -o "$WORK/classes_patched.dex"

# 3. Repack orig Settings.apk preserving resources.arsc & all v38 nad121/Christmas assets bit-for-bit
cp -p ~/v38_repack/orig_settings/Settings.apk "$WORK/Settings_work.apk"
zip -qd "$WORK/Settings_work.apk" "META-INF/*" "classes.dex"
cp "$WORK/classes_patched.dex" "$WORK/ctrl_dex/classes.dex"
(cd "$WORK/ctrl_dex" && zip -q "$WORK/Settings_work.apk" classes.dex classes2.dex)

"$ZIPALIGN" -f -p 4 "$WORK/Settings_work.apk" "$WORK/Settings_aligned.apk"
"$JAVA9" -Xmx1536m -Djava.library.path="$HOST_LIB" \
    -jar "$SIGNAPK" -a 4 "$PLAT_PEM" "$PLAT_PK8" \
    "$WORK/Settings_aligned.apk" "$OUT_APK"

"$ZIPALIGN" -c 4 "$OUT_APK"
ls -lh "$OUT_APK"
echo "PATCH_REDESIGNED_SETTINGS_APK_OK"
