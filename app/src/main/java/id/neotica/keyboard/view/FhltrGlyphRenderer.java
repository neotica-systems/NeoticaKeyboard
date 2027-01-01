package id.neotica.keyboard.view;

import android.graphics.Canvas;
import android.graphics.DashPathEffect;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;

import id.neotica.keyboard.layout.FhltrGlyphs;

/**
 * Vector Canvas renderer for FH-LTR 2016 keycaps and popup previews.
 *
 * <p>Draws the canonical 100x100 stroke polylines from {@link FhltrGlyphs} directly onto
 * Android Canvas so FH-LTR keycaps look razor-sharp on any Android version (1.6 through 16)
 * regardless of whether the device has {@code FHLTR-Regular.ttf} installed system-wide.
 */
public final class FhltrGlyphRenderer {

    private final Paint strokePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint dotPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint baseGuidePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path path = new Path();
    private final RectF guideRect = new RectF();

    public FhltrGlyphRenderer(float density) {
        strokePaint.setStyle(Paint.Style.STROKE);
        strokePaint.setStrokeCap(Paint.Cap.ROUND);
        strokePaint.setStrokeJoin(Paint.Join.ROUND);

        dotPaint.setStyle(Paint.Style.FILL);

        baseGuidePaint.setStyle(Paint.Style.STROKE);
        baseGuidePaint.setStrokeWidth(Math.max(1f, 1.1f * density));
        baseGuidePaint.setPathEffect(new DashPathEffect(new float[]{2.5f * density, 2.5f * density}, 0f));
    }

    /** Returns true if {@code label} consists exclusively of 1-2 FH-LTR PUA codepoints. */
    public static boolean isFhltrLabel(String label) {
        if (label == null || label.length() == 0 || label.length() > 2) {
            return false;
        }
        for (int i = 0; i < label.length(); i++) {
            if (!FhltrGlyphs.isFhltrCodePoint(label.charAt(i))) {
                return false;
            }
        }
        return true;
    }

    /**
     * Draws a 1-char or 2-char (e.g. carrier + combining vowel) FH-LTR label centered inside
     * {@code bounds}.
     */
    public void drawLabel(Canvas canvas, RectF bounds, String label, int strokeColor, int guideColor) {
        if (!isFhltrLabel(label)) {
            return;
        }
        float size = Math.min(bounds.width() * 0.72f, bounds.height() * 0.76f);
        float left = bounds.centerX() - size / 2f;
        float top = bounds.centerY() - size / 2f;
        float scale = size / 100f;

        strokePaint.setColor(strokeColor);
        strokePaint.setStrokeWidth(Math.max(1.5f, 6.2f * scale));
        dotPaint.setColor(strokeColor);
        baseGuidePaint.setColor(guideColor);

        if (label.length() == 1) {
            int cp = label.charAt(0);
            if (FhltrGlyphs.isCombiningVowel(cp)) {
                // Draw subtle dotted circle in consonant zone (y=36..84) so combining vowels
                // are unmistakably distinguished from standalone full glyphs.
                float r = 20f * scale;
                float cx = left + 50f * scale;
                float cy = top + 60f * scale;
                guideRect.set(cx - r, cy - r, cx + r, cy + r);
                canvas.drawOval(guideRect, baseGuidePaint);
                drawStrokes(canvas, cp, left, top + 6f * scale, scale);
            } else {
                // Vertically center consonant / punctuation zone (y=34..86 -> mid 60) inside bounds
                float yShift = (50f - 60f) * scale;
                drawStrokes(canvas, cp, left, top + yShift, scale);
            }
        } else {
            // 2-char sequence (e.g. s_carrier + combining vowel) shares the exact 100x100 cell
            drawStrokes(canvas, label.charAt(0), left, top, scale);
            drawStrokes(canvas, label.charAt(1), left, top, scale);
        }
    }

    private void drawStrokes(Canvas canvas, int codePoint, float originX, float originY, float scale) {
        byte[][] strokes = FhltrGlyphs.getStrokes(codePoint);
        if (strokes == null) {
            return;
        }
        for (int s = 0; s < strokes.length; s++) {
            byte[] pts = strokes[s];
            if (pts == null || pts.length < 2) {
                continue;
            }
            if (pts.length == 4 && Math.abs(pts[0] - pts[2]) <= 1 && Math.abs(pts[1] - pts[3]) <= 1) {
                // Dot stroke (e.g. v_i)
                float cx = originX + ((pts[0] + pts[2]) * 0.5f) * scale;
                float cy = originY + ((pts[1] + pts[3]) * 0.5f) * scale;
                canvas.drawCircle(cx, cy, Math.max(1.5f, 3.8f * scale), dotPaint);
                continue;
            }
            path.reset();
            path.moveTo(originX + pts[0] * scale, originY + pts[1] * scale);
            for (int i = 2; i + 1 < pts.length; i += 2) {
                path.lineTo(originX + pts[i] * scale, originY + pts[i + 1] * scale);
            }
            canvas.drawPath(path, strokePaint);
        }
    }
}
