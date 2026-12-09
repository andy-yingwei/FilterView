package com.example.myfilterview;

import android.os.Bundle;
import android.util.Log;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.example.filterview.AbsFilterView;
import com.example.filterview.FilterConfig;
import com.example.filterview.FilterModels.FilterGroup;
import com.example.filterview.FilterModels.FilterOption;
import com.example.filterview.FilterModels.GroupResult;
import com.example.filterview.MultiFilterView;
import com.example.filterview.QuickFilterView;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 文件名/类名沿用旧的 QuickFilterTestActivity，但页面里同时放两个控件：
 * - quick_filter：单组单选（点击即提交回调）
 * - multi_filter：多组单选（重置清空临时态、确定才提交回调、角标为已选分组数）
 *
 * 验证方式：按注释里的 TAG 看 Logcat，配合回复中的手动用例清单逐条核对。
 * 框架里没有「一个分组内选多项」的模型，Multi 是「多个分组、每组至多一项」。
 */
public class QuickFilterTestActivity extends AppCompatActivity {

    private static final String TAG_QUICK = "QuickFilterTest";
    private static final String TAG_MULTI = "MultiFilterTest";

    private QuickFilterView quickFilter;
    private MultiFilterView multiFilter;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.test);

        quickFilter = findViewById(R.id.quick_filter);
        multiFilter = findViewById(R.id.multi_filter);

        initQuick();
        initMulti();
    }

    // ==================================================================
    // A. QuickFilterView —— 单组单选：内容少，验证「按实际高度」+ 点击即回调
    // ==================================================================

    private void initQuick() {
        FilterConfig config = FilterConfig.builder()
                .triggerText("排序")
                .triggerCornerRadius(18f)
                .triggerTextSize(14f)
                .triggerAutoAdjustHeight(true)
                .triggerPaddingHorizontal(16)
                .triggerPaddingVertical(8)
                .optionColumnCount(3)          // 固定 3 列：走 buildFixedColumns 分支
                .optionFixedColumnGap(12)
                .optionSpacing(8)              // 固定列数模式下不生效，留着验证不会被误读
                .optionTextSize(13f)
                .optionPaddingHorizontal(12)
                .optionPaddingVertical(8)
                .optionCornerRadius(16f)
                .optionBgNormal(android.R.color.white)
                .optionBgSelected(R.color.purple_200)
                .optionTextColorNormal(android.R.color.darker_gray)
                .optionTextColorSelected(R.color.white)
                .groupTitleTextSize(15f)
                .groupTitleTextColor(R.color.purple_500)
                .groupTitlePaddingBottom(8)
                .closeIconColor(R.color.purple_500)
                .closeIconSize(24)
                .sheetBgColor(R.color.white)
                .sheetTopCornerRadius(20f)
                .build();

        quickFilter.applyConfig(config);

        Map<String, Object> sortMap = new LinkedHashMap<>();
        sortMap.put("综合排序", "comprehensive");
        sortMap.put("最新发布", "latest");
        sortMap.put("最多播放", "most_played");
        sortMap.put("最多收藏", "most_fav");
        sortMap.put("最多评论", "most_comment");
        sortMap.put("评分最高", "highest_rating");
        sortMap.put("最多点赞", "most_like");
        sortMap.put("最近更新", "recently_updated");
        quickFilter.setFilterGroup("排序方式", sortMap);

        // 默认选中下标 1（"最新发布"），触发按钮应立刻显示该文本而不是"排序"
        quickFilter.setSelectedPosition(1);
        logTrigger(TAG_QUICK, quickFilter, "初始");

        quickFilter.setOnOptionSelectedListener(new QuickFilterView.OnOptionSelectedListener() {
            @Override
            public void onOptionSelected(FilterGroup group, FilterOption option, int position) {
                Log.d(TAG_QUICK, "===== onOptionSelected =====");
                Log.d(TAG_QUICK, "group=" + group.title + ", options=" + group.options.size());
                Log.d(TAG_QUICK, "option=" + option.text + ", value=" + option.value
                        + ", position=" + position);
                logTrigger(TAG_QUICK, quickFilter, "回调后");

                Toast.makeText(QuickFilterTestActivity.this,
                        "选中: " + option.text + " (value=" + option.value + ")",
                        Toast.LENGTH_SHORT).show();
            }
        });
    }

    // ==================================================================
    // B. MultiFilterView —— 多组单选：选项多，验证「超一屏滚动」+ 临时态/提交
    // ==================================================================

    private void initMulti() {
        FilterConfig config = FilterConfig.builder()
                .triggerText("筛选")
                .triggerCornerRadius(18f)
                .triggerTextSize(14f)
                .triggerShowSelectedGroupCount(true)
                .triggerSelectedGroupCountFormat(" (%d)")
                .optionColumnCount(0)          // 自动换行：走 FlowLayout 分支
                .optionSpacing(8)
                .optionFixedColumnGap(12)      // 自动模式下不生效
                .optionTextSize(13f)
                .optionPaddingHorizontal(12)
                .optionPaddingVertical(8)
                .optionCornerRadius(16f)
                .optionBgNormal(android.R.color.white)
                .optionBgSelected(R.color.purple_200)
                .optionTextColorNormal(android.R.color.darker_gray)
                .optionTextColorSelected(R.color.white)
                .groupTitleTextSize(15f)
                .groupTitleTextColor(R.color.purple_500)
                .groupTitlePaddingBottom(8)
                .groupSpacing(24)
                .closeIconColor(R.color.purple_500)
                .closeIconSize(24)
                .sheetBgColor(android.R.color.white)
                .sheetTopCornerRadius(20f)
                .resetButtonVisible(true)
                .resetButtonText("重置")
                .resetBgColor(android.R.color.transparent)
                .resetCornerRadius(22f)
                .resetButtonHeight(44f)
                .confirmButtonText("确定")
                .confirmBgColor(R.color.purple_500)
                .confirmCornerRadius(22f)
                .confirmButtonHeight(44f)
                .buttonTextSize(14f)
                .buttonBarGap(8)
                .buttonBarPadding(12)
                .build();

        multiFilter.applyConfig(config);

        // 4 组 × 8 项，内容明显超过一屏，用来验证弹窗限高 + 内部滚动 + 下滑关闭。
        // 若大屏设备仍装得下，继续往每组加选项即可。
        List<FilterGroup> groups = new ArrayList<>();
        groups.add(group("分类", "全部", "动画", "影视", "音乐", "游戏", "纪录片", "综艺", "其他"));
        groups.add(group("年份", "全部", "2026", "2025", "2024", "2023", "2022", "2021", "更早"));
        groups.add(group("时长", "全部", "0-10分", "10-30分", "30-60分", "60-90分",
                "90-120分", "120分以上", "不限"));
        groups.add(group("清晰度", "全部", "480P", "720P", "1080P", "2K", "4K", "8K", "原画"));
        multiFilter.setFilterGroups(groups);

        // 默认只让第 0 组选"全部"，角标应为 "筛选 (1)"
        multiFilter.setDefaultSelections(0, -1, -1, -1);
        logTrigger(TAG_MULTI, multiFilter, "初始");

        multiFilter.setOnOptionsSelectedListener(new MultiFilterView.OnOptionsSelectedListener() {
            @Override
            public void onOptionsSelected(List<GroupResult> results) {
                Log.d(TAG_MULTI, "===== onOptionsSelected =====");
                Log.d(TAG_MULTI, "size=" + results.size() + " (应等于分组数 4)");
                Log.d(TAG_MULTI, fmtResults(results));
                logTrigger(TAG_MULTI, multiFilter, "提交后");

                Toast.makeText(QuickFilterTestActivity.this,
                        "已提交 " + countSelected(results) + " 处选择",
                        Toast.LENGTH_SHORT).show();
            }
        });
    }

    // ==================================================================
    // 测试辅助
    // ==================================================================

    private static FilterGroup group(String title, String... texts) {
        FilterGroup g = new FilterGroup(title);
        for (int i = 0; i < texts.length; i++) {
            g.addOption(texts[i], title + "_" + i);
        }
        return g;
    }

    /** 把回调结果压成一行，方便在 Logcat 里核对「与分组等长 + 未选组占位」 */
    private static String fmtResults(List<GroupResult> results) {
        StringBuilder sb = new StringBuilder();
        for (GroupResult r : results) {
            if (sb.length() > 0) sb.append(" | ");
            sb.append('#').append(r.groupIndex).append(' ').append(r.groupTitle)
                    .append('=')
                    .append(r.isSelected() ? (r.option.text + "@" + r.position) : "未选");
        }
        return sb.toString();
    }

    private static int countSelected(List<GroupResult> results) {
        int n = 0;
        for (GroupResult r : results) {
            if (r.isSelected()) n++;
        }
        return n;
    }

    /**
     * 触发按钮文案是 committed 的唯一镜像，用它验证「关闭是否丢弃修改」。
     * 这里遍历取第一个 TextView，而不是按资源 id 查找：
     * 控件源码可能在独立 library module，app module 的 R 不一定能看到库内定义的 id。
     */
    private static void logTrigger(String tag, AbsFilterView view, String stage) {
        TextView t = firstTextView(view);
        Log.d(tag, stage + " triggerText=" + (t == null ? "null" : t.getText().toString()));
    }

    private static TextView firstTextView(android.view.View v) {
        if (v instanceof TextView) return (TextView) v;
        if (v instanceof android.view.ViewGroup) {
            android.view.ViewGroup g = (android.view.ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) {
                TextView found = firstTextView(g.getChildAt(i));
                if (found != null) return found;
            }
        }
        return null;
    }
}

