package com.example.filterview;

import androidx.annotation.ColorRes;

/**
 * QuickFilterView / MultiFilterView 共用的一份配置。
 *
 * 标注「仅 Multi」的字段在 QuickFilterView 中不会被读取。
 * 弹窗高度只有一个策略：内容不超过一屏就按实际高度，超过一屏就固定一屏高、内部滚动，
 * 因此不再提供高度模式 / 百分比 / 展开模式之类的开关。
 *
 * 规则：下面每一个 public 字段都必须有一个同名 Builder setter，
 * 避免出现「定义了但改不了」的配置。
 */
public class FilterConfig {

    // ======================== 触发按钮 ========================

    /** 触发按钮默认文案 */
    public String triggerText = "筛选";
    public @ColorRes int triggerTextColor = R.color.qf_text_primary;
    public float triggerTextSizeSp = 14f;
    public @ColorRes int triggerBgColor = R.color.qf_btn_confirm_bg;
    public float triggerCornerRadiusDp = 18f;
    public boolean triggerAutoAdjustHeight = true;
    /** triggerAutoAdjustHeight=false 时生效 */
    public float triggerFixedHeightDp = 36f;
    public int triggerPaddingHorizontalDp = 16;
    public int triggerPaddingVerticalDp = 8;

    /** 仅 Multi：是否在触发按钮上显示「已选中的分组数」 */
    public boolean triggerShowSelectedGroupCount = true;
    /** 仅 Multi：%d 替换为已选中的分组数 */
    public String triggerSelectedGroupCountFormat = " (%d)";

    // ======================== 选项 ========================

    /** 0=FlowLayout 自动换行，>0=固定列数 */
    public int optionColumnCount = 0;
    public float optionTextSizeSp = 13f;
    public int optionPaddingHorizontalDp = 12;
    public int optionPaddingVerticalDp = 8;
    public float optionCornerRadiusDp = 16f;
    public @ColorRes int optionBgSelected = R.color.qf_option_bg_selected;
    public @ColorRes int optionBgNormal = R.color.qf_option_bg_normal;
    public @ColorRes int optionTextColorSelected = R.color.qf_text_white;
    public @ColorRes int optionTextColorNormal = R.color.qf_text_primary;
    /** 自动换行模式的选项间距 */
    public int optionSpacingDp = 8;
    /** 固定列数模式的行列间距 */
    public int optionFixedColumnGapDp = 8;

    // ======================== 分组标题 ========================

    public float groupTitleTextSizeSp = 15f;
    public @ColorRes int groupTitleTextColor = R.color.qf_text_primary;
    public int groupTitlePaddingBottomDp = 8;
    /** 仅 Multi：组与组之间的间距 */
    public int groupSpacingDp = 24;

    // ======================== 关闭按钮 ========================

    public @ColorRes int closeIconColor = R.color.qf_close_icon;
    public int closeIconSizeDp = 24;

    // ======================== 弹窗 ========================

    public @ColorRes int sheetBgColor = R.color.qf_sheet_bg;
    public float sheetTopCornerRadiusDp = 20f;

    // ======================== 仅 Multi：底部按钮栏 ========================

    public boolean resetButtonVisible = true;
    public String resetButtonText = "重置";
    public @ColorRes int resetTextColor = R.color.qf_text_primary;
    /** 透明=仅文字按钮 */
    public @ColorRes int resetBgColor = android.R.color.transparent;
    public float resetCornerRadiusDp = 22f;
    public float resetButtonHeightDp = 44f;

    public String confirmButtonText = "确定";
    public @ColorRes int confirmTextColor = R.color.qf_text_white;
    public @ColorRes int confirmBgColor = R.color.qf_btn_confirm_bg;
    public float confirmCornerRadiusDp = 22f;
    public float confirmButtonHeightDp = 44f;

    public float buttonTextSizeSp = 14f;
    public int buttonBarGapDp = 8;
    public int buttonBarPaddingDp = 12;
    public @ColorRes int buttonBarDividerColor = android.R.color.transparent;

    public static Builder builder() {
        return new Builder();
    }

    public static class Builder {
        private final FilterConfig c = new FilterConfig();

        // 触发按钮
        public Builder triggerText(String v) { c.triggerText = v; return this; }
        public Builder triggerTextColor(@ColorRes int v) { c.triggerTextColor = v; return this; }
        public Builder triggerTextSize(float sp) { c.triggerTextSizeSp = sp; return this; }
        public Builder triggerBgColor(@ColorRes int v) { c.triggerBgColor = v; return this; }
        public Builder triggerCornerRadius(float dp) { c.triggerCornerRadiusDp = dp; return this; }
        public Builder triggerAutoAdjustHeight(boolean v) { c.triggerAutoAdjustHeight = v; return this; }
        public Builder triggerFixedHeight(float dp) {
            c.triggerFixedHeightDp = dp;
            c.triggerAutoAdjustHeight = false;
            return this;
        }
        public Builder triggerPaddingHorizontal(int dp) { c.triggerPaddingHorizontalDp = dp; return this; }
        public Builder triggerPaddingVertical(int dp) { c.triggerPaddingVerticalDp = dp; return this; }
        public Builder triggerShowSelectedGroupCount(boolean v) { c.triggerShowSelectedGroupCount = v; return this; }
        public Builder triggerSelectedGroupCountFormat(String v) { c.triggerSelectedGroupCountFormat = v; return this; }

        // 选项
        public Builder optionColumnCount(int v) { c.optionColumnCount = v; return this; }
        public Builder optionTextSize(float sp) { c.optionTextSizeSp = sp; return this; }
        public Builder optionPaddingHorizontal(int dp) { c.optionPaddingHorizontalDp = dp; return this; }
        public Builder optionPaddingVertical(int dp) { c.optionPaddingVerticalDp = dp; return this; }
        public Builder optionCornerRadius(float dp) { c.optionCornerRadiusDp = dp; return this; }
        public Builder optionBgSelected(@ColorRes int v) { c.optionBgSelected = v; return this; }
        public Builder optionBgNormal(@ColorRes int v) { c.optionBgNormal = v; return this; }
        public Builder optionTextColorSelected(@ColorRes int v) { c.optionTextColorSelected = v; return this; }
        public Builder optionTextColorNormal(@ColorRes int v) { c.optionTextColorNormal = v; return this; }
        public Builder optionSpacing(int dp) { c.optionSpacingDp = dp; return this; }
        public Builder optionFixedColumnGap(int dp) { c.optionFixedColumnGapDp = dp; return this; }

        // 分组标题
        public Builder groupTitleTextSize(float sp) { c.groupTitleTextSizeSp = sp; return this; }
        public Builder groupTitleTextColor(@ColorRes int v) { c.groupTitleTextColor = v; return this; }
        public Builder groupTitlePaddingBottom(int dp) { c.groupTitlePaddingBottomDp = dp; return this; }
        public Builder groupSpacing(int dp) { c.groupSpacingDp = dp; return this; }

        // 关闭按钮
        public Builder closeIconColor(@ColorRes int v) { c.closeIconColor = v; return this; }
        public Builder closeIconSize(int dp) { c.closeIconSizeDp = dp; return this; }

        // 弹窗
        public Builder sheetBgColor(@ColorRes int v) { c.sheetBgColor = v; return this; }
        public Builder sheetTopCornerRadius(float dp) { c.sheetTopCornerRadiusDp = dp; return this; }

        // 仅 Multi：底部按钮栏
        public Builder resetButtonVisible(boolean v) { c.resetButtonVisible = v; return this; }
        public Builder resetButtonText(String v) { c.resetButtonText = v; return this; }
        public Builder resetTextColor(@ColorRes int v) { c.resetTextColor = v; return this; }
        public Builder resetBgColor(@ColorRes int v) { c.resetBgColor = v; return this; }
        public Builder resetCornerRadius(float dp) { c.resetCornerRadiusDp = dp; return this; }
        public Builder resetButtonHeight(float dp) { c.resetButtonHeightDp = dp; return this; }
        public Builder confirmButtonText(String v) { c.confirmButtonText = v; return this; }
        public Builder confirmTextColor(@ColorRes int v) { c.confirmTextColor = v; return this; }
        public Builder confirmBgColor(@ColorRes int v) { c.confirmBgColor = v; return this; }
        public Builder confirmCornerRadius(float dp) { c.confirmCornerRadiusDp = dp; return this; }
        public Builder confirmButtonHeight(float dp) { c.confirmButtonHeightDp = dp; return this; }
        public Builder buttonTextSize(float sp) { c.buttonTextSizeSp = sp; return this; }
        public Builder buttonBarGap(int dp) { c.buttonBarGapDp = dp; return this; }
        public Builder buttonBarPadding(int dp) { c.buttonBarPaddingDp = dp; return this; }
        public Builder buttonBarDividerColor(@ColorRes int v) { c.buttonBarDividerColor = v; return this; }

        public FilterConfig build() {
            return c;
        }
    }
}
