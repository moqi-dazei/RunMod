package com.moqi.runmod.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.ObjectSelectionList;
import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.client.gui.widget.ModListWidget;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

public class RunModSelectionList extends ObjectSelectionList<RunModEntry> {
    private final List<String> allModIds = new ArrayList<>();
    //偏差值
    private static final int TOP_OFFSET = -4;

    public RunModSelectionList(Minecraft mc, int width, int height, int y0, int y1) {
        super(mc, width, height, y0, y1);

    }


    public void setModIds(List<String> modIds, Consumer<String> onSelectAction) {
        this.allModIds.clear();
        this.allModIds.addAll(modIds);
        this.allModIds.sort(String::compareToIgnoreCase); // 按首字母排序
        this.refreshEntries("", onSelectAction); // 初始显示全部
    }
    @Override
    protected int getRowTop(int index) {
        return super.getRowTop(index) + TOP_OFFSET;
    }

    @Override
    protected int getRowBottom(int index) {
        return super.getRowBottom(index) + TOP_OFFSET;
    }


    /**
     * 折腾半天结果被注释掉的方法用不上，getRowLeft和RowWidth是有用的，但是我用不着，我的意思是实现我想要的效果不需要重写那么多方法
     * 决定了文字所在的是渲染类，决定交互区域的是y0和y1参数
     */

    /*@Override
    public int getRowLeft() {
        return this.getX();      // 从列表左边界开始，贴左
    }


    /*@Override
    public int getRowWidth() {
        return this.width - 10;  // 留 10px 给右侧滚动条
    }*/

    public void filter(String searchText, Consumer<String> onSelectAction) {
        this.refreshEntries(searchText, onSelectAction);
    }

    private void refreshEntries(String searchText, Consumer<String> onSelectAction) {
        this.clearEntries();
        String lowerSearch = searchText.toLowerCase();
        //将搜索框中被传入的文本与allModIds中储存的文本进行遍历与比较，若满足判断条件中的其一则会刷新列表只显示被筛选过的modid
        for (String modId : allModIds) {
            String name = getModName(modId);
            if (modId.toLowerCase().contains(lowerSearch) || name.toLowerCase().contains(lowerSearch)) {
                // 将点击动作和模组 ID 绑定
                //将满足条件的modId装进管理列表条目的集合中
                this.addEntry(new RunModEntry(modId, onSelectAction));
            }
        }
    }
    public String getModName(String modId){
        Component translated = Component.translatable("runmod.mod_name." + modId);
        String text = translated.getString();
        return text.equals("runmod.mod_name." + modId) ? modId : text;
    }
   /*@Override
    protected int getRowTop(int index) {
        // 行顶部 = 列表顶部 + 行索引 * 行高 - 滚动偏移
        return this.getY() + index * ROW_HEIGHT - (int) this.getScrollAmount();
    }

    @Override
    protected int getRowBottom(int index) {
        // 行底部，留 4px 间距
        return this.getRowTop(index) + ROW_HEIGHT - 4;
    }*/

    /*@Override
    protected int getMaxPosition() {
        // 列表总高度，滚动条范围用它
        return this.getItemCount() * ROW_HEIGHT + this.headerHeight;
    }*/

}