package com.android.settings.stealth;

import android.app.Activity;
import android.content.Context;
import android.content.res.Configuration;
import android.content.res.Resources;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.GradientDrawable;
import android.os.SystemProperties;
import android.provider.Settings;
import android.util.TypedValue;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowManager;
import android.widget.TextView;
import android.widget.Toolbar;

import androidx.preference.PreferenceViewHolder;
import androidx.recyclerview.widget.RecyclerView;

/**
 * Eliminates Activity transition flashes, enforces cohesive Christmas MD3 surfaces,
 * and overhauls About Phone header tiles and grouped preference rows.
 */
public final class SettingsUiPolish {
    private static final int DARK_BG = 0xFF130B0C;
    private static final int DARK_CARD = 0xFF1E1315;
    private static final int DARK_CARD_BORDER = 0xFF3A2428;
    private static final int DARK_GREEN_CARD = 0xFF12231B;
    private static final int DARK_GREEN_BORDER = 0xFF285941;
    private static final int DARK_ROW = 0xFF1B1113;
    private static final int DARK_ROW_BORDER = 0xFF2F1D21;

    private static final int LIGHT_BG = 0xFFFDF8F6;
    private static final int LIGHT_CARD = 0xFFF5ECE8;
    private static final int LIGHT_CARD_BORDER = 0xFFE3D3CC;
    private static final int LIGHT_GREEN_CARD = 0xFFE6F4EC;
    private static final int LIGHT_GREEN_BORDER = 0xFF9ACBB0;
    private static final int LIGHT_ROW = 0xFFFFFFFF;
    private static final int LIGHT_ROW_BORDER = 0xFFEAE0DC;

    private static final int TAG_ABOUT_STYLED = 0x52534142;

    private SettingsUiPolish() {}

    private static boolean isDark(Context ctx) {
        if (ctx == null) return true;
        int mode = ctx.getResources().getConfiguration().uiMode & Configuration.UI_MODE_NIGHT_MASK;
        return mode == Configuration.UI_MODE_NIGHT_YES;
    }

    private static int surfaceBg(Context ctx) {
        return isDark(ctx) ? DARK_BG : LIGHT_BG;
    }

    private static int dp(Context ctx, int d) {
        return Math.round(TypedValue.applyDimension(
                TypedValue.COMPLEX_UNIT_DIP, d, ctx.getResources().getDisplayMetrics()));
    }

    private static float dpf(Context ctx, float d) {
        return TypedValue.applyDimension(
                TypedValue.COMPLEX_UNIT_DIP, d, ctx.getResources().getDisplayMetrics());
    }

    private static GradientDrawable makeRoundedCard(Context ctx, int fill, int stroke, float radiusDp) {
        GradientDrawable gd = new GradientDrawable();
        gd.setShape(GradientDrawable.RECTANGLE);
        gd.setColor(fill);
        gd.setCornerRadius(dpf(ctx, radiusDp));
        gd.setStroke(Math.max(1, dp(ctx, 1)), stroke);
        return gd;
    }

    private static View findByName(Activity act, String idName) {
        if (act == null) return null;
        int id = act.getResources().getIdentifier(idName, "id", act.getPackageName());
        return id != 0 ? act.findViewById(id) : null;
    }

    private static void applyWindowSurface(Activity act) {
        if (act == null) return;
        final int bg = surfaceBg(act);
        try {
            Window w = act.getWindow();
            if (w != null) {
                w.clearFlags(WindowManager.LayoutParams.FLAG_SHOW_WALLPAPER);
                w.setBackgroundDrawable(new ColorDrawable(bg));
                w.setStatusBarColor(bg);
                w.setNavigationBarColor(bg);
            }
        } catch (Throwable ignored) {}
    }

    public static void applyHomepage(Activity act) {
        if (act == null) return;
        applyWindowSurface(act);
        final int bg = surfaceBg(act);
        try {
            View root = findByName(act, "settings_homepage_container");
            if (root != null) root.setBackgroundColor(bg);

            for (String cardId : new String[]{"nad_card_about", "nad_card_system"}) {
                View card = findByName(act, cardId);
                if (card != null) {
                    card.setMinimumHeight(dp(act, 52));
                    card.setPadding(dp(act, 16), dp(act, 11), dp(act, 14), dp(act, 11));
                }
            }
        } catch (Throwable ignored) {}
    }

    public static void applySubpage(Activity act) {
        if (act == null) return;
        applyWindowSurface(act);
        final int bg = surfaceBg(act);
        try {
            View cp = findByName(act, "content_parent");
            if (cp != null) cp.setBackgroundColor(bg);

            View hdr = findByName(act, "nad58_header_wrap");
            if (hdr != null) hdr.setBackgroundColor(bg);

            View tb = findByName(act, "action_bar");
            if (tb instanceof Toolbar) {
                ViewGroup.LayoutParams lp = tb.getLayoutParams();
                if (lp != null) {
                    lp.height = dp(act, 48);
                    tb.setLayoutParams(lp);
                }
            }

            View titleView = findByName(act, "nad58_page_title");
            if (titleView instanceof TextView) {
                TextView tv = (TextView) titleView;
                tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 24f);
                tv.setPadding(dp(act, 20), 0, dp(act, 20), dp(act, 10));
            }

            View cf = findByName(act, "content_frame");
            if (cf != null) {
                cf.setBackgroundColor(bg);
                cf.setPadding(0, dp(act, 2), 0, 0);
            }
        } catch (Throwable ignored) {}
    }

    private static void stylePreferenceRow(View child, boolean dark) {
        if (child == null) return;
        Context ctx = child.getContext();
        if (ctx == null) return;
        // Skip the custom About header itself
        int heroId = ctx.getResources().getIdentifier("about_hero_card", "id", ctx.getPackageName());
        if (heroId != 0 && child.findViewById(heroId) != null) return;

        try {
            ViewGroup.LayoutParams lp = child.getLayoutParams();
            if (lp instanceof ViewGroup.MarginLayoutParams) {
                ViewGroup.MarginLayoutParams mlp = (ViewGroup.MarginLayoutParams) lp;
                int h = dp(ctx, 14);
                int v = dp(ctx, 4);
                if (mlp.leftMargin != h || mlp.rightMargin != h || mlp.topMargin != v || mlp.bottomMargin != v) {
                    mlp.setMargins(h, v, h, v);
                    child.setLayoutParams(mlp);
                }
            }
            child.setMinimumHeight(dp(ctx, 56));
            child.setPadding(dp(ctx, 16), dp(ctx, 11), dp(ctx, 16), dp(ctx, 11));
            child.setBackground(makeRoundedCard(
                    ctx,
                    dark ? DARK_ROW : LIGHT_ROW,
                    dark ? DARK_ROW_BORDER : LIGHT_ROW_BORDER,
                    16f));

            TextView title = child.findViewById(android.R.id.title);
            if (title != null) {
                title.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14.5f);
                title.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
                title.setTextColor(dark ? 0xFFF7ECE8 : 0xFF1D1314);
            }
            TextView summary = child.findViewById(android.R.id.summary);
            if (summary != null) {
                summary.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f);
                summary.setTextColor(dark ? 0xFFB8A2A6 : 0xFF6B5A5D);
            }
        } catch (Throwable ignored) {}
    }

    private static void updateTileTexts(View tile, String labelOverride, String valueOverride, String subOverride, boolean dark, boolean isGreen) {
        if (!(tile instanceof ViewGroup)) return;
        ViewGroup vg = (ViewGroup) tile;
        java.util.ArrayList<TextView> tvs = new java.util.ArrayList<>();
        collectTextViews(vg, tvs);
        if (tvs.size() >= 1) {
            TextView lbl = tvs.get(0);
            if (labelOverride != null) lbl.setText(labelOverride);
            lbl.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11f);
            lbl.setAllCaps(true);
            lbl.setLetterSpacing(0.06f);
            lbl.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
            if (isGreen) {
                lbl.setTextColor(dark ? 0xFF5EE09C : 0xFF147A4B);
            } else {
                lbl.setTextColor(dark ? 0xFFE87A7A : 0xFFB23434);
            }
        }
        if (tvs.size() >= 2) {
            TextView val = tvs.get(1);
            if (valueOverride != null) val.setText(valueOverride);
            val.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15f);
            val.setTypeface(Typeface.create("sans-serif-medium", Typeface.BOLD));
            val.setTextColor(dark ? 0xFFFCF4F1 : 0xFF1C1213);
        }
        if (tvs.size() >= 3) {
            TextView sub = tvs.get(2);
            if (subOverride != null) sub.setText(subOverride);
            sub.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11.5f);
            sub.setTextColor(dark ? 0xFFB69FA3 : 0xFF6B595C);
        }
    }

    private static void collectTextViews(ViewGroup vg, java.util.ArrayList<TextView> out) {
        for (int i = 0; i < vg.getChildCount(); i++) {
            View c = vg.getChildAt(i);
            if (c instanceof TextView) {
                out.add((TextView) c);
            } else if (c instanceof ViewGroup) {
                collectTextViews((ViewGroup) c, out);
            }
        }
    }

    public static void polishAboutHeader(PreferenceViewHolder holder) {
        if (holder == null || holder.itemView == null) return;
        Context ctx = holder.itemView.getContext();
        if (ctx == null) return;
        final boolean dark = isDark(ctx);
        try {
            Resources res = ctx.getResources();
            String pkg = ctx.getPackageName();

            // Tighten outer header wrapper spacing
            holder.itemView.setPadding(dp(ctx, 14), dp(ctx, 4), dp(ctx, 14), dp(ctx, 8));

            int heroId = res.getIdentifier("about_hero_card", "id", pkg);
            View hero = heroId != 0 ? holder.findViewById(heroId) : null;
            if (hero != null) {
                hero.setPadding(dp(ctx, 16), dp(ctx, 14), dp(ctx, 16), dp(ctx, 14));
                hero.setElevation(dpf(ctx, 2f));
            }

            String svc = SystemProperties.get("init.svc.sys_cfg_sync", "stopped");
            boolean autoProt = Settings.Secure.getInt(ctx.getContentResolver(), "rom_stealth_auto_protect", 1) != 0;
            String stealthVal = "running".equals(svc) ? "Active · v39.4" : "Ready · v39.4";
            String stealthSub = autoProt ? "Auto-Protect ON · Isolated" : "Manual guard lists";

            String[] tiles = new String[]{
                    "about_tile_maintainer", "about_tile_device",
                    "about_tile_kernel", "about_tile_stealth"
            };
            for (String tileName : tiles) {
                int tid = res.getIdentifier(tileName, "id", pkg);
                View tile = tid != 0 ? holder.findViewById(tid) : null;
                if (tile != null) {
                    boolean isGreen = "about_tile_stealth".equals(tileName);
                    tile.setPadding(dp(ctx, 14), dp(ctx, 12), dp(ctx, 14), dp(ctx, 12));
                    tile.setBackground(makeRoundedCard(
                            ctx,
                            isGreen ? (dark ? DARK_GREEN_CARD : LIGHT_GREEN_CARD)
                                    : (dark ? DARK_CARD : LIGHT_CARD),
                            isGreen ? (dark ? DARK_GREEN_BORDER : LIGHT_GREEN_BORDER)
                                    : (dark ? DARK_CARD_BORDER : LIGHT_CARD_BORDER),
                            18f));
                    if ("about_tile_kernel".equals(tileName)) {
                        updateTileTexts(tile, null, "Linux 4.4.247", "SUSFS v2.4.0 · Enforcing", dark, false);
                    } else if (isGreen) {
                        updateTileTexts(tile, null, stealthVal, stealthSub, dark, true);
                    } else {
                        updateTileTexts(tile, null, null, null, dark, false);
                    }
                }
            }

            // Style all preference rows in the About Phone RecyclerView consistently
            holder.itemView.post(() -> {
                try {
                    View p = (View) holder.itemView.getParent();
                    if (p instanceof RecyclerView) {
                        RecyclerView rv = (RecyclerView) p;
                        rv.setBackgroundColor(surfaceBg(ctx));
                        rv.setClipToPadding(false);
                        rv.setPadding(0, dp(ctx, 2), 0, dp(ctx, 24));
                        for (int i = 0; i < rv.getChildCount(); i++) {
                            stylePreferenceRow(rv.getChildAt(i), dark);
                        }
                        if (!Boolean.TRUE.equals(rv.getTag(TAG_ABOUT_STYLED))) {
                            rv.setTag(TAG_ABOUT_STYLED, Boolean.TRUE);
                            rv.addOnChildAttachStateChangeListener(new RecyclerView.OnChildAttachStateChangeListener() {
                                @Override
                                public void onChildViewAttachedToWindow(View view) {
                                    stylePreferenceRow(view, isDark(view.getContext()));
                                }
                                @Override
                                public void onChildViewDetachedFromWindow(View view) {}
                            });
                        }
                    }
                } catch (Throwable ignored) {}
            });
        } catch (Throwable ignored) {}
    }
}
