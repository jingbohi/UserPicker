package com.bo.userpicker;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.RectF;
import android.view.View;

/**
 * 右上角设置菜单按钮，使用 Canvas 绘制圆角底和三横线菜单图标。
 */
public class MenuButton extends View {
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF bgRect = new RectF();
    private final float density;

    public MenuButton(Context context) {
        super(context);
        density = context.getResources().getDisplayMetrics().density;
        setClickable(true);
        setFocusable(true);
        setContentDescription("操作提示设置");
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
        boolean active = isEnabled() && isPressed();

        paint.setStyle(Paint.Style.FILL);
        paint.setColor(Color.parseColor(active ? "#6A6A6A" : "#555555"));
        canvas.drawRoundRect(bgRect, dp(9f), dp(9f), paint);

        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(dp(1f));
        paint.setColor(Color.parseColor("#777777"));
        canvas.drawRoundRect(bgRect, dp(9f), dp(9f), paint);

        float cx = w / 2f;
        float cy = h / 2f;
        float iconSize = dp(20f);
        float scale = iconSize / 24f;
        canvas.save();
        canvas.translate(cx - iconSize / 2f, cy - iconSize / 2f);
        canvas.scale(scale, scale);
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeCap(Paint.Cap.ROUND);
        paint.setStrokeWidth(2f);
        paint.setColor(Color.parseColor(active ? "#FFFFFF" : "#E6E6E6"));
        canvas.drawLine(5f, 7f, 19f, 7f, paint);
        canvas.drawLine(5f, 12f, 19f, 12f, paint);
        canvas.drawLine(5f, 17f, 19f, 17f, paint);
        canvas.restore();
    }
}
