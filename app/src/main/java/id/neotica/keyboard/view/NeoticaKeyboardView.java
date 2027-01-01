package id.neotica.keyboard.view;

import android.content.Context;
import android.content.res.Configuration;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.Typeface;
import android.os.Build;
import android.os.Handler;
import android.os.Message;
import android.view.MotionEvent;
import android.view.View;

import java.util.Locale;

import id.neotica.keyboard.compat.MultiTouchCompat;
import id.neotica.keyboard.input.BackspaceSwipeController;
import id.neotica.keyboard.input.ShiftStateController;
import id.neotica.keyboard.layout.KeyboardLayouts;
import id.neotica.keyboard.layout.KeyboardLayouts.KeyRow;
import id.neotica.keyboard.layout.KeyboardLayouts.KeySpec;
import id.neotica.keyboard.layout.KeyboardLayouts.KeyboardSpec;

/**
 * Custom Canvas-drawn soft keyboard view for Neotica Keyboard.
 *
 * <p>Avoids Android's deprecated {@code android.inputmethodservice.KeyboardView} so
 * rendering stays razor-sharp from 320x480 HVGA Android 1.6 Donut up through modern
 * high-DPI Android displays, with full Neotica Indigo & Light theme support,
 * key preview bubbles, long-press alternate popups, press-and-hold Backspace repeat,
 * and API 5+ multi-touch rollover safely isolated from API 4 Dalvik.
 */
public final class NeoticaKeyboardView extends View {

    public interface OnKeyboardActionListener {
        void onKey(int primaryCode, String label);
        void onText(String text);
        void onPressFeedback(int primaryCode);
        void onDeleteWord();
    }

    private static final int MSG_LONG_PRESS = 1;
    private static final int MSG_REPEAT_DELETE = 2;

    private static final long DEFAULT_LONG_PRESS_DELAY_MS = 380L;
    private static final long REPEAT_INITIAL_DELAY_MS = 400L;
    private static final long REPEAT_INTERVAL_MS = 55L;

    private static final class KeyBounds {
        final KeySpec spec;
        final RectF rect;

        KeyBounds(KeySpec spec, RectF rect) {
            this.spec = spec;
            this.rect = rect;
        }
    }

    private final float density;
    private final KeyPopupWindow popupWindow;
    private final FhltrGlyphRenderer fhltrRenderer;
    private final BackspaceSwipeController deleteSwipeController;

    private final Paint bgPaint = new Paint();
    private final Paint dividerPaint = new Paint();
    private final Paint keyFillPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint keyShadowPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint labelPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint hintPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint iconPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path iconPath = new Path();
    private final RectF drawRect = new RectF();

    private KeyboardTheme theme = KeyboardTheme.INDIGO;
    private KeyboardSpec keyboardSpec;
    private KeyBounds[] keyBounds = new KeyBounds[0];
    private OnKeyboardActionListener listener;

    private int shiftState = ShiftStateController.SHIFT_OFF;
    private boolean keyPreviewEnabled = true;
    private boolean longPressSymbolsEnabled = true;
    private long longPressDelayMs = DEFAULT_LONG_PRESS_DELAY_MS;

    private int activePointerId = -1;
    private KeyBounds pressedKey = null;
    private boolean repeatTriggered = false;
    private boolean deleteSwipeTracking = false;
    private float deleteSwipeStartX = 0f;
    private int lastBgHeight = -1;

    private final Handler handler = new Handler() {
        @Override
        public void handleMessage(Message msg) {
            if (msg.what == MSG_LONG_PRESS) {
                handleLongPress();
            } else if (msg.what == MSG_REPEAT_DELETE) {
                if (pressedKey != null && pressedKey.spec.repeatable && listener != null) {
                    repeatTriggered = true;
                    listener.onKey(pressedKey.spec.code, pressedKey.spec.label);
                    sendEmptyMessageDelayed(MSG_REPEAT_DELETE, REPEAT_INTERVAL_MS);
                }
            }
        }
    };

    public NeoticaKeyboardView(Context context) {
        super(context);
        this.density = context.getResources().getDisplayMetrics().density;
        this.popupWindow = new KeyPopupWindow(context);
        this.fhltrRenderer = new FhltrGlyphRenderer(density);
        this.deleteSwipeController = new BackspaceSwipeController(density);
        this.keyboardSpec = KeyboardLayouts.build(
                KeyboardLayouts.MODE_QWERTY, KeyboardLayouts.VARIANT_NORMAL, "\u21B5");

        labelPaint.setTextAlign(Paint.Align.CENTER);
        hintPaint.setTextAlign(Paint.Align.RIGHT);
        iconPaint.setStrokeCap(Paint.Cap.ROUND);
        iconPaint.setStrokeJoin(Paint.Join.ROUND);

        applyTheme();
    }

    public void setOnKeyboardActionListener(OnKeyboardActionListener listener) {
        this.listener = listener;
    }

    public void setTheme(KeyboardTheme theme) {
        this.theme = theme != null ? theme : KeyboardTheme.INDIGO;
        this.lastBgHeight = -1;
        this.popupWindow.setTheme(this.theme);
        applyTheme();
        invalidate();
    }

    public void setKeyPreviewEnabled(boolean enabled) {
        this.keyPreviewEnabled = enabled;
        if (!enabled && !popupWindow.isShowingAlternates()) {
            popupWindow.dismiss();
        }
    }

    /**
     * Controls long-press alternate popups on character keys (letters, digits, punctuation,
     * currency, FH-LTR alternates). Modifier/action popups such as Emoji/Settings and
     * backspace hold-repeat remain available regardless of this setting.
     */
    public void setLongPressSymbolsEnabled(boolean enabled) {
        this.longPressSymbolsEnabled = enabled;
        if (!enabled) {
            handler.removeMessages(MSG_LONG_PRESS);
            if (pressedKey != null && pressedKey.spec.type == KeyboardLayouts.TYPE_CHAR
                    && popupWindow.isShowingAlternates()) {
                popupWindow.dismiss();
            }
        }
        invalidate();
    }

    public boolean isLongPressSymbolsEnabled() {
        return longPressSymbolsEnabled;
    }

    public void setLongPressDelayMs(long delayMs) {
        this.longPressDelayMs = Math.max(50L, delayMs);
    }

    public long getLongPressDelayMs() {
        return longPressDelayMs;
    }

    public void setShiftState(int shiftState) {
        if (this.shiftState != shiftState) {
            this.shiftState = shiftState;
            invalidate();
        }
    }

    public void setKeyboardSpec(KeyboardSpec spec) {
        if (spec == null) {
            return;
        }
        cancelInteraction();
        this.keyboardSpec = spec;
        if (getWidth() > 0 && getHeight() > 0) {
            computeKeyBounds(getWidth(), getHeight());
        }
        invalidate();
    }

    public int computeDesiredHeightPx() {
        Configuration cfg = getResources().getConfiguration();
        boolean landscape = cfg.orientation == Configuration.ORIENTATION_LANDSCAPE;
        int rowHeightDp = landscape ? 38 : 50;
        int verticalPadDp = landscape ? 8 : 12;
        int rows = keyboardSpec != null ? keyboardSpec.rows.length : 4;
        if (rows > 4) {
            // Five-row layouts (number row on): keep a modest footprint on 320x480 devices.
            rowHeightDp = landscape ? 33 : 43;
        }
        return Math.round((rows * rowHeightDp + verticalPadDp) * density);
    }

    public void dismissPopups() {
        cancelInteraction();
    }

    private void applyTheme() {
        dividerPaint.setColor(theme.topDivider);
        keyShadowPaint.setColor(theme.keyCharShadow);
        hintPaint.setColor(theme.textHint);
        updateBackgroundShader(getHeight());
    }

    private void updateBackgroundShader(int height) {
        if (height <= 0) {
            bgPaint.setShader(null);
            bgPaint.setColor(theme.bgTop);
            return;
        }
        if (height != lastBgHeight || bgPaint.getShader() == null) {
            lastBgHeight = height;
            bgPaint.setShader(new LinearGradient(
                    0f, 0f, 0f, height,
                    theme.bgTop, theme.bgBottom,
                    Shader.TileMode.CLAMP));
        }
    }

    @Override
    protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
        int width = MeasureSpec.getSize(widthMeasureSpec);
        int height = computeDesiredHeightPx();
        setMeasuredDimension(width, height);
    }

    @Override
    protected void onSizeChanged(int w, int h, int oldw, int oldh) {
        super.onSizeChanged(w, h, oldw, oldh);
        updateBackgroundShader(h);
        computeKeyBounds(w, h);
    }

    private void computeKeyBounds(int viewWidth, int viewHeight) {
        if (keyboardSpec == null || viewWidth <= 0 || viewHeight <= 0) {
            keyBounds = new KeyBounds[0];
            return;
        }

        KeyRow[] rows = keyboardSpec.rows;
        int totalKeys = 0;
        for (int r = 0; r < rows.length; r++) {
            totalKeys += rows[r].keys.length;
        }
        KeyBounds[] bounds = new KeyBounds[totalKeys];

        float topMargin = Math.max(1f, density) + 4f * density;
        float bottomMargin = 4f * density;
        float sideMargin = 2f * density;
        float hGap = 3.5f * density;
        float vGap = 5.5f * density;

        float usableH = Math.max(1f, viewHeight - topMargin - bottomMargin);
        float rowH = (usableH - vGap * (rows.length - 1)) / rows.length;
        float usableW = Math.max(1f, viewWidth - sideMargin * 2f);

        int outIdx = 0;
        for (int r = 0; r < rows.length; r++) {
            KeyRow row = rows[r];
            float totalWeight = row.getTotalWeight();
            float unitW = usableW / totalWeight;
            float x = sideMargin + row.sidePaddingWeight * unitW;
            float y = topMargin + r * (rowH + vGap);

            for (int c = 0; c < row.keys.length; c++) {
                KeySpec spec = row.keys[c];
                float cellW = spec.weight * unitW;
                RectF rect = new RectF(
                        x + hGap * 0.5f,
                        y,
                        x + cellW - hGap * 0.5f,
                        y + rowH);
                bounds[outIdx++] = new KeyBounds(spec, rect);
                x += cellW;
            }
        }
        this.keyBounds = bounds;
    }

    @Override
    protected void onDraw(Canvas canvas) {
        int w = getWidth();
        int h = getHeight();
        if (w <= 0 || h <= 0) {
            return;
        }

        updateBackgroundShader(h);
        canvas.drawRect(0f, 0f, w, h, bgPaint);

        // Top 1dp Neotica periwinkle hairline divider
        float hairline = Math.max(1f, density);
        canvas.drawRect(0f, 0f, w, hairline, dividerPaint);

        boolean shifted = (shiftState == ShiftStateController.SHIFT_ON
                || shiftState == ShiftStateController.SHIFT_CAPS_LOCK);
        boolean capsLock = (shiftState == ShiftStateController.SHIFT_CAPS_LOCK);
        float radius = 5f * density;
        float shadowOffset = Math.max(1f, 1.5f * density);

        for (int i = 0; i < keyBounds.length; i++) {
            KeyBounds kb = keyBounds[i];
            KeySpec spec = kb.spec;
            RectF rect = kb.rect;
            boolean isPressed = (kb == pressedKey);

            boolean isShiftKey = (spec.code == KeyboardLayouts.KEYCODE_SHIFT);
            boolean isActionKey = (spec.type == KeyboardLayouts.TYPE_ACTION);
            boolean useAccentFill = isActionKey || (isShiftKey && capsLock);

            // Subtle bottom drop bevel for crisp retro depth
            drawRect.set(rect.left, rect.top + shadowOffset, rect.right, rect.bottom + shadowOffset);
            canvas.drawRoundRect(drawRect, radius, radius, keyShadowPaint);

            // Keycap fill
            int fillColor;
            if (useAccentFill) {
                fillColor = isPressed ? theme.accentPressed : theme.accentBg;
            } else if (spec.type == KeyboardLayouts.TYPE_MODIFIER) {
                fillColor = isPressed ? theme.keyModPressed : theme.keyModBg;
            } else if (spec.type == KeyboardLayouts.TYPE_SPACE) {
                fillColor = isPressed ? theme.keyCharPressed : theme.keySpaceBg;
            } else {
                fillColor = isPressed ? theme.keyCharPressed : theme.keyCharBg;
            }
            keyFillPaint.setColor(fillColor);
            canvas.drawRoundRect(rect, radius, radius, keyFillPaint);

            // Draw key content
            if (isShiftKey) {
                drawShiftIcon(canvas, rect, shifted, capsLock);
            } else if (spec.code == KeyboardLayouts.KEYCODE_DELETE) {
                drawBackspaceIcon(canvas, rect);
            } else if (spec.code == KeyboardLayouts.KEYCODE_ENTER
                    && "\u21B5".equals(spec.label)) {
                drawReturnIcon(canvas, rect, useAccentFill ? theme.accentText : theme.textPrimary);
            } else if (spec.code == KeyboardLayouts.KEYCODE_EMOJI) {
                drawSmileyIcon(canvas, rect);
            } else if (spec.emojiComma) {
                drawEmojiCommaIcon(canvas, rect, spec);
            } else if (spec.type == KeyboardLayouts.TYPE_SPACE) {
                drawSpacebarHint(canvas, rect);
            } else {
                drawKeyLabel(canvas, rect, spec, shifted, useAccentFill);
            }

            // Draw sub-hints (top-left Latin / top-right symbol) or subtle long-press dot
            drawKeyHint(canvas, rect, spec);
        }
    }

    private void drawKeyLabel(Canvas canvas, RectF rect, KeySpec spec, boolean shifted, boolean useAccentFill) {
        String label = spec.getDisplayLabel(shifted);
        if (label == null || label.length() == 0) {
            return;
        }

        if (FhltrGlyphRenderer.isFhltrLabel(label)) {
            int color = useAccentFill ? theme.accentText : theme.textPrimary;
            fhltrRenderer.drawLabel(canvas, rect, label, color, theme.textHint);
            return;
        }

        if (useAccentFill) {
            labelPaint.setColor(theme.accentText);
            labelPaint.setTypeface(Typeface.DEFAULT_BOLD);
        } else if (spec.type == KeyboardLayouts.TYPE_MODIFIER) {
            labelPaint.setColor(theme.textSecondary);
            labelPaint.setTypeface(Typeface.DEFAULT_BOLD);
        } else {
            labelPaint.setColor(theme.textPrimary);
            labelPaint.setTypeface(Typeface.DEFAULT);
        }

        float baseSize;
        if (label.length() == 1) {
            baseSize = Math.min(rect.height() * 0.44f, 20f * density);
        } else if (label.length() <= 4) {
            baseSize = Math.min(rect.height() * 0.31f, 13.5f * density);
        } else {
            baseSize = Math.min(rect.height() * 0.27f, 12f * density);
        }
        labelPaint.setTextSize(baseSize);

        // Shrink if wider than keycap
        float maxW = rect.width() - 6f * density;
        float measured = labelPaint.measureText(label);
        if (measured > maxW && measured > 0f) {
            labelPaint.setTextSize(baseSize * (maxW / measured));
        }

        Paint.FontMetrics fm = labelPaint.getFontMetrics();
        float baseline = rect.centerY() - (fm.ascent + fm.descent) / 2f;
        canvas.drawText(label, rect.centerX(), baseline, labelPaint);
    }

    private void drawKeyHint(Canvas canvas, RectF rect, KeySpec spec) {
        boolean drewHint = false;
        if (spec.hint != null && spec.hint.length() > 0) {
            hintPaint.setColor(theme.textHint);
            hintPaint.setTextSize(Math.min(rect.height() * 0.22f, 9.5f * density));
            Paint.FontMetrics fm = hintPaint.getFontMetrics();
            float y = rect.top - fm.ascent + 1.5f * density;
            if (spec.hintOnLeft) {
                hintPaint.setTextAlign(Paint.Align.LEFT);
                canvas.drawText(spec.hint, rect.left + 3f * density, y, hintPaint);
                hintPaint.setTextAlign(Paint.Align.RIGHT);
            } else {
                hintPaint.setTextAlign(Paint.Align.RIGHT);
                canvas.drawText(spec.hint, rect.right - 3f * density, y, hintPaint);
            }
            drewHint = true;
        }
        if (longPressSymbolsEnabled && spec.symbolHint != null && spec.symbolHint.length() > 0) {
            hintPaint.setColor(theme.textHint);
            hintPaint.setTextSize(Math.min(rect.height() * 0.22f, 9.5f * density));
            Paint.FontMetrics fm = hintPaint.getFontMetrics();
            float y = rect.top - fm.ascent + 1.5f * density;
            hintPaint.setTextAlign(Paint.Align.RIGHT);
            canvas.drawText(spec.symbolHint, rect.right - 3f * density, y, hintPaint);
            drewHint = true;
        }
        if (!drewHint && shouldShowPopupDot(spec)) {
            hintPaint.setColor(theme.textHint);
            float dotR = Math.max(1f, 1.15f * density);
            canvas.drawCircle(rect.right - 4.5f * density, rect.top + 4.5f * density, dotR, hintPaint);
        }
    }

    private boolean shouldShowPopupDot(KeySpec spec) {
        if (!spec.hasPopups() || spec.emojiComma) {
            return false;
        }
        if (spec.type == KeyboardLayouts.TYPE_CHAR) {
            return longPressSymbolsEnabled;
        }
        return spec.code == KeyboardLayouts.KEYCODE_EMOJI
                || spec.code == KeyboardLayouts.KEYCODE_MODE_SYMBOLS;
    }

    private void drawShiftIcon(Canvas canvas, RectF rect, boolean shifted, boolean capsLock) {
        float cx = rect.centerX();
        float cy = rect.centerY();
        float s = Math.min(rect.width(), rect.height()) * 0.25f;

        iconPath.reset();
        iconPath.moveTo(cx, cy - s * 1.05f);
        iconPath.lineTo(cx + s * 1.05f, cy + s * 0.05f);
        iconPath.lineTo(cx + s * 0.45f, cy + s * 0.05f);
        iconPath.lineTo(cx + s * 0.45f, cy + s * 0.90f);
        iconPath.lineTo(cx - s * 0.45f, cy + s * 0.90f);
        iconPath.lineTo(cx - s * 0.45f, cy + s * 0.05f);
        iconPath.lineTo(cx - s * 1.05f, cy + s * 0.05f);
        iconPath.close();

        if (capsLock) {
            iconPaint.setStyle(Paint.Style.FILL);
            iconPaint.setColor(theme.accentText);
            canvas.drawPath(iconPath, iconPaint);
            // Underline indicator bar for Caps Lock
            float barY = cy + s * 1.25f;
            iconPaint.setStyle(Paint.Style.STROKE);
            iconPaint.setStrokeWidth(Math.max(1.5f, 2f * density));
            canvas.drawLine(cx - s * 0.65f, barY, cx + s * 0.65f, barY, iconPaint);
        } else if (shifted) {
            iconPaint.setStyle(Paint.Style.FILL);
            iconPaint.setColor(theme.accentPressed);
            canvas.drawPath(iconPath, iconPaint);
        } else {
            iconPaint.setStyle(Paint.Style.STROKE);
            iconPaint.setStrokeWidth(Math.max(1.5f, 1.7f * density));
            iconPaint.setColor(theme.textSecondary);
            canvas.drawPath(iconPath, iconPaint);
        }
    }

    private void drawBackspaceIcon(Canvas canvas, RectF rect) {
        float cx = rect.centerX();
        float cy = rect.centerY();
        float halfW = Math.min(rect.width() * 0.28f, 11f * density);
        float halfH = Math.min(rect.height() * 0.22f, 7.5f * density);

        iconPath.reset();
        iconPath.moveTo(cx - halfW, cy);
        iconPath.lineTo(cx - halfW * 0.35f, cy - halfH);
        iconPath.lineTo(cx + halfW, cy - halfH);
        iconPath.lineTo(cx + halfW, cy + halfH);
        iconPath.lineTo(cx - halfW * 0.35f, cy + halfH);
        iconPath.close();

        iconPaint.setStyle(Paint.Style.STROKE);
        iconPaint.setStrokeWidth(Math.max(1.4f, 1.6f * density));
        iconPaint.setColor(theme.textSecondary);
        canvas.drawPath(iconPath, iconPaint);

        // Inner 'X'
        float xOff = halfW * 0.22f;
        float r = halfH * 0.42f;
        canvas.drawLine(cx + xOff - r, cy - r, cx + xOff + r, cy + r, iconPaint);
        canvas.drawLine(cx + xOff + r, cy - r, cx + xOff - r, cy + r, iconPaint);
    }

    private void drawReturnIcon(Canvas canvas, RectF rect, int color) {
        float cx = rect.centerX();
        float cy = rect.centerY();
        float halfW = Math.min(rect.width() * 0.22f, 9f * density);
        float halfH = Math.min(rect.height() * 0.19f, 6.5f * density);

        iconPaint.setStyle(Paint.Style.STROKE);
        iconPaint.setStrokeWidth(Math.max(1.6f, 1.9f * density));
        iconPaint.setColor(color);

        iconPath.reset();
        iconPath.moveTo(cx + halfW, cy - halfH);
        iconPath.lineTo(cx + halfW, cy + halfH * 0.35f);
        iconPath.lineTo(cx - halfW, cy + halfH * 0.35f);
        canvas.drawPath(iconPath, iconPaint);

        // Arrowhead
        float head = halfH * 0.55f;
        canvas.drawLine(cx - halfW, cy + halfH * 0.35f, cx - halfW + head, cy + halfH * 0.35f - head, iconPaint);
        canvas.drawLine(cx - halfW, cy + halfH * 0.35f, cx - halfW + head, cy + halfH * 0.35f + head, iconPaint);
    }

    private void drawSmileyIcon(Canvas canvas, RectF rect) {
        float cx = rect.centerX();
        float cy = rect.centerY();
        float r = Math.min(rect.width(), rect.height()) * 0.24f;
        drawSmileyAt(canvas, cx, cy, r);
    }

    private void drawSmileyAt(Canvas canvas, float cx, float cy, float r) {
        iconPaint.setStyle(Paint.Style.STROKE);
        iconPaint.setStrokeWidth(Math.max(1.3f, 1.5f * density));
        iconPaint.setColor(theme.textSecondary);
        canvas.drawCircle(cx, cy, r, iconPaint);

        // Eyes
        iconPaint.setStyle(Paint.Style.FILL);
        float eyeR = Math.max(1.1f, r * 0.14f);
        canvas.drawCircle(cx - r * 0.33f, cy - r * 0.20f, eyeR, iconPaint);
        canvas.drawCircle(cx + r * 0.33f, cy - r * 0.20f, eyeR, iconPaint);

        // Smile arc
        iconPaint.setStyle(Paint.Style.STROKE);
        drawRect.set(cx - r * 0.48f, cy - r * 0.30f, cx + r * 0.48f, cy + r * 0.52f);
        canvas.drawArc(drawRect, 20f, 140f, false, iconPaint);
    }

    /** Gboard-style combined comma/emoji key: smiley above, comma glyph below. */
    private void drawEmojiCommaIcon(Canvas canvas, RectF rect, KeySpec spec) {
        float cx = rect.centerX();
        float cy = rect.centerY() - rect.height() * 0.10f;
        float r = Math.min(rect.width(), rect.height()) * 0.19f;
        drawSmileyAt(canvas, cx, cy, r);

        String label = (spec.label != null && spec.label.length() > 0) ? spec.label : ",";
        RectF subRect = new RectF(
                rect.left,
                rect.centerY() + rect.height() * 0.10f,
                rect.right,
                rect.bottom - rect.height() * 0.04f);
        if (FhltrGlyphRenderer.isFhltrLabel(label)) {
            fhltrRenderer.drawLabel(canvas, subRect, label, theme.textSecondary, theme.textHint);
        } else {
            labelPaint.setColor(theme.textSecondary);
            labelPaint.setTypeface(Typeface.DEFAULT_BOLD);
            labelPaint.setTextSize(Math.min(rect.height() * 0.25f, 10.5f * density));
            Paint.FontMetrics fm = labelPaint.getFontMetrics();
            float baseline = subRect.centerY() - (fm.ascent + fm.descent) / 2f;
            canvas.drawText(label, rect.centerX(), baseline, labelPaint);
        }
    }

    private void drawSpacebarHint(Canvas canvas, RectF rect) {
        hintPaint.setColor(theme.textHint);
        hintPaint.setTextAlign(Paint.Align.CENTER);
        hintPaint.setTextSize(Math.min(rect.height() * 0.24f, 10.5f * density));
        Paint.FontMetrics fm = hintPaint.getFontMetrics();
        float baseline = rect.centerY() - (fm.ascent + fm.descent) / 2f;
        String label = (keyboardSpec != null && keyboardSpec.mode == KeyboardLayouts.MODE_FHLTR)
                ? "FH-LTR"
                : "Neotica";
        canvas.drawText(label, rect.centerX(), baseline, hintPaint);
        hintPaint.setTextAlign(Paint.Align.RIGHT);
    }

    @Override
    public boolean onTouchEvent(MotionEvent event) {
        if (Build.VERSION.SDK_INT >= 5) {
            return handleMultiTouchEvent(event);
        }
        return handleSingleTouchEvent(event);
    }

    private boolean handleSingleTouchEvent(MotionEvent event) {
        int action = event.getAction();
        float x = event.getX();
        float y = event.getY();

        if (action == MotionEvent.ACTION_DOWN) {
            activePointerId = 0;
            onPointerDown(x, y);
            return true;
        } else if (action == MotionEvent.ACTION_MOVE) {
            onPointerMove(x, y);
            return true;
        } else if (action == MotionEvent.ACTION_UP) {
            onPointerUp(x, y);
            activePointerId = -1;
            return true;
        } else if (action == MotionEvent.ACTION_CANCEL) {
            cancelInteraction();
            return true;
        }
        return false;
    }

    private boolean handleMultiTouchEvent(MotionEvent event) {
        int action = MultiTouchCompat.getActionMasked(event);
        int actionIndex = MultiTouchCompat.getActionIndex(event);

        switch (action) {
            case MotionEvent.ACTION_DOWN:
                activePointerId = MultiTouchCompat.getPointerId(event, 0);
                onPointerDown(MultiTouchCompat.getX(event, 0), MultiTouchCompat.getY(event, 0));
                return true;

            case MultiTouchCompat.ACTION_POINTER_DOWN: {
                // Multi-touch rollover: commit the previously held key before switching
                // to the newly pressed finger for responsive two-thumb typing.
                if (pressedKey != null && !popupWindow.isShowingAlternates()) {
                    if (!deleteSwipeController.isActive()) {
                        commitKey(pressedKey);
                    }
                    clearPressedState();
                }
                activePointerId = MultiTouchCompat.getPointerId(event, actionIndex);
                onPointerDown(
                        MultiTouchCompat.getX(event, actionIndex),
                        MultiTouchCompat.getY(event, actionIndex));
                return true;
            }

            case MotionEvent.ACTION_MOVE: {
                int idx = MultiTouchCompat.findPointerIndex(event, activePointerId);
                if (idx >= 0) {
                    onPointerMove(MultiTouchCompat.getX(event, idx), MultiTouchCompat.getY(event, idx));
                }
                return true;
            }

            case MultiTouchCompat.ACTION_POINTER_UP: {
                int pointerId = MultiTouchCompat.getPointerId(event, actionIndex);
                if (pointerId == activePointerId) {
                    onPointerUp(
                            MultiTouchCompat.getX(event, actionIndex),
                            MultiTouchCompat.getY(event, actionIndex));
                    activePointerId = -1;
                }
                return true;
            }

            case MotionEvent.ACTION_UP: {
                int idx = MultiTouchCompat.findPointerIndex(event, activePointerId);
                if (idx >= 0) {
                    onPointerUp(MultiTouchCompat.getX(event, idx), MultiTouchCompat.getY(event, idx));
                } else {
                    clearPressedState();
                }
                activePointerId = -1;
                return true;
            }

            case MotionEvent.ACTION_CANCEL:
                cancelInteraction();
                return true;

            default:
                return false;
        }
    }

    private void onPointerDown(float x, float y) {
        KeyBounds kb = findKeyAt(x, y);
        setPressedKey(kb, true);
        if (kb != null && kb.spec.code == KeyboardLayouts.KEYCODE_DELETE) {
            deleteSwipeController.reset();
            deleteSwipeStartX = x;
            deleteSwipeTracking = true;
        }
    }

    private void onPointerMove(float x, float y) {
        if (popupWindow.isShowingAlternates()) {
            popupWindow.updateAlternateSelection(this, x);
            return;
        }
        if (deleteSwipeTracking && pressedKey != null
                && pressedKey.spec.code == KeyboardLayouts.KEYCODE_DELETE) {
            int additionalWords = deleteSwipeController.onDrag(x - deleteSwipeStartX);
            if (deleteSwipeController.isActive()) {
                handler.removeMessages(MSG_REPEAT_DELETE);
                handler.removeMessages(MSG_LONG_PRESS);
                repeatTriggered = true;
                if (additionalWords > 0 && listener != null) {
                    for (int i = 0; i < additionalWords; i++) {
                        listener.onDeleteWord();
                    }
                }
                invalidate();
                return;
            }
            if (x < deleteSwipeStartX) {
                // Stay anchored to Backspace while dragging left so slow swipes that briefly
                // leave the keycap still reach the word-delete activation threshold.
                return;
            }
        }
        KeyBounds kb = findKeyAt(x, y);
        if (kb != pressedKey) {
            setPressedKey(kb, false);
        }
    }

    private void onPointerUp(float x, float y) {
        if (popupWindow.isShowingAlternates()) {
            KeyBounds origin = pressedKey;
            String chosen = popupWindow.getSelectedAlternate();
            clearPressedState();
            if (origin != null && chosen != null && listener != null) {
                boolean isEmojiKey = origin.spec.code == KeyboardLayouts.KEYCODE_EMOJI
                        || origin.spec.emojiComma;
                boolean isSymbolsKey = origin.spec.code == KeyboardLayouts.KEYCODE_MODE_SYMBOLS;
                if (KeyboardLayouts.POPUP_LABEL_SETTINGS.equals(chosen)
                        && (isEmojiKey || isSymbolsKey)) {
                    listener.onKey(KeyboardLayouts.KEYCODE_OPEN_SETTINGS, null);
                    return;
                }
                if (KeyboardLayouts.POPUP_LABEL_EMOJI.equals(chosen)
                        && (isSymbolsKey || origin.spec.emojiComma)) {
                    listener.onKey(KeyboardLayouts.KEYCODE_EMOJI, null);
                    return;
                }
                if ((KeyboardLayouts.POPUP_LABEL_FH.equals(chosen)
                        || KeyboardLayouts.POPUP_LABEL_EN.equals(chosen))
                        && (isEmojiKey || isSymbolsKey)) {
                    listener.onKey(KeyboardLayouts.KEYCODE_SWITCH_SCRIPT, chosen);
                    return;
                }
            }
            if (chosen != null && chosen.length() > 0 && listener != null) {
                listener.onText(chosen);
            }
            return;
        }

        KeyBounds target = pressedKey != null ? pressedKey : findKeyAt(x, y);
        boolean alreadyRepeated = repeatTriggered || deleteSwipeController.isActive();
        clearPressedState();

        if (target != null && !alreadyRepeated) {
            commitKey(target);
        }
    }

    private void setPressedKey(KeyBounds kb, boolean triggerFeedback) {
        handler.removeMessages(MSG_LONG_PRESS);
        handler.removeMessages(MSG_REPEAT_DELETE);
        repeatTriggered = false;
        deleteSwipeTracking = false;
        deleteSwipeController.reset();
        pressedKey = kb;

        if (kb == null) {
            popupWindow.dismiss();
            invalidate();
            return;
        }

        if (triggerFeedback && listener != null) {
            listener.onPressFeedback(kb.spec.code);
        }

        boolean shifted = (shiftState == ShiftStateController.SHIFT_ON
                || shiftState == ShiftStateController.SHIFT_CAPS_LOCK);
        if (keyPreviewEnabled && kb.spec.type == KeyboardLayouts.TYPE_CHAR) {
            popupWindow.showPreview(this, kb.rect, kb.spec.getDisplayLabel(shifted));
        } else {
            popupWindow.dismiss();
        }

        if (kb.spec.repeatable) {
            handler.sendEmptyMessageDelayed(MSG_REPEAT_DELETE, REPEAT_INITIAL_DELAY_MS);
        } else if (kb.spec.hasPopups()
                && (kb.spec.type != KeyboardLayouts.TYPE_CHAR || longPressSymbolsEnabled)) {
            handler.sendEmptyMessageDelayed(MSG_LONG_PRESS, longPressDelayMs);
        }
        invalidate();
    }

    private void handleLongPress() {
        if (pressedKey == null || !pressedKey.spec.hasPopups()) {
            return;
        }
        if (pressedKey.spec.type == KeyboardLayouts.TYPE_CHAR && !longPressSymbolsEnabled) {
            return;
        }
        boolean shifted = (shiftState == ShiftStateController.SHIFT_ON
                || shiftState == ShiftStateController.SHIFT_CAPS_LOCK);
        String[] raw = pressedKey.spec.popups;
        String[] display = new String[raw.length];
        for (int i = 0; i < raw.length; i++) {
            String item = raw[i];
            if (shifted && item.length() == 1 && Character.isLetter(item.charAt(0))) {
                display[i] = item.toUpperCase(Locale.US);
            } else {
                display[i] = item;
            }
        }
        popupWindow.showAlternates(this, pressedKey.rect, display);
    }

    private void commitKey(KeyBounds kb) {
        if (listener == null || kb == null) {
            return;
        }
        KeySpec spec = kb.spec;
        if (spec.code == KeyboardLayouts.KEYCODE_COMMIT_STRING && spec.commitText != null) {
            listener.onText(spec.commitText);
            return;
        }
        boolean shifted = (shiftState == ShiftStateController.SHIFT_ON
                || shiftState == ShiftStateController.SHIFT_CAPS_LOCK);
        listener.onKey(spec.code, spec.getDisplayLabel(shifted));
    }

    private void clearPressedState() {
        handler.removeMessages(MSG_LONG_PRESS);
        handler.removeMessages(MSG_REPEAT_DELETE);
        pressedKey = null;
        repeatTriggered = false;
        deleteSwipeTracking = false;
        deleteSwipeController.reset();
        popupWindow.dismiss();
        invalidate();
    }

    private void cancelInteraction() {
        activePointerId = -1;
        clearPressedState();
    }

    private KeyBounds findKeyAt(float x, float y) {
        KeyBounds nearest = null;
        float bestDistSq = Float.MAX_VALUE;
        for (int i = 0; i < keyBounds.length; i++) {
            KeyBounds kb = keyBounds[i];
            if (kb.rect.contains(x, y)) {
                return kb;
            }
            float dx = Math.max(0f, Math.max(kb.rect.left - x, x - kb.rect.right));
            float dy = Math.max(0f, Math.max(kb.rect.top - y, y - kb.rect.bottom));
            float distSq = dx * dx + dy * dy;
            if (distSq < bestDistSq) {
                bestDistSq = distSq;
                nearest = kb;
            }
        }
        float maxSnap = 12f * density;
        return (nearest != null && bestDistSq <= maxSnap * maxSnap) ? nearest : null;
    }
}
