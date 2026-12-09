package com.example.filterview;

import android.content.Context;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.util.AttributeSet;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.LinearLayout;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import com.example.filterview.FilterModels.FilterGroup;
import com.example.filterview.FilterModels.FilterOption;
import com.example.filterview.FilterModels.GroupResult;

import static com.example.filterview.FilterModels.NO_SELECTION;

/**
 * 多分组单选：每组至多一项。
 * - 点选项只改弹窗内临时态，不关闭、不回调
 * - 重置：清空本次弹窗的选择（不提交）
 * - 确定：提交并触发回调
 * - 关闭按钮 / 返回键 / 点外部 / 下滑手势：丢弃本次修改
 * - 触发按钮角标 = 已选中的分组数
 */
public class MultiFilterView extends AbsFilterView {

    public interface OnOptionsSelectedListener {
        void onOptionsSelected(List<GroupResult> results);
    }

    private OnOptionsSelectedListener mListener;

    public MultiFilterView(@NonNull Context context) {
        super(context);
    }

    public MultiFilterView(@NonNull Context context, @Nullable AttributeSet attrs) {
        super(context, attrs);
    }

    public MultiFilterView(@NonNull Context context, @Nullable AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
    }

    public void setOnOptionsSelectedListener(OnOptionsSelectedListener listener) {
        mListener = listener;
    }

    /**
     * 一键：所有分组都默认选中第一个选项，不用关心分组数量、不用手写 (0, 0, 0, ...)。

     * 设置的是已提交态：角标立刻显示已选分组数，打开弹窗时各组第一项高亮，
     * 点 X / 返回键 / 下滑关闭后回到这个状态（不是回到"全部未选"）。
     * 空分组会被基类自动记为未选中，不会越界。

     * 必须在 setFilterGroups() / setFilterGroup() 之后调用，
     * 否则分组数为 0，设置会被随后的数据重置覆盖。
     */
    public void setDefaultSelections() {
        // new int[n] 元素全为 0；基类逐组校验 0 < options.size()，空组自动降级为 NO_SELECTION
        setSelectedPositions(new int[mGroups.size()]);
    }

    /** 逐组指定下标；-1 或越界值表示该组未选中。例：setDefaultSelections(0, -1, 2) */
    public void setDefaultSelections(int... positions) {
        setSelectedPositions(positions);
    }

    @Override
    protected CharSequence getTriggerText() {
        int selectedGroups = 0;
        for (int p : mCommitted) {
            if (p != NO_SELECTION) selectedGroups++;
        }
        if (selectedGroups > 0 && mConfig.triggerShowSelectedGroupCount) {
            return mConfig.triggerText + String.format(
                    Locale.getDefault(), mConfig.triggerSelectedGroupCountFormat, selectedGroups);
        }
        return mConfig.triggerText;
    }

    @Override
    protected void addBottomContent(LinearLayout container) {
        int dividerColor = color(mConfig.buttonBarDividerColor);
        if (dividerColor != Color.TRANSPARENT) {
            View divider = new View(getContext());
            divider.setBackgroundColor(dividerColor);
            LinearLayout.LayoutParams dp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, dp2px(1));
            dp.bottomMargin = dp2px(mConfig.buttonBarPaddingDp);
            container.addView(divider, dp);
        }

        LinearLayout bar = new LinearLayout(getContext());
        bar.setOrientation(LinearLayout.HORIZONTAL);
        bar.setGravity(Gravity.CENTER_VERTICAL);
        int pad = dp2px(mConfig.buttonBarPaddingDp);
        bar.setPadding(pad, pad, pad, pad);

        if (mConfig.resetButtonVisible) {
            Button reset = createButton(
                    mConfig.resetButtonText,
                    mConfig.resetTextColor,
                    mConfig.resetBgColor,
                    mConfig.resetCornerRadiusDp);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    0, dp2px(mConfig.resetButtonHeightDp), 1f);
            lp.rightMargin = dp2px(mConfig.buttonBarGapDp);
            reset.setLayoutParams(lp);
            reset.setOnClickListener(v -> resetPending());
            bar.addView(reset);
        }

        Button confirm = createButton(
                mConfig.confirmButtonText,
                mConfig.confirmTextColor,
                mConfig.confirmBgColor,
                mConfig.confirmCornerRadiusDp);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                0, dp2px(mConfig.confirmButtonHeightDp),
                mConfig.resetButtonVisible ? 1f : 2f);
        confirm.setLayoutParams(lp);
        confirm.setOnClickListener(v -> {
            commitPending();
            updateTriggerText();
            if (mListener != null) {
                mListener.onOptionsSelected(buildResults());
            }
            dismissSheet();
        });
        bar.addView(confirm);

        container.addView(bar, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
    }

    /** 全量回传，与分组等长，调用方可以按 groupIndex 直接对号入座 */
    private List<GroupResult> buildResults() {
        List<GroupResult> results = new ArrayList<>(mGroups.size());
        for (int gi = 0; gi < mGroups.size(); gi++) {
            FilterGroup g = mGroups.get(gi);
            int pos = mCommitted[gi];
            FilterOption option = (pos >= 0 && pos < g.options.size()) ? g.options.get(pos) : null;
            results.add(new GroupResult(
                    gi, g.title, option == null ? NO_SELECTION : pos, option));
        }
        return results;
    }

    /**
     * defStyleAttr 传 0 是为了绕开主题给 Button 附加的默认 background / 阴影，
     * 让代码设置的 GradientDrawable 成为唯一背景来源。
     */
    private Button createButton(String text, int textColorRes, int bgColorRes,
                                float cornerRadiusDp) {
        Button b = new Button(getContext(), null, 0);
        b.setText(text);
        b.setTextColor(color(textColorRes));
        b.setTextSize(TypedValue.COMPLEX_UNIT_SP, mConfig.buttonTextSizeSp);
        b.setGravity(Gravity.CENTER);
        b.setIncludeFontPadding(false);
        b.setMinWidth(0);
        b.setMinHeight(0);
        b.setPadding(0, 0, 0, 0);

        GradientDrawable bg = new GradientDrawable();
        bg.setColor(color(bgColorRes));
        bg.setCornerRadius(dp2px(cornerRadiusDp));
        b.setBackground(bg);
        return b;
    }
}

