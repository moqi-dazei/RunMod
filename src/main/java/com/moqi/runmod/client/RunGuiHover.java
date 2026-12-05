package com.moqi.runmod.client;

import com.mojang.math.Axis;
import com.moqi.runmod.api.IRunRadialEntry;
import com.moqi.runmod.api.RunAPI;
import com.moqi.runmod.api.RunContext;
import com.moqi.runmod.api.RunRecord;
import com.moqi.runmod.network.RunActionPayload;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

import static com.moqi.runmod.client.RunClientEvent.RUN_KEY;

public class RunGuiHover extends Screen {
    //储存被传入的物品信息,玩家与界面属性
    private RunContext context;
    //用于后续的轮盘分类索引(主界面显示的左 中 右，三种界面),记录状态，用于记录当前的轮盘应该放入对应集合的第几页的元素,也就是轮盘的当前页码
    private int currentCategoryIndex = 0;
    //用于记录轮盘当前总共有几页,记录状态的变量
    private int totalCategories = 0;
    //列表容器，一个储存了轮盘目前应该显示模组的功能对象的集合,在方法中使用
    private final List<List<IRunRadialEntry>> allCategoriesActions = new ArrayList<>();
    //列表容器，储存轮盘单个页面中所有槽位的对象的集合,同上
    private final List<IRunRadialEntry> currentPageActions  = new ArrayList<>();
    //历史导航栏，记录操作历史，进入子文件夹时会将当前页面数据存入此栈对象，等到玩家执行返回上一级操作时再从栈对象中调取数据，从而实现返回上一级功能
    private final Stack<List<List<IRunRadialEntry>>> navigationStack = new Stack<>();
    //记录了玩家打开文件夹功能前的页面的页码
    private final Stack<Integer> pageNumber = new Stack<>();
    //储存玩家所使用轮盘的全局历史记录
    public static final Map<UUID, RunRecord> PLAYER_HOVER_Record = new ConcurrentHashMap<>();
    //储存玩家所使用轮盘的文件夹功能的路径
    private final List<ResourceLocation> currentFolderPath = new ArrayList<>();



    //鼠标当前悬停在 （slotAllocation变量对应值） 个扇区中的哪一个 (0-7)。
    // -1 表示鼠标在不可交互的区域，也就是8个扇形区之外。记录状态
    private int hoveredIndex = -1;
    //控制轮盘被分割的槽位数量
    private int slotAllocation = 6;
    private int datumPointX;
    private int datumPointY;


    private static final ResourceLocation Gui_TEXTURE = ResourceLocation.fromNamespaceAndPath("runmod","textures/gui/runroulette.png");
    private static final ResourceLocation HIGHLIGHTGui_TEXTURE = ResourceLocation.fromNamespaceAndPath("runmod","textures/gui/runroulette_highlight.png");
    private static final ResourceLocation HIGHLIGHTGui_DARK = ResourceLocation.fromNamespaceAndPath("runmod","textures/gui/runroulette_dark_highlight.png");

    public RunGuiHover(ItemStack item,Screen parent){
        super(Component.translatable("runmod.screen.hover"));
        //保存被传入的界面对象
        Screen parentScreen = parent;
        ItemStack hoveredItem = (item == null) ? ItemStack.EMPTY : item;

        Player player = Minecraft.getInstance().player;
        //在界面打开时获取并固定轮盘的中心
        Minecraft mc = Minecraft.getInstance();
        //获取当前界面的缩放倍率（系统分辨率设置/界面尺寸设置，界面尺寸是缩放倍率）
        double guiScale = mc.getWindow().getGuiScale();
        this.datumPointX = (int) (mc.mouseHandler.xpos()/guiScale);
        this.datumPointY = (int) (mc.mouseHandler.ypos()/guiScale);
        if (player != null){
            this.context = new RunContext(player,hoveredItem,parent);
            loadAllMod();
            RunRecord record = PLAYER_HOVER_Record.get(player.getUUID());
            if (record != null){
                if (record.theFolderPath != null && !record.theFolderPath.isEmpty()){
                    for (ResourceLocation targetId : record.theFolderPath){
                        IRunRadialEntry targetFolder = null;
                        for (IRunRadialEntry entry : currentPageActions){
                            if (entry.getId().equals(targetId)) {
                                targetFolder = entry;
                                break;
                            }
                        }
                        if (targetFolder != null && targetFolder.getChildren() != null){
                            List<IRunRadialEntry> applicableChildren = new ArrayList<>();
                            for (IRunRadialEntry child : targetFolder.getChildren()){
                                if (child.isApplicable(context.item)){
                                    applicableChildren.add(child);
                                }
                            }
                            if (!applicableChildren.isEmpty()){
                                navigationStack.push(new ArrayList<>(allCategoriesActions));
                                pageNumber.push(currentCategoryIndex);

                                resetCollection(loadPages(applicableChildren));
                                currentFolderPath.add(targetId);
                            }else {
                                break;
                            }
                        }else {
                            break;
                        }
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
    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick){
        //若parentScreen不为空则使父界面使用父界面的render方法渲染
        if (context.screen!= null) {
            context.screen.render(graphics, -1, -1, partialTick);
        }

        int radius = 35;
        int itemradius = (int) (35*0.7);


        this.hoveredIndex = calculateHoveredIndex(mouseX, mouseY, datumPointX, datumPointY, radius);
        graphics.pose().pushPose();
        graphics.pose().translate(0, 0, 400);
        if (totalCategories >= 0){
            String text = currentCategoryIndex+1 + "/" + totalCategories;
            int textWidth = font.width(text);
            int x = datumPointX - (textWidth/2);
            graphics.drawString(Minecraft.getInstance().font, text,x, datumPointY - 4, 0xFFFFFF);
        }
        if (!navigationStack.isEmpty()){
            Component textComponent = Component.translatable("runmod.navigationStack.hover_layer",navigationStack.size());
            String text = textComponent.getString();
            for (int i = 0 ; i < text.length();i++){
            String character = String.valueOf(text.charAt(i));
            int textWidth = font.width(character);
            int textX = datumPointX - (textWidth / 2);
            int textY = ((datumPointY +5)- ((text.length() * 11) / 2))+(i * 9);


            graphics.drawString(Minecraft.getInstance().font, character,textX - radius - 2, textY, 0xFFFFFF);
            }
        }

        graphics.pose().popPose();

        graphics.pose().pushPose();
        com.mojang.blaze3d.systems.RenderSystem.enableBlend();
        com.mojang.blaze3d.systems.RenderSystem.defaultBlendFunc();
        graphics.pose().translate(0, 0, 300);
        graphics.blit(Gui_TEXTURE,datumPointX-radius,datumPointY-radius,radius*2,radius*2,0,0,512,512,512,512);
        drawWheelItems(graphics,datumPointX,datumPointY,itemradius,slotAllocation,1.0F,this.hoveredIndex,allCategoriesActions.get(currentCategoryIndex),radius);
        com.mojang.blaze3d.systems.RenderSystem.disableBlend();
        graphics.pose().popPose();
    }
    //计算物品贴图槽位所在的方法,除了第一个参数，其余形参依次需要，x值，y值，功能贴图所在位置需要的半径，槽位数量，缩放倍率,鼠标状态，功能的集合，半径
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
            graphics.pose().translate(x, y, 200);
            graphics.pose().scale(scale, scale, 1.0f);

            // 3. 渲染物品
            //通过被传入的pageData数据获取对应被注册功能的贴图
            // 注意：物品通常默认大小是 16x16，所以我们要减去 8，让物品贴图的中心对准 (x, y),如果不减去贴图一半的宽与高，会导致贴图的左上角起始点位于坐标中心的错位
            if (i < pageData.size()) {
                if (!pageData.get(i).getIcon().isEmpty() && pageData.get(i).getIcon() != null) {
                    ItemStack icon = pageData.get(i).getIcon();
                    graphics.renderItem(icon, -8, -8);
                }else if (pageData.get(i).getDisplayName() != null){
                    Component text = pageData.get(i).getDisplayName();
                    int textWidth = font.width(text);
                    graphics.drawString(Minecraft.getInstance().font, text, - (textWidth/2), -4, 0xFFFFFF);

                }else if (!pageData.get(i).getName().isEmpty()){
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

                        }else if(!selectedAction.canUse(context)){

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
                        if (selectedAction.canUse(context)) {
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
            //关闭界面
            this.onClose();
            //返回结果终止事件
            return true;
        }
        return super.keyReleased(keyCode, scanCode, modifiers);
    }
    @Override
    //重写监听鼠标滚轮的方法，该方法实现了切换储存了可用功能的页面的能力
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        int allSize = totalCategories;
        if(allSize == 0){
            return false;
        }
        if (scrollY > 0) {
            currentCategoryIndex = (currentCategoryIndex -1 + totalCategories) % totalCategories;
            refreshCurrentPage();
            return true;
        } else if (scrollY < 0) {
            currentCategoryIndex = (currentCategoryIndex +1 + totalCategories) % totalCategories;
            refreshCurrentPage();
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
    }
    @Override
    //鼠标左右中键的事件监听方法
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        //参数分别为鼠标的x与y坐标，用于判定鼠标是否在交互区域内部的基准x与y坐标，以及圆的半径
        int hovered = calculateHoveredIndex((int) mouseX,(int) mouseY,datumPointX, datumPointY, 35);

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
                    //负责储存被筛选过的文件夹内部的功能（储存被选中物品能够使用的功能）
                    List<IRunRadialEntry> functionalContainer = new ArrayList<>();
                    //判断该功能是否能够被物品使用，若能则塞入集合
                    for (IRunRadialEntry function : selectedAction.getChildren()){
                        if (function.isApplicable(context.item)){
                            functionalContainer.add(function);
                        }

                    }
                    if (functionalContainer.isEmpty()){
                        return true;
                    }
                    //将当前模组的所有被注册功能存入栈
                    navigationStack.push(new ArrayList<>(allCategoriesActions));
                    pageNumber.push(currentCategoryIndex);
                    List<List<IRunRadialEntry>> folder = loadPages(functionalContainer);
                    resetCollection(folder);
                    currentFolderPath.add(selectedAction.getId());
                    return true;

                }else {
                    //不是文件夹而是普通的功能则执行
                    Player player = Minecraft.getInstance().player;
                    if (context.player != null) {
                        if (selectedAction.canUse(context)){
                            this.onClose();
                        //调用接口的方法，执行对象的方法内部的逻辑
                            if (selectedAction.isClientOnly()){
                                selectedAction.execute(context);
                            }else {
                                PacketDistributor.sendToServer(new RunActionPayload(selectedAction.getId(), context.item.copy()));
                            }
                            return true;
                        }else {return true;}

                    }
                    this.onClose();
                    return true;
                }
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
            String currentModId = "悬停功能";

            PLAYER_HOVER_Record.put(player.getUUID(),new RunRecord (currentModId,currentCategoryIndex, new ArrayList<>(currentFolderPath)));
        }
        if (context.screen != null){
            //若储存父界面的对象不为空，则在界面关闭时返回父界面
            Minecraft.getInstance().setScreen(context.screen);
        }else {
            super.onClose();
        }
    }
    @Override
    //返回值决定打开界面是否暂停游戏
    public boolean isPauseScreen() {
        return false;
    }
    //基于Map的Key的对于不同模组的功能的分类与分配方法
    public void loadAllMod(){
        //基于Map的Key将同一个Key的值分配到一个集合中，若没有对应modid的集合对象则新建一个集合对象将值存入
       List<IRunRadialEntry> applicableActions = new ArrayList<>();
        for (Map.Entry<ResourceLocation, IRunRadialEntry> pair : RunAPI.getIDAndValuesHover()){

            IRunRadialEntry entry = pair.getValue();
            if (entry.isApplicable(context.item)){
                applicableActions.add(entry);
            }

        }

        List<List<IRunRadialEntry>> pages = loadPages(applicableActions);
        allCategoriesActions.clear();
        allCategoriesActions.addAll(pages);
        totalCategories = allCategoriesActions.size();
        currentCategoryIndex = 0;
        refreshCurrentPage();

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
    //一个重置轮盘当前使用的集合内容，总页码与当前页数的方法
    public void resetCollection(List<List<IRunRadialEntry>> reset) {
        allCategoriesActions.clear();
        allCategoriesActions.addAll(reset);
        totalCategories = allCategoriesActions.size();
        currentCategoryIndex = 0;
        hoveredIndex = -1;
        refreshCurrentPage();
    }

}
