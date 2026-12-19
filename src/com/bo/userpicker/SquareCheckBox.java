package com.bo.userpicker;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.RectF;
import android.widget.CheckBox;

/**
 * 方框内显示序号的复选框。
 * 未启用保持深色，已启用未解锁为琥珀色，已启用已解锁为绿色；选中时整格填充青色。
 */
public class SquareCheckBox extends CheckBox {
    public static final int STATE_STOPPED = 0;
    public static final int STATE_LOCKED = 1;
    public static final int STATE_UNLOCKED = 2;

    public static final int COLOR_ACCENT = 0xFF4DD0E1;
    public static final int COLOR_LOCKED = 0xFFE6B45E;
    public static final int COLOR_LOCKED_STROKE = 0xFFF0C87A;
    public static final int COLOR_UNLOCKED = 0xFF66BB6A;
    public static final int COLOR_UNLOCKED_STROKE = 0xFF81C784;
    public static final int COLOR_LAUNCHED = 0xFFFF5252;
    public static final int COLOR_LAUNCHED_PRESSED = 0xFFFF1744;
    public static final int COLOR_LAUNCHED_BORDER = 0xFF1B1B1B;
    public static final int COLOR_LAUNCHED_TEXT = 0xFF1B1B1B;

    public static final int BADGE_NONE = 0;
    public static final int BADGE_JD = 1;
    public static final int BADGE_WECHAT = 2;
    public static final int BADGE_DIDI = 3;
    public static final int BADGE_USER_ID = 4;

    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF rect = new RectF();
    private final float density;
    private final float border;
    private final float radius;
    private final float inset;
    private final float scaledDensity;
    private String label = "";
    private int userId = -1;
    private int userState = STATE_STOPPED;
    private boolean jdInstalled;
    private boolean wechatInstalled;
    private boolean didiInstalled;
    private boolean jdLaunched;
    private boolean wechatLaunched;
    private boolean didiLaunched;
    private int pressedBadge = BADGE_NONE;

    public SquareCheckBox(Context context) {
        super(context);
        density = context.getResources().getDisplayMetrics().density;
        border = 2.0f * density;
        radius = 8.0f * density;
        inset = 3.0f * density;
        scaledDensity = context.getResources().getDisplayMetrics().scaledDensity;
        setButtonDrawable(null);
        setText("");
        setBackground(null);
        setWillNotDraw(false);
        setClickable(true);
        setFocusable(true);
    }

    public void setLabel(String text) {
        label = text;
        setContentDescription(text);
        invalidate();
    }

    public void setUserId(int id) {
        if (userId != id) {
            userId = id;
            invalidate();
        }
    }

    public void setUserState(int state) {
        if (userState != state) {
            userState = state;
            invalidate();
        }
    }

    public int getUserState() {
        return userState;
    }

    public void setInstalledFlags(boolean jd, boolean wechat, boolean didi) {
        if (jdInstalled != jd || wechatInstalled != wechat
                || didiInstalled != didi) {
            jdInstalled = jd;
            wechatInstalled = wechat;
            didiInstalled = didi;
            invalidate();
        }
    }

    public boolean isJdInstalled() {
        return jdInstalled;
    }

    public boolean isWechatInstalled() {
        return wechatInstalled;
    }

    public boolean isDidiInstalled() {
        return didiInstalled;
    }

    public void setLaunchedFlags(boolean jd, boolean wechat, boolean didi) {
        if (jdLaunched != jd || wechatLaunched != wechat
                || didiLaunched != didi) {
            jdLaunched = jd;
            wechatLaunched = wechat;
            didiLaunched = didi;
            invalidate();
        }
    }

    public boolean isJdLaunched() {
        return jdLaunched;
    }

    public boolean isWechatLaunched() {
        return wechatLaunched;
    }

    public boolean isDidiLaunched() {
        return didiLaunched;
    }

    public void setPressedBadge(int badge) {
        if (pressedBadge != badge) {
            pressedBadge = badge;
            invalidate();
        }
    }

    public int hitTestBadge(float x, float y) {
        if (!isEnabled()) {
            return BADGE_NONE;
        }
        float w = getWidth();
        float h = getHeight();
        if (w <= 0f || h <= 0f) {
            return BADGE_NONE;
        }
        float hitW = Math.min(26f * density, w * 0.46f);
        float hitH = Math.min(24f * density, h * 0.42f);
        if (y >= 0f && y <= hitH) {
            if (jdInstalled && x >= 0f && x <= hitW) {
                return BADGE_JD;
            }
            if (wechatInstalled && x >= w - hitW && x <= w) {
                return BADGE_WECHAT;
            }
        }
        if (y >= h - hitH && y <= h) {
            if (didiInstalled && x >= 0f && x <= hitW) {
                return BADGE_DIDI;
            }
            if (userId >= 0 && x >= w - hitW && x <= w) {
                return BADGE_USER_ID;
            }
        }
        return BADGE_NONE;
    }

    private void drawCornerBadge(Canvas canvas, String text, float anchorX,
            float anchorY, float textSize, int color, boolean pressed,
            Paint.Align align, boolean fromBottom, boolean launched) {
        paint.setTextSize(textSize);
        paint.setTextAlign(align);
        Paint.FontMetrics cm = paint.getFontMetrics();
        float baseline = fromBottom
                ? anchorY - cm.descent : anchorY - cm.ascent;
        float width = paint.measureText(text);
        float padX = 2.2f * density;
        float padY = 1.2f * density;
        float left = align == Paint.Align.LEFT
                ? anchorX - padX : anchorX - width - padX;
        float right = align == Paint.Align.LEFT
                ? anchorX + width + padX : anchorX + padX;
        if (launched) {
            float bgTop = baseline + cm.ascent - padY;
            float bgBottom = baseline + cm.descent + padY;
            float radius = 2.6f * density;
            paint.setStyle(Paint.Style.FILL);
            paint.setColor(pressed ? COLOR_LAUNCHED_PRESSED : COLOR_LAUNCHED);
            canvas.drawRoundRect(left, bgTop, right, bgBottom,
                    radius, radius, paint);
            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeWidth(1.2f * density);
            paint.setColor(COLOR_LAUNCHED_BORDER);
            canvas.drawRoundRect(left, bgTop, right, bgBottom,
                    radius, radius, paint);
            paint.setStyle(Paint.Style.FILL);
            paint.setColor(COLOR_LAUNCHED_TEXT);
            canvas.drawText(text, anchorX, baseline, paint);
            return;
        }
        int r = Color.red(color);
        int g = Color.green(color);
        int b = Color.blue(color);
        if (pressed) {
            float pad = 2.2f * density;
            float bgTop = baseline + cm.ascent - pad;
            float bgBottom = baseline + cm.descent + pad;
            paint.setStyle(Paint.Style.FILL);
            paint.setColor(Color.argb(70, r, g, b));
            canvas.drawRoundRect(left, bgTop, right, bgBottom,
                    pad, pad, paint);
        }
        paint.setStyle(Paint.Style.FILL);
        paint.setColor(Color.argb(pressed ? 255 : 210, r, g, b));
        canvas.drawText(text, anchorX, baseline, paint);
    }

    @Override
    public void setChecked(boolean checked) {
        super.setChecked(checked);
        invalidate();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        int w = getWidth();
        int h = getHeight();
        float size = Math.min(w, h) - inset * 2;
        float left = (w - size) / 2f;
        float top = (h - size) / 2f;
        rect.set(left, top, left + size, top + size);

        boolean checked = isChecked();
        int fill;
        int stroke;
        int textColor;
        float strokeWidth = border;

        if (checked) {
            fill = COLOR_ACCENT;
            stroke = Color.parseColor("#B2EBF2");
            textColor = Color.parseColor("#102A2E");
            strokeWidth = 2.5f * density;
        } else if (userState == STATE_UNLOCKED) {
            fill = COLOR_UNLOCKED;
            stroke = COLOR_UNLOCKED_STROKE;
            textColor = Color.parseColor("#1B1B1B");
        } else if (userState == STATE_LOCKED) {
            fill = COLOR_LOCKED;
            stroke = COLOR_LOCKED_STROKE;
            textColor = Color.parseColor("#1B1B1B");
        } else {
            fill = isPressed() ? Color.parseColor("#55FFFFFF") : Color.TRANSPARENT;
            stroke = Color.parseColor("#BDBDBD");
            textColor = Color.WHITE;
        }

        paint.setStyle(Paint.Style.FILL);
        paint.setColor(fill);
        canvas.drawRoundRect(rect, radius, radius, paint);

        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(strokeWidth);
        paint.setColor(stroke);
        canvas.drawRoundRect(rect, radius, radius, paint);

        float mainTextSize = Math.min(18.0f * scaledDensity, size * 0.37f);
        float smallTextSize = Math.min(9.5f * scaledDensity, size * 0.205f);
        paint.setStyle(Paint.Style.FILL);
        paint.setTextAlign(Paint.Align.CENTER);
        paint.setTextSize(mainTextSize);
        paint.setFakeBoldText(checked);
        paint.setColor(textColor);
        Paint.FontMetrics fm = paint.getFontMetrics();
        float baseline = h / 2f - (fm.ascent + fm.descent) / 2f;
        canvas.drawText(label, w / 2f, baseline, paint);

        paint.setFakeBoldText(false);
        float cornerPad = Math.min(4.5f * density, size * 0.085f);
        float cornerSize = Math.min(10.0f * scaledDensity, size * 0.22f);
        if (jdInstalled) {
            drawCornerBadge(canvas, "京", rect.left + cornerPad,
                    rect.top + cornerPad, cornerSize, textColor,
                    pressedBadge == BADGE_JD, Paint.Align.LEFT, false,
                    jdLaunched);
        }
        if (wechatInstalled) {
            drawCornerBadge(canvas, "微", rect.right - cornerPad,
                    rect.top + cornerPad, cornerSize, textColor,
                    pressedBadge == BADGE_WECHAT, Paint.Align.RIGHT, false,
                    wechatLaunched);
        }
        if (didiInstalled) {
            drawCornerBadge(canvas, "滴", rect.left + cornerPad,
                    rect.bottom - cornerPad, cornerSize, textColor,
                    pressedBadge == BADGE_DIDI, Paint.Align.LEFT, true,
                    didiLaunched);
        }
        int tr = Color.red(textColor);
        int tg = Color.green(textColor);
        int tb = Color.blue(textColor);
        if (userId >= 0) {
            paint.setTextSize(smallTextSize);
            paint.setTextAlign(Paint.Align.RIGHT);
            Paint.FontMetrics sm = paint.getFontMetrics();
            float idPad = Math.min(4.5f * density, size * 0.085f);
            float idBaseline = rect.bottom - idPad - sm.descent;
            String idText = String.valueOf(userId);
            float idRight = rect.right - idPad;
            if (pressedBadge == BADGE_USER_ID) {
                float textWidth = paint.measureText(idText);
                float padX = 2.2f * density;
                float padY = 1.2f * density;
                float bgLeft = idRight - textWidth - padX;
                float bgRight = idRight + padX;
                float bgTop = idBaseline + sm.ascent - padY;
                float bgBottom = idBaseline + sm.descent + padY;
                paint.setStyle(Paint.Style.FILL);
                paint.setColor(Color.argb(70, tr, tg, tb));
                canvas.drawRoundRect(bgLeft, bgTop, bgRight, bgBottom,
                        padY, padY, paint);
            }
            paint.setStyle(Paint.Style.FILL);
            paint.setColor(Color.argb(210, tr, tg, tb));
            canvas.drawText(idText, idRight, idBaseline, paint);
        }
    }
}
