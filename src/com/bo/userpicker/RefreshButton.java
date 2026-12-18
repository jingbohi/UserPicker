package com.bo.userpicker;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.view.View;
import android.view.animation.DecelerateInterpolator;

/**
 * 手动刷新按钮，使用 Canvas 绘制圆角底和刷新图标。
 */
public class RefreshButton extends View {
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF bgRect = new RectF();
    private final Path refreshPath = new Path();
    private final float density;
    private float iconRotation = 0f;
    private ValueAnimator animator;

    public RefreshButton(Context context) {
        super(context);
        density = context.getResources().getDisplayMetrics().density;
        setClickable(true);
        setFocusable(true);
        setContentDescription("刷新用户状态");
        refreshPath.moveTo(17.65f, 6.35f);
        refreshPath.cubicTo(16.2f, 4.9f, 14.21f, 4f, 12f, 4f);
        refreshPath.cubicTo(7.58f, 4f, 4.01f, 7.58f, 4.01f, 12f);
        refreshPath.cubicTo(4.01f, 16.42f, 7.58f, 20f, 12f, 20f);
        refreshPath.cubicTo(15.73f, 20f, 18.84f, 17.45f, 19.73f, 14f);
        refreshPath.lineTo(17.65f, 14f);
        refreshPath.cubicTo(16.83f, 16.33f, 14.61f, 18f, 12f, 18f);
        refreshPath.cubicTo(8.69f, 18f, 6f, 15.31f, 6f, 12f);
        refreshPath.cubicTo(6f, 8.69f, 8.69f, 6f, 12f, 6f);
        refreshPath.cubicTo(13.66f, 6f, 15.14f, 6.69f, 16.22f, 7.78f);
        refreshPath.lineTo(13f, 11f);
        refreshPath.lineTo(20f, 11f);
        refreshPath.lineTo(20f, 4f);
        refreshPath.close();
    }

    private float dp(float v) {
        return v * density;
    }

    public void startRefreshAnimation() {
        if (animator != null) {
            animator.cancel();
        }
        iconRotation = 0f;
        animator = ValueAnimator.ofFloat(0f, 360f);
        animator.setDuration(450L);
        animator.setInterpolator(new DecelerateInterpolator());
        animator.addUpdateListener(new ValueAnimator.AnimatorUpdateListener() {
            @Override
            public void onAnimationUpdate(ValueAnimator animation) {
                iconRotation = (Float) animation.getAnimatedValue();
                invalidate();
            }
        });
        animator.start();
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
        float iconSize = dp(20f);
        float scale = iconSize / 24f;
        canvas.save();
        canvas.rotate(iconRotation, cx, cy);
        canvas.translate(cx - iconSize / 2f, cy - iconSize / 2f);
        canvas.scale(scale, scale);
        paint.setStyle(Paint.Style.FILL);
        paint.setColor(Color.parseColor(isPressed() ? "#FFFFFF" : "#E6E6E6"));
        canvas.drawPath(refreshPath, paint);
        canvas.restore();
    }
}
