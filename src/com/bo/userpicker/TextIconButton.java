package com.bo.userpicker;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.view.View;

/**
 * 文字图标按钮，使用与刷新按钮一致的圆角底，中间绘制单个汉字。
 */
public class TextIconButton extends View {
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF bgRect = new RectF();
    private final float density;
    private final String label;

    public TextIconButton(Context context, String label, String description) {
        super(context);
        this.label = label;
        density = context.getResources().getDisplayMetrics().density;
        setClickable(true);
        setFocusable(true);
        setContentDescription(description);
    }

    private float dp(float v) {
        return v * density;
    }

    @Override
    protected void drawableStateChanged() {
        super.drawableStateChanged();
        invalidate();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        float w = getWidth();
        float h = getHeight();
        float bgPad = dp(2f);
        bgRect.set(bgPad, bgPad, w - bgPad, h - bgPad);
        boolean enabled = isEnabled();
        boolean active = enabled && isPressed();

        paint.setStyle(Paint.Style.FILL);
        paint.setColor(Color.parseColor(active ? "#6A6A6A"
                : (enabled ? "#555555" : "#444444")));
        canvas.drawRoundRect(bgRect, dp(9f), dp(9f), paint);

        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(dp(1f));
        paint.setColor(Color.parseColor(enabled ? "#777777" : "#5E5E5E"));
        canvas.drawRoundRect(bgRect, dp(9f), dp(9f), paint);

        paint.setStyle(Paint.Style.FILL);
        paint.setTypeface(Typeface.DEFAULT_BOLD);
        paint.setTextAlign(Paint.Align.CENTER);
        paint.setTextSize(dp(17f));
        paint.setColor(Color.parseColor(active ? "#FFFFFF"
                : (enabled ? "#E6E6E6" : "#888888")));
        Paint.FontMetrics fm = paint.getFontMetrics();
        float baseline = h / 2f - (fm.ascent + fm.descent) / 2f;
        canvas.drawText(label, w / 2f, baseline, paint);
    }
}
