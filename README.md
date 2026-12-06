# RunMod

**An English version of this document is available in the second half.**

RunMod 是一个把其他模组的按键功能装入轮盘的模组，用来减少玩家游戏中的按键占用和按键冲突。

目前内置了对 JEI 的适配：JEI 收藏、JEI 配方查询、JEI 用途查询。

作者后续只会进行游戏版本、兼容性和 Bug 相关维护，不会对模组本身做大幅修改。

## 开发依赖

如果你正在开发与 RunMod 联动的模组，可以在你的 `build.gradle` 中添加以下内容：

```gradle
repositories {
    mavenCentral()
    maven { url 'https://jitpack.io' }
    maven { url 'https://maven.neoforged.net/releases' }
}

dependencies {
    compileOnly 'com.github.moqi-dazei:RunMod:v1.0.0'
    localRuntime 'com.github.moqi-dazei:RunMod:v1.0.0'
}
```

目前 RunMod 还没有拆分为独立的 API 模块，上面的坐标拉取的是完整的 RunMod jar。开发时请只使用 `com.moqi.runmod.api` 包下的公开接口，不要引用 `client`、`compat`、`network` 等内部包，以免后续版本更新导致不兼容。

- `compileOnly`：编译期使用 RunMod，不会打包进你的模组。
- `localRuntime`：开发环境运行时加载 RunMod，方便测试；发布时不会带上。
- 玩家实际游玩时仍需自行安装 RunMod。

---

# RunMod API

## IRunRadialEntry

`IRunRadialEntry` 是 RunMod 轮盘功能的统一接口。任何想出现在轮盘里的功能，都需要实现这个接口，然后注册到 `RunAPI`。

```java
public interface IRunRadialEntry {
    String getName();
    Component getDisplayName();
    ResourceLocation getId();
    void execute(RunContext context);

    default List<IRunRadialEntry> getChildren() { return Collections.emptyList(); }
    default boolean isApplicable(ItemStack stack) { return true; }
    default boolean canUse(RunContext context) { return true; }
    default ItemStack getIcon() { return ItemStack.EMPTY; }
    default boolean getPlayerIsUnlocked(RunContext context) {
        return context.player == null || RunAPI.hasLearned(context.player, this.getId());
    }
    default boolean isClientOnly() { return true; }
}
```

### 方法说明

| 方法 | 作用 | 默认值 |
| :--- | :--- | :--- |
| `getName()` | 功能的名字，用于日志、聊天提示和没有翻译键时的兜底显示 | 必须实现 |
| `getDisplayName()` | 功能的翻译键，轮盘优先显示它对应的文本 | 必须实现 |
| `getId()` | 功能的注册名，同时决定它在哪个模组分组下显示 | 必须实现 |
| `execute(RunContext context)` | 点击功能后执行的逻辑 | 必须实现 |
| `getChildren()` | 如果这是文件夹，返回里面的子功能 | 空集合 |
| `isApplicable(ItemStack stack)` | 当前物品能不能使用这个功能 | `true` |
| `canUse(RunContext context)` | 玩家当前状态能不能使用这个功能 | `true` |
| `getIcon()` | 功能的图标 | `ItemStack.EMPTY` |
| `getPlayerIsUnlocked(RunContext context)` | 玩家是否解锁/学习了这个功能 | 查 `RunAPI.hasLearned` |
| `isClientOnly()` | 功能是否只在客户端执行 | `true` |

### 注册

```java
// 注册到全局轮盘（无界面时按 R 打开）
RunAPI.register(new MySkill());

// 注册到悬停轮盘（打开容器界面时按 R 打开）
RunAPI.registerHover(new MySkill());

// 同时注册到两个轮盘
RunAPI.register(new MySkill());
RunAPI.registerHover(new MySkill());
```

### 实现示例

```java
public class MySkill implements IRunRadialEntry {
    @Override
    public String getName() {
        return Component.translatable("key.mymod.my_skill").getString();
    }

    @Override
    public Component getDisplayName() {
        return Component.translatable("key.mymod.my_skill");
    }

    @Override
    public ResourceLocation getId() {
        return ResourceLocation.fromNamespaceAndPath("mymod", "my_skill");
    }

    @Override
    public ItemStack getIcon() {
        return new ItemStack(Items.DIAMOND);
    }

    @Override
    public boolean isApplicable(ItemStack stack) {
        return stack.is(Items.DIAMOND_SWORD);
    }

    @Override
    public boolean canUse(RunContext context) {
        return context.player != null && context.player.experienceLevel >= 10;
    }

    @Override
    public void execute(RunContext context) {
        context.player.sendSystemMessage(Component.literal("My skill executed"));
    }
}
```

### 文件夹示例

```java
public class MyFolder implements IRunRadialEntry {
    private final List<IRunRadialEntry> children = new ArrayList<>();

    public MyFolder() {
        children.add(new MySkill());
        children.add(new MySkill());
    }

    @Override
    public String getName() {
        return Component.translatable("key.mymod.my_folder").getString();
    }

    @Override
    public Component getDisplayName() {
        return Component.translatable("key.mymod.my_folder");
    }

    @Override
    public ResourceLocation getId() {
        return ResourceLocation.fromNamespaceAndPath("mymod", "my_folder");
    }

    @Override
    public ItemStack getIcon() {
        return new ItemStack(Items.BOOK);
    }

    @Override
    public List<IRunRadialEntry> getChildren() {
        return Collections.unmodifiableList(children);
    }

    @Override
    public void execute(RunContext context) {
        // 文件夹本身不执行逻辑
    }
}
```

建议在构造器里构建 `children`，不要在 `getChildren()` 里每次 `new ArrayList`，因为轮盘会多次调用 `getChildren()`。

### 语言文件

`assets/<你的modid>/lang/zh_cn.json`：

```json
{
  "key.mymod.my_skill": "我的技能",
  "key.mymod.my_folder": "我的文件夹",
  "runmod.mod_name.mymod": "我的模组"
}
```

`runmod.mod_name.<modid>` 用于轮盘顶部的模组名称显示。`<modid>` 是 `getId()` 里 `ResourceLocation` 的命名空间。

### 全局轮盘与悬停轮盘

- **全局轮盘**：没有打开任何界面时按 R 打开。用 `RunAPI.register(...)` 注册。
- **悬停轮盘**：打开容器界面时按 R 打开，读取鼠标悬停槽位的物品。用 `RunAPI.registerHover(...)` 注册。

`isApplicable(ItemStack)` 在两种轮盘里都会用来过滤“这个物品能不能用这个功能”。全局轮盘拿的是主手/副手物品，悬停轮盘拿的是鼠标悬停槽位的物品。

### 客户端与服务端

`isClientOnly()` 默认返回 `true`，表示 `execute` 只在客户端执行，适合 JEI 查询、打开 GUI 这类操作。

如果功能需要修改世界、给物品、造成伤害等，覆写：

```java
@Override
public boolean isClientOnly() {
    return false;
}
```

此时客户端会发送 `RunActionPayload` 给服务端，服务端重新校验物品和 `canUse` 后执行 `execute`。

### 注意事项

1. `getDisplayName()` 不要返回 `null`，否则轮盘会回退到 `getName()` 的文本。
2. `getName()` 建议也返回翻译后的字符串，避免聊天/日志里出现硬编码中文。
3. `getId()` 的 namespace 决定功能显示在哪个模组分组下。
4. `getChildren()` 返回不可变列表，避免外部修改文件夹内部状态。
5. `getPlayerIsUnlocked()` 默认要求玩家学习过该功能；不想限制就返回 `true`。
6. `canUse()` 是玩家状态判断，`isApplicable()` 是物品判断，两者分开写，不要混在一起。

---

## 许可协议

本项目使用 MIT License，详见 [LICENSE](LICENSE)。

---

# RunMod (English)

RunMod puts keybind functions from other mods into a radial menu, reducing keybind usage and conflicts.

Currently, JEI is the only built-in integration: JEI bookmarking, recipe lookup, and uses lookup.

Future updates will focus on game version support, compatibility, and bug fixes. No large-scale redesigns are planned.

GitHub repository: coming soon.

## IRunRadialEntry

`IRunRadialEntry` is the unified interface for RunMod radial entries. Any feature that should appear in the wheel must implement this interface and register itself with `RunAPI`.

```java
public interface IRunRadialEntry {
    String getName();
    Component getDisplayName();
    ResourceLocation getId();
    void execute(RunContext context);

    default List<IRunRadialEntry> getChildren() { return Collections.emptyList(); }
    default boolean isApplicable(ItemStack stack) { return true; }
    default boolean canUse(RunContext context) { return true; }
    default ItemStack getIcon() { return ItemStack.EMPTY; }
    default boolean getPlayerIsUnlocked(RunContext context) {
        return context.player == null || RunAPI.hasLearned(context.player, this.getId());
    }
    default boolean isClientOnly() { return true; }
}
```

### Methods

| Method | Purpose | Default |
| :--- | :--- | :--- |
| `getName()` | Display name used in logs, chat messages, and as a fallback | Required |
| `getDisplayName()` | Translation key; the wheel prefers this text | Required |
| `getId()` | Registry name and the mod group the entry belongs to | Required |
| `execute(RunContext context)` | Logic executed when the entry is clicked | Required |
| `getChildren()` | Child entries when this entry is a folder | Empty list |
| `isApplicable(ItemStack stack)` | Whether the item can use this feature | `true` |
| `canUse(RunContext context)` | Whether the player can use this feature now | `true` |
| `getIcon()` | Icon shown in the wheel | `ItemStack.EMPTY` |
| `getPlayerIsUnlocked(RunContext context)` | Whether the player has unlocked this feature | `RunAPI.hasLearned` |
| `isClientOnly()` | Whether the feature runs only on the client | `true` |

### Registration

```java
// Global wheel (press R with no screen open)
RunAPI.register(new MySkill());

// Hover wheel (press R while a container screen is open)
RunAPI.registerHover(new MySkill());

// Register to both wheels
RunAPI.register(new MySkill());
RunAPI.registerHover(new MySkill());
```

### Example

```java
public class MySkill implements IRunRadialEntry {
    @Override
    public String getName() {
        return Component.translatable("key.mymod.my_skill").getString();
    }

    @Override
    public Component getDisplayName() {
        return Component.translatable("key.mymod.my_skill");
    }

    @Override
    public ResourceLocation getId() {
        return ResourceLocation.fromNamespaceAndPath("mymod", "my_skill");
    }

    @Override
    public ItemStack getIcon() {
        return new ItemStack(Items.DIAMOND);
    }

    @Override
    public boolean isApplicable(ItemStack stack) {
        return stack.is(Items.DIAMOND_SWORD);
    }

    @Override
    public boolean canUse(RunContext context) {
        return context.player != null && context.player.experienceLevel >= 10;
    }

    @Override
    public void execute(RunContext context) {
        context.player.sendSystemMessage(Component.literal("My skill executed"));
    }
}
```

### Folder example

```java
public class MyFolder implements IRunRadialEntry {
    private final List<IRunRadialEntry> children = new ArrayList<>();

    public MyFolder() {
        children.add(new MySkill());
        children.add(new MySkill());
    }

    @Override
    public String getName() {
        return Component.translatable("key.mymod.my_folder").getString();
    }

    @Override
    public Component getDisplayName() {
        return Component.translatable("key.mymod.my_folder");
    }

    @Override
    public ResourceLocation getId() {
        return ResourceLocation.fromNamespaceAndPath("mymod", "my_folder");
    }

    @Override
    public ItemStack getIcon() {
        return new ItemStack(Items.BOOK);
    }

    @Override
    public List<IRunRadialEntry> getChildren() {
        return Collections.unmodifiableList(children);
    }

    @Override
    public void execute(RunContext context) {
        // Folders do not execute logic themselves.
    }
}
```

Build `children` in the constructor instead of creating a new list inside `getChildren()`, because the wheel calls `getChildren()` multiple times.

### Language files

`assets/<your_modid>/lang/en_us.json`:

```json
{
  "key.mymod.my_skill": "My Skill",
  "key.mymod.my_folder": "My Folder",
  "runmod.mod_name.mymod": "My Mod"
}
```

`runmod.mod_name.<modid>` controls the mod name shown above the wheel. `<modid>` is the namespace of the `ResourceLocation` returned by `getId()`.

### Global wheel and hover wheel

- **Global wheel**: opened by pressing R with no screen open. Register with `RunAPI.register(...)`.
- **Hover wheel**: opened by pressing R while a container screen is open; it reads the item in the slot under the mouse. Register with `RunAPI.registerHover(...)`.

`isApplicable(ItemStack)` filters whether the current item can use the feature. The global wheel uses the main-hand or off-hand item; the hover wheel uses the item in the hovered slot.

### Client and server

`isClientOnly()` defaults to `true`, so `execute` runs only on the client. This is suitable for JEI lookups, opening GUIs, and other client-side actions.

If a feature needs to modify the world, give items, or deal damage, override it:

```java
@Override
public boolean isClientOnly() {
    return false;
}
```

The client then sends a `RunActionPayload` to the server. The server re-checks the item and `canUse` before executing `execute`.

### Notes

1. Do not return `null` from `getDisplayName()`, or the wheel falls back to `getName()`.
2. Make `getName()` return translated text as well, to avoid hardcoded text in logs and chat.
3. The namespace of `getId()` determines which mod group the entry appears under.
4. Return an immutable list from `getChildren()` so callers cannot modify the folder's internal state.
5. `getPlayerIsUnlocked()` defaults to requiring the player to have learned the feature. Return `true` to remove that requirement.
6. `canUse()` checks player state; `isApplicable()` checks items. Keep them separate.

## License

This project is licensed under the MIT License. See [LICENSE](LICENSE) for details.
