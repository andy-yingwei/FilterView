package com.example.filterview;

import java.util.ArrayList;
import java.util.List;

/**
 * 两个筛选控件共用的数据结构。
 * 独立成文件，避免 MultiFilterView 反向依赖 QuickFilterView 的内部类。
 */
public final class FilterModels {

    /** 未选中 */
    public static final int NO_SELECTION = -1;

    private FilterModels() {
    }

    public static class FilterOption {
        public final String text;
        public final Object value;

        public FilterOption(String text, Object value) {
            this.text = text;
            this.value = value;
        }
    }

    public static class FilterGroup {
        public final String title;
        public final List<FilterOption> options = new ArrayList<>();

        public FilterGroup(String title) {
            this.title = title;
        }

        public FilterGroup addOption(String text, Object value) {
            options.add(new FilterOption(text, value));
            return this;
        }
    }

    /**
     * 与分组等长回传。
     * 未选中的分组：position == NO_SELECTION，option == null。
     */
    public static class GroupResult {
        public final int groupIndex;
        public final String groupTitle;
        public final int position;
        public final FilterOption option;

        public GroupResult(int groupIndex, String groupTitle, int position, FilterOption option) {
            this.groupIndex = groupIndex;
            this.groupTitle = groupTitle;
            this.position = position;
            this.option = option;
        }

        public boolean isSelected() {
            return option != null;
        }
    }
}
