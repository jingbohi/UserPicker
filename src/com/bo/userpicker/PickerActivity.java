package com.bo.userpicker;

import android.app.Activity;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.SharedPreferences;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.Rect;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.StateListDrawable;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.util.DisplayMetrics;
import android.util.Log;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewConfiguration;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowManager;
import android.view.animation.AccelerateInterpolator;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class PickerActivity extends Activity {
    private static final String TAG = "UserPicker";
    private static final int FIRST_USER = 10;
    private static final int COLUMNS = 6;
    private static final String PREFS_NAME = "userpicker_settings";
    private static final String PREF_LAUNCH_HINT = "hint_launch_app";
    private static final String PREF_MINIMIZE_HINT = "hint_minimize";
    private static final String PREF_DETAILS_CONFIG = "details_config_enabled";

    private final List<SquareCheckBox> boxes = new ArrayList<SquareCheckBox>();
    private final List<Integer> userIds = new ArrayList<Integer>();
    // Session-wide launch marks. Stored statically so they survive Activity
    // recreation / a second PickerActivity instance within the same process;
    // exit kills the process, which resets them.
    private static final Set<Integer> launchedJdUsers = new HashSet<Integer>();
    private static final Set<Integer> launchedWechatUsers = new HashSet<Integer>();
    private static final Set<Integer> launchedDidiUsers = new HashSet<Integer>();
    private LinearLayout grid;
    private Button okButton;
    private Button stopButton;
    private Button stopAllButton;
    private RefreshButton refreshButton;
    private MinimizeButton minimizeButton;
    private TextIconButton wechatUser0Button;
    private TextIconButton jdUser0Button;
    private MenuButton menuButton;
    private ConfigButton configButton;
    private boolean detailsConfigEnabled;
    private SharedPreferences settings;
    private boolean launchHintEnabled;
    private boolean minimizeHintEnabled;
    private FrameLayout rootFrame;
    private View menuCatcher;
    private View menuPanel;
    private boolean menuMinPressed;
    private boolean keepMenuOnNextPause;
    private int rootPad;
    private int windowWidth;
    private float titleTextPx;
    private float legendTextPx;
    private int pendingRefreshAttempts;
    private boolean dragState;
    private int lastDragIndex = -1;
    private int touchDownIndex = -1;
    private float touchDownX;
    private float touchDownY;
    private boolean touchDownWasChecked;
    private boolean draggingBoxes;
    private boolean longPressTriggered;
    private int badgeTargetIndex = -1;
    private int badgeTargetType = SquareCheckBox.BADGE_NONE;
    private int touchSlop;
    private boolean refreshingStates;
    private boolean refreshPending;
    private boolean refreshNotifyPending;
    private boolean stateErrorShown;
    private boolean clearSelectionOnRefresh;
    private boolean keepSelectionOnRefresh;
    private boolean pendingEnable;
    private boolean closing;
    private boolean finishSent;
    private View rootView;
    private final List<Integer> pendingActionUsers = new ArrayList<Integer>();
    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Runnable longPressRunnable = new Runnable() {
        @Override
        public void run() {
            if (closing || touchDownIndex < 0 || draggingBoxes
                    || touchDownIndex >= boxes.size()) {
                return;
            }
            final SquareCheckBox box = boxes.get(touchDownIndex);
            if (!box.isEnabled()) {
                return;
            }
            longPressTriggered = true;
            clearBadgePressed();
            showUserMenu(touchDownIndex);
        }
    };
    private final Runnable refreshRunnable = new Runnable() {
        @Override
        public void run() {
            if (!closing && !isFinishing() && !isDestroyed()) {
                refreshUserStates(false);
            }
        }
    };
    private final Runnable killProcessRunnable = new Runnable() {
        @Override
        public void run() {
            android.os.Process.killProcess(android.os.Process.myPid());
        }
    };
    private final Runnable finishRunnable = new Runnable() {
        @Override
        public void run() {
            if (finishSent) {
                return;
            }
            finishSent = true;
            finishAndRemoveTask();
            overridePendingTransition(0, 0);
            handler.postDelayed(killProcessRunnable, 100L);
        }
    };
    private final BroadcastReceiver userPresentReceiver = new BroadcastReceiver() {
        @Override
        public void onReceive(Context context, Intent intent) {
            if (Intent.ACTION_USER_PRESENT.equals(intent.getAction())
                    && !closing && !isFinishing() && !isDestroyed()) {
                if (refreshButton != null) {
                    refreshButton.startRefreshAnimation();
                }
                scheduleRefresh(350L, 1200L);
            }
        }
    };

    private int dp(int v) {
        return (int) (v * getResources().getDisplayMetrics().density + 0.5f);
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (savedInstanceState != null) {
            restoreLaunchMarks(savedInstanceState, "launched_jd", launchedJdUsers);
            restoreLaunchMarks(savedInstanceState, "launched_wechat", launchedWechatUsers);
            restoreLaunchMarks(savedInstanceState, "launched_didi", launchedDidiUsers);
        }
        requestWindowFeature(Window.FEATURE_NO_TITLE);
        if (getWindow() != null) {
            getWindow().setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
            getWindow().setWindowAnimations(0);
        }

        DisplayMetrics dm = getResources().getDisplayMetrics();
        rootPad = dp(14);
        windowWidth = Math.min((int) (dm.widthPixels * 0.92f), dp(460));
        settings = getSharedPreferences(PREFS_NAME, MODE_PRIVATE);
        launchHintEnabled = settings.getBoolean(PREF_LAUNCH_HINT, false);
        minimizeHintEnabled = settings.getBoolean(PREF_MINIMIZE_HINT, false);
        detailsConfigEnabled = settings.getBoolean(PREF_DETAILS_CONFIG, false);

        FrameLayout root = new FrameLayout(this);
        GradientDrawable dialogBg = new GradientDrawable();
        dialogBg.setColor(Color.parseColor("#424242"));
        dialogBg.setCornerRadius(dp(16));
        root.setBackground(dialogBg);

        LinearLayout content = new LinearLayout(this);
        content.setOrientation(LinearLayout.VERTICAL);
        content.setPadding(rootPad, rootPad, rootPad, rootPad);

        FrameLayout titleRow = new FrameLayout(this);
        titleRow.setPadding(0, dp(2), 0, dp(6));

        TextView title = new TextView(this);
        title.setText(getString(R.string.app_name));
        int titleAvail = windowWidth - rootPad * 2 - dp(44) * 2;
        titleTextPx = Math.max(12f * dm.density,
                Math.min(18f * dm.scaledDensity, titleAvail / 11.6f));
        title.setTextSize(TypedValue.COMPLEX_UNIT_PX, titleTextPx);
        title.setSingleLine(true);
        title.setGravity(Gravity.CENTER);
        title.setPadding(dp(44), 0, dp(44), 0);
        FrameLayout.LayoutParams titleLp = new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.WRAP_CONTENT);
        titleLp.gravity = Gravity.CENTER_VERTICAL;
        titleRow.addView(title, titleLp);

        configButton = new ConfigButton(this);
        configButton.setActive(detailsConfigEnabled);
        configButton.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                detailsConfigEnabled = !detailsConfigEnabled;
                configButton.setActive(detailsConfigEnabled);
                settings.edit()
                        .putBoolean(PREF_DETAILS_CONFIG, detailsConfigEnabled)
                        .apply();
            }
        });
        FrameLayout.LayoutParams configBtnLp = new FrameLayout.LayoutParams(
                dp(38), dp(38));
        configBtnLp.gravity = Gravity.START | Gravity.CENTER_VERTICAL;
        titleRow.addView(configButton, configBtnLp);

        menuButton = new MenuButton(this);
        menuButton.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                showSettingsMenu();
            }
        });
        FrameLayout.LayoutParams menuBtnLp = new FrameLayout.LayoutParams(
                dp(38), dp(38));
        menuBtnLp.gravity = Gravity.END | Gravity.CENTER_VERTICAL;
        titleRow.addView(menuButton, menuBtnLp);
        content.addView(titleRow, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT));

        float legendRaw = (windowWidth - rootPad * 2 - dp(63)) / 18.6f;
        legendTextPx = Math.max(9f * dm.density,
                Math.min(11f * dm.scaledDensity, legendRaw));

        LinearLayout legend = new LinearLayout(this);
        legend.setOrientation(LinearLayout.HORIZONTAL);
        legend.setGravity(Gravity.CENTER);
        legend.setPadding(0, 0, 0, dp(10));
        addLegendItem(legend, Color.parseColor("#424242"), Color.parseColor("#BDBDBD"),
                "用户尚未启用", false);
        addLegendItem(legend, SquareCheckBox.COLOR_LOCKED, SquareCheckBox.COLOR_LOCKED_STROKE,
                "已启用未解锁", false);
        addLegendItem(legend, SquareCheckBox.COLOR_UNLOCKED, SquareCheckBox.COLOR_UNLOCKED_STROKE,
                "已启用已解锁", true);
        content.addView(legend, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT));

        grid = new LinearLayout(this);
        grid.setOrientation(LinearLayout.VERTICAL);
        grid.setClickable(true);
        touchSlop = ViewConfiguration.get(this).getScaledTouchSlop();

        grid.setOnTouchListener(new View.OnTouchListener() {
            @Override
            public boolean onTouch(View v, MotionEvent event) {
                switch (event.getActionMasked()) {
                    case MotionEvent.ACTION_DOWN:
                        int idx = indexAt(grid, event.getX(), event.getY());
                        if (idx < 0) {
                            return false;
                        }
                        handler.removeCallbacks(longPressRunnable);
                        clearBadgePressed();
                        touchDownIndex = idx;
                        touchDownX = event.getX();
                        touchDownY = event.getY();
                        touchDownWasChecked = boxes.get(idx).isChecked();
                        draggingBoxes = false;
                        longPressTriggered = false;
                        lastDragIndex = -1;
                        int badge = badgeAt(idx, event.getX(), event.getY());
                        if (badge != SquareCheckBox.BADGE_NONE) {
                            badgeTargetIndex = idx;
                            badgeTargetType = badge;
                            boxes.get(idx).setPressedBadge(badge);
                        }
                        handler.postDelayed(longPressRunnable,
                                ViewConfiguration.getLongPressTimeout());
                        return true;
                    case MotionEvent.ACTION_MOVE:
                        if (touchDownIndex < 0 || longPressTriggered) {
                            return true;
                        }
                        if (!draggingBoxes) {
                            float dx = event.getX() - touchDownX;
                            float dy = event.getY() - touchDownY;
                            if (dx * dx + dy * dy <= touchSlop * touchSlop) {
                                if (badgeTargetIndex >= 0
                                        && badgeTargetIndex < boxes.size()) {
                                    int currentBadge = badgeAt(badgeTargetIndex,
                                            event.getX(), event.getY());
                                    boxes.get(badgeTargetIndex).setPressedBadge(
                                            currentBadge == badgeTargetType
                                                    ? badgeTargetType
                                                    : SquareCheckBox.BADGE_NONE);
                                }
                                return true;
                            }
                            handler.removeCallbacks(longPressRunnable);
                            clearBadgePressed();
                            draggingBoxes = true;
                            dragState = !touchDownWasChecked;
                            if (touchDownIndex < boxes.size()) {
                                boxes.get(touchDownIndex).setChecked(dragState);
                            }
                            lastDragIndex = touchDownIndex;
                        }
                        int current = indexAt(grid, event.getX(), event.getY());
                        if (current >= 0) {
                            applyDrag(current);
                        }
                        return true;
                    case MotionEvent.ACTION_UP:
                        handler.removeCallbacks(longPressRunnable);
                        boolean badgeTap = false;
                        int badgeIdx = badgeTargetIndex;
                        int badgeType = badgeTargetType;
                        clearBadgePressed();
                        if (badgeIdx >= 0 && badgeIdx == touchDownIndex
                                && !longPressTriggered && !draggingBoxes
                                && badgeIdx < boxes.size()
                                && boxes.get(badgeIdx).isEnabled()
                                && badgeAt(badgeIdx, event.getX(), event.getY())
                                        == badgeType) {
                            badgeTap = true;
                            if (badgeType == SquareCheckBox.BADGE_USER_ID) {
                                toggleUserFromIdBadge(boxes.get(badgeIdx));
                            } else {
                                clickBadgeForUser(boxes.get(badgeIdx), badgeType);
                            }
                        }
                        if (!badgeTap && badgeIdx < 0 && touchDownIndex >= 0
                                && !longPressTriggered && !draggingBoxes
                                && touchDownIndex < boxes.size()) {
                            boxes.get(touchDownIndex).setChecked(!touchDownWasChecked);
                        }
                        touchDownIndex = -1;
                        draggingBoxes = false;
                        longPressTriggered = false;
                        lastDragIndex = -1;
                        return true;
                    case MotionEvent.ACTION_CANCEL:
                        handler.removeCallbacks(longPressRunnable);
                        clearBadgePressed();
                        touchDownIndex = -1;
                        draggingBoxes = false;
                        longPressTriggered = false;
                        lastDragIndex = -1;
                        return true;
                }
                return false;
            }
        });

        content.addView(grid, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT));

        LinearLayout buttons = new LinearLayout(this);
        buttons.setOrientation(LinearLayout.HORIZONTAL);
        buttons.setPadding(0, dp(8), 0, 0);

        stopButton = new Button(this);
        stopButton.setText("停用");
        styleButton(stopButton);
        stopButton.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                stopSelected();
            }
        });
        buttons.addView(stopButton, new LinearLayout.LayoutParams(0, dp(44), 1f));

        int buttonGap = dp(8);
        View gap1 = new View(this);
        buttons.addView(gap1, new LinearLayout.LayoutParams(
                buttonGap, LinearLayout.LayoutParams.MATCH_PARENT));

        okButton = new Button(this);
        okButton.setText("启用");
        styleButton(okButton);
        okButton.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                startSelected();
            }
        });
        buttons.addView(okButton, new LinearLayout.LayoutParams(0, dp(44), 1f));

        View gap2 = new View(this);
        buttons.addView(gap2, new LinearLayout.LayoutParams(
                buttonGap, LinearLayout.LayoutParams.MATCH_PARENT));

        stopAllButton = new Button(this);
        stopAllButton.setText("全停");
        styleButton(stopAllButton);
        stopAllButton.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                stopAllUsers();
            }
        });
        buttons.addView(stopAllButton, new LinearLayout.LayoutParams(0, dp(44), 1f));

        content.addView(buttons, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT));

        LinearLayout iconRow = new LinearLayout(this);
        iconRow.setOrientation(LinearLayout.HORIZONTAL);
        iconRow.setGravity(Gravity.CENTER_VERTICAL);
        iconRow.setPadding(0, dp(8), 0, 0);

        ExitButton exitButton = new ExitButton(this);
        exitButton.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                closeDialog();
            }
        });
        iconRow.addView(exitButton, new LinearLayout.LayoutParams(dp(38), dp(38)));

        View iconSpacer1 = new View(this);
        iconRow.addView(iconSpacer1, new LinearLayout.LayoutParams(
                0, LinearLayout.LayoutParams.MATCH_PARENT, 1f));

        jdUser0Button = new TextIconButton(this, "京", "启动用户0京东");
        jdUser0Button.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                runUser0App(SquareCheckBox.BADGE_JD);
            }
        });
        iconRow.addView(jdUser0Button,
                new LinearLayout.LayoutParams(dp(38), dp(38)));

        View iconSpacer2 = new View(this);
        iconRow.addView(iconSpacer2, new LinearLayout.LayoutParams(
                0, LinearLayout.LayoutParams.MATCH_PARENT, 1f));

        minimizeButton = new MinimizeButton(this);
        minimizeButton.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                minimizeDialog();
            }
        });
        iconRow.addView(minimizeButton, new LinearLayout.LayoutParams(dp(38), dp(38)));

        View iconSpacer3 = new View(this);
        iconRow.addView(iconSpacer3, new LinearLayout.LayoutParams(
                0, LinearLayout.LayoutParams.MATCH_PARENT, 1f));

        wechatUser0Button = new TextIconButton(this, "微", "启动用户0微信");
        wechatUser0Button.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                runUser0App(SquareCheckBox.BADGE_WECHAT);
            }
        });
        iconRow.addView(wechatUser0Button,
                new LinearLayout.LayoutParams(dp(38), dp(38)));

        View iconSpacer4 = new View(this);
        iconRow.addView(iconSpacer4, new LinearLayout.LayoutParams(
                0, LinearLayout.LayoutParams.MATCH_PARENT, 1f));

        refreshButton = new RefreshButton(this);
        refreshButton.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                refreshButton.startRefreshAnimation();
                refreshUserStates(true);
            }
        });
        iconRow.addView(refreshButton, new LinearLayout.LayoutParams(dp(38), dp(38)));

        content.addView(iconRow, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT));
        rootFrame = root;
        root.addView(content, new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.WRAP_CONTENT));
        rootView = root;
        setContentView(root);

        Window window = getWindow();
        if (window != null) {
            window.setLayout(windowWidth,
                    WindowManager.LayoutParams.WRAP_CONTENT);
            window.clearFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND);
            window.setDimAmount(0f);
            window.setTransitionBackgroundFadeDuration(0L);
        }
        registerReceiver(userPresentReceiver,
                new IntentFilter(Intent.ACTION_USER_PRESENT));
    }

    private static void restoreLaunchMarks(Bundle state, String key,
            Set<Integer> target) {
        ArrayList<Integer> ids = state.getIntegerArrayList(key);
        if (ids != null) {
            target.addAll(ids);
        }
    }

    @Override
    protected void onSaveInstanceState(Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putIntegerArrayList("launched_jd",
                new ArrayList<Integer>(launchedJdUsers));
        outState.putIntegerArrayList("launched_wechat",
                new ArrayList<Integer>(launchedWechatUsers));
        outState.putIntegerArrayList("launched_didi",
                new ArrayList<Integer>(launchedDidiUsers));
    }

    @Override
    protected void onResume() {
        super.onResume();
        // Badge state may have changed while the activity was minimized
        // (the launch command completes in the background), so apply the
        // session marks directly before redrawing on return instead of
        // relying on setLaunchedFlags() to notice a change.
        applyLaunchedFlagsToBoxes();
        invalidateBadgeViews();
        refreshUserStates(false);
        scheduleRefresh(700L);
    }

    private void applyLaunchedFlagsToBoxes() {
        for (int i = 0; i < boxes.size() && i < userIds.size(); i++) {
            int uid = userIds.get(i);
            boxes.get(i).setLaunchedFlags(
                    launchedJdUsers.contains(uid),
                    launchedWechatUsers.contains(uid),
                    launchedDidiUsers.contains(uid));
        }
    }

    private void invalidateBadgeViews() {
        for (int i = 0; i < boxes.size(); i++) {
            boxes.get(i).invalidate();
        }
    }

    @Override
    protected void onPause() {
        if (!keepMenuOnNextPause) {
            dismissMenu();
        }
        keepMenuOnNextPause = false;
        super.onPause();
    }

    @Override
    protected void onDestroy() {
        dismissMenu();
        handler.removeCallbacks(refreshRunnable);
        handler.removeCallbacks(longPressRunnable);
        try {
            unregisterReceiver(userPresentReceiver);
        } catch (IllegalArgumentException ignored) {
        }
        super.onDestroy();
    }

    private void scheduleRefresh(long... delays) {
        handler.removeCallbacks(refreshRunnable);
        for (long delay : delays) {
            handler.postDelayed(refreshRunnable, delay);
        }
    }

    private void closeDialog() {
        if (closing) {
            return;
        }
        closing = true;
        launchedJdUsers.clear();
        launchedWechatUsers.clear();
        launchedDidiUsers.clear();
        dismissMenu();
        clearBadgePressed();
        handler.removeCallbacks(refreshRunnable);
        handler.removeCallbacks(longPressRunnable);
        setButtonsEnabled(false);
        rootView.animate()
                .alpha(0f)
                .scaleX(0.97f)
                .scaleY(0.97f)
                .setDuration(160L)
                .setInterpolator(new AccelerateInterpolator(1.5f))
                .withEndAction(finishRunnable)
                .start();
        handler.postDelayed(finishRunnable, 260L);
    }

    private void minimizeDialog() {
        if (closing) {
            return;
        }
        handler.removeCallbacks(longPressRunnable);
        clearBadgePressed();
        touchDownIndex = -1;
        draggingBoxes = false;
        longPressTriggered = false;
        lastDragIndex = -1;
        keepMenuOnNextPause = true;
        boolean moved = moveTaskToBack(true);
        if (!moved) {
            keepMenuOnNextPause = false;
        }
        overridePendingTransition(0, 0);
        if (moved && minimizeHintEnabled) {
            Toast.makeText(this, "已最小化，可从桌面图标重新打开",
                    Toast.LENGTH_SHORT).show();
        }
    }

    @Override
    public void onBackPressed() {
        if (menuPanel != null) {
            dismissMenu();
            return;
        }
        closeDialog();
    }

    @Override
    public boolean onTouchEvent(MotionEvent event) {
        if (closing) {
            return true;
        }
        int action = event.getActionMasked();
        boolean outside = action == MotionEvent.ACTION_OUTSIDE;
        if (!outside && action == MotionEvent.ACTION_UP) {
            Window window = getWindow();
            View decor = window == null ? null : window.peekDecorView();
            if (decor != null) {
                int slop = ViewConfiguration.get(this).getScaledWindowTouchSlop();
                float x = event.getX();
                float y = event.getY();
                outside = x < -slop || y < -slop
                        || x > decor.getWidth() + slop
                        || y > decor.getHeight() + slop;
            }
        }
        if (outside) {
            if (menuPanel != null) {
                dismissMenu();
            }
            return true;
        }
        return super.onTouchEvent(event);
    }

    private void addLegendItem(LinearLayout parent, int fill, int stroke, String text,
            boolean last) {
        View dot = new View(this);
        GradientDrawable drawable = new GradientDrawable();
        drawable.setColor(fill);
        drawable.setCornerRadius(dp(3));
        drawable.setStroke(dp(1), stroke);
        dot.setBackground(drawable);
        LinearLayout.LayoutParams dotLp = new LinearLayout.LayoutParams(dp(11), dp(11));
        dotLp.rightMargin = dp(4);
        parent.addView(dot, dotLp);

        TextView label = new TextView(this);
        label.setText(text);
        label.setTextSize(TypedValue.COMPLEX_UNIT_PX, legendTextPx);
        label.setTextColor(Color.parseColor("#DDDDDD"));
        label.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout.LayoutParams textLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT);
        textLp.rightMargin = last ? 0 : dp(9);
        parent.addView(label, textLp);
    }

    private void rebuildGrid(final List<Integer> ids) {
        dismissMenu();
        handler.removeCallbacks(longPressRunnable);
        clearBadgePressed();
        touchDownIndex = -1;
        draggingBoxes = false;
        longPressTriggered = false;
        lastDragIndex = -1;
        userIds.clear();
        userIds.addAll(ids);
        boxes.clear();
        grid.removeAllViews();

        DisplayMetrics dm = getResources().getDisplayMetrics();
        int gridWidth = Math.max(dp(120), windowWidth - rootPad * 2);
        int cellWidth = Math.max(dp(34), gridWidth / COLUMNS);
        float titleBlock = Math.max(titleTextPx * 1.3f, dp(38)) + dp(8);
        float legendBlock = Math.max(dp(11), legendTextPx * 1.3f) + dp(10);
        int buttonsBlock = dp(44) + dp(8) + dp(38) + dp(8);
        int fixedHeight = rootPad * 2 + (int) (titleBlock + legendBlock) + buttonsBlock;
        int maxDialogHeight = (int) (dm.heightPixels * 0.88f);
        int gridAvail = Math.max(dp(60), maxDialogHeight - fixedHeight - dp(6));
        int rows = Math.max(1, (userIds.size() + COLUMNS - 1) / COLUMNS);
        int cellHeight = Math.max(dp(24),
                Math.min(Math.min(cellWidth, dp(54)), gridAvail / rows));
        boolean enabled = okButton == null || okButton.isEnabled();

        for (int start = 0; start < userIds.size(); start += COLUMNS) {
            LinearLayout line = new LinearLayout(this);
            line.setOrientation(LinearLayout.HORIZONTAL);
            line.setGravity(Gravity.CENTER);
            int rowCount = Math.min(COLUMNS, userIds.size() - start);
            for (int col = 0; col < rowCount; col++) {
                int number = start + col + 1;
                int userId = userIds.get(start + col);
                SquareCheckBox cb = new SquareCheckBox(this);
                cb.setLabel(String.valueOf(number));
                cb.setUserId(userId);
                cb.setTag(userId);
                cb.setClickable(false);
                cb.setFocusable(false);
                cb.setEnabled(enabled);
                cb.setLaunchedFlags(launchedJdUsers.contains(userId),
                        launchedWechatUsers.contains(userId),
                        launchedDidiUsers.contains(userId));
                line.addView(cb, new LinearLayout.LayoutParams(cellWidth, cellHeight));
                boxes.add(cb);
            }
            grid.addView(line, new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT));
        }
    }

    private static class UserSnapshot {
        final Map<Integer, Integer> states = new HashMap<Integer, Integer>();
        final Map<Integer, Boolean> jdInstalled = new HashMap<Integer, Boolean>();
        final Map<Integer, Boolean> wechatInstalled = new HashMap<Integer, Boolean>();
        final Map<Integer, Boolean> didiInstalled = new HashMap<Integer, Boolean>();
        final List<Integer> ids = new ArrayList<Integer>();
        boolean ok;
    }

    private UserSnapshot readUserSnapshot() {
        UserSnapshot snap = new UserSnapshot();
        try {
            String cmd = "dumpsys user; a=$?; echo __UP_SPLIT__; "
                    + "dumpsys package com.tencent.mm; echo __UP_SPLIT__; "
                    + "dumpsys package com.jingdong.app.mall; echo __UP_SPLIT__; "
                    + "dumpsys package com.sdu.didi.psnger; exit $a";
            Process p = Runtime.getRuntime().exec(
                    new String[]{"su", "-c", cmd});
            BufferedReader reader = new BufferedReader(
                    new InputStreamReader(p.getInputStream()));
            Pattern userPattern = Pattern.compile("UserInfo\\{(\\d+):");
            Pattern statePattern = Pattern.compile("^\\s*State:\\s*(\\S+)");
            Pattern pkgPattern = Pattern.compile(
                    "^\\s*User\\s+(\\d+):.*\\binstalled=(true|false)\\b");
            int section = 0;
            int currentUser = -1;
            String line;
            while ((line = reader.readLine()) != null) {
                if ("__UP_SPLIT__".equals(line.trim())) {
                    section++;
                    currentUser = -1;
                    continue;
                }
                if (section == 0) {
                    Matcher userMatcher = userPattern.matcher(line);
                    if (userMatcher.find()) {
                        int uid = Integer.parseInt(userMatcher.group(1));
                        if (uid >= FIRST_USER) {
                            currentUser = uid;
                            if (!snap.ids.contains(uid)) {
                                snap.ids.add(uid);
                            }
                        } else {
                            currentUser = -1;
                        }
                        continue;
                    }
                    if (currentUser >= FIRST_USER) {
                        Matcher stateMatcher = statePattern.matcher(line);
                        if (stateMatcher.find()) {
                            String value = stateMatcher.group(1);
                            int state;
                            if ("RUNNING_UNLOCKED".equals(value)) {
                                state = SquareCheckBox.STATE_UNLOCKED;
                            } else if ("-1".equals(value)) {
                                state = SquareCheckBox.STATE_STOPPED;
                            } else {
                                state = SquareCheckBox.STATE_LOCKED;
                            }
                            snap.states.put(currentUser, state);
                            currentUser = -1;
                        }
                    }
                } else if (section >= 1 && section <= 3) {
                    Matcher pkgMatcher = pkgPattern.matcher(line);
                    if (pkgMatcher.find()) {
                        int uid = Integer.parseInt(pkgMatcher.group(1));
                        if (uid >= FIRST_USER) {
                            boolean installed = "true".equals(pkgMatcher.group(2));
                            Map<Integer, Boolean> target;
                            if (section == 1) {
                                target = snap.wechatInstalled;
                            } else if (section == 2) {
                                target = snap.jdInstalled;
                            } else {
                                target = snap.didiInstalled;
                            }
                            Boolean old = target.get(uid);
                            if (installed) {
                                target.put(uid, Boolean.TRUE);
                            } else if (old == null) {
                                target.put(uid, Boolean.FALSE);
                            }
                        }
                    }
                }
            }
            reader.close();
            int code = p.waitFor();
            Collections.sort(snap.ids);
            snap.ok = (code == 0);
        } catch (Exception e) {
            Log.e(TAG, "read user states failed", e);
        }
        return snap;
    }

    private void refreshUserStates(final boolean notifyUser) {
        if (refreshingStates) {
            refreshPending = true;
            if (notifyUser) {
                refreshNotifyPending = true;
            }
            return;
        }
        refreshingStates = true;
        new Thread(new Runnable() {
            @Override
            public void run() {
                final UserSnapshot snap = readUserSnapshot();
                final Map<Integer, Integer> states = snap.states;
                final List<Integer> ids = snap.ids;
                final boolean success = snap.ok;
                runOnUiThread(new Runnable() {
                    @Override
                    public void run() {
                        refreshingStates = false;
                        if (closing) {
                            return;
                        }
                        if (success) {
                            if (!ids.equals(userIds)) {
                                rebuildGrid(ids);
                            }
                            for (int i = 0; i < boxes.size(); i++) {
                                int uid = userIds.get(i);
                                Integer state = states.get(uid);
                                SquareCheckBox box = boxes.get(i);
                                box.setUserState(state == null
                                        ? SquareCheckBox.STATE_STOPPED : state);
                                box.setInstalledFlags(
                                        Boolean.TRUE.equals(snap.jdInstalled.get(uid)),
                                        Boolean.TRUE.equals(snap.wechatInstalled.get(uid)),
                                        Boolean.TRUE.equals(snap.didiInstalled.get(uid)));
                                box.setLaunchedFlags(
                                        launchedJdUsers.contains(uid),
                                        launchedWechatUsers.contains(uid),
                                        launchedDidiUsers.contains(uid));
                            }
                            if (clearSelectionOnRefresh) {
                                pendingRefreshAttempts++;
                                boolean targetsReady = true;
                                for (Integer uid : pendingActionUsers) {
                                    Integer state = states.get(uid);
                                    if (pendingEnable) {
                                        if (state == null
                                                || state == SquareCheckBox.STATE_STOPPED) {
                                            targetsReady = false;
                                            break;
                                        }
                                    } else {
                                        if (state == null
                                                || state != SquareCheckBox.STATE_STOPPED) {
                                            targetsReady = false;
                                            break;
                                        }
                                    }
                                }
                                if (targetsReady || pendingRefreshAttempts >= 4) {
                                    if (!keepSelectionOnRefresh) {
                                        for (CheckBox cb : boxes) {
                                            cb.setChecked(false);
                                        }
                                        dragState = false;
                                        lastDragIndex = -1;
                                    }
                                    keepSelectionOnRefresh = false;
                                    clearSelectionOnRefresh = false;
                                    pendingActionUsers.clear();
                                    setButtonsEnabled(true);
                                }
                            }
                            stateErrorShown = false;
                            if (notifyUser) {
                                Toast.makeText(PickerActivity.this,
                                        "用户状态已刷新",
                                        Toast.LENGTH_SHORT).show();
                            }
                        } else if (!stateErrorShown || notifyUser) {
                            stateErrorShown = true;
                            if (clearSelectionOnRefresh) {
                                keepSelectionOnRefresh = false;
                                clearSelectionOnRefresh = false;
                                pendingActionUsers.clear();
                                setButtonsEnabled(true);
                            }
                            Toast.makeText(PickerActivity.this,
                                    "无法读取用户状态，请检查 Root 授权",
                                    Toast.LENGTH_LONG).show();
                        }
                        if (refreshPending) {
                            boolean pendingNotify = refreshNotifyPending;
                            refreshPending = false;
                            refreshNotifyPending = false;
                            refreshUserStates(pendingNotify);
                        }
                    }
                });
            }
        }).start();
    }

    private void styleButton(Button button) {
        int radius = dp(9);
        GradientDrawable normal = new GradientDrawable();
        normal.setColor(Color.parseColor("#5A5A5A"));
        normal.setCornerRadius(radius);
        GradientDrawable pressed = new GradientDrawable();
        pressed.setColor(Color.parseColor("#737373"));
        pressed.setCornerRadius(radius);
        GradientDrawable disabled = new GradientDrawable();
        disabled.setColor(Color.parseColor("#3C3C3C"));
        disabled.setCornerRadius(radius);
        StateListDrawable states = new StateListDrawable();
        states.addState(new int[]{android.R.attr.state_pressed}, pressed);
        states.addState(new int[]{-android.R.attr.state_enabled}, disabled);
        states.addState(new int[0], normal);
        button.setBackground(states);
        button.setTextColor(Color.WHITE);
        float scaledDensity = getResources().getDisplayMetrics().scaledDensity;
        button.setTextSize(TypedValue.COMPLEX_UNIT_PX,
                Math.min(16f * scaledDensity, dp(20)));
        button.setAllCaps(false);
        button.setStateListAnimator(null);
        button.setElevation(0f);
    }

    private void clearBadgePressed() {
        if (badgeTargetIndex >= 0 && badgeTargetIndex < boxes.size()) {
            boxes.get(badgeTargetIndex).setPressedBadge(
                    SquareCheckBox.BADGE_NONE);
        }
        badgeTargetIndex = -1;
        badgeTargetType = SquareCheckBox.BADGE_NONE;
    }

    private int badgeAt(int index, float gridX, float gridY) {
        if (index < 0 || index >= boxes.size()) {
            return SquareCheckBox.BADGE_NONE;
        }
        SquareCheckBox box = boxes.get(index);
        if (!box.isEnabled()) {
            return SquareCheckBox.BADGE_NONE;
        }
        Rect r = new Rect();
        grid.offsetDescendantRectToMyCoords(box, r);
        return box.hitTestBadge(gridX - r.left, gridY - r.top);
    }

    private int indexAt(LinearLayout grid, float x, float y) {
        int rows = grid.getChildCount();
        if (rows <= 0) {
            return -1;
        }
        int row = -1;
        for (int r = 0; r < rows; r++) {
            View line = grid.getChildAt(r);
            if (y >= line.getTop() && y < line.getBottom()) {
                row = r;
                break;
            }
        }
        if (row < 0) {
            return -1;
        }
        LinearLayout line = (LinearLayout) grid.getChildAt(row);
        for (int col = 0; col < line.getChildCount(); col++) {
            View child = line.getChildAt(col);
            if (x >= child.getLeft() && x < child.getRight()) {
                int idx = row * COLUMNS + col;
                return idx < boxes.size() ? idx : -1;
            }
        }
        return -1;
    }

    private void applyDrag(int current) {
        if (lastDragIndex < 0) {
            lastDragIndex = current;
            boxes.get(current).setChecked(dragState);
            return;
        }
        if (current == lastDragIndex) {
            boxes.get(current).setChecked(dragState);
            return;
        }
        int r0 = lastDragIndex / COLUMNS;
        int c0 = lastDragIndex % COLUMNS;
        int r1 = current / COLUMNS;
        int c1 = current % COLUMNS;
        int steps = Math.max(Math.abs(r1 - r0), Math.abs(c1 - c0));
        for (int i = 1; i <= steps; i++) {
            int r = r0 + Math.round((r1 - r0) * (float) i / steps);
            int c = c0 + Math.round((c1 - c0) * (float) i / steps);
            int idx = r * COLUMNS + c;
            if (idx >= 0 && idx < boxes.size()) {
                boxes.get(idx).setChecked(dragState);
            }
        }
        boxes.get(current).setChecked(dragState);
        lastDragIndex = current;
    }

    private void setButtonsEnabled(boolean enabled) {
        if (!enabled) {
            clearBadgePressed();
        }
        okButton.setEnabled(enabled);
        stopButton.setEnabled(enabled);
        if (stopAllButton != null) {
            stopAllButton.setEnabled(enabled);
        }
        if (minimizeButton != null) {
            minimizeButton.setEnabled(enabled);
        }
        if (wechatUser0Button != null) {
            wechatUser0Button.setEnabled(enabled);
        }
        if (jdUser0Button != null) {
            jdUser0Button.setEnabled(enabled);
        }
        if (configButton != null) {
            configButton.setEnabled(enabled);
        }
        for (CheckBox cb : boxes) {
            cb.setEnabled(enabled);
        }
    }

    private void runUser0App(int badgeType) {
        if (closing) {
            return;
        }
        if (detailsConfigEnabled) {
            openAppDetailsForUser(0, badgeType);
        } else {
            runAppCommand(0, badgeType, true, false);
        }
        minimizeDialog();
    }

    private void startSelected() {
        runSelected(true);
    }

    private void stopSelected() {
        runSelected(false);
    }

    private void stopAllUsers() {
        if (closing) {
            return;
        }
        if (userIds.isEmpty()) {
            Toast.makeText(this, "没有可停用的用户", Toast.LENGTH_SHORT).show();
            return;
        }
        setButtonsEnabled(false);
        new Thread(new Runnable() {
            @Override
            public void run() {
                final UserSnapshot snap = readUserSnapshot();
                final List<Integer> running = new ArrayList<Integer>();
                if (snap.ok) {
                    for (Integer uid : snap.ids) {
                        Integer state = snap.states.get(uid);
                        if (state != null && state != SquareCheckBox.STATE_STOPPED) {
                            running.add(uid);
                        }
                    }
                }
                runOnUiThread(new Runnable() {
                    @Override
                    public void run() {
                        if (closing || isFinishing() || isDestroyed()) {
                            return;
                        }
                        if (!snap.ok) {
                            setButtonsEnabled(true);
                            Toast.makeText(PickerActivity.this,
                                    "无法读取用户状态，请检查 Root 授权",
                                    Toast.LENGTH_LONG).show();
                            return;
                        }
                        if (running.isEmpty()) {
                            setButtonsEnabled(true);
                            Toast.makeText(PickerActivity.this,
                                    "没有已启用的用户", Toast.LENGTH_SHORT).show();
                            refreshUserStates(false);
                            return;
                        }
                        runUsers(running, false, true);
                    }
                });
            }
        }).start();
    }

    private void runSelected(final boolean enable) {
        final List<Integer> users = new ArrayList<Integer>();
        for (CheckBox cb : boxes) {
            if (cb.isChecked()) {
                users.add((Integer) cb.getTag());
            }
        }
        if (users.isEmpty()) {
            Toast.makeText(this, "请先选择序号", Toast.LENGTH_SHORT).show();
            return;
        }
        runUsers(users, enable, false);
    }

    private void dismissMenu() {
        if (menuCatcher != null) {
            if (rootFrame != null) {
                rootFrame.removeView(menuCatcher);
            }
            menuCatcher = null;
        }
        if (menuPanel != null) {
            if (rootFrame != null) {
                rootFrame.removeView(menuPanel);
            }
            menuPanel = null;
        }
        menuMinPressed = false;
        if (minimizeButton != null) {
            minimizeButton.setPressed(false);
        }
    }

    private boolean isInMinimizeButton(float rawX, float rawY) {
        if (minimizeButton == null || rootFrame == null
                || !minimizeButton.isEnabled()) {
            return false;
        }
        int[] loc = new int[2];
        minimizeButton.getLocationOnScreen(loc);
        Rect rect = new Rect(loc[0], loc[1],
                loc[0] + minimizeButton.getWidth(),
                loc[1] + minimizeButton.getHeight());
        return rect.contains((int) rawX, (int) rawY);
    }

    private Button createMenuButton(String text, View.OnClickListener listener) {
        Button button = new Button(this);
        button.setText(text);
        styleButton(button);
        int radius = dp(9);
        GradientDrawable normal = new GradientDrawable();
        normal.setColor(Color.parseColor("#666666"));
        normal.setCornerRadius(radius);
        GradientDrawable pressed = new GradientDrawable();
        pressed.setColor(Color.parseColor("#808080"));
        pressed.setCornerRadius(radius);
        GradientDrawable disabled = new GradientDrawable();
        disabled.setColor(Color.parseColor("#555555"));
        disabled.setCornerRadius(radius);
        StateListDrawable states = new StateListDrawable();
        states.addState(new int[]{android.R.attr.state_pressed}, pressed);
        states.addState(new int[]{-android.R.attr.state_enabled}, disabled);
        states.addState(new int[0], normal);
        button.setBackground(states);
        button.setOnClickListener(listener);
        return button;
    }

    private void showUserMenu(final int index) {
        if (closing || index < 0 || index >= boxes.size()) {
            return;
        }
        final SquareCheckBox box = boxes.get(index);
        final int uid = (Integer) box.getTag();
        final int number = index + 1;
        dismissMenu();

        LinearLayout panel = new LinearLayout(this);
        panel.setOrientation(LinearLayout.VERTICAL);
        panel.setClickable(true);
        GradientDrawable panelBg = new GradientDrawable();
        panelBg.setColor(Color.parseColor("#4A4A4A"));
        panelBg.setCornerRadius(dp(16));
        panelBg.setStroke(dp(1), Color.parseColor("#7A7A7A"));
        panel.setBackground(panelBg);
        panel.setPadding(dp(14), dp(14), dp(14), dp(14));

        float scaledDensity = getResources().getDisplayMetrics().scaledDensity;
        TextView title = new TextView(this);
        title.setText("序号 " + number + "（用户 " + uid + "）");
        title.setTextColor(Color.WHITE);
        title.setTextSize(TypedValue.COMPLEX_UNIT_PX,
                Math.min(16f * scaledDensity, dp(19)));
        title.setGravity(Gravity.CENTER);
        title.setSingleLine(true);
        panel.addView(title, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT));

        int gap = dp(8);
        LinearLayout row1 = new LinearLayout(this);
        row1.setOrientation(LinearLayout.HORIZONTAL);
        row1.addView(createMenuButton("启动京东", new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                dismissMenu();
                startAppForUser(box, false);
            }
        }), new LinearLayout.LayoutParams(0, dp(44), 1f));
        View rowGap1 = new View(this);
        row1.addView(rowGap1, new LinearLayout.LayoutParams(
                gap, LinearLayout.LayoutParams.MATCH_PARENT));
        row1.addView(createMenuButton("停止京东", new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                dismissMenu();
                stopAppForUser(box, false);
            }
        }), new LinearLayout.LayoutParams(0, dp(44), 1f));
        LinearLayout.LayoutParams row1Lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT);
        row1Lp.topMargin = dp(10);
        panel.addView(row1, row1Lp);

        LinearLayout row2 = new LinearLayout(this);
        row2.setOrientation(LinearLayout.HORIZONTAL);
        row2.addView(createMenuButton("启动微信", new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                dismissMenu();
                startAppForUser(box, true);
            }
        }), new LinearLayout.LayoutParams(0, dp(44), 1f));
        View rowGap2 = new View(this);
        row2.addView(rowGap2, new LinearLayout.LayoutParams(
                gap, LinearLayout.LayoutParams.MATCH_PARENT));
        row2.addView(createMenuButton("停止微信", new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                dismissMenu();
                stopAppForUser(box, true);
            }
        }), new LinearLayout.LayoutParams(0, dp(44), 1f));
        LinearLayout.LayoutParams row2Lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT);
        row2Lp.topMargin = gap;
        panel.addView(row2, row2Lp);

        int menuWidth = grid.getWidth() > 0
                ? grid.getWidth() : windowWidth - rootPad * 2;
        showMenuOverlay(panel, menuWidth, false);
    }

    private void showSettingsMenu() {
        if (closing) {
            return;
        }
        dismissMenu();

        final LinearLayout panel = new LinearLayout(this);
        panel.setOrientation(LinearLayout.VERTICAL);
        panel.setClickable(true);
        GradientDrawable panelBg = new GradientDrawable();
        panelBg.setColor(Color.parseColor("#4A4A4A"));
        panelBg.setCornerRadius(dp(16));
        panelBg.setStroke(dp(1), Color.parseColor("#7A7A7A"));
        panel.setBackground(panelBg);
        panel.setPadding(dp(14), dp(14), dp(14), dp(14));

        float scaledDensity = getResources().getDisplayMetrics().scaledDensity;
        TextView header = new TextView(this);
        header.setText("操作提示");
        header.setTextColor(Color.parseColor("#DDDDDD"));
        header.setTextSize(TypedValue.COMPLEX_UNIT_PX,
                Math.min(15f * scaledDensity, dp(18)));
        header.setSingleLine(true);
        panel.addView(header, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT));

        addHintOptionRow(panel, "启动应用", true);
        addHintOptionRow(panel, "最小界面", false);

        int overlayWidth = rootFrame.getWidth() > 0
                ? rootFrame.getWidth() : windowWidth;
        int menuWidth = Math.min(dp(210),
                Math.max(dp(120), overlayWidth - rootPad * 2));
        showMenuOverlay(panel, menuWidth, true);
    }

    private void addHintOptionRow(LinearLayout parent, String label,
            final boolean launchOption) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(dp(6), 0, dp(2), 0);
        row.setClickable(true);
        GradientDrawable normal = new GradientDrawable();
        normal.setColor(Color.TRANSPARENT);
        normal.setCornerRadius(dp(8));
        GradientDrawable pressed = new GradientDrawable();
        pressed.setColor(Color.parseColor("#5E5E5E"));
        pressed.setCornerRadius(dp(8));
        StateListDrawable rowBg = new StateListDrawable();
        rowBg.addState(new int[]{android.R.attr.state_pressed}, pressed);
        rowBg.addState(new int[0], normal);
        row.setBackground(rowBg);

        float scaledDensity = getResources().getDisplayMetrics().scaledDensity;
        TextView text = new TextView(this);
        text.setText(label);
        text.setTextColor(Color.WHITE);
        text.setTextSize(TypedValue.COMPLEX_UNIT_PX,
                Math.min(15f * scaledDensity, dp(18)));
        text.setSingleLine(true);
        row.addView(text, new LinearLayout.LayoutParams(
                0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));

        final CheckBox check = new CheckBox(this);
        check.setClickable(false);
        check.setFocusable(false);
        check.setBackground(null);
        check.setPadding(0, 0, 0, 0);
        check.setGravity(Gravity.CENTER);
        ColorStateList tint = new ColorStateList(
                new int[][]{
                        new int[]{android.R.attr.state_checked},
                        new int[0]
                },
                new int[]{
                        Color.parseColor("#4DD0E1"),
                        Color.parseColor("#BDBDBD")
                });
        check.setButtonTintList(tint);
        check.setChecked(launchOption
                ? launchHintEnabled : minimizeHintEnabled);
        row.addView(check, new LinearLayout.LayoutParams(dp(40), dp(40)));

        row.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                boolean checked = !check.isChecked();
                check.setChecked(checked);
                if (launchOption) {
                    launchHintEnabled = checked;
                } else {
                    minimizeHintEnabled = checked;
                }
                if (settings != null) {
                    settings.edit()
                            .putBoolean(PREF_LAUNCH_HINT, launchHintEnabled)
                            .putBoolean(PREF_MINIMIZE_HINT, minimizeHintEnabled)
                            .apply();
                }
            }
        });
        LinearLayout.LayoutParams rowLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, dp(44));
        rowLp.topMargin = dp(6);
        parent.addView(row, rowLp);
    }

    private void showMenuOverlay(final View panel, int menuWidth,
            boolean topRight) {
        View catcher = new View(this);
        catcher.setClickable(true);
        catcher.setOnTouchListener(new View.OnTouchListener() {
            @Override
            public boolean onTouch(View v, MotionEvent event) {
                switch (event.getActionMasked()) {
                    case MotionEvent.ACTION_DOWN:
                        if (isInMinimizeButton(event.getRawX(), event.getRawY())) {
                            menuMinPressed = true;
                            minimizeButton.setPressed(true);
                        } else {
                            dismissMenu();
                        }
                        return true;
                    case MotionEvent.ACTION_MOVE:
                        if (menuMinPressed) {
                            minimizeButton.setPressed(isInMinimizeButton(
                                    event.getRawX(), event.getRawY()));
                        }
                        return true;
                    case MotionEvent.ACTION_UP:
                        if (menuMinPressed) {
                            boolean inside = isInMinimizeButton(
                                    event.getRawX(), event.getRawY());
                            menuMinPressed = false;
                            minimizeButton.setPressed(false);
                            if (inside) {
                                minimizeButton.performClick();
                            }
                        }
                        return true;
                    case MotionEvent.ACTION_CANCEL:
                        if (menuMinPressed) {
                            menuMinPressed = false;
                            minimizeButton.setPressed(false);
                        }
                        return true;
                }
                return true;
            }
        });
        int overlayWidth = rootFrame.getWidth();
        int overlayHeight = rootFrame.getHeight();
        rootFrame.addView(catcher, overlayWidth > 0 && overlayHeight > 0
                ? new FrameLayout.LayoutParams(overlayWidth, overlayHeight)
                : new FrameLayout.LayoutParams(
                        FrameLayout.LayoutParams.MATCH_PARENT,
                        FrameLayout.LayoutParams.MATCH_PARENT));
        menuCatcher = catcher;
        FrameLayout.LayoutParams panelLp = new FrameLayout.LayoutParams(
                menuWidth, FrameLayout.LayoutParams.WRAP_CONTENT);
        if (topRight) {
            panelLp.gravity = Gravity.TOP | Gravity.END;
            panelLp.topMargin = rootPad + dp(44);
            panelLp.rightMargin = rootPad;
        } else {
            panelLp.gravity = Gravity.CENTER;
        }
        panel.setElevation(dp(8));
        rootFrame.addView(panel, panelLp);
        menuPanel = panel;
    }

    private void openAppDetailsForUser(final int uid, final int badgeType) {
        if (closing) {
            return;
        }
        final String appName;
        final String pkg;
        if (badgeType == SquareCheckBox.BADGE_WECHAT) {
            appName = "微信";
            pkg = "com.tencent.mm";
        } else if (badgeType == SquareCheckBox.BADGE_DIDI) {
            appName = "滴滴";
            pkg = "com.sdu.didi.psnger";
        } else {
            appName = "京东";
            pkg = "com.jingdong.app.mall";
        }
        final String shell = "/system/bin/am start --user " + uid
                + " -a android.settings.APPLICATION_DETAILS_SETTINGS"
                + " -d package:" + pkg + " >/dev/null 2>&1";
        new Thread(new Runnable() {
            @Override
            public void run() {
                final int code;
                try {
                    Process p = Runtime.getRuntime().exec(
                            new String[]{"su", "-c", shell});
                    BufferedReader reader = new BufferedReader(
                            new InputStreamReader(p.getInputStream()));
                    while (reader.readLine() != null) {
                        // drain
                    }
                    reader.close();
                    BufferedReader err = new BufferedReader(
                            new InputStreamReader(p.getErrorStream()));
                    while (err.readLine() != null) {
                        // drain
                    }
                    err.close();
                    code = p.waitFor();
                } catch (Exception e) {
                    Log.e(TAG, "open app details failed", e);
                    runOnUiThread(new Runnable() {
                        @Override
                        public void run() {
                            if (closing || isFinishing() || isDestroyed()) {
                                return;
                            }
                            Toast.makeText(PickerActivity.this,
                                    "打不开应用详情，请确认已授予 Root 权限",
                                    Toast.LENGTH_LONG).show();
                        }
                    });
                    return;
                }
                runOnUiThread(new Runnable() {
                    @Override
                    public void run() {
                        if (closing || isFinishing() || isDestroyed()) {
                            return;
                        }
                        if (code != 0) {
                            Toast.makeText(PickerActivity.this,
                                    "打开" + appName + "应用详情失败，请检查 Root 授权",
                                    Toast.LENGTH_LONG).show();
                        }
                    }
                });
            }
        }).start();
    }

    private void startAppForUser(final SquareCheckBox box, final boolean wechat) {
        startAppForUser(box, wechat
                ? SquareCheckBox.BADGE_WECHAT : SquareCheckBox.BADGE_JD,
                false, true);
    }

    private void startAppForUser(final SquareCheckBox box, final int badgeType) {
        startAppForUser(box, badgeType, false, true);
    }

    private void clickBadgeForUser(final SquareCheckBox box, final int badgeType) {
        boolean openDetails = detailsConfigEnabled
                && box.getUserState() == SquareCheckBox.STATE_UNLOCKED;
        startAppForUser(box, badgeType, true, false, openDetails);
    }

    private boolean startAppForUser(final SquareCheckBox box, final int badgeType,
            final boolean minimizeAfterLaunch, final boolean manageButtons) {
        return startAppForUser(box, badgeType, minimizeAfterLaunch,
                manageButtons, false);
    }

    private boolean startAppForUser(final SquareCheckBox box, final int badgeType,
            final boolean minimizeAfterLaunch, final boolean manageButtons,
            final boolean openDetails) {
        if (closing) {
            return false;
        }
        final String appName;
        final boolean installed;
        if (badgeType == SquareCheckBox.BADGE_WECHAT) {
            appName = "微信";
            installed = box.isWechatInstalled();
        } else if (badgeType == SquareCheckBox.BADGE_DIDI) {
            appName = "滴滴";
            installed = box.isDidiInstalled();
        } else {
            appName = "京东";
            installed = box.isJdInstalled();
        }
        if (!installed) {
            Toast.makeText(this, "该用户未安装" + appName,
                    Toast.LENGTH_SHORT).show();
            return false;
        }
        int state = box.getUserState();
        if (state == SquareCheckBox.STATE_STOPPED) {
            Toast.makeText(this, "请先启用该用户", Toast.LENGTH_SHORT).show();
            return false;
        }
        if (state != SquareCheckBox.STATE_UNLOCKED) {
            Toast.makeText(this, "请先解锁该用户", Toast.LENGTH_SHORT).show();
            return false;
        }
        int uid = (Integer) box.getTag();
        if (openDetails) {
            openAppDetailsForUser(uid, badgeType);
        } else {
            runAppCommand(uid, badgeType, true, manageButtons);
        }
        if (minimizeAfterLaunch) {
            minimizeDialog();
        }
        return true;
    }

    private void stopAppForUser(final SquareCheckBox box, final boolean wechat) {
        if (closing) {
            return;
        }
        final String appName = wechat ? "微信" : "京东";
        boolean installed = wechat ? box.isWechatInstalled() : box.isJdInstalled();
        if (!installed) {
            Toast.makeText(this, "该用户未安装" + appName,
                    Toast.LENGTH_SHORT).show();
            return;
        }
        if (box.getUserState() == SquareCheckBox.STATE_STOPPED) {
            Toast.makeText(this, "该用户尚未启用", Toast.LENGTH_SHORT).show();
            return;
        }
        int uid = (Integer) box.getTag();
        runAppCommand(uid, wechat
                ? SquareCheckBox.BADGE_WECHAT : SquareCheckBox.BADGE_JD, false);
    }

    private void runAppCommand(final int uid, final int badgeType,
            final boolean start) {
        runAppCommand(uid, badgeType, start, true);
    }

    private void runAppCommand(final int uid, final int badgeType,
            final boolean start, final boolean manageButtons) {
        if (closing) {
            return;
        }
        if (manageButtons) {
            setButtonsEnabled(false);
        }
        final String appName;
        final String pkg;
        final String fallback;
        if (badgeType == SquareCheckBox.BADGE_WECHAT) {
            appName = "微信";
            pkg = "com.tencent.mm";
            fallback = "com.tencent.mm/.ui.LauncherUI";
        } else if (badgeType == SquareCheckBox.BADGE_DIDI) {
            appName = "滴滴";
            pkg = "com.sdu.didi.psnger";
            fallback = "com.sdu.didi.psnger/com.didi.sdk.app.launch.splash.SplashActivity";
        } else {
            appName = "京东";
            pkg = "com.jingdong.app.mall";
            fallback = "com.jingdong.app.mall/.MainFrameActivity";
        }
        final String action = start ? "启动" : "停止";
        final String shell;
        if (start) {
            shell = "comp=$(/system/bin/cmd package resolve-activity --brief --user "
                    + uid + " -a android.intent.action.MAIN"
                    + " -c android.intent.category.LAUNCHER " + pkg
                    + " 2>/dev/null | /system/bin/tail -n 1); "
                    + "case \"$comp\" in */*) ;; *) comp=" + fallback + ";; esac; "
                    + "/system/bin/am start --user " + uid
                    + " -a android.intent.action.MAIN"
                    + " -c android.intent.category.LAUNCHER"
                    + " -f 0x10200000 -n \"$comp\" >/dev/null 2>&1";
        } else {
            shell = "/system/bin/am force-stop --user " + uid + " " + pkg
                    + " >/dev/null 2>&1";
        }

        new Thread(new Runnable() {
            @Override
            public void run() {
                final int code;
                try {
                    Process p = Runtime.getRuntime().exec(
                            new String[]{"su", "-c", shell});
                    BufferedReader reader = new BufferedReader(
                            new InputStreamReader(p.getInputStream()));
                    while (reader.readLine() != null) {
                        // drain
                    }
                    reader.close();
                    BufferedReader err = new BufferedReader(
                            new InputStreamReader(p.getErrorStream()));
                    while (err.readLine() != null) {
                        // drain
                    }
                    err.close();
                    code = p.waitFor();
                } catch (Exception e) {
                    Log.e(TAG, "app command failed", e);
                    runOnUiThread(new Runnable() {
                        @Override
                        public void run() {
                            if (closing || isFinishing() || isDestroyed()) {
                                return;
                            }
                            if (manageButtons) {
                                setButtonsEnabled(true);
                            }
                            Toast.makeText(PickerActivity.this,
                                    "执行失败，请确认已授予 Root 权限",
                                    Toast.LENGTH_LONG).show();
                        }
                    });
                    return;
                }
                runOnUiThread(new Runnable() {
                    @Override
                    public void run() {
                        if (closing || isFinishing() || isDestroyed()) {
                            return;
                        }
                        if (manageButtons) {
                            setButtonsEnabled(true);
                        }
                        if (code == 0) {
                            if (start) {
                                markBadgeLaunched(uid, badgeType);
                            }
                            if (!start || launchHintEnabled) {
                                Toast.makeText(PickerActivity.this,
                                        "已" + action + appName
                                                + "（用户 " + uid + "）",
                                        Toast.LENGTH_SHORT).show();
                            }
                        } else {
                            Toast.makeText(PickerActivity.this,
                                    action + appName + "失败，请检查 Root 授权",
                                    Toast.LENGTH_LONG).show();
                        }
                    }
                });
            }
        }).start();
    }

    private void markBadgeLaunched(int uid, int badgeType) {
        if (badgeType == SquareCheckBox.BADGE_WECHAT) {
            launchedWechatUsers.add(uid);
        } else if (badgeType == SquareCheckBox.BADGE_DIDI) {
            launchedDidiUsers.add(uid);
        } else {
            launchedJdUsers.add(uid);
        }
        for (int i = 0; i < boxes.size(); i++) {
            if (i < userIds.size() && userIds.get(i) == uid) {
                boxes.get(i).setLaunchedFlags(
                        launchedJdUsers.contains(uid),
                        launchedWechatUsers.contains(uid),
                        launchedDidiUsers.contains(uid));
            }
        }
    }

    private void toggleUserFromIdBadge(final SquareCheckBox box) {
        if (closing) {
            return;
        }
        boolean enable = box.getUserState() == SquareCheckBox.STATE_STOPPED;
        List<Integer> users = new ArrayList<Integer>();
        users.add((Integer) box.getTag());
        runUsers(users, enable, false, true);
    }

    private void runUsers(final List<Integer> users, final boolean enable,
            final boolean stopAll) {
        runUsers(users, enable, stopAll, false);
    }

    private void runUsers(final List<Integer> users, final boolean enable,
            final boolean stopAll, final boolean preserveSelection) {
        setButtonsEnabled(false);

        final StringBuilder shell = new StringBuilder();
        shell.append("failed=0; ");
        for (int userId : users) {
            if (enable) {
                shell.append("/system/bin/am start-user ")
                        .append(userId)
                        .append(" >/dev/null 2>&1 || failed=1; ");
            } else {
                shell.append("/system/bin/am stop-user -w -f ")
                        .append(userId)
                        .append(" >/dev/null 2>&1 || failed=1; ");
            }
        }
        shell.append("exit $failed");

        new Thread(new Runnable() {
            @Override
            public void run() {
                final StringBuilder log = new StringBuilder();
                final int code;
                try {
                    Process p = Runtime.getRuntime().exec(
                            new String[]{"su", "-c", shell.toString()});
                    BufferedReader reader = new BufferedReader(
                            new InputStreamReader(p.getInputStream()));
                    String line;
                    while ((line = reader.readLine()) != null) {
                        log.append(line).append('\n');
                    }
                    BufferedReader err = new BufferedReader(
                            new InputStreamReader(p.getErrorStream()));
                    while ((line = err.readLine()) != null) {
                        log.append(line).append('\n');
                    }
                    code = p.waitFor();
                } catch (Exception e) {
                    Log.e(TAG, "root command failed", e);
                    runOnUiThread(new Runnable() {
                        @Override
                        public void run() {
                            if (closing || isFinishing() || isDestroyed()) {
                                return;
                            }
                            setButtonsEnabled(true);
                            Toast.makeText(PickerActivity.this,
                                    "执行失败，请确认已授予 Root 权限",
                                    Toast.LENGTH_LONG).show();
                        }
                    });
                    return;
                }

                final String message;
                final String action = enable ? "启用" : "停用";
                if (code == 0) {
                    if (stopAll) {
                        message = "已停用 " + users.size() + " 个已启用用户";
                    } else {
                        StringBuilder names = new StringBuilder();
                        for (int i = 0; i < users.size(); i++) {
                            if (i > 0) names.append("、");
                            names.append(users.get(i));
                        }
                        message = "已" + action + "用户：" + names;
                    }
                } else {
                    message = action + "失败，请检查 Root 授权";
                    Log.e(TAG, "am user command failed: enable=" + enable
                            + " code=" + code + " log=" + log);
                }

                runOnUiThread(new Runnable() {
                    @Override
                    public void run() {
                        if (closing || isFinishing() || isDestroyed()) {
                            return;
                        }
                        Toast.makeText(PickerActivity.this, message,
                                Toast.LENGTH_SHORT).show();
                        if (code == 0) {
                            clearSelectionOnRefresh = true;
                            keepSelectionOnRefresh = preserveSelection;
                            pendingEnable = enable;
                            pendingRefreshAttempts = 0;
                            pendingActionUsers.clear();
                            pendingActionUsers.addAll(users);
                            scheduleRefresh(200L, 700L, 1400L, 2200L);
                        } else {
                            keepSelectionOnRefresh = false;
                            setButtonsEnabled(true);
                        }
                    }
                });
            }
        }).start();
    }
}
