package id.neotica.keyboard.view;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.graphics.drawable.ColorDrawable;
import android.view.Gravity;
import android.view.View;
import android.widget.PopupWindow;

import id.neotica.keyboard.layout.KeyboardLayouts;

/**
 * Lightweight Canvas-rendered popup for:
 * <ol>
 *   <li>Single-key magnified preview bubble on press.</li>
 *   <li>Horizontal long-press alternate character strip with finger-drag selection.</li>
 * </ol>
 */
public final class KeyPopupWindow {

    private final PopupWindow popupWindow;
    private final PopupContentView contentView;
    private final float density;

    private boolean showingAlternates = false;
    private String[] alternates = null;
    private int selectedIndex = 0;
    private int popupScreenX = 0;
    private int cellWidthPx = 1;

    public KeyPopupWindow(Context context) {
        this.density = context.getResources().getDisplayMetrics().density;
        this.contentView = new PopupContentView(context, density);
        this.popupWindow = new PopupWindow(contentView);
        this.popupWindow.setBackgroundDrawable(new ColorDrawable(0x00000000));
        this.popupWindow.setTouchable(false);
        this.popupWindow.setFocusable(false);
        this.popupWindow.setClippingEnabled(false);
    }

    public void setTheme(KeyboardTheme theme) {
        contentView.setTheme(theme);
    }

    public boolean isShowingAlternates() {
        return showingAlternates && popupWindow.isShowing();
    }

    public String getSelectedAlternate() {
        if (!showingAlternates || alternates == null || alternates.length == 0) {
            return null;
        }
        int idx = Math.max(0, Math.min(selectedIndex, alternates.length - 1));
        return alternates[idx];
    }

    /** Shows a single-character preview bubble above the key rect (anchor-local coordinates). */
    public void showPreview(View anchor, RectF keyRect, String label) {
        if (anchor == null || anchor.getWindowToken() == null || label == null || label.length() == 0) {
            return;
        }
        showingAlternates = false;
        alternates = null;
        selectedIndex = 0;

        int w = Math.max((int) (keyRect.width() * 1.25f), dp(42));
        int h = dp(52);
        contentView.configureSingle(label, w, h);

        int[] anchorLoc = new int[2];
        anchor.getLocationInWindow(anchorLoc);
        int x = anchorLoc[0] + (int) (keyRect.centerX() - w / 2f);
        int maxW = anchor.getWidth();
        if (x < anchorLoc[0]) {
            x = anchorLoc[0];
        } else if (x + w > anchorLoc[0] + maxW) {
            x = anchorLoc[0] + maxW - w;
        }
        int y = anchorLoc[1] + (int) keyRect.top - h - dp(4);

        showOrUpdate(anchor, x, y, w, h);
    }

    /** Shows a horizontal strip of long-press alternate characters above the pressed key. */
    public void showAlternates(View anchor, RectF keyRect, String[] items) {
        showAlternates(anchor, keyRect, items, 0, false);
    }

    /**
     * Shows a horizontal strip of long-press alternates with an optional pre-selected item and
     * emoji rendering mode (larger, regular-weight glyphs for color/mono emoji).
     */
    public void showAlternates(
            View anchor,
            RectF keyRect,
            String[] items,
            int initialSelectedIndex,
            boolean emojiMode) {
        if (anchor == null || anchor.getWindowToken() == null || items == null || items.length == 0) {
            return;
        }
        showingAlternates = true;
        alternates = items;
        selectedIndex = Math.max(0, Math.min(initialSelectedIndex, items.length - 1));

        int maxItemLen = 1;
        for (int i = 0; i < items.length; i++) {
            if (items[i] != null && !FhltrGlyphRenderer.isFhltrLabel(items[i]) && items[i].length() > maxItemLen) {
                maxItemLen = items[i].length();
            }
        }

        int pad = dp(4);
        int desiredCellW;
        if (maxItemLen >= 6) {
            desiredCellW = dp(86);
        } else if (maxItemLen > 1) {
            desiredCellW = dp(52);
        } else {
            desiredCellW = dp(34);
        }
        int maxPopupW = Math.max(dp(120), anchor.getWidth() - dp(8));
        cellWidthPx = Math.min(desiredCellW, Math.max(dp(24), (maxPopupW - pad * 2) / items.length));
        int w = cellWidthPx * items.length + pad * 2;
        int h = dp(46);

        int[] anchorLoc = new int[2];
        anchor.getLocationInWindow(anchorLoc);
        int x = anchorLoc[0] + (int) (keyRect.centerX() - w / 2f);
        if (x < anchorLoc[0] + dp(4)) {
            x = anchorLoc[0] + dp(4);
        } else if (x + w > anchorLoc[0] + anchor.getWidth() - dp(4)) {
            x = anchorLoc[0] + anchor.getWidth() - dp(4) - w;
        }
        int y = anchorLoc[1] + (int) keyRect.top - h - dp(6);

        popupScreenX = x + pad;
        contentView.configureAlternates(
                items, selectedIndex, cellWidthPx, pad, w, h, emojiMode);
        showOrUpdate(anchor, x, y, w, h);
    }

    public int getSelectedIndex() {
        return selectedIndex;
    }

    /** Updates highlighted alternate index as the user drags horizontally in anchor-local X. */
    public void updateAlternateSelection(View anchor, float anchorLocalX) {
        if (!showingAlternates || alternates == null || alternates.length == 0) {
            return;
        }
        int[] anchorLoc = new int[2];
        anchor.getLocationInWindow(anchorLoc);
        float windowX = anchorLoc[0] + anchorLocalX;
        int idx = (int) ((windowX - popupScreenX) / Math.max(1, cellWidthPx));
        if (idx < 0) {
            idx = 0;
        } else if (idx >= alternates.length) {
            idx = alternates.length - 1;
        }
        if (idx != selectedIndex) {
            selectedIndex = idx;
            contentView.setSelectedIndex(idx);
        }
    }

    public void dismiss() {
        showingAlternates = false;
        alternates = null;
        if (popupWindow.isShowing()) {
            try {
                popupWindow.dismiss();
            } catch (IllegalArgumentException ignored) {
                // Window already detached
            }
        }
    }

    private void showOrUpdate(View anchor, int x, int y, int w, int h) {
        try {
            if (popupWindow.isShowing()) {
                popupWindow.update(x, y, w, h);
            } else {
                popupWindow.setWidth(w);
                popupWindow.setHeight(h);
                popupWindow.showAtLocation(anchor, Gravity.NO_GRAVITY, x, y);
            }
            contentView.invalidate();
        } catch (RuntimeException ignored) {
            // Defensive guard for window token race during IME teardown
        }
    }

    private int dp(int value) {
        return Math.round(value * density);
    }

    private static final class PopupContentView extends View {
        private final float density;
        private final FhltrGlyphRenderer fhltrRenderer;
        private final Paint bgPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint borderPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint selPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint textPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint symbolPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final RectF bgRect = new RectF();
        private final RectF cellRect = new RectF();
        private final RectF symbolRect = new RectF();

        private KeyboardTheme theme = KeyboardTheme.INDIGO;
        private boolean multiMode = false;
        private String singleLabel = "";
        private String[] items = null;
        private int selectedIndex = 0;
        private int cellW = 1;
        private int pad = 0;
        private boolean emojiMode = false;

        PopupContentView(Context context, float density) {
            super(context);
            this.density = density;
            this.fhltrRenderer = new FhltrGlyphRenderer(density);
            borderPaint.setStyle(Paint.Style.STROKE);
            borderPaint.setStrokeWidth(Math.max(1f, density));
            textPaint.setTextAlign(Paint.Align.CENTER);
            textPaint.setTypeface(Typeface.DEFAULT_BOLD);
            applyTheme();
        }

        void setTheme(KeyboardTheme theme) {
            this.theme = theme;
            applyTheme();
            invalidate();
        }

        private void applyTheme() {
            bgPaint.setColor(theme.popupBg);
            borderPaint.setColor(theme.popupBorder);
            selPaint.setColor(theme.popupSelectedBg);
            textPaint.setColor(theme.textPrimary);
            symbolPaint.setColor(theme.textPrimary);
        }

        void configureSingle(String label, int w, int h) {
            this.multiMode = false;
            this.singleLabel = label;
            this.items = null;
            setMinimumWidth(w);
            setMinimumHeight(h);
            invalidate();
        }

        void configureAlternates(
                String[] items, int selectedIndex, int cellW, int pad, int w, int h, boolean emojiMode) {
            this.multiMode = true;
            this.items = items;
            this.selectedIndex = selectedIndex;
            this.cellW = cellW;
            this.pad = pad;
            this.emojiMode = emojiMode;
            setMinimumWidth(w);
            setMinimumHeight(h);
            invalidate();
        }

        void setSelectedIndex(int idx) {
            this.selectedIndex = idx;
            invalidate();
        }

        @Override
        protected void onDraw(Canvas canvas) {
            float w = getWidth();
            float h = getHeight();
            if (w <= 0 || h <= 0) {
                return;
            }
            float stroke = borderPaint.getStrokeWidth();
            float radius = 6f * density;
            bgRect.set(stroke, stroke, w - stroke, h - stroke);
            canvas.drawRoundRect(bgRect, radius, radius, bgPaint);
            canvas.drawRoundRect(bgRect, radius, radius, borderPaint);

            if (!multiMode) {
                if (FhltrGlyphRenderer.isFhltrLabel(singleLabel)) {
                    fhltrRenderer.drawLabel(canvas, bgRect, singleLabel, theme.textPrimary, theme.textHint);
                } else {
                    textPaint.setTextSize(singleLabel.length() > 2 ? 15f * density : 22f * density);
                    Paint.FontMetrics fm = textPaint.getFontMetrics();
                    float baseline = (h - fm.ascent - fm.descent) / 2f;
                    canvas.drawText(singleLabel, w / 2f, baseline, textPaint);
                }
            } else if (items != null) {
                float cellRadius = 4f * density;
                for (int i = 0; i < items.length; i++) {
                    float left = pad + i * cellW;
                    float right = left + cellW;
                    cellRect.set(left + density, pad, right - density, h - pad);
                    if (i == selectedIndex) {
                        canvas.drawRoundRect(cellRect, cellRadius, cellRadius, selPaint);
                    }
                    String item = items[i];
                    float centerX = (left + right) / 2f;
                    if (KeyboardLayouts.POPUP_LABEL_EMOJI.equals(item)) {
                        float iconR = Math.min(cellW, h - pad * 2f) * 0.27f;
                        drawSmileySymbol(canvas, centerX, h / 2f, iconR);
                    } else if (KeyboardLayouts.POPUP_LABEL_SETTINGS.equals(item)) {
                        float iconR = Math.min(cellW, h - pad * 2f) * 0.29f;
                        drawGearSymbol(canvas, centerX, h / 2f, iconR);
                    } else if (FhltrGlyphRenderer.isFhltrLabel(item)) {
                        fhltrRenderer.drawLabel(canvas, cellRect, item, theme.textPrimary, theme.textHint);
                    } else {
                        if (emojiMode) {
                            textPaint.setTypeface(Typeface.DEFAULT);
                            textPaint.setTextSize(Math.min(cellW, h - pad * 2f) * 0.62f);
                        } else {
                            textPaint.setTypeface(Typeface.DEFAULT_BOLD);
                            textPaint.setTextSize(item.length() > 2 ? 13f * density : 17f * density);
                        }
                        Paint.FontMetrics fm = textPaint.getFontMetrics();
                        float baseline = (h - fm.ascent - fm.descent) / 2f;
                        canvas.drawText(item, centerX, baseline, textPaint);
                    }
                }
            }
        }

        /** Reuses the keyboard's smiley drawing for the emoji popup item. */
        private void drawSmileySymbol(Canvas canvas, float cx, float cy, float r) {
            symbolPaint.setStyle(Paint.Style.STROKE);
            symbolPaint.setStrokeWidth(Math.max(1.3f, 1.5f * density));
            symbolPaint.setColor(theme.textPrimary);
            canvas.drawCircle(cx, cy, r, symbolPaint);

            symbolPaint.setStyle(Paint.Style.FILL);
            float eyeR = Math.max(1.1f, r * 0.14f);
            canvas.drawCircle(cx - r * 0.33f, cy - r * 0.20f, eyeR, symbolPaint);
            canvas.drawCircle(cx + r * 0.33f, cy - r * 0.20f, eyeR, symbolPaint);

            symbolPaint.setStyle(Paint.Style.STROKE);
            symbolRect.set(cx - r * 0.48f, cy - r * 0.30f, cx + r * 0.48f, cy + r * 0.52f);
            canvas.drawArc(symbolRect, 20f, 140f, false, symbolPaint);
        }

        /** Lightweight Canvas gear icon for the Settings popup item (no font dependency). */
        private void drawGearSymbol(Canvas canvas, float cx, float cy, float r) {
            symbolPaint.setStyle(Paint.Style.STROKE);
            symbolPaint.setStrokeWidth(Math.max(1.4f, 1.6f * density));
            symbolPaint.setStrokeCap(Paint.Cap.ROUND);
            symbolPaint.setColor(theme.textPrimary);
            canvas.drawCircle(cx, cy, r * 0.58f, symbolPaint);
            for (int i = 0; i < 8; i++) {
                double angle = i * Math.PI / 4.0;
                float cos = (float) Math.cos(angle);
                float sin = (float) Math.sin(angle);
                canvas.drawLine(
                        cx + cos * r * 0.72f,
                        cy + sin * r * 0.72f,
                        cx + cos * r * 1.02f,
                        cy + sin * r * 1.02f,
                        symbolPaint);
            }
            canvas.drawCircle(cx, cy, r * 0.22f, symbolPaint);
        }
    }
}
