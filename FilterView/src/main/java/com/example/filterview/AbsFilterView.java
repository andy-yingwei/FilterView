package com.example.filterview;

import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.StateListDrawable;
import android.text.TextUtils;
import android.util.AttributeSet;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewGroup.MarginLayoutParams;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.Space;
import android.widget.TextView;

import androidx.annotation.ColorRes;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;

import com.google.android.material.bottomsheet.BottomSheetBehavior;
import com.google.android.material.bottomsheet.BottomSheetDialog;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;

import com.example.filterview.FilterModels.FilterGroup;
import com.example.filterview.FilterModels.FilterOption;

import static com.example.filterview.FilterModels.NO_SELECTION;

/**
 * 两个筛选控件的公共实现。子类的差异只有两处：
 * 1) getTriggerText() —— 触发按钮文案（Quick 显示选中项文本，Multi 显示已选分组数）
 * 2) onOptionClicked() / addBottomContent() —— 点击语义与是否带底部按钮栏
 *
 * 选中态分两层：
 * - committed：已提交，驱动触发按钮文案，也是每次打开弹窗时 pending 的起点
 * - pending  ：弹窗内的临时选择，关闭时丢弃，只有「确定」才写回 committed
 */
public abstract class AbsFilterView extends FrameLayout {

    protected FilterConfig mConfig;
    /** 防御性拷贝后的分组数据，外部再改原对象不会影响控件 */
    protected final List<FilterGroup> mGroups = new ArrayList<>();
    protected int[] mCommitted = new int[0];
    protected int[] mPending = new int[0];

    private TextView mTrigger;
    private BottomSheetDialog mDialog;
    /** ColorStateList 不可变，可共享 */
    private ColorStateList mOptionTextColors;
    /** 按分组收集选项 View，用于局部刷新 */
    private final List<List<TextView>> mOptionViews = new ArrayList<>();

    private View mSheetRoot;
    private View mTitleBar;
    private View mScrollOptions;
    private LinearLayout mContainer;

    // ======================== 构造 ========================

    public AbsFilterView(@NonNull Context context) {
        super(context);
        init(context);
    }

    public AbsFilterView(@NonNull Context context, @Nullable AttributeSet attrs) {
        super(context, attrs);
        init(context);
    }

    public AbsFilterView(@NonNull Context context, @Nullable AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
        init(context);
    }

    private void init(Context context) {
        mConfig = FilterConfig.builder().build();
        LayoutInflater.from(context).inflate(R.layout.layout_view_filter, this, true);
        mTrigger = findViewById(R.id.tv_trigger);
        mTrigger.setOnClickListener(v -> showFilterSheet());
        // 构造期不调用抽象方法 getTriggerText()，先给默认文案
        mTrigger.setText(mConfig.triggerText);
        applyTriggerStyle();
    }

    // ======================== 对外 API ========================

    public final void applyConfig(@NonNull FilterConfig config) {
        mConfig = config;
        mOptionTextColors = null;
        destroySheet();
        applyTriggerStyle();
        updateTriggerText();
    }

    public final void setFilterGroup(@NonNull FilterGroup group) {
        List<FilterGroup> one = new ArrayList<>(1);
        one.add(group);
        setFilterGroups(one);
    }

    public final void setFilterGroup(String title, Map<String, ?> map) {
        setFilterGroup(buildGroup(title, map));
    }

    public final void setFilterGroup(String title, String[] texts, Object[] values) {
        FilterGroup g = new FilterGroup(title);
        if (texts != null && values != null) {
            int n = Math.min(texts.length, values.length);
            for (int i = 0; i < n; i++) {
                g.addOption(texts[i], values[i]);
            }
        }
        setFilterGroup(g);
    }

    public final void setFilterGroups(@NonNull List<FilterGroup> groups) {
        mGroups.clear();
        mGroups.addAll(copyGroups(groups));
        resetSelections();
    }

    /** 设置指定分组的已提交选中项；越界按「未选中」处理 */
    public final void setSelectedPosition(int groupIndex, int position) {
        if (groupIndex < 0 || groupIndex >= mCommitted.length) return;
        FilterGroup g = mGroups.get(groupIndex);
        mCommitted[groupIndex] = (position >= 0 && position < g.options.size()) ? position : NO_SELECTION;
        mPending = mCommitted.clone();
        destroySheet();
        updateTriggerText();
    }

    /** 批量设置已提交选中项（MultiFilterView.setDefaultSelections 使用） */
    protected final void setSelectedPositions(int... positions) {
        for (int i = 0; i < positions.length && i < mCommitted.length; i++) {
            FilterGroup g = mGroups.get(i);
            mCommitted[i] = (positions[i] >= 0 && positions[i] < g.options.size()) ? positions[i] : NO_SELECTION;
        }
        mPending = mCommitted.clone();
        destroySheet();
        updateTriggerText();
    }

    // ======================== 触发按钮 ========================

    private void applyTriggerStyle() {
        if (mTrigger == null) return;
        mTrigger.setTextColor(color(mConfig.triggerTextColor));
        mTrigger.setTextSize(TypedValue.COMPLEX_UNIT_SP, mConfig.triggerTextSizeSp);

        GradientDrawable bg = new GradientDrawable();
        bg.setColor(color(mConfig.triggerBgColor));
        bg.setCornerRadius(dp2px(mConfig.triggerCornerRadiusDp));
        mTrigger.setBackground(bg);

        int ph = dp2px(mConfig.triggerPaddingHorizontalDp);
        int pv = dp2px(mConfig.triggerPaddingVerticalDp);
        mTrigger.setPadding(ph, pv, ph, pv);

        ViewGroup.LayoutParams lp = mTrigger.getLayoutParams();
        lp.height = mConfig.triggerAutoAdjustHeight
                ? ViewGroup.LayoutParams.WRAP_CONTENT
                : dp2px(mConfig.triggerFixedHeightDp);
        mTrigger.setLayoutParams(lp);
    }

    protected final void updateTriggerText() {
        if (mTrigger != null) {
            mTrigger.setText(getTriggerText());
        }
    }

    /** 触发按钮文案，由子类决定 */
    protected abstract CharSequence getTriggerText();

    // ======================== 弹窗生命周期 ========================

    public final void showFilterSheet() {
        if (!hasAnyOption()) return;
        if (mDialog == null) createSheet();
        if (mDialog.isShowing()) return;

        // 每次打开都从已提交态重新拷贝，天然实现「关闭即丢弃本次修改」
        mPending = mCommitted.clone();
        buildSheetContent();
        mDialog.setOnShowListener(d -> {
            if (mSheetRoot != null) {
                mSheetRoot.post(this::applySheetHeight);
            }
        });
        mDialog.show();
    }

    private boolean hasAnyOption() {
        for (FilterGroup g : mGroups) {
            if (!g.options.isEmpty()) return true;
        }
        return false;
    }

    private void createSheet() {
        mDialog = new BottomSheetDialog(getContext(), R.style.ThemeOverlay_Filter);
        mDialog.setContentView(R.layout.layout_filter_sheet);

        mSheetRoot = mDialog.findViewById(R.id.sheet_root);
        mTitleBar = mDialog.findViewById(R.id.title_bar);
        mScrollOptions = mDialog.findViewById(R.id.scroll_options);
        mContainer = mDialog.findViewById(R.id.container_filters);

        ImageView close = mDialog.findViewById(R.id.iv_close);
        if (close != null) {
            close.setColorFilter(color(mConfig.closeIconColor));
            ViewGroup.LayoutParams lp = close.getLayoutParams();
            int size = dp2px(mConfig.closeIconSizeDp);
            lp.width = size;
            lp.height = size;
            close.setLayoutParams(lp);
            close.setOnClickListener(v -> dismissSheet());
        }

        GradientDrawable bg = new GradientDrawable();
        bg.setColor(color(mConfig.sheetBgColor));
        float r = dp2px(mConfig.sheetTopCornerRadiusDp);
        bg.setCornerRadii(new float[]{r, r, r, r, 0, 0, 0, 0});
        if (mSheetRoot != null) {
            mSheetRoot.setBackground(bg);
        }

        // 关闭按钮 / 返回键 / 点外部 / 下滑手势，全部可关闭
        mDialog.setCancelable(true);
        mDialog.setCanceledOnTouchOutside(true);
        BottomSheetBehavior<?> behavior = mDialog.getBehavior();
        behavior.setHideable(true);
        behavior.setDraggable(true);

        mDialog.setOnDismissListener(d -> {
            mPending = mCommitted.clone();
            mOptionViews.clear();
        });
    }

    private void destroySheet() {
        if (mDialog != null) {
            mDialog.setOnShowListener(null);
            mDialog.setOnDismissListener(null);
            if (mDialog.isShowing()) {
                mDialog.dismiss();
            }
            mDialog = null;
        }
        mOptionViews.clear();
        mSheetRoot = null;
        mTitleBar = null;
        mScrollOptions = null;
        mContainer = null;
    }

    protected final void dismissSheet() {
        if (mDialog != null) {
            mDialog.dismiss();
        }
    }

    @Override
    protected void onDetachedFromWindow() {
        destroySheet();
        super.onDetachedFromWindow();
    }

    // ======================== 弹窗高度与手势 ========================

    /**
     * 内容高度 = 标题栏实测高度 + 选项容器自然高度。
     * 不超过一屏 → 弹窗就是内容高度；超过一屏 → 弹窗固定一屏高，
     * 由 NestedScrollView 内部滚动。
     *
     * 手势关闭不自己写 OnTouchListener：BottomSheetBehavior 会把
     * NestedScrollView 识别为 scrolling child，滚到顶部继续下滑时接管拖拽，
     * hideable=true 时进入 STATE_HIDDEN，由 BottomSheetDialog 自动 dismiss。
     */
    private void applySheetHeight() {
        if (mDialog == null || !mDialog.isShowing()) return;
        if (mSheetRoot == null || mTitleBar == null || mScrollOptions == null || mContainer == null) return;

        int screenHeight = getResources().getDisplayMetrics().heightPixels;
        int maxHeight = Math.max(1, screenHeight - getStatusBarHeight());

        int width = mSheetRoot.getWidth() > 0
                ? mSheetRoot.getWidth()
                : getResources().getDisplayMetrics().widthPixels;
        mContainer.measure(
                MeasureSpec.makeMeasureSpec(width, MeasureSpec.EXACTLY),
                MeasureSpec.makeMeasureSpec(0, MeasureSpec.UNSPECIFIED));

        int titleHeight = mTitleBar.getMeasuredHeight();
        int contentHeight = mContainer.getMeasuredHeight();
        int target = Math.min(titleHeight + contentHeight, maxHeight);

        // sheet_root 是 wrap_content，限制滚动区高度即可决定整个弹窗高度
        ViewGroup.LayoutParams lp = mScrollOptions.getLayoutParams();
        lp.height = Math.max(0, target - titleHeight);
        mScrollOptions.setLayoutParams(lp);

        BottomSheetBehavior<?> behavior = mDialog.getBehavior();
        behavior.setPeekHeight(target);
        behavior.setFitToContents(true);
        behavior.setHideable(true);
        behavior.setDraggable(true);
        behavior.setState(BottomSheetBehavior.STATE_EXPANDED);
    }

    private int getStatusBarHeight() {
        int id = getResources().getIdentifier("status_bar_height", "dimen", "android");
        return id > 0 ? getResources().getDimensionPixelSize(id) : 0;
    }

    // ======================== 内容构建 ========================

    private void buildSheetContent() {
        if (mContainer == null) return;
        mContainer.removeAllViews();
        mOptionViews.clear();

        for (int gi = 0; gi < mGroups.size(); gi++) {
            FilterGroup group = mGroups.get(gi);
            if (gi > 0) {
                Space space = new Space(getContext());
                space.setLayoutParams(new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT, dp2px(mConfig.groupSpacingDp)));
                mContainer.addView(space);
            }

            addGroupTitle(group);

            List<TextView> row = new ArrayList<>();
            mOptionViews.add(row);
            if (mConfig.optionColumnCount <= 0) {
                buildAutoColumns(gi, group, row);
            } else {
                buildFixedColumns(gi, group, row);
            }
        }
        addBottomContent(mContainer);
    }

    /** 子类钩子：Multi 追加重置/确定按钮栏，Quick 默认空 */
    protected void addBottomContent(LinearLayout container) {
    }

    private void addGroupTitle(FilterGroup group) {
        TextView tv = new TextView(getContext());
        tv.setText(group.title);
        tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, mConfig.groupTitleTextSizeSp);
        tv.setTextColor(color(mConfig.groupTitleTextColor));
        tv.setPadding(0, 0, 0, dp2px(mConfig.groupTitlePaddingBottomDp));
        mContainer.addView(tv, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
    }

    private void buildAutoColumns(int gi, FilterGroup group, List<TextView> row) {
        FlowLayout flow = new FlowLayout(getContext());
        flow.setLayoutParams(new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        int spacing = dp2px(mConfig.optionSpacingDp);

        for (int i = 0; i < group.options.size(); i++) {
            final int gIndex = gi;
            final int position = i;
            TextView tv = createOptionView(group.options.get(i), mPending[gi] == i);
            MarginLayoutParams lp = new MarginLayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            lp.setMargins(spacing, spacing, 0, 0);
            tv.setLayoutParams(lp);
            tv.setOnClickListener(v -> onOptionClicked(gIndex, position));
            flow.addView(tv);
            row.add(tv);
        }
        mContainer.addView(flow);
    }

    private void buildFixedColumns(int gi, FilterGroup group, List<TextView> row) {
        int columns = mConfig.optionColumnCount;
        int gap = dp2px(mConfig.optionFixedColumnGapDp);
        LinearLayout line = null;

        for (int i = 0; i < group.options.size(); i++) {
            if (i % columns == 0) {
                line = new LinearLayout(getContext());
                line.setOrientation(LinearLayout.HORIZONTAL);
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
                if (i > 0) {
                    lp.topMargin = gap;
                }
                mContainer.addView(line, lp);
            }

            final int gIndex = gi;
            final int position = i;
            TextView tv = createOptionView(group.options.get(i), mPending[gi] == i);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
            if (i % columns < columns - 1) {
                lp.rightMargin = gap;
            }
            tv.setLayoutParams(lp);
            tv.setOnClickListener(v -> onOptionClicked(gIndex, position));
            line.addView(tv);
            row.add(tv);
        }
    }

    private TextView createOptionView(FilterOption option, boolean selected) {
        TextView tv = new TextView(getContext());
        tv.setText(option.text);
        tv.setGravity(Gravity.CENTER);
        tv.setSingleLine(true);
        tv.setEllipsize(TextUtils.TruncateAt.END);
        tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, mConfig.optionTextSizeSp);

        int ph = dp2px(mConfig.optionPaddingHorizontalDp);
        int pv = dp2px(mConfig.optionPaddingVerticalDp);
        tv.setPadding(ph, pv, ph, pv);

        tv.setBackground(createOptionBackground());
        tv.setTextColor(getOptionTextColors());
        tv.setSelected(selected);
        return tv;
    }

    /**
     * 每个选项独立一份 StateListDrawable。
     * Drawable 自身持有 state，多个 View 共享同一实例会互相覆盖选中态，不能复用。
     */
    private StateListDrawable createOptionBackground() {
        float radius = dp2px(mConfig.optionCornerRadiusDp);

        GradientDrawable selected = new GradientDrawable();
        selected.setColor(color(mConfig.optionBgSelected));
        selected.setCornerRadius(radius);

        GradientDrawable normal = new GradientDrawable();
        normal.setColor(color(mConfig.optionBgNormal));
        normal.setCornerRadius(radius);

        StateListDrawable sld = new StateListDrawable();
        sld.addState(new int[]{android.R.attr.state_selected}, selected);
        sld.addState(new int[]{}, normal);
        return sld;
    }

    private ColorStateList getOptionTextColors() {
        if (mOptionTextColors == null) {
            mOptionTextColors = new ColorStateList(
                    new int[][]{
                            new int[]{android.R.attr.state_selected},
                            new int[]{}
                    },
                    new int[]{
                            color(mConfig.optionTextColorSelected),
                            color(mConfig.optionTextColorNormal)
                    });
        }
        return mOptionTextColors;
    }

    // ======================== 选中态 ========================

    /** 默认：单选写 pending + 局部刷新，不提交、不回调、不关闭 */
    protected void onOptionClicked(int groupIndex, int position) {
        if (groupIndex < 0 || groupIndex >= mPending.length) return;
        FilterGroup g = mGroups.get(groupIndex);
        if (position < 0 || position >= g.options.size()) return;
        if (mPending[groupIndex] == position) return;
        mPending[groupIndex] = position;
        refreshGroupSelection(groupIndex);
    }

    protected final void refreshGroupSelection(int gi) {
        if (gi < 0 || gi >= mOptionViews.size() || gi >= mPending.length) return;
        List<TextView> row = mOptionViews.get(gi);
        for (int i = 0; i < row.size(); i++) {
            row.get(i).setSelected(mPending[gi] == i);
        }
    }

    protected final void refreshAllSelections() {
        for (int gi = 0; gi < mOptionViews.size(); gi++) {
            refreshGroupSelection(gi);
        }
    }

    /** 重置：只清空本次弹窗的临时态，角标数字和已提交数据不变 */
    protected final void resetPending() {
        Arrays.fill(mPending, NO_SELECTION);
        refreshAllSelections();
    }

    /** 确认：临时态写回已提交态 */
    protected final void commitPending() {
        mCommitted = mPending.clone();
    }

    // ======================== 工具 ========================

    protected final int color(@ColorRes int res) {
        return ContextCompat.getColor(getContext(), res);
    }

    protected final int dp2px(float dp) {
        return (int) TypedValue.applyDimension(
                TypedValue.COMPLEX_UNIT_DIP, dp, getResources().getDisplayMetrics());
    }

    private void resetSelections() {
        mCommitted = new int[mGroups.size()];
        Arrays.fill(mCommitted, NO_SELECTION);
        mPending = mCommitted.clone();
        destroySheet();
        updateTriggerText();
    }

    private static FilterGroup buildGroup(String title, Map<String, ?> map) {
        FilterGroup g = new FilterGroup(title);
        if (map != null) {
            for (Map.Entry<String, ?> e : map.entrySet()) {
                g.addOption(e.getKey(), e.getValue());
            }
        }
        return g;
    }

    private static List<FilterGroup> copyGroups(List<FilterGroup> src) {
        List<FilterGroup> out = new ArrayList<>(src.size());
        for (FilterGroup g : src) {
            FilterGroup copy = new FilterGroup(g.title);
            copy.options.addAll(g.options);
            out.add(copy);
        }
        return out;
    }
}
