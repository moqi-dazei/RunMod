package com.moqi.runmod.client;

import com.mojang.math.Axis;
import com.moqi.runmod.RunMod;
import com.moqi.runmod.api.IRunRadialEntry;
import com.moqi.runmod.api.RunAPI;
import com.moqi.runmod.api.RunContext;
import com.moqi.runmod.api.RunRecord;
import com.moqi.runmod.network.RunActionPayload;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.PacketDistributor;


import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

import static com.moqi.runmod.client.RunClientEvent.RUN_KEY;


public class RunGui extends Screen {
    public RunGui() {
        super(Component.translatable("runmod.screen.main"));

        Player player = Minecraft.getInstance().player;

        if (player != null){
            ItemStack hoveredItem = player.getMainHandItem().isEmpty()
                    ? player.getOffhandItem()
                    : player.getMainHandItem();
            this.context = new RunContext(player,hoveredItem,this);
            //放在构造方法中，当这个类被调用时，进行以模组id，轮盘槽位为基准的分类与分配操作
            loadAllMod();
            RunRecord record = PLAYER_Record.get(player.getUUID());
            if (record != null){
                int savedModIndex = availableMods.indexOf(record.theModId);
                //在availableMods集合内通过.indexOf方法检索与record对象中储存的theModId属性的值相同的对象，再将位置的信息存入savedModIndex变量
                //至于theModId的属性哪来的，在下面重写的OnClose方法中进行的储存操作

                if (savedModIndex != -1) {
                    //将轮盘的模组索引切换到savedModIndex的值对应的模组
                    switchToMod(savedModIndex);

                }
                //非空判断
                if (record.theFolderPath != null && !record.theFolderPath.isEmpty()){
                    //清空集合内属性防止对象被重复塞入
                    currentFolderPath.clear();
                    //遍历对象的路径属性，将对象属性传进方法内部判断当前页码是否有该对象，若有则执行打开文件夹的行为
                    for (ResourceLocation pathId : record.theFolderPath){
                        enterFolderById(pathId);
                    }

                }
                //防止越界，将储存的第几页的信息存回去
                if (record.thePageIndex >= 0 && record.thePageIndex < totalCategories) {
                    currentCategoryIndex = record.thePageIndex;
                    refreshCurrentPage();
                }


            }
        }
    }
    private static final ResourceLocation Gui_TEXTURE = ResourceLocation.fromNamespaceAndPath("runmod","textures/gui/runroulette.png");
    private static final ResourceLocation Gui_TEXTURE_HLIGHT = ResourceLocation.fromNamespaceAndPath("runmod","textures/gui/runroulette_hlight.png");
    private static final ResourceLocation HIGHLIGHTGui_TEXTURE = ResourceLocation.fromNamespaceAndPath("runmod","textures/gui/runroulette_highlight.png");
    private static final ResourceLocation HIGHLIGHTGui_DARK = ResourceLocation.fromNamespaceAndPath("runmod","textures/gui/runroulette_dark_highlight.png");
    private static final ResourceLocation GUI_MOD_LIST = ResourceLocation.fromNamespaceAndPath("runmod","textures/gui/runroulette_list.png");
    private static final ResourceLocation GUI_MOD_LIST_HLIGHT = ResourceLocation.fromNamespaceAndPath("runmod","textures/gui/runroulette_list_hlight.png");

    //用于后续的轮盘分类索引(主界面显示的左 中 右，三种界面),记录状态，用于记录当前的轮盘应该放入对应集合的第几页的元素,也就是轮盘的当前页码
    private int currentCategoryIndex = 0;
    //用于记录轮盘当前总共有几页,记录状态的变量
    private int totalCategories = 0;
    //状态变量，用于控制轮盘切换不同模组的功能
    private int currentModIndex = 0;
    //列表容器，一个储存了轮盘目前应该显示模组的功能对象的集合,在方法中使用
    private final List<List<IRunRadialEntry>> allCategoriesActions = new ArrayList<>();
    //列表容器，储存轮盘单个页面中所有槽位的对象的集合,同上
    private final List<IRunRadialEntry> currentPageActions  = new ArrayList<>();
    //历史导航栏，记录操作历史，进入子文件夹时会将当前页面数据存入此栈对象，等到玩家执行返回上一级操作时再从栈对象中调取数据，从而实现返回上一级功能
    private final Stack<List<List<IRunRadialEntry>>> navigationStack = new Stack<>();
    //记录了玩家打开文件夹功能前的页面的页码
    private final Stack<Integer> pageNumber = new Stack<>();
    // 通过Key筛选与分类不同模组的注册功能，Key所映射的值是储存了对应MOD_ID的功能集合
    private final Map<String, List<List<IRunRadialEntry>>> groupedModActions = new ConcurrentHashMap<>();
    // 记录所有的已注册功能对应的 modId，方便通过索引切换不同模组的功能
    private final List<String> availableMods = new ArrayList<>();
    //储存玩家所使用轮盘的全局历史记录
    public static final Map<UUID,RunRecord> PLAYER_Record = new ConcurrentHashMap<>();
    //储存玩家所使用轮盘的文件夹功能的路径
    private List<ResourceLocation> currentFolderPath = new ArrayList<>();


    private RunContext context;
     //鼠标当前悬停在 （slotAllocation变量对应值） 个扇区中的哪一个 (0-7)。
     // -1 表示鼠标在不可交互的区域，也就是8个扇形区之外。记录状态
    private int hoveredIndex = -1;
    //检测鼠标是否位于大轮盘外，小轮盘内
    private int mousePosition = 0;
    //控制轮盘被分割的槽位数量
    private int slotAllocation = 6;
    //判断按钮是否可见
    private boolean isModListVisible = false;
    private EditBox searchBox;
    private RunModSelectionList modList;
    private RunButton toggleListButton;





    @Override
    //这是个负责控制贴图位置与显示大小的事件监听方法
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick){
        //为界面底部加一层透明灰底
        super.render(graphics,mouseX,mouseY,partialTick);
        if (!this.isModListVisible){
            int centerX = this.width / 2;
            int centerY = this.height / 2;
            int radius = Math.min(this.width, this.height); //取当前界面中x与y中较小一方的值为基准值，用于动态调整轮盘大小

            //以当前界面的大小为基准求大圆与小圆的直径，也是贴图显示的范围,用*0.x表达缩放比例
            int bigRunRoulette = (int) (radius * 0.5);
            int minRunRoulette = (int) (bigRunRoulette * 0.6);

            //获取半径，用以得出偏差值
            int bigRunRouletteRadius = (bigRunRoulette / 2);
            int minRunRouletteRadius = (minRunRoulette / 2);

            //依据界面大小自适应偏差值
            int offsetX = (int) (bigRunRouletteRadius + minRunRouletteRadius * 0.25);
            int offsetY = (int) (bigRunRouletteRadius * 0.5);


            //左侧小轮盘的各项值。实际只需要x坐标存在偏差
            int leftX = (centerX - offsetX);
            int leftY = (centerY + offsetY);


            //右侧小轮盘,因为界面的x与y坐标自左上角开始，所以右侧的为圆心+偏差值
            int rightX = (centerX + offsetX);
            int rightY = (centerY + offsetY);

            int textY = (int) (bigRunRouletteRadius * 0.15);


            // 算鼠标悬停（只算中间的）
            //参数分别为鼠标的x与y坐标，用于判定鼠标是否在交互区域内部的基准x与y坐标，以及圆的半径
            this.hoveredIndex = calculateHoveredIndex(mouseX, mouseY, centerX, centerY, bigRunRouletteRadius);
            //这下面两个变量的值决定了贴图位于圆的什么位置
            int itemRadius = (int) (bigRunRouletteRadius * 0.7);
            int itemRadius1 = (int) (minRunRouletteRadius * 0.7);
            // 计算左、右页的索引,用于判断左右两页小轮盘中的内容，左侧需要当前页面-1再加集合中储存的元素总个数
            // 以此来防止页面的元素索引发生越界，比如索引到集合中[-1]的位置，但集合与数组储存的第一个元素位置都是0
            // 后续的 % 操作(取模操作)依旧是防止元素索引发生越界，比如总共有12个元素，但在集合与数组的索引中是[0]-[11]
            //该变量仅用于轮盘内容的贴图索引
            int leftIdx = (currentCategoryIndex - 1 + totalCategories) % totalCategories;
            int rightIdx = (currentCategoryIndex + 1) % totalCategories;

            //计算鼠标是否位于轮盘半径内
            int distToLeft = (int) Math.sqrt(Math.pow(mouseX - leftX, 2) + Math.pow(mouseY - leftY, 2));
            int distToRight = (int) Math.sqrt(Math.pow(mouseX - rightX, 2) + Math.pow(mouseY - rightY, 2));
            boolean isMinLeft = distToLeft < minRunRouletteRadius;
            boolean isMinRight = distToRight < minRunRouletteRadius;
            mousePosition = 0;


            graphics.pose().pushPose();
            //开启和关闭贴图渲染的混合模式，让贴图拥有透明管道
            //打开透明混合计算
            com.mojang.blaze3d.systems.RenderSystem.enableBlend();
            //使用源透明度叠加计算
            com.mojang.blaze3d.systems.RenderSystem.defaultBlendFunc();
            //贴图显示的各项属性
            //括号内分别为存有材质路径的变量，贴图起始点（左上角）的x与y坐标,因为起始点位于圆心的左上角，所以这里的leftX与Y需要减去各自的半径值，才能保证贴图处于正确位置
            //贴图在屏幕中显示的高与宽
            // 材质的uv也就是从材质原图的u=x，v=y坐标开始裁剪
            // 然后是贴图在屏幕中显示的宽与高,这里直接输入直径
            //最后是原图的分辨率大小=宽与高两个值，以下是轮盘贴图的渲染与显示设置
            graphics.blit(Gui_TEXTURE, leftX - minRunRouletteRadius, leftY - minRunRouletteRadius, minRunRoulette, minRunRoulette, 0, 0, 512, 512, 512, 512);
            graphics.blit(Gui_TEXTURE, rightX - minRunRouletteRadius, rightY - minRunRouletteRadius, minRunRoulette, minRunRoulette, 0, 0, 512, 512, 512, 512);
            //判断鼠标位置是否位于小轮盘内部
            if (hoveredIndex == -1) {
                if (isMinLeft) {
                    mousePosition = -1;
                    graphics.blit(Gui_TEXTURE_HLIGHT, leftX - minRunRouletteRadius, leftY - minRunRouletteRadius, minRunRoulette, minRunRoulette, 0, 0, 512, 512, 512, 512);
                } else if (isMinRight) {
                    mousePosition = 1;
                    graphics.blit(Gui_TEXTURE_HLIGHT, rightX - minRunRouletteRadius, rightY - minRunRouletteRadius, minRunRoulette, minRunRoulette, 0, 0, 512, 512, 512, 512);
                }
            }
            com.mojang.blaze3d.systems.RenderSystem.disableBlend();
            graphics.pose().popPose();
            //小轮盘,因为不需要小轮盘拥有直接交互功能，这里直接将传入的状态设为-1，以下是绘制轮盘之上的功能贴图
            drawWheelItems(graphics, rightX, rightY, itemRadius1, slotAllocation, 0.6f, -1, allCategoriesActions.get(rightIdx), minRunRouletteRadius);
            drawWheelItems(graphics, leftX, leftY, itemRadius1, slotAllocation, 0.6f, -1, allCategoriesActions.get(leftIdx), minRunRouletteRadius);

            //大轮盘，贴图渲染时，后渲染的图层会位于先渲染的图层的上方，其中.pushPose是保存这个不用多少了，.translate(x,y,z)负责修改被渲染贴图的高度...
            // 没错，mc的图层渲染是有Z轴的
            //保存贴图当前坐标系状态
            graphics.pose().pushPose();
            //将贴图的z轴提高至200
            com.mojang.blaze3d.systems.RenderSystem.enableBlend();
            com.mojang.blaze3d.systems.RenderSystem.defaultBlendFunc();
            graphics.pose().translate(0, 0, 200);
            graphics.blit(Gui_TEXTURE, centerX - bigRunRouletteRadius, centerY - bigRunRouletteRadius, bigRunRoulette, bigRunRoulette, 0, 0, 512, 512, 512, 512);
            drawWheelItems(graphics, centerX, centerY, itemRadius, slotAllocation, 1.0f, this.hoveredIndex, allCategoriesActions.get(currentCategoryIndex), bigRunRouletteRadius);
            com.mojang.blaze3d.systems.RenderSystem.disableBlend();
            //读取并恢复到先前保存的坐标系状态,.pushPose()与.popPose达成了隔离的效果，可以只修改被二者包裹的贴图渲染语句而不影响其他贴图的渲染
            graphics.pose().popPose();
            graphics.pose().pushPose();
            graphics.pose().translate(0, 0, 400);

            if (totalCategories >= 0) {
                String text = currentCategoryIndex + 1 + "/" + totalCategories;
                int textWidth = font.width(text);
                int x = centerX - (textWidth / 2);
                graphics.drawString(Minecraft.getInstance().font, text, x + 1, centerY - 2, 0xFFFFFF);
            }
            if (!navigationStack.isEmpty()) {
                Component textComponent = Component.translatable("runmod.navigationStack.layer",navigationStack.size());
                String text = textComponent.getString();
                int textWidth = font.width(text);
                int x = centerX - (textWidth / 2);
                graphics.drawString(Minecraft.getInstance().font, text, x + 1, centerY - textY, 0xFFFFFF);
            }
            if (!availableMods.isEmpty() && currentModIndex != -1) {
                Component translated = Component.translatable("runmod.mod_name." + availableMods.get(currentModIndex));
                //获取翻译键对应的被翻译后的文本，若无被翻译文本则返回翻译键原文
                String text = translated.getString();
                int textWidth = font.width(text);
                int x = centerX - (textWidth / 2);
                int y = centerY - bigRunRouletteRadius - 9;
                if ( !text.equals("runmod.mod_name." + availableMods.get(currentModIndex))) {
                    graphics.drawString(Minecraft.getInstance().font, text, x + 1, y, 0xFFFFFF);
                }else {
                    int modIdWidth = font.width(availableMods.get(currentModIndex));
                    int modIdX = centerX - (modIdWidth/ 2);
                    int modIdY = centerY - bigRunRouletteRadius - 9;
                    graphics.drawString(Minecraft.getInstance().font, availableMods.get(currentModIndex), modIdX, modIdY, 0xFFFFFF);
                }
            }
            graphics.pose().popPose();

        }
    }
    //计算槽位的方法,除了第一个参数，其余形参依次需要，x值，y值，功能贴图所在位置需要的半径，槽位数量，缩放倍率,鼠标状态，功能的集合，半径
    private void drawWheelItems(GuiGraphics graphics, int centerX, int centerY, int itemradius, int slotCount, float scale, int activeId, List<IRunRadialEntry> pageData, int radius){

        // 循环渲染每个槽位
        for (int i = 0; i < slotCount; i++) {
            // 1. 计算当前槽位的角度
            // 2 *Math.PI 是一圈（360度）。
            // 减去 Math.PI / 2 (90度) 是为了让第一个物品从正上方（12点钟方向）开始,因为Java的屏幕坐标系在左上角所以正顺负逆，正数顺时针旋转，负数逆时针旋转，最右方是0度，正上方是-90度
            double angle = (2 * Math.PI / slotCount) * i - (Math.PI / 2);

            //  用.sin与.cos算出这个物品在屏幕上的绝对坐标，屏幕中心的x与y坐标点+半径*当前槽位对应角度的cos与sin值，得到对应的x与y坐标，强制将最后结果转换为int类型
            int x = centerX + (int) (itemradius * Math.cos(angle));
            int y = centerY + (int) (itemradius * Math.sin(angle));







            graphics.pose().pushPose();
            //修改坐标系原点为被输入参数
            graphics.pose().translate(x, y, 0);
            graphics.pose().scale(scale, scale, 1.0f);

            // 3. 渲染物品
            //通过被传入的pageData数据获取对应被注册功能的贴图
            // 注意：物品通常默认大小是 16x16，所以我们要减去 8，让物品贴图的中心对准 (x, y),如果不减去贴图一半的宽与高，会导致贴图的左上角起始点位于坐标中心的错位
            if (i < pageData.size()) {
                if (!pageData.get(i).getIcon().isEmpty() && pageData.get(i).getIcon() != null) {
                    ItemStack icon = pageData.get(i).getIcon();
                    graphics.renderItem(icon, -8, -8);
                }else if (pageData.get(i).getDisplayName() != null){
                    Component textName = pageData.get(i).getDisplayName();
                    String text = textName.getString();
                    int textWidth = font.width(text);
                    graphics.drawString(Minecraft.getInstance().font, text, - (textWidth/2), -4, 0xFFFFFF);
                }else if (!pageData.get(i).getName().isEmpty()){
                    //没有图标没有翻译键则渲染name的文本

                    Component text = Component.nullToEmpty(pageData.get(i).getName());
                    int textWidth = font.width(text);
                    graphics.drawString(Minecraft.getInstance().font, text, - (textWidth/2), -4, 0xFFFFFF);
                }
            }
            //读档，坐标系原点复位
            graphics.pose().popPose();

            //通过判断鼠标的当前位置来为对应槽位赋予高亮效果
            if (i == activeId) {
                //保存坐标系原点，需要放第一个
                graphics.pose().pushPose();

                //前两个参数传入想要的缩放倍率
                graphics.pose().scale(scale, scale, 1.0f);
                graphics.pose().translate(centerX, centerY, 100);
                //绕Z轴旋转，旋转的度数是angle被转换为角度后的值
                graphics.pose().mulPose(Axis.ZP.rotationDegrees((float) Math.toDegrees(angle)+90));
                com.mojang.blaze3d.systems.RenderSystem.enableBlend();
                com.mojang.blaze3d.systems.RenderSystem.defaultBlendFunc();
                if (activeId < currentPageActions.size()) {
                    IRunRadialEntry selectedAction = currentPageActions.get(activeId);
                    if (context.player != null) {

                    if (selectedAction.isApplicable(context.item) && selectedAction.canUse(context)) {
                        graphics.blit(HIGHLIGHTGui_TEXTURE, -radius, -radius, radius * 2, radius * 2, 0, 0, 512, 512, 512, 512);

                    }else if(!selectedAction.isApplicable(context.item) || !selectedAction.canUse(context)){

                        graphics.pose().translate(0, 0, 400);
                            graphics.blit(HIGHLIGHTGui_DARK, -radius, -radius, radius * 2, radius * 2, 0, 0, 512, 512, 512, 512);

                        }
                    }
                }
                com.mojang.blaze3d.systems.RenderSystem.disableBlend();
                graphics.pose().popPose();



            }

        }

    }
    //重写方法实现
    @Override
    //实现了gui检测键位松开时关闭界面，外部调用打开轮盘，轮盘内部负责关闭
    public boolean keyReleased(int keyCode, int scanCode, int modifiers){

        //判断按键绑定的对象的被绑定按键是否被激活（按下或抬起），因为原对象被延迟实例化，所以此处也需要使用.get（）获取对象属性
        if (keyCode == RUN_KEY.get().getKey().getValue()){
            if (hoveredIndex != -1 && hoveredIndex < currentPageActions.size()){
                IRunRadialEntry selectedAction = currentPageActions.get(hoveredIndex);
                //判断槽位对应功能的.getChildren()的返回值是否为null，或集合内部是否为空，是则执行功能逻辑
                if (selectedAction.getChildren() == null || selectedAction.getChildren().isEmpty()) {
                    Player player = Minecraft.getInstance().player;
                    if (player != null) {
                        if (selectedAction.isApplicable(context.item) && selectedAction.canUse(context)) {
                            this.onClose();
                            //调用接口的方法，执行对象的方法内部的逻辑
                            if (selectedAction.isClientOnly()){
                            selectedAction.execute(context);
                            }else {
                                PacketDistributor.sendToServer(new RunActionPayload(selectedAction.getId(), context.item.copy()));
                            }

                            return true;
                        }
                    }
                }
            }
            if (!isModListVisible) {
                //关闭界面
                this.onClose();
            }
            //返回结果终止事件
            return true;
        }
        return super.keyReleased(keyCode, scanCode, modifiers);
    }
    @Override
    //重写监听鼠标滚轮的方法，switchToMod的内部实现了依据currentModIndex变量值切换储内部储存的不同模组的功能的作用，因此该方法实现了通过滚轮修改
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        if (this.isModListVisible) {
            return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
        }
        int allSize = availableMods.size();
        int centerX = this.width / 2;
        int centerY = this.height / 2;
        int radius = Math.min(this.width,this.height);
        int bigRunRoulette = (int) (radius*0.5);
        int bigRunRouletteRadius = bigRunRoulette/2;
        //参数分别为鼠标的x与y坐标，用于判定鼠标是否在交互区域内部的基准x与y坐标，以及圆的半径
        int hovered = calculateHoveredIndexTwo((int) mouseX,(int) mouseY, centerX, centerY, bigRunRouletteRadius);
        if (hovered == -1) {

            if (allSize == 0) {
                return false;
            }
            if (scrollY > 0) {
                currentModIndex = (currentModIndex - 1 + allSize) % allSize;
                switchToMod(currentModIndex);
                return true;
            } else if (scrollY < 0) {
                currentModIndex = (currentModIndex + 1) % allSize;
                switchToMod(currentModIndex);
                return true;
            }
        }else if (hovered != -1){
            if (allSize == 0) {
                return false;
            }
            if (scrollY > 0) {
                currentCategoryIndex = (totalCategories - 1 + totalCategories) % totalCategories;
                refreshCurrentPage();
                return true;
            }else if (scrollY < 0) {
                currentCategoryIndex = (currentCategoryIndex + 1) % totalCategories;
                refreshCurrentPage();
                return true;
            }
        }
        return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
    }
    @Override
    //鼠标左右中键的事件监听方法
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (this.isModListVisible) {
            if (button == 1) {
                this.isModListVisible = false;
                this.rebuildWidgets();

                return true;
            }
            return super.mouseClicked(mouseX, mouseY, button);
        }

        int centerX = this.width / 2;
        int centerY = this.height / 2;
        int radius = Math.min(this.width,this.height);
        int bigRunRoulette = (int) (radius*0.5);
        int bigRunRouletteRadius = bigRunRoulette/2;
        //参数分别为鼠标的x与y坐标，用于判定鼠标是否在交互区域内部的基准x与y坐标，以及圆的半径
         int hovered = calculateHoveredIndex((int) mouseX,(int) mouseY, centerX, centerY, bigRunRouletteRadius);

        if (super.mouseClicked(mouseX, mouseY, button)) {
            return true;
        }


        //检测鼠标右键是否按下0是左键，1是右键，2是中键
        if (button == 1) {
            //判断navigationStack这个栈是否存在元素
            if (!navigationStack.isEmpty()) {
                //.pop()从栈navigationStack中取出最后一个被放入的元素,此处被存入元素的对象必须与栈内储存的对象类型相同
                List<List<IRunRadialEntry>> previousBook = navigationStack.pop();
                //页数初始化到打开文件夹前的页面
                currentCategoryIndex = pageNumber.pop();
                //判断储存路径的集合是否为空，如果不为空则将将最后一个被存入集合的元素减去
                if (!currentFolderPath.isEmpty()) {
                    currentFolderPath.remove(currentFolderPath.size() - 1);
                }
                //清空单模组功能的集合
                allCategoriesActions.clear();
                //将被取出的元素.addall进去
                allCategoriesActions.addAll(previousBook);
                //获取总页数
                totalCategories = allCategoriesActions.size();
                refreshCurrentPage();
                return true;
            } else {
                //否则关闭界面
                this.onClose();
                return true;
            }
        }
        if (button == 0){
            if (hovered != -1 && hovered < currentPageActions.size()){
                IRunRadialEntry selectedAction = currentPageActions.get(hovered);
                //判断被选择槽位的对象内部是否存在文件夹且不为空
                if (selectedAction.getChildren() != null && !selectedAction.getChildren().isEmpty()){
                    //将当前模组的所有被注册功能存入栈
                    navigationStack.push(new ArrayList<>(allCategoriesActions));
                    pageNumber.push(currentCategoryIndex);

                    List<List<IRunRadialEntry>> folder;
                    List<IRunRadialEntry> repository = new ArrayList<>();
                    for ( IRunRadialEntry entry : selectedAction.getChildren() ){
                        if (entry.getPlayerIsUnlocked(this.context)){
                            repository.add(entry);
                        }
                    }
                    //分割并将文件夹内部的对象存进allCategoriesActions,最后调用refreshCurrentPage()方法刷新页面
                    folder = loadPages(repository);
                    //使用方法重置集合内容，总页码与当前页数，在将需要的集合内容装入allallCategoriesActions
                    resetCollection(folder);
                    currentFolderPath.add(selectedAction.getId());
                    return true;

                }else {
                    //不是文件夹而是普通的功能则执行
                    Player player = Minecraft.getInstance().player;
                    if (player != null) {
                        if (selectedAction.isApplicable(context.item) && selectedAction.canUse(context)){
                            this.onClose();
                        //调用接口的方法，执行对象的方法内部的逻辑
                            if (selectedAction.isClientOnly()){
                                selectedAction.execute(context);
                            }else {
                                RunMod.LOGGER.debug("客户端发送技能请求: {}", selectedAction.getId());
                                PacketDistributor.sendToServer(new RunActionPayload(selectedAction.getId(), context.item.copy()));
                            }
                        //测试用

                            return true;
                        }else {return true;}

                    }
                    this.onClose();
                    return true;
                }
            }
            //判断鼠标是否位于可切换轮盘的位置
            if (mousePosition == -1 && totalCategories != 0) {
                currentCategoryIndex = (currentCategoryIndex -1 + totalCategories) % totalCategories;
                refreshCurrentPage();
                return true;
            }else if(mousePosition == 1 && totalCategories != 0) {
                currentCategoryIndex = (currentCategoryIndex +1 + totalCategories) % totalCategories;
                refreshCurrentPage();
                return true;
            }
            //如果并非上述情况，则关闭页面
            this.onClose();
            return true;
        }
        return super.mouseClicked(mouseX,mouseY,button);
    }
    @Override
    public void onClose() {
        Player player = Minecraft.getInstance().player;
        //判断gui关闭时储存modId的集合是否为空
        if (player != null){
        String currentModId = availableMods.isEmpty() ? "null" : availableMods.get(currentModIndex);

        PLAYER_Record.put(player.getUUID(),new RunRecord (currentModId,currentCategoryIndex,new ArrayList<>(currentFolderPath)));
        }
        super.onClose();
    }
    @Override
    //返回值决定打开界面是否暂停游戏
    public boolean isPauseScreen() {
        return false;
    }
    @Override
    public void init(){
        super.init();
        int centerX = this.width / 2;
        int centerY = this.height / 2;
        int radius = Math.min(this.width,this.height);
        int bigRunRoulette = (int) (radius*0.5);
        int bigRunRouletteRadius = bigRunRoulette/2;
        //创建打开搜索列表的按钮
        //可以新建一个Button的子工具类来实现渲染我自己的贴图
        this.toggleListButton = new RunButton(centerX - 25,centerY+bigRunRouletteRadius +8,64,64,Component.translatable("runmod.button.select_mod"),runbtr -> {
            this.isModListVisible = !this.isModListVisible;
            this.rebuildWidgets(); // 重建界面，列表会随之显示/隐藏
        },GUI_MOD_LIST,GUI_MOD_LIST_HLIGHT);
        this.toggleListButton.setHitbox(0,0,52,22);
        this.addRenderableWidget(this.toggleListButton);
        if (this.isModListVisible) {
            this.toggleListButton.setControl(1);
            // 创建搜索框
            this.searchBox = new EditBox(this.font, this.width / 2 - 100, 20, 200, 20, Component.translatable("runmod.search.hint"));
            this.searchBox.setResponder(text -> {
                // 当文本变化时，通知列表进行过滤
                if (this.modList != null) {
                this.modList.filter(text, this::onModSelected);
                }
            });
            this.addRenderableWidget(this.searchBox);

            // 创建列表,y0和y1决定了交互起始点以及列表的起始点
            this.modList = new RunModSelectionList(this.minecraft, this.width, this.height, 46, 66);
            this.addRenderableWidget(this.modList);

            // 准备数据源：将所有模组 ID 传入列表
            List<String> modIds = new ArrayList<>(this.availableMods);
            this.modList.setModIds(modIds, (id) -> {}); // 先设置数据，点击回调在 filter 中处理
            // 注意：setModIds 内部会调用 filter，但我们需要在这里就绑定好回调
            // 更稳妥的方式：直接调用 filter，并传入回调
            this.modList.filter("", this::onModSelected);
        }

    }
    // 当在列表中被选中时调用
    private void onModSelected(String modId) {
        int index = this.availableMods.indexOf(modId);
        if (index != -1) {
            this.switchToMod(index); // 切换模组
            this.isModListVisible = false; // 切换后自动关闭列表
            this.rebuildWidgets();
        }
    }
    //基于Map的Key的对于不同模组的功能的分类与分配方法
    public void loadAllMod(){
        //基于Map的Key将同一个Key的值分配到一个集合中，若没有对应modid的集合对象则新建一个集合对象将值存入
        Map<String, List<IRunRadialEntry>> rawModGroups = new ConcurrentHashMap<>();
        for (Map.Entry<ResourceLocation, IRunRadialEntry> pair : RunAPI.getIDAndValues()) {
            //getkey.getNamespace()，获取key的命名空间的值，即冒号左侧的modid，若要获取注册名则使用.getkey().getPath（）
            String id = pair.getKey().getNamespace();
            IRunRadialEntry entry = pair.getValue();
            if (entry.getPlayerIsUnlocked(this.context)) {


                rawModGroups.computeIfAbsent(id, k -> new ArrayList<>()).add(entry);
            }
        }
        groupedModActions.clear();
        availableMods.clear();
        //遍历，分组
        for (Map.Entry<String, List<IRunRadialEntry>> modGroup : rawModGroups.entrySet()){
            String modId = modGroup.getKey();
            List<IRunRadialEntry> modAllSkills = modGroup.getValue();
            List<List<IRunRadialEntry>> pages = loadPages(modAllSkills);
            // 功能的集合，将对应modid的被分割好的对象存入groupedModActions集合中
            groupedModActions.put(modId, pages);
            // 记录被储存过的modid，用于索引
            availableMods.add(modId);
        }
        if (availableMods.isEmpty()){
            List<List<IRunRadialEntry>> emptyPages = new ArrayList<>();
            emptyPages.add(new ArrayList<>());
            groupedModActions.put("null",emptyPages);
            availableMods.add("null");
        }
        //按英文首字母排序
        availableMods.sort(String::compareToIgnoreCase);
        //根据被传入的参数的值的改变而切换来源于不同模组的功能
        switchToMod(currentModIndex);

    }
    public List<List<IRunRadialEntry>> loadPages (List<IRunRadialEntry> division){
        List<List<IRunRadialEntry>> result = new ArrayList<>();
        //单次分割的数量上限
        int pageSize = slotAllocation;
        //for循环配合Math.min获取每次分割的长度,使用.add与.subList（起点，终点）将切割位置的数据储存进集合变量中
        //这里需要new ArratList将通过division.subList获取的数据复制一份然后再储存进result变量
        //否则当方法结束时，该方法中的被传入的参数将会销毁.subList指向的对象被回收将导致传出空指针（null）
        for (int i=0;i<division.size();i += pageSize){
            int end = Math.min(i + pageSize,division.size());
            result.add(new ArrayList<>(division.subList(i,end)));
        }
        //判断result变量中是否为空，若为空则为其装入一个空的ArrayList对象
        if (result.isEmpty()) {
            result.add(new ArrayList<>());
        }

        return result;
    }
    //刷新页面数据，通过将allCategoriesActions变量内部的,(int类型的)currentCategoryIndex变量的值对应的位置的数据存到currentPageActions这个一维列表中
    //因为allCategoriesActions是List<List<>>的二维列表，其中储存的数据是List<>的一维列表对象
    // 所以需要使用.addAll的方法将二维列表中的一维列表对象遍历出来再塞进currentPageActions这个需要储存单个轮盘页面中所有功能对象的一维List列表中
    private void refreshCurrentPage() {
        currentPageActions.clear();
        if (currentCategoryIndex >= 0 && currentCategoryIndex < allCategoriesActions.size()){
        currentPageActions.addAll(allCategoriesActions.get(currentCategoryIndex));
        }
    }
    //方法本身不决定鼠标的交互，但方法最终传出的结果会用于交互的判断
    private int calculateHoveredIndex (int mx, int my, int cx, int cy, int radius){
        //为浮点数类型的变量distance传入鼠标mx和my距点cx与cy的直线距离
        double distance = Math.sqrt(Math.pow(mx - cx, 2) + Math.pow(my - cy, 2));
        //若直线距离小于被传入半径的0.3倍，或大于被传入的半径，则返回 -1（不在交互区域）
        if (distance < radius * 0.3 || distance > radius)
            return -1;

        //通过my，mx与cy，cx的差值求出鼠标距离基准坐标的度数差（0度在数学中为正右方，所以需要通过加90度，也就是Math.PI的1/2，让鼠标在最右边的时候传出2的结果，在最上方时传出0的结果）
        //若鼠标的当前度数小于0，则+360度回正
        double angle = Math.atan2(my - cy, mx - cx) + Math.PI / 2;
        angle += (Math.PI / slotAllocation);
        if (angle < 0) angle += 2 * Math.PI;
        //同时完成了为圆形分区与计算鼠标当前位于几号槽位的操作，index最终传出鼠标位于几号槽位的数据
        int index = (int) (angle / (2 * Math.PI / slotAllocation));
        //判断鼠标当前位于几号槽位，防止数据越界，若超过或等于slotAllocation则传0
        return index >= slotAllocation ? 0 : index;

    }
    //用于分割轮盘外与轮盘内部作交互判断的方法
    private int calculateHoveredIndexTwo (int mx, int my, int cx, int cy, int radius){
        //为浮点数类型的变量distance传入鼠标mx和my距点cx与cy的直线距离
        double distance = Math.sqrt(Math.pow(mx - cx, 2) + Math.pow(my - cy, 2));
        //若直线距离小于被传入半径的0.3倍，或大于被传入的半径，则返回 -1（不在交互区域）
        if ( distance > radius)
            return -1;

        //通过my，mx与cy，cx的差值求出鼠标距离基准坐标的度数差（0度在数学中为正右方，所以需要通过加90度，也就是Math.PI的1/2，让鼠标在最右边的时候传出2的结果，在最上方时传出0的结果）
        //若鼠标的当前度数小于0，则+360度回正
        double angle = Math.atan2(my - cy, mx - cx) + Math.PI / 2;
        angle += (Math.PI / slotAllocation);
        if (angle < 0) angle += 2 * Math.PI;
        //同时完成了为圆形分区与计算鼠标当前位于几号槽位的操作，index最终传出鼠标位于几号槽位的数据
        int index = (int) (angle / (2 * Math.PI / slotAllocation));
        //判断鼠标当前位于几号槽位，防止数据越界，若超过或等于slotAllocation则传0
        return index >= slotAllocation ? 0 : index;

    }
    //基于被传入的int值，控制allCategoriesActions内部被传入的值是哪个模组
    public void switchToMod(int targetIndex) {
        if (availableMods.isEmpty())
            return;

        if (targetIndex >= availableMods.size()){
            targetIndex = 0;
        }
        if (targetIndex < 0){
            targetIndex = availableMods.size() - 1;
        }

        currentModIndex = targetIndex;
        //获取集合availableMods中,targetIndex值对应位置的ModId
        String currentModId = availableMods.get(currentModIndex);

        // 将groupedModActions变量中key相同的值遍历并传入allCategoriesActions
        allCategoriesActions.clear();
        allCategoriesActions.addAll(groupedModActions.get(currentModId));
        //通过变量totalCat储存被分割过的allCategoriesActions变量的内容数量,allCategoriesActions变量的元素个数/8等于总页数
        // 因为被分割后的内容会按（slotAllocation变量对应值）个一组的规律放入allCategoriesActions变量中，也就是allCategoriesActions变量的第0个位置储存了（slotAllocation变量对应值）个对象的集合，第1个位置储存了（slotAllocation变量对应值）个对象（不满（slotAllocation变量对应值）个也能存，这里只是举例子）
        //所以int类型的tota变量可以用于轮盘页面的状态检测
        totalCategories = allCategoriesActions.size();
        currentCategoryIndex = 0;
        refreshCurrentPage();
    }
    //一个重置轮盘当前使用的集合内容，总页码与当前页数的方法
    public void resetCollection(List<List<IRunRadialEntry>> reset) {
        allCategoriesActions.clear();
        allCategoriesActions.addAll(reset);
        totalCategories = allCategoriesActions.size();
        currentCategoryIndex = 0;
        hoveredIndex = -1;
        refreshCurrentPage();
    }
    //依据被存入的路径属性将玩家的轮盘恢复至关闭前打开的文件夹内部
    private void enterFolderById(ResourceLocation targetId){

        for (IRunRadialEntry entry : currentPageActions){
            if (entry.getId().equals(targetId) && entry.getChildren() != null && !entry.getChildren().isEmpty()){
                navigationStack.push(new ArrayList<>(allCategoriesActions));
                pageNumber.push(currentCategoryIndex);
                currentFolderPath.add(targetId);
                resetCollection(loadPages(entry.getChildren()));
                return;
            }


        }

    }


}