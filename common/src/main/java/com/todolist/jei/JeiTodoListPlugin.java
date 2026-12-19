package com.todolist.jei;

import com.todolist.jei.bridge.MainModSupport;
import com.todolist.jei.bridge.ScreenScrollWatcher;
import com.todolist.jei.bridge.TodoDelivery;
import com.todolist.jei.button.RecipeQuantityState;
import com.todolist.jei.button.RecipeTodoButtonFactory;
import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.gui.drawable.IDrawable;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.helpers.IJeiHelpers;
import mezz.jei.api.registration.IAdvancedRegistration;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/**
 * JEI 插件入口：todoList 附属模组与 JEI 的全部交互都经由本类。
 *
 * <p>Fabric 经 {@code jei_mod_plugin} entrypoint、Forge / NeoForge 经 {@link JeiPlugin} 注解扫描被 JEI 发现；
 * 在 {@link #registerAdvanced(IAdvancedRegistration)} 阶段注册「配方界面生成待办任务」
 * 单按钮（成书图标，数量倍率在悬浮提示中展示与调整；JEI 15.38+ 的
 * {@code addRecipeButtonFactory} 通道，适用于任意模组的配方界面）。</p>
 */
@JeiPlugin
public class JeiTodoListPlugin implements IModPlugin {

    /** 附属模组 modid，同时作为插件 uid 的命名空间。 */
    public static final String MOD_ID = "jei_todolist";

    /**
     * 返回插件唯一 ID：命名空间必须为本附属模组的 modid。
     */
    @Override
    public ResourceLocation getPluginUid() {
        return ResourceLocation.fromNamespaceAndPath(MOD_ID, "plugin");
    }

    /**
     * 高级注册：创建成书图标、注册生成按钮工厂（单槽位，倍率按布局独立记忆），
     * 并挂接输入事件桥（悬停按钮时滚轮 / 上下方向键 / 数字键调整倍率）与主模组导入回执监听。
     */
    @Override
    public void registerAdvanced(IAdvancedRegistration registration) {
        RecipeQuantityState quantityState = RecipeQuantityState.create();
        IJeiHelpers jeiHelpers = registration.getJeiHelpers();
        IGuiHelper guiHelper = jeiHelpers.getGuiHelper();
        IDrawable buttonIcon = guiHelper.createDrawableItemStack(new ItemStack(Items.WRITABLE_BOOK));
        registration.addRecipeButtonFactory(
            new RecipeTodoButtonFactory(quantityState, buttonIcon));
        ScreenScrollWatcher.register(quantityState);
        // 主模组导入包的回执监听（主模组缺席时静默跳过）
        MainModSupport.ensureReceiptListener(TodoDelivery::onImportReceipt);
    }
}
