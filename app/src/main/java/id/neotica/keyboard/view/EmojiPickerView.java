package id.neotica.keyboard.view;

import android.content.Context;
import android.content.res.Configuration;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.os.Handler;
import android.os.Message;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewConfiguration;
import android.widget.LinearLayout;
import android.widget.ScrollView;

import id.neotica.keyboard.R;
import id.neotica.keyboard.layout.EmojiCatalog;
import id.neotica.keyboard.layout.EmojiSkinTones;

/**
 * Categorized single-codepoint Emoji 17.0 picker matching NeoticaKeyboardView's height.
 *
 * <p>Uses a Canvas-drawn {@link EmojiGridCanvasView} inside a {@link ScrollView} that only
 * paints rows intersecting {@code canvas.getClipBounds()}, keeping memory footprint tiny
 * on 128 MB Android 1.6 Donut devices while scrolling smoothly through 1,350+ emojis.
 */
public final class EmojiPickerView extends LinearLayout {

    public interface OnEmojiActionListener {
        void onEmojiSelected(String baseEmoji, int skinToneIndex);
        void onBackspace();
        void onBackToKeyboard();
    }

    private final float density;
    private final CategoryTabBar tabBar;
    private final ScrollView scrollView;
    private final EmojiGridCanvasView gridView;
    private final BottomActionBar bottomBar;

    private KeyboardTheme theme = KeyboardTheme.INDIGO;
    private OnEmojiActionListener listener;
    private int currentCategory = EmojiCatalog.CATEGORY_SMILEYS;
    private String[] recentEmojis = new String[0];
    private boolean fullCatalogEnabled = false;
    private int targetHeightPx;

    public EmojiPickerView(Context context) {
        super(context);
        setOrientation(VERTICAL);
        this.density = context.getResources().getDisplayMetrics().density;

        this.tabBar = new CategoryTabBar(context, density);
        this.gridView = new EmojiGridCanvasView(context, density);
        this.scrollView = new ScrollView(context);
        this.scrollView.setVerticalScrollBarEnabled(true);
        this.scrollView.setFadingEdgeLength(0);
        this.scrollView.addView(gridView, new LayoutParams(
                LayoutParams.FILL_PARENT, LayoutParams.WRAP_CONTENT));
        this.bottomBar = new BottomActionBar(context, density);

        addView(tabBar, new LayoutParams(LayoutParams.FILL_PARENT, dp(36)));
        LayoutParams scrollParams = new LayoutParams(LayoutParams.FILL_PARENT, 0, 1f);
        addView(scrollView, scrollParams);
        addView(bottomBar, new LayoutParams(LayoutParams.FILL_PARENT, dp(40)));

        setTheme(KeyboardTheme.INDIGO);
        selectCategory(EmojiCatalog.CATEGORY_SMILEYS);
    }

    public void setTargetHeightPx(int heightPx) {
        this.targetHeightPx = heightPx;
        requestLayout();
    }

    @Override
    protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
        if (targetHeightPx > 0) {
            heightMeasureSpec = MeasureSpec.makeMeasureSpec(targetHeightPx, MeasureSpec.EXACTLY);
        }
        super.onMeasure(widthMeasureSpec, heightMeasureSpec);
    }

    public void setOnEmojiActionListener(OnEmojiActionListener listener) {
        this.listener = listener;
    }

    public void setTheme(KeyboardTheme theme) {
        this.theme = theme != null ? theme : KeyboardTheme.INDIGO;
        setBackgroundColor(this.theme.bgBottom);
        tabBar.setTheme(this.theme);
        gridView.setTheme(this.theme);
        bottomBar.setTheme(this.theme);
    }

    public void setSkinToneState(boolean supported, int preferredTone) {
        boolean modeChanged = this.fullCatalogEnabled != supported;
        this.fullCatalogEnabled = supported;
        tabBar.setCatalogMode(supported);
        gridView.setSkinToneState(supported, preferredTone);
        if (modeChanged) {
            if (currentCategory >= EmojiCatalog.getCategoryCount(supported)) {
                currentCategory = EmojiCatalog.CATEGORY_SMILEYS;
            }
            selectCategory(currentCategory);
        }
    }

    public void setLongPressDelayMs(long delayMs) {
        gridView.setLongPressDelayMs(delayMs);
    }

    public void dismissPopups() {
        gridView.cancelSkinLongPress();
    }

    public void setRecentEmojis(String[] recents) {
        this.recentEmojis = recents != null ? recents : new String[0];
        if (currentCategory == EmojiCatalog.CATEGORY_RECENTS) {
            gridView.setEmojis(this.recentEmojis, true);
        }
    }

    public void openDefaultCategory() {
        if (recentEmojis != null && recentEmojis.length > 0) {
            selectCategory(EmojiCatalog.CATEGORY_RECENTS);
        } else {
            selectCategory(EmojiCatalog.CATEGORY_SMILEYS);
        }
    }

    public void selectCategory(int category) {
        int count = EmojiCatalog.getCategoryCount(fullCatalogEnabled);
        if (category < 0 || category >= count) {
            category = EmojiCatalog.CATEGORY_SMILEYS;
        }
        this.currentCategory = category;
        tabBar.setSelectedCategory(category);
        bottomBar.setCategoryTitle(EmojiCatalog.CATEGORY_NAMES[category]);
        if (category == EmojiCatalog.CATEGORY_RECENTS) {
            gridView.setEmojis(recentEmojis, true);
        } else {
            gridView.setEmojis(EmojiCatalog.getCategoryEmojis(category, fullCatalogEnabled), false);
        }
        scrollView.scrollTo(0, 0);
    }

    public void stopRepeats() {
        bottomBar.stopRepeat();
    }

    private int dp(int value) {
        return Math.round(value * density);
    }

    private final class CategoryTabBar extends View {
        private final float density;
        private final Paint bgPaint = new Paint();
        private final Paint dividerPaint = new Paint();
        private final Paint indicatorPaint = new Paint();
        private final Paint iconPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private KeyboardTheme barTheme = KeyboardTheme.INDIGO;
        private int selectedCategory = EmojiCatalog.CATEGORY_SMILEYS;
        private boolean fullCatalog = false;

        CategoryTabBar(Context context, float density) {
            super(context);
            this.density = density;
            iconPaint.setTextAlign(Paint.Align.CENTER);
        }

        void setTheme(KeyboardTheme theme) {
            this.barTheme = theme;
            bgPaint.setColor(theme.tabBarBg);
            dividerPaint.setColor(theme.topDivider);
            indicatorPaint.setColor(theme.tabIndicator);
            invalidate();
        }

        void setSelectedCategory(int category) {
            this.selectedCategory = category;
            invalidate();
        }

        void setCatalogMode(boolean full) {
            this.fullCatalog = full;
            invalidate();
        }

        @Override
        protected void onDraw(Canvas canvas) {
            float w = getWidth();
            float h = getHeight();
            if (w <= 0 || h <= 0) {
                return;
            }
            canvas.drawRect(0f, 0f, w, h, bgPaint);

            // Top 1dp Neotica periwinkle hairline divider
            float hairline = Math.max(1f, density);
            canvas.drawRect(0f, 0f, w, hairline, dividerPaint);

            int count = EmojiCatalog.getCategoryCount(fullCatalog);
            String[] icons = EmojiCatalog.getCategoryIcons(fullCatalog);
            float tabW = w / count;
            iconPaint.setTextSize(Math.min(tabW * 0.56f, 17f * density));
            Paint.FontMetrics fm = iconPaint.getFontMetrics();
            float baseline = (h - fm.ascent - fm.descent) / 2f;

            for (int i = 0; i < count; i++) {
                float left = i * tabW;
                boolean active = (i == selectedCategory);
                iconPaint.setColor(active ? barTheme.textPrimary : barTheme.textHint);
                canvas.drawText(icons[i], left + tabW / 2f, baseline, iconPaint);

                if (active) {
                    float indH = Math.max(2f, 2.5f * density);
                    canvas.drawRect(left + 4f * density, h - indH, left + tabW - 4f * density, h, indicatorPaint);
                }
            }
        }

        @Override
        public boolean onTouchEvent(MotionEvent event) {
            if (event.getAction() == MotionEvent.ACTION_DOWN || event.getAction() == MotionEvent.ACTION_UP) {
                float w = getWidth();
                if (w > 0) {
                    int count = EmojiCatalog.getCategoryCount(fullCatalog);
                    int idx = (int) (event.getX() / (w / count));
                    idx = Math.max(0, Math.min(count - 1, idx));
                    if (event.getAction() == MotionEvent.ACTION_UP && idx != selectedCategory) {
                        selectCategory(idx);
                    }
                }
                return true;
            }
            return super.onTouchEvent(event);
        }
    }

    private final class EmojiGridCanvasView extends View {
        private final float density;
        private final int touchSlop;
        private final Paint emojiPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint pressedPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint emptyPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Rect clipRect = new Rect();
        private final RectF cellRect = new RectF();
        private final String emptyText;

        private KeyboardTheme gridTheme = KeyboardTheme.INDIGO;
        private String[] emojis = new String[0];
        private boolean isRecentsTab = false;
        private int columns = 8;
        private int cellSizePx = 1;
        private int pressedIndex = -1;
        private float downX = 0f;
        private float downY = 0f;
        private boolean moved = false;

        private static final int MSG_SKIN_LONG_PRESS = 1;
        private static final long DEFAULT_LONG_PRESS_DELAY_MS = 380L;
        private final KeyPopupWindow tonePopup;
        private boolean skinToneSupported = false;
        private int preferredSkinTone = EmojiSkinTones.TONE_DEFAULT;
        private long longPressDelayMs = DEFAULT_LONG_PRESS_DELAY_MS;
        private int longPressCellIndex = -1;
        private int popupBaseIndex = -1;
        private boolean tonePopupShowing = false;
        private final Handler longPressHandler = new Handler() {
            @Override
            public void handleMessage(Message msg) {
                if (msg.what == MSG_SKIN_LONG_PRESS) {
                    onSkinLongPress();
                }
            }
        };

        EmojiGridCanvasView(Context context, float density) {
            super(context);
            this.density = density;
            this.touchSlop = ViewConfiguration.get(context).getScaledTouchSlop();
            this.emptyText = context.getString(R.string.emoji_recents_empty);
            this.tonePopup = new KeyPopupWindow(context);
            emojiPaint.setTextAlign(Paint.Align.CENTER);
            emptyPaint.setTextAlign(Paint.Align.CENTER);
            emptyPaint.setTextSize(13f * density);
        }

        void setTheme(KeyboardTheme theme) {
            this.gridTheme = theme;
            emojiPaint.setColor(theme.textPrimary);
            pressedPaint.setColor(theme.keyCharPressed);
            emptyPaint.setColor(theme.textHint);
            tonePopup.setTheme(theme);
            invalidate();
        }

        void setSkinToneState(boolean supported, int preferredTone) {
            this.skinToneSupported = supported;
            this.preferredSkinTone = EmojiSkinTones.clampTone(preferredTone);
            cancelSkinLongPress();
            invalidate();
        }

        void setLongPressDelayMs(long delayMs) {
            this.longPressDelayMs = Math.max(100L, delayMs);
        }

        void cancelSkinLongPress() {
            longPressHandler.removeMessages(MSG_SKIN_LONG_PRESS);
            if (tonePopupShowing) {
                tonePopup.dismiss();
            }
            tonePopupShowing = false;
            popupBaseIndex = -1;
            longPressCellIndex = -1;
        }

        private int effectiveToneForBase(String baseEmoji) {
            if (skinToneSupported && EmojiSkinTones.supportsSkinTones(baseEmoji)) {
                return preferredSkinTone;
            }
            return EmojiSkinTones.TONE_DEFAULT;
        }

        private void onSkinLongPress() {
            if (!skinToneSupported || longPressCellIndex < 0 || longPressCellIndex >= emojis.length) {
                return;
            }
            String base = emojis[longPressCellIndex];
            if (!EmojiSkinTones.supportsSkinTones(base)) {
                return;
            }
            int width = getWidth();
            if (width <= 0 || columns <= 0 || cellSizePx <= 0) {
                return;
            }
            int col = longPressCellIndex % columns;
            int row = longPressCellIndex / columns;
            float cellW = (float) width / columns;
            cellRect.set(col * cellW, row * cellSizePx, (col + 1) * cellW, (row + 1) * cellSizePx);
            String[] items = new String[EmojiSkinTones.TONE_COUNT];
            for (int t = 0; t < EmojiSkinTones.TONE_COUNT; t++) {
                items[t] = EmojiSkinTones.getEmoji(base, t);
            }
            popupBaseIndex = longPressCellIndex;
            pressedIndex = -1;
            tonePopup.showAlternates(this, cellRect, items, preferredSkinTone, true);
            tonePopupShowing = true;
            invalidate();
        }

        void setEmojis(String[] emojis, boolean isRecentsTab) {
            cancelSkinLongPress();
            this.emojis = emojis != null ? emojis : new String[0];
            this.isRecentsTab = isRecentsTab;
            this.pressedIndex = -1;
            requestLayout();
            invalidate();
        }

        @Override
        protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
            int width = MeasureSpec.getSize(widthMeasureSpec);
            Configuration cfg = getResources().getConfiguration();
            boolean landscape = cfg.orientation == Configuration.ORIENTATION_LANDSCAPE;
            columns = landscape ? 12 : 8;
            cellSizePx = Math.max(Math.round(36f * density), width / Math.max(1, columns));
            int rows = emojis.length == 0 ? 1 : (emojis.length + columns - 1) / columns;
            int desiredHeight = Math.max(Math.round(96f * density), rows * cellSizePx + Math.round(8f * density));
            setMeasuredDimension(width, desiredHeight);
        }

        @Override
        protected void onDraw(Canvas canvas) {
            int w = getWidth();
            if (w <= 0) {
                return;
            }
            if (emojis.length == 0) {
                if (isRecentsTab) {
                    Paint.FontMetrics fm = emptyPaint.getFontMetrics();
                    float y = (getHeight() - fm.ascent - fm.descent) / 2f;
                    canvas.drawText(emptyText, w / 2f, y, emptyPaint);
                }
                return;
            }

            float cellW = (float) w / columns;
            int cellH = cellSizePx;
            emojiPaint.setTextSize(Math.min(cellW, cellH) * 0.56f);
            Paint.FontMetrics fm = emojiPaint.getFontMetrics();
            float textCenterOffset = -(fm.ascent + fm.descent) / 2f;

            canvas.getClipBounds(clipRect);
            int firstRow = Math.max(0, clipRect.top / Math.max(1, cellH));
            int totalRows = (emojis.length + columns - 1) / columns;
            int lastRow = Math.min(totalRows - 1, (clipRect.bottom / Math.max(1, cellH)) + 1);
            float pad = 2f * density;
            float radius = 5f * density;

            for (int r = firstRow; r <= lastRow; r++) {
                float top = r * cellH;
                for (int c = 0; c < columns; c++) {
                    int idx = r * columns + c;
                    if (idx >= emojis.length) {
                        break;
                    }
                    float left = c * cellW;
                    if (idx == pressedIndex) {
                        cellRect.set(left + pad, top + pad, left + cellW - pad, top + cellH - pad);
                        canvas.drawRoundRect(cellRect, radius, radius, pressedPaint);
                    }
                    String base = emojis[idx];
                    String s = skinToneSupported
                            ? EmojiSkinTones.getEmoji(base, effectiveToneForBase(base))
                            : base;
                    canvas.drawText(s, left + cellW / 2f, top + cellH / 2f + textCenterOffset, emojiPaint);
                }
            }
        }

        @Override
        public boolean onTouchEvent(MotionEvent event) {
            if (emojis.length == 0) {
                return false;
            }
            int action = event.getAction();
            float x = event.getX();
            float y = event.getY();

            if (action == MotionEvent.ACTION_DOWN) {
                downX = x;
                downY = y;
                moved = false;
                cancelSkinLongPress();
                pressedIndex = hitTest(x, y);
                if (skinToneSupported && pressedIndex >= 0 && pressedIndex < emojis.length
                        && EmojiSkinTones.supportsSkinTones(emojis[pressedIndex])) {
                    longPressCellIndex = pressedIndex;
                    longPressHandler.sendEmptyMessageDelayed(MSG_SKIN_LONG_PRESS, longPressDelayMs);
                }
                invalidate();
                return true;
            } else if (action == MotionEvent.ACTION_MOVE) {
                if (tonePopupShowing) {
                    tonePopup.updateAlternateSelection(this, x);
                    return true;
                }
                if (Math.abs(x - downX) > touchSlop || Math.abs(y - downY) > touchSlop) {
                    moved = true;
                    longPressHandler.removeMessages(MSG_SKIN_LONG_PRESS);
                    if (pressedIndex != -1) {
                        pressedIndex = -1;
                        invalidate();
                    }
                }
                return true;
            } else if (action == MotionEvent.ACTION_UP) {
                if (tonePopupShowing) {
                    int selectedTone = tonePopup.getSelectedIndex();
                    int baseIndex = popupBaseIndex;
                    cancelSkinLongPress();
                    pressedIndex = -1;
                    invalidate();
                    if (listener != null && baseIndex >= 0 && baseIndex < emojis.length) {
                        listener.onEmojiSelected(emojis[baseIndex], selectedTone);
                    }
                    return true;
                }
                longPressHandler.removeMessages(MSG_SKIN_LONG_PRESS);
                longPressCellIndex = -1;
                int idx = moved ? -1 : pressedIndex;
                pressedIndex = -1;
                invalidate();
                if (idx >= 0 && idx < emojis.length && listener != null) {
                    String base = emojis[idx];
                    listener.onEmojiSelected(base, effectiveToneForBase(base));
                }
                return true;
            } else if (action == MotionEvent.ACTION_CANCEL) {
                cancelSkinLongPress();
                pressedIndex = -1;
                invalidate();
                return true;
            }
            return false;
        }

        private int hitTest(float x, float y) {
            int w = getWidth();
            if (w <= 0 || cellSizePx <= 0 || y < 0) {
                return -1;
            }
            int col = (int) (x / ((float) w / columns));
            int row = (int) (y / cellSizePx);
            if (col < 0 || col >= columns || row < 0) {
                return -1;
            }
            int idx = row * columns + col;
            return (idx >= 0 && idx < emojis.length) ? idx : -1;
        }
    }

    private final class BottomActionBar extends View {
        private static final int MSG_REPEAT_BS = 10;
        private static final long REPEAT_DELAY_MS = 400L;
        private static final long REPEAT_INTERVAL_MS = 60L;

        private final float density;
        private final Paint bgPaint = new Paint();
        private final Paint btnPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint textPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint titlePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint iconPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Path iconPath = new Path();
        private final RectF abcRect = new RectF();
        private final RectF bsRect = new RectF();

        private KeyboardTheme barTheme = KeyboardTheme.INDIGO;
        private String categoryTitle = "Smileys";
        private boolean abcPressed = false;
        private boolean bsPressed = false;
        private boolean bsRepeated = false;

        private final Handler repeatHandler = new Handler() {
            @Override
            public void handleMessage(Message msg) {
                if (msg.what == MSG_REPEAT_BS && bsPressed && listener != null) {
                    bsRepeated = true;
                    listener.onBackspace();
                    sendEmptyMessageDelayed(MSG_REPEAT_BS, REPEAT_INTERVAL_MS);
                }
            }
        };

        BottomActionBar(Context context, float density) {
            super(context);
            this.density = density;
            textPaint.setTextAlign(Paint.Align.CENTER);
            textPaint.setTypeface(Typeface.DEFAULT_BOLD);
            textPaint.setTextSize(13f * density);
            titlePaint.setTextAlign(Paint.Align.CENTER);
            titlePaint.setTextSize(12f * density);
            iconPaint.setStyle(Paint.Style.STROKE);
            iconPaint.setStrokeCap(Paint.Cap.ROUND);
            iconPaint.setStrokeJoin(Paint.Join.ROUND);
            iconPaint.setStrokeWidth(Math.max(1.4f, 1.6f * density));
        }

        void setTheme(KeyboardTheme theme) {
            this.barTheme = theme;
            bgPaint.setColor(theme.tabBarBg);
            textPaint.setColor(theme.textPrimary);
            titlePaint.setColor(theme.textHint);
            iconPaint.setColor(theme.textSecondary);
            invalidate();
        }

        void setCategoryTitle(String title) {
            this.categoryTitle = title != null ? title : "";
            invalidate();
        }

        void stopRepeat() {
            repeatHandler.removeMessages(MSG_REPEAT_BS);
            abcPressed = false;
            bsPressed = false;
            bsRepeated = false;
            invalidate();
        }

        @Override
        protected void onSizeChanged(int w, int h, int oldw, int oldh) {
            super.onSizeChanged(w, h, oldw, oldh);
            float pad = 4f * density;
            float btnW = Math.max(58f * density, w * 0.20f);
            abcRect.set(pad, pad, pad + btnW, h - pad);
            bsRect.set(w - pad - btnW, pad, w - pad, h - pad);
        }

        @Override
        protected void onDraw(Canvas canvas) {
            float w = getWidth();
            float h = getHeight();
            if (w <= 0 || h <= 0) {
                return;
            }
            canvas.drawRect(0f, 0f, w, h, bgPaint);

            float radius = 5f * density;
            btnPaint.setColor(abcPressed ? barTheme.keyModPressed : barTheme.keyModBg);
            canvas.drawRoundRect(abcRect, radius, radius, btnPaint);
            Paint.FontMetrics fm = textPaint.getFontMetrics();
            canvas.drawText("ABC", abcRect.centerX(), abcRect.centerY() - (fm.ascent + fm.descent) / 2f, textPaint);

            Paint.FontMetrics tfm = titlePaint.getFontMetrics();
            canvas.drawText(categoryTitle, w / 2f, h / 2f - (tfm.ascent + tfm.descent) / 2f, titlePaint);

            btnPaint.setColor(bsPressed ? barTheme.keyModPressed : barTheme.keyModBg);
            canvas.drawRoundRect(bsRect, radius, radius, btnPaint);

            // Draw Backspace icon
            float cx = bsRect.centerX();
            float cy = bsRect.centerY();
            float halfW = 9f * density;
            float halfH = 6.5f * density;
            iconPath.reset();
            iconPath.moveTo(cx - halfW, cy);
            iconPath.lineTo(cx - halfW * 0.35f, cy - halfH);
            iconPath.lineTo(cx + halfW, cy - halfH);
            iconPath.lineTo(cx + halfW, cy + halfH);
            iconPath.lineTo(cx - halfW * 0.35f, cy + halfH);
            iconPath.close();
            canvas.drawPath(iconPath, iconPaint);
            float xOff = halfW * 0.22f;
            float r = halfH * 0.42f;
            canvas.drawLine(cx + xOff - r, cy - r, cx + xOff + r, cy + r, iconPaint);
            canvas.drawLine(cx + xOff + r, cy - r, cx + xOff - r, cy + r, iconPaint);
        }

        @Override
        public boolean onTouchEvent(MotionEvent event) {
            int action = event.getAction();
            float x = event.getX();
            float y = event.getY();

            if (action == MotionEvent.ACTION_DOWN) {
                if (abcRect.contains(x, y)) {
                    abcPressed = true;
                    invalidate();
                    return true;
                }
                if (bsRect.contains(x, y)) {
                    bsPressed = true;
                    bsRepeated = false;
                    repeatHandler.sendEmptyMessageDelayed(MSG_REPEAT_BS, REPEAT_DELAY_MS);
                    invalidate();
                    return true;
                }
            } else if (action == MotionEvent.ACTION_UP) {
                boolean fireAbc = abcPressed && abcRect.contains(x, y);
                boolean fireBs = bsPressed && !bsRepeated && bsRect.contains(x, y);
                stopRepeat();
                if (fireAbc && listener != null) {
                    listener.onBackToKeyboard();
                } else if (fireBs && listener != null) {
                    listener.onBackspace();
                }
                return true;
            } else if (action == MotionEvent.ACTION_CANCEL) {
                stopRepeat();
                return true;
            }
            return true;
        }
    }
}
