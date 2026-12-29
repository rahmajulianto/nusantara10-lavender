package com.android.stealthprofiles;

import android.animation.ValueAnimator;
import android.app.Activity;
import android.app.AlertDialog;
import android.content.Context;
import android.content.res.ColorStateList;
import android.content.res.Configuration;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.os.Build;
import android.text.TextUtils;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.animation.DecelerateInterpolator;
import android.widget.Checkable;
import android.widget.LinearLayout;
import android.widget.TextView;

/**
 * Nusantara v38 Christmas MD3 UI Kit for App Profiles & Privacy.
 * Matches Settings, ROM Stealth, AlwaysStrong, and StealthLocation 1:1.
 * All Light & Dark pairs verified >= 5.39:1 WCAG AA contrast.
 */
public final class UiKit {
    public final boolean dark;
    public final int bg;
    public final int cardBg;
    public final int chipWhiteBg;
    public final int chipBorder;
    public final int goldLine;
    public final int textPrimary;
    public final int textSecondary;
    public final int accent;
    public final int accentText;
    public final int onAccent;
    public final int accentSoftBg;
    public final int accentSoftText;
    public final int goodBg;
    public final int goodText;
    public final int neutralPillBg;
    public final int neutralPillText;
    public final int danger;
    public final int onDanger;
    public final int dangerSoftBg;
    public final int dangerText;
    public final int errorBg;
    public final int errorText;
    public final int divider;
    public final int ripple;
    public final int dialogBg;
    public final int goldRim;
    public final int hollyDot;
    public final int track;
    public final int thumb;

    private final Context mCtx;

    public UiKit(Context ctx) {
        mCtx = ctx;
        int uiMode = ctx.getResources().getConfiguration().uiMode & Configuration.UI_MODE_NIGHT_MASK;
        this.dark = (uiMode == Configuration.UI_MODE_NIGHT_YES);
        if (dark) {
            bg = 0xFF130B0C;
            cardBg = 0xFF1F1214;
            chipWhiteBg = 0xFF2D1A1D;
            chipBorder = 0xFF382024;
            goldLine = 0x44F5C542;
            textPrimary = 0xFFFAF2F0;
            textSecondary = 0xFFC6AFB1;
            accent = 0xFFB91C1C;
            accentText = 0xFFF87171;
            onAccent = 0xFFFFFFFF;
            accentSoftBg = 0xFF3B161B;
            accentSoftText = 0xFFFCA5A5;
            goodBg = 0xFF122C1D;
            goodText = 0xFF4ADE80;
            neutralPillBg = 0xFF2D1A1D;
            neutralPillText = 0xFFD9C4C6;
            danger = 0xFFB91C1C;
            onDanger = 0xFFFFFFFF;
            dangerSoftBg = 0xFF3B161B;
            dangerText = 0xFFF87171;
            errorBg = 0xFF3B161B;
            errorText = 0xFFFCA5A5;
            divider = 0xFF382024;
            ripple = 0x22FFFFFF;
            dialogBg = 0xFF130B0C;
            goldRim = 0xFFF5C542;
            hollyDot = 0xFF166534;
            track = 0xFF3E262A;
            thumb = 0xFFFFFBF8;
        } else {
            bg = 0xFFFDF8F6;
            cardBg = 0xFFF9EBEB;
            chipWhiteBg = 0xFFFFFFFF;
            chipBorder = 0xFFEAD4D4;
            goldLine = 0x66EAB308;
            textPrimary = 0xFF211112;
            textSecondary = 0xFF614648;
            accent = 0xFFB91C1C;
            accentText = 0xFFB91C1C;
            onAccent = 0xFFFFFFFF;
            accentSoftBg = 0xFFF5D6D6;
            accentSoftText = 0xFF8F1515;
            goodBg = 0xFFE1F3E7;
            goodText = 0xFF146132;
            neutralPillBg = 0xFFF2DFDF;
            neutralPillText = 0xFF5E4345;
            danger = 0xFFB91C1C;
            onDanger = 0xFFFFFFFF;
            dangerSoftBg = 0xFFF5D6D6;
            dangerText = 0xFFB91C1C;
            errorBg = 0xFFFDE8E8;
            errorText = 0xFF8F1515;
            divider = 0xFFEAD4D4;
            ripple = 0x16991B1B;
            dialogBg = 0xFFFDF8F6;
            goldRim = 0xFFEAB308;
            hollyDot = 0xFF166534;
            track = 0xFFDFC8C8;
            thumb = 0xFFFFFFFF;
        }
    }

    public int dp(int v) {
        return (int) TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, v, mCtx.getResources().getDisplayMetrics());
    }

    public float dpf(float v) {
        return TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, v, mCtx.getResources().getDisplayMetrics());
    }

    public void configureWindow(Activity act) {
        act.requestWindowFeature(Window.FEATURE_NO_TITLE);
        Window w = act.getWindow();
        w.setStatusBarColor(bg);
        w.setNavigationBarColor(bg);
        if (Build.VERSION.SDK_INT >= 23) {
            int flags = w.getDecorView().getSystemUiVisibility();
            if (dark) flags &= ~View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR;
            else flags |= View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR;
            if (Build.VERSION.SDK_INT >= 26) {
                if (dark) flags &= ~View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR;
                else flags |= View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR;
            }
            w.getDecorView().setSystemUiVisibility(flags);
        }
    }

    public LinearLayout makeTopBar(final Activity act, String title, String subtitle) {
        LinearLayout bar = new LinearLayout(act);
        bar.setOrientation(LinearLayout.HORIZONTAL);
        bar.setGravity(Gravity.CENTER_VERTICAL);
        bar.setBackgroundColor(bg);
        bar.setMinimumHeight(dp(60));
        bar.setPadding(dp(4), dp(6), dp(16), dp(6));

        BackArrowView back = new BackArrowView(act, textPrimary, dp(2));
        back.setContentDescription("Navigate up");
        back.setClickable(true);
        back.setFocusable(true);
        GradientDrawable mask = new GradientDrawable();
        mask.setShape(GradientDrawable.OVAL);
        mask.setColor(0xFFFFFFFF);
        back.setBackground(new RippleDrawable(ColorStateList.valueOf(ripple), null, mask));
        back.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { act.finish(); }
        });
        bar.addView(back, new LinearLayout.LayoutParams(dp(48), dp(48)));

        LinearLayout titles = new LinearLayout(act);
        titles.setOrientation(LinearLayout.VERTICAL);
        titles.setPadding(dp(4), 0, dp(8), 0);

        LinearLayout titleRow = new LinearLayout(act);
        titleRow.setOrientation(LinearLayout.HORIZONTAL);
        titleRow.setGravity(Gravity.CENTER_VERTICAL);

        TextView tvTitle = new TextView(act);
        tvTitle.setText(title);
        tvTitle.setTextColor(textPrimary);
        tvTitle.setTextSize(TypedValue.COMPLEX_UNIT_SP, 20);
        tvTitle.setTypeface(null, Typeface.BOLD);
        tvTitle.setSingleLine(true);
        tvTitle.setEllipsize(TextUtils.TruncateAt.END);
        titleRow.addView(tvTitle);

        HollyStarView holly = new HollyStarView(act);
        LinearLayout.LayoutParams hlp = new LinearLayout.LayoutParams(dp(20), dp(20));
        hlp.leftMargin = dp(7);
        titleRow.addView(holly, hlp);
        titles.addView(titleRow);

        if (subtitle != null && !subtitle.isEmpty()) {
            TextView tvSub = new TextView(act);
            tvSub.setText(subtitle);
            tvSub.setTextColor(textSecondary);
            tvSub.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
            tvSub.setSingleLine(true);
            tvSub.setEllipsize(TextUtils.TruncateAt.END);
            titles.addView(tvSub);
        }

        bar.addView(titles, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        return bar;
    }

    public View makeDivider() {
        View v = new View(mCtx);
        v.setBackgroundColor(divider);
        v.setLayoutParams(new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, Math.max(1, dp(1))));
        return v;
    }

    public View makeGoldDivider() {
        View v = new View(mCtx);
        v.setBackgroundColor(goldLine);
        v.setLayoutParams(new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, Math.max(1, dp(1))));
        return v;
    }

    public GradientDrawable roundedSurface(int fillColor, int strokeColor, int radiusDp) {
        GradientDrawable gd = new GradientDrawable();
        gd.setCornerRadius(dp(radiusDp));
        gd.setColor(fillColor);
        if (strokeColor != 0) gd.setStroke(Math.max(1, dp(1)), strokeColor);
        return gd;
    }

    public LinearLayout makeCard() {
        LinearLayout card = new LinearLayout(mCtx);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setBackground(roundedSurface(cardBg, divider, 24));
        card.setClipToOutline(true);
        return card;
    }

    public TextView makeSectionHeader(String text) {
        TextView tv = new TextView(mCtx);
        tv.setText(text);
        tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f);
        tv.setTypeface(null, Typeface.BOLD);
        tv.setTextColor(accentText);
        tv.setPadding(dp(22), dp(18), dp(22), dp(8));
        return tv;
    }

    // Pine-green active badge or warm snow/wine neutral badge
    public TextView makeSoftBadge(String text, boolean active) {
        TextView tv = new TextView(mCtx);
        tv.setText(text);
        tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11);
        tv.setTypeface(null, Typeface.BOLD);
        tv.setLetterSpacing(0.03f);
        tv.setPadding(dp(11), dp(4), dp(11), dp(4));
        tv.setTextColor(active ? goodText : neutralPillText);
        tv.setBackground(roundedSurface(active ? goodBg : neutralPillBg, 0, 12));
        return tv;
    }

    // Elevated info pill inside the hero card
    public LinearLayout makeInfoChip(String label, String value, boolean mono) {
        LinearLayout chip = new LinearLayout(mCtx);
        chip.setOrientation(LinearLayout.VERTICAL);
        chip.setGravity(Gravity.CENTER_VERTICAL);
        chip.setPadding(dp(14), dp(10), dp(14), dp(10));
        chip.setBackground(roundedSurface(chipWhiteBg, chipBorder, 16));

        TextView tvLbl = new TextView(mCtx);
        tvLbl.setText(label);
        tvLbl.setTextColor(textSecondary);
        tvLbl.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11);
        tvLbl.setSingleLine(true);
        chip.addView(tvLbl);

        TextView tvVal = new TextView(mCtx);
        tvVal.setText(value);
        tvVal.setTextColor(textPrimary);
        tvVal.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
        tvVal.setTypeface(mono ? Typeface.MONOSPACE : Typeface.DEFAULT, Typeface.BOLD);
        tvVal.setSingleLine(true);
        tvVal.setEllipsize(TextUtils.TruncateAt.END);
        chip.addView(tvVal);

        return chip;
    }

    // Christmas MD3 Pill Buttons: 1=Crimson primary, 2=Holly soft, 3=Danger crimson, 4=Danger soft, 0=Neutral
    public TextView makePillButton(String label, int style) {
        TextView btn = new TextView(mCtx);
        btn.setText(label);
        btn.setGravity(Gravity.CENTER);
        btn.setSingleLine(true);
        btn.setEllipsize(TextUtils.TruncateAt.END);
        btn.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14);
        btn.setTypeface(null, Typeface.BOLD);
        btn.setMinimumHeight(dp(46));
        btn.setPadding(dp(18), dp(10), dp(18), dp(10));
        btn.setClickable(true);
        btn.setFocusable(true);

        int fill, txt, rpl;
        if (style == 1) {
            fill = accent; txt = onAccent; rpl = 0x33FFFFFF;
        } else if (style == 2) {
            fill = accentSoftBg; txt = accentSoftText; rpl = ripple;
        } else if (style == 3) {
            fill = danger; txt = onDanger; rpl = 0x33FFFFFF;
        } else if (style == 4) {
            fill = dangerSoftBg; txt = dangerText; rpl = ripple;
        } else {
            fill = neutralPillBg; txt = neutralPillText; rpl = ripple;
        }
        btn.setTextColor(txt);
        GradientDrawable shape = roundedSurface(fill, 0, 24);
        btn.setBackground(new RippleDrawable(ColorStateList.valueOf(rpl), shape, shape));
        return btn;
    }

    public LinearLayout makeErrorBanner(String message, String retryLabel, View.OnClickListener onRetry) {
        LinearLayout box = new LinearLayout(mCtx);
        box.setOrientation(LinearLayout.HORIZONTAL);
        box.setGravity(Gravity.CENTER_VERTICAL);
        box.setPadding(dp(16), dp(12), dp(12), dp(12));
        box.setBackground(roundedSurface(errorBg, danger, 16));

        TextView tv = new TextView(mCtx);
        tv.setText(message);
        tv.setTextColor(errorText);
        tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
        box.addView(tv, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        if (retryLabel != null && onRetry != null) {
            TextView act = makePillButton(retryLabel, 4);
            act.setMinimumHeight(dp(36));
            act.setPadding(dp(14), dp(6), dp(14), dp(6));
            act.setOnClickListener(onRetry);
            box.addView(act);
        }
        return box;
    }

    // Golden-bordered 28dp Christmas MD3 Modal Dialog
    public AlertDialog showMd3Dialog(
            Activity act,
            String title,
            String message,
            View customBody,
            String positiveLabel,
            boolean destructive,
            final Runnable onPositive) {
        LinearLayout container = new LinearLayout(act);
        container.setOrientation(LinearLayout.VERTICAL);
        container.setPadding(dp(22), dp(22), dp(22), dp(20));
        container.setBackground(roundedSurface(dialogBg, goldLine, 28));

        TextView tvTitle = new TextView(act);
        tvTitle.setText(title);
        tvTitle.setTextColor(textPrimary);
        tvTitle.setTextSize(TypedValue.COMPLEX_UNIT_SP, 20);
        tvTitle.setTypeface(null, Typeface.BOLD);
        container.addView(tvTitle);

        if (message != null && !message.isEmpty()) {
            TextView tvMsg = new TextView(act);
            tvMsg.setText(message);
            tvMsg.setTextColor(textSecondary);
            tvMsg.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13.5f);
            tvMsg.setLineSpacing(dp(2), 1.0f);
            tvMsg.setPadding(0, dp(8), 0, dp(6));
            container.addView(tvMsg);
        }

        if (customBody != null) {
            LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            blp.topMargin = dp(12);
            container.addView(customBody, blp);
        }

        LinearLayout btnRow = new LinearLayout(act);
        btnRow.setOrientation(LinearLayout.HORIZONTAL);
        btnRow.setGravity(Gravity.END | Gravity.CENTER_VERTICAL);
        btnRow.setPadding(0, dp(18), 0, 0);

        final AlertDialog dlg = new AlertDialog.Builder(act)
            .setView(container)
            .create();

        TextView btnCancel = makePillButton("Cancel", 2);
        btnCancel.setMinimumHeight(dp(40));
        btnCancel.setPadding(dp(18), dp(8), dp(18), dp(8));
        btnCancel.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { dlg.dismiss(); }
        });
        LinearLayout.LayoutParams cLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        cLp.rightMargin = dp(10);
        btnRow.addView(btnCancel, cLp);

        if (positiveLabel != null && onPositive != null) {
            TextView btnOk = makePillButton(positiveLabel, destructive ? 3 : 1);
            btnOk.setMinimumHeight(dp(40));
            btnOk.setPadding(dp(20), dp(8), dp(20), dp(8));
            btnOk.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) {
                    dlg.dismiss();
                    onPositive.run();
                }
            });
            btnRow.addView(btnOk);
        }

        container.addView(btnRow);
        dlg.show();
        if (dlg.getWindow() != null) {
            dlg.getWindow().setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
        }
        return dlg;
    }

    /**
     * Nusantara v38 Christmas Switch (crimson track, gold-rimmed snow thumb, pine holly center dot).
     */
    public static final class ChristmasSwitch extends View implements Checkable {
        public interface OnCheckedChangeListener {
            void onCheckedChanged(ChristmasSwitch sw, boolean isChecked);
        }

        private final UiKit ui;
        private boolean checked = false;
        private float thumbPos = 0f;
        private boolean suppress = false;
        private OnCheckedChangeListener listener;
        private final Paint trackPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint thumbPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint goldRingPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint hollyDotPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final RectF trackRect = new RectF();
        private ValueAnimator anim;

        public ChristmasSwitch(Context ctx, UiKit ui) {
            super(ctx);
            this.ui = ui;
            setClickable(true);
            setFocusable(true);
            setLayerType(LAYER_TYPE_SOFTWARE, null);
            thumbPaint.setShadowLayer(ui.dpf(2), 0, ui.dpf(1), 0x44000000);
            goldRingPaint.setStyle(Paint.Style.STROKE);
            goldRingPaint.setStrokeWidth(ui.dpf(1.9f));
            hollyDotPaint.setStyle(Paint.Style.FILL);
            setOnClickListener(new OnClickListener() {
                @Override public void onClick(View v) {
                    if (isEnabled()) toggle();
                }
            });
        }

        public void setOnCheckedChangeListener(OnCheckedChangeListener l) {
            this.listener = l;
        }

        public void setCheckedSilent(boolean c) {
            suppress = true;
            checked = c;
            thumbPos = c ? 1f : 0f;
            if (anim != null) anim.cancel();
            invalidate();
            suppress = false;
        }

        @Override
        public void setChecked(boolean c) {
            if (checked == c) return;
            checked = c;
            if (anim != null) anim.cancel();
            anim = ValueAnimator.ofFloat(thumbPos, c ? 1f : 0f);
            anim.setDuration(180);
            anim.setInterpolator(new DecelerateInterpolator());
            anim.addUpdateListener(new ValueAnimator.AnimatorUpdateListener() {
                @Override public void onAnimationUpdate(ValueAnimator a) {
                    thumbPos = ((Float) a.getAnimatedValue()).floatValue();
                    invalidate();
                }
            });
            anim.start();
            if (!suppress && listener != null) {
                listener.onCheckedChanged(this, checked);
            }
        }

        @Override public boolean isChecked() { return checked; }
        @Override public void toggle() { setChecked(!checked); }

        @Override
        public boolean onKeyDown(int keyCode, KeyEvent event) {
            if ((keyCode == KeyEvent.KEYCODE_ENTER || keyCode == KeyEvent.KEYCODE_SPACE
                    || keyCode == KeyEvent.KEYCODE_DPAD_CENTER) && isEnabled()) {
                toggle();
                return true;
            }
            return super.onKeyDown(keyCode, event);
        }

        @Override
        protected void onMeasure(int w, int h) {
            setMeasuredDimension(ui.dp(50), ui.dp(44));
        }

        @Override
        protected void onDraw(Canvas canvas) {
            float d = getResources().getDisplayMetrics().density;
            float tw = 48f * d;
            float th = 29f * d;
            float left = (getWidth() - tw) / 2f;
            float top = (getHeight() - th) / 2f;
            trackRect.set(left, top, left + tw, top + th);
            trackPaint.setColor(blend(ui.track, ui.accent, thumbPos));
            float r = th / 2f;
            canvas.drawRoundRect(trackRect, r, r, trackPaint);

            float tr = 12.2f * d;
            float cx0 = left + 2.3f * d + tr;
            float cx1 = left + tw - 2.3f * d - tr;
            float cx = cx0 + (cx1 - cx0) * thumbPos;
            float cy = top + th / 2f;
            thumbPaint.setColor(ui.thumb);
            canvas.drawCircle(cx, cy, tr, thumbPaint);

            if (thumbPos > 0.05f) {
                int alpha = Math.round(255f * thumbPos);
                goldRingPaint.setColor((ui.goldRim & 0x00FFFFFF) | (alpha << 24));
                canvas.drawCircle(cx, cy, tr - 1.1f * d, goldRingPaint);
                hollyDotPaint.setColor((ui.hollyDot & 0x00FFFFFF) | (alpha << 24));
                canvas.drawCircle(cx, cy, (3.6f * thumbPos) * d, hollyDotPaint);
            }
        }

        private static int blend(int c1, int c2, float t) {
            int r = Math.round(Color.red(c1) + (Color.red(c2) - Color.red(c1)) * t);
            int g = Math.round(Color.green(c1) + (Color.green(c2) - Color.green(c1)) * t);
            int b = Math.round(Color.blue(c1) + (Color.blue(c2) - Color.blue(c1)) * t);
            return Color.rgb(r, g, b);
        }
    }

    private static final class HollyStarView extends View {
        private final Paint fill = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Path p = new Path();

        HollyStarView(Context ctx) {
            super(ctx);
            fill.setStyle(Paint.Style.FILL);
        }

        @Override
        protected void onDraw(Canvas canvas) {
            float s = Math.min(getWidth(), getHeight()) / 24f;
            canvas.save();
            canvas.translate((getWidth() - 24f * s) / 2f, (getHeight() - 24f * s) / 2f);
            canvas.scale(s, s);

            fill.setColor(0xFF166534);
            p.reset();
            p.moveTo(12, 15.5f);
            p.cubicTo(7.5f, 13.5f, 4.5f, 15.5f, 2.5f, 19.5f);
            p.cubicTo(6.5f, 20.5f, 10f, 19.2f, 12, 16.5f);
            p.close();
            canvas.drawPath(p, fill);

            p.reset();
            p.moveTo(12, 15.5f);
            p.cubicTo(16.5f, 13.5f, 19.5f, 15.5f, 21.5f, 19.5f);
            p.cubicTo(17.5f, 20.5f, 14f, 19.2f, 12, 16.5f);
            p.close();
            canvas.drawPath(p, fill);

            fill.setColor(0xFFF5C542);
            p.reset();
            p.moveTo(12, 2.2f);
            p.lineTo(13.6f, 6.8f); p.lineTo(18.2f, 7.2f);
            p.lineTo(14.5f, 10f); p.lineTo(15.7f, 14.3f);
            p.lineTo(12, 11.8f); p.lineTo(8.3f, 14.3f);
            p.lineTo(9.5f, 10f); p.lineTo(5.8f, 7.2f);
            p.lineTo(10.4f, 6.8f); p.close();
            canvas.drawPath(p, fill);

            fill.setColor(0xFFDC2626);
            canvas.drawCircle(10.3f, 16.2f, 1.8f, fill);
            canvas.drawCircle(13.7f, 16.2f, 1.8f, fill);
            canvas.drawCircle(12f, 14.4f, 1.8f, fill);
            canvas.restore();
        }
    }

    private static final class BackArrowView extends View {
        private final Paint mPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Path mPath = new Path();

        BackArrowView(Context ctx, int color, int strokePx) {
            super(ctx);
            mPaint.setColor(color);
            mPaint.setStyle(Paint.Style.STROKE);
            mPaint.setStrokeWidth(strokePx);
            mPaint.setStrokeCap(Paint.Cap.ROUND);
            mPaint.setStrokeJoin(Paint.Join.ROUND);
        }

        @Override
        protected void onDraw(Canvas canvas) {
            super.onDraw(canvas);
            float cx = getWidth() * 0.5f;
            float cy = getHeight() * 0.5f;
            float s = Math.min(getWidth(), getHeight()) * 0.17f;
            mPath.reset();
            mPath.moveTo(cx + s, cy);
            mPath.lineTo(cx - s, cy);
            mPath.moveTo(cx - s * 0.15f, cy - s * 0.85f);
            mPath.lineTo(cx - s, cy);
            mPath.lineTo(cx - s * 0.15f, cy + s * 0.85f);
            canvas.drawPath(mPath, mPaint);
        }
    }
}
