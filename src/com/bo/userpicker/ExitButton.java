package com.bo.userpicker;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.view.View;

/**
 * 退出按钮，使用 Canvas 绘制圆角底和关闭图标。
 */
public class ExitButton extends View {
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF bgRect = new RectF();
    private final Path closePath = new Path();
    private final float density;

    public ExitButton(Context context) {
        super(context);
        density = context.getResources().getDisplayMetrics().density;
        setClickable(true);
        setFocusable(true);
        setContentDescription("退出");
        closePath.moveTo(19f, 6.41f);
        closePath.lineTo(17.59f, 5f);
        closePath.lineTo(12f, 10.59f);
        closePath.lineTo(6.41f, 5f);
        closePath.lineTo(5f, 6.41f);
        closePath.lineTo(10.59f, 12f);
        closePath.lineTo(5f, 17.59f);
        closePath.lineTo(6.41f, 19f);
        closePath.lineTo(12f, 13.41f);
        closePath.lineTo(17.59f, 19f);
        closePath.lineTo(19f, 17.59f);
        closePath.lineTo(13.41f, 12f);
        closePath.close();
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

        paint.setStyle(Paint.Style.FILL);
        paint.setColor(Color.parseColor(isPressed() ? "#6A6A6A" : "#555555"));
        canvas.drawRoundRect(bgRect, dp(9f), dp(9f), paint);

        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(dp(1f));
        paint.setColor(Color.parseColor("#777777"));
        canvas.drawRoundRect(bgRect, dp(9f), dp(9f), paint);

        float cx = w / 2f;
        float cy = h / 2f;
        float iconSize = dp(18f);
        float scale = iconSize / 24f;
        canvas.save();
        canvas.translate(cx - iconSize / 2f, cy - iconSize / 2f);
        canvas.scale(scale, scale);
        paint.setStyle(Paint.Style.FILL);
        paint.setColor(Color.parseColor(isPressed() ? "#FFFFFF" : "#E6E6E6"));
        canvas.drawPath(closePath, paint);
        canvas.restore();
    }
}
