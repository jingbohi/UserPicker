package com.bo.userpicker;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.RectF;
import android.view.View;

/**
 * 左上角配置开关按钮，使用与刷新按钮一致的圆角底，启用后切换为高亮配色。
 */
public class ConfigButton extends View {
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF bgRect = new RectF();
    private final float density;
    private boolean active;

    public ConfigButton(Context context) {
        super(context);
        density = context.getResources().getDisplayMetrics().density;
        setClickable(true);
        setFocusable(true);
        setContentDescription("配置模式：关闭");
    }

    private float dp(float v) {
        return v * density;
    }

    public boolean isActive() {
        return active;
    }

    public void setActive(boolean active) {
        if (this.active != active) {
            this.active = active;
            setContentDescription(active ? "配置模式：开启" : "配置模式：关闭");
            invalidate();
        }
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
        boolean pressed = enabled && isPressed();

        int bgColor;
        int borderColor;
        int iconColor;
        if (!enabled) {
            bgColor = Color.parseColor("#444444");
            borderColor = Color.parseColor("#5E5E5E");
            iconColor = Color.parseColor("#888888");
        } else if (active) {
            bgColor = Color.parseColor(pressed ? "#26B6C8" : "#4DD0E1");
            borderColor = Color.parseColor("#B2EBF2");
            iconColor = Color.parseColor("#102A2E");
        } else {
            bgColor = Color.parseColor(pressed ? "#6A6A6A" : "#555555");
            borderColor = Color.parseColor("#777777");
            iconColor = Color.parseColor("#E6E6E6");
        }

        paint.setStyle(Paint.Style.FILL);
        paint.setColor(bgColor);
        canvas.drawRoundRect(bgRect, dp(9f), dp(9f), paint);

        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(dp(1f));
        paint.setColor(borderColor);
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
        paint.setColor(iconColor);
        paint.setStrokeWidth(2.2f);
        canvas.drawCircle(12f, 12f, 4.6f, paint);
        for (int i = 0; i < 8; i++) {
            double angle = Math.PI * i / 4.0;
            float cos = (float) Math.cos(angle);
            float sin = (float) Math.sin(angle);
            canvas.drawLine(12f + cos * 6.3f, 12f + sin * 6.3f,
                    12f + cos * 8.4f, 12f + sin * 8.4f, paint);
        }
        canvas.restore();
    }
}
