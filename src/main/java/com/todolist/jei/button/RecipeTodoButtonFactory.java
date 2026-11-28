package com.todolist.jei.button;

import mezz.jei.api.gui.IRecipeLayoutDrawable;
import mezz.jei.api.gui.buttons.IIconButtonController;
import mezz.jei.api.gui.drawable.IDrawable;
import mezz.jei.api.recipe.advanced.IRecipeButtonControllerFactory;

/**
 * 生成按钮工厂：为每条 JEI 配方布局创建单按钮控制器（成书图标，数量倍率在悬浮提示中展示）。
 *
 * <p>由 JEI 经 {@code IAdvancedRegistration#addRecipeButtonFactory} 在每条配方布局创建时回调；
 * 布局间共享同一份 {@link RecipeQuantityState}（倍率按布局独立记忆）。</p>
 */
public class RecipeTodoButtonFactory implements IRecipeButtonControllerFactory {

    /** 与悬浮提示共享的布局数量状态。 */
    private final RecipeQuantityState quantityState;

    /** 按钮图标（成书，与插件注册阶段共享同一实例）。 */
    private final IDrawable icon;

    /**
     * 构造工厂：绑定共享数量状态与图标。
     */
    public RecipeTodoButtonFactory(RecipeQuantityState quantityState, IDrawable icon) {
        this.quantityState = quantityState;
        this.icon = icon;
    }

    /**
     * 为指定配方布局创建按钮控制器。
     */
    @Override
    public <T> IIconButtonController createButtonController(IRecipeLayoutDrawable<T> layout) {
        return new RecipeTodoButtonController(layout, this.quantityState, this.icon);
    }
}
