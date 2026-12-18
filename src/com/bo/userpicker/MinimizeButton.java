package com.bo.userpicker;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.RectF;
import android.view.View;

/**
 * 最小化按钮，使用 Canvas 绘制圆角底和收起图标。
 */
public class MinimizeButton extends View {
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF bgRect = new RectF();
    private final float density;

    public MinimizeButton(Context context) {
        super(context);
        density = context.getResources().getDisplayMetrics().density;
        setClickable(true);
        setFocusable(true);
        setContentDescription("最小化");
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

        float cx = w / 2f;
        float cy = h / 2f;
        float iconSize = dp(18f);
        float scale = iconSize / 24f;
        canvas.save();
        canvas.translate(cx - iconSize / 2f, cy - iconSize / 2f);
        canvas.scale(scale, scale);
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeCap(Paint.Cap.ROUND);
        paint.setStrokeWidth(2.5f);
        paint.setColor(Color.parseColor(active ? "#FFFFFF"
                : (enabled ? "#E6E6E6" : "#888888")));
        canvas.drawLine(5.5f, 12f, 18.5f, 12f, paint);
        canvas.restore();
    }
}
