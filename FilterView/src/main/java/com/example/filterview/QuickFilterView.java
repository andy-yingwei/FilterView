package com.example.filterview;

import android.content.Context;
import android.util.AttributeSet;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.example.filterview.FilterModels.FilterOption;
import com.example.filterview.FilterModels.FilterGroup;

/**
 * 单分组单选：因为是单选，点击选项即提交、回调并关闭弹窗。
 * 无重置按钮、无确定按钮、无角标数字。
 * 默认未选中；选过之后触发按钮显示该项文本。
 */
public class QuickFilterView extends AbsFilterView {

    public interface OnOptionSelectedListener {
        void onOptionSelected(FilterGroup group, FilterOption option, int position);
    }

    private OnOptionSelectedListener mListener;

    public QuickFilterView(@NonNull Context context) {
        super(context);
    }

    public QuickFilterView(@NonNull Context context, @Nullable AttributeSet attrs) {
        super(context, attrs);
    }

    public QuickFilterView(@NonNull Context context, @Nullable AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
    }

    public void setOnOptionSelectedListener(OnOptionSelectedListener listener) {
        mListener = listener;
    }

    /** 单分组的便捷重载 */
    public void setSelectedPosition(int position) {
        setSelectedPosition(0, position);
    }

    @Override
    protected CharSequence getTriggerText() {
        if (mCommitted.length == 0 || mGroups.isEmpty()) {
            return mConfig.triggerText;
        }
        int pos = mCommitted[0];
        if (pos >= 0 && pos < mGroups.get(0).options.size()) {
            return mGroups.get(0).options.get(pos).text;
        }
        return mConfig.triggerText;
    }

    @Override
    protected void onOptionClicked(int groupIndex, int position) {
        if (mGroups.isEmpty()) return;
        FilterGroup group = mGroups.get(0);
        if (position < 0 || position >= group.options.size()) return;

        // 单选：点一下就定，不区分「是否已选中」，点已选中项同样算确认
        mPending[0] = position;
        refreshGroupSelection(0);
        mCommitted[0] = position;
        updateTriggerText();

        FilterOption option = group.options.get(position);
        if (mListener != null) {
            mListener.onOptionSelected(group, option, position);
        }
        dismissSheet();
    }

    // addBottomContent 不重写：基类空实现，天然没有重置/确定按钮
}
