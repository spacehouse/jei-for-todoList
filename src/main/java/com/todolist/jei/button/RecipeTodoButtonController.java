package com.todolist.jei.button;

import com.todolist.jei.bridge.TodoDelivery;
import com.todolist.jei.generate.RecipeTaskJsonBuilder;
import mezz.jei.api.gui.IRecipeLayoutDrawable;
import mezz.jei.api.gui.builder.ITooltipBuilder;
import mezz.jei.api.gui.buttons.IButtonState;
import mezz.jei.api.gui.buttons.IIconButtonController;
import mezz.jei.api.gui.drawable.IDrawable;
import mezz.jei.api.gui.inputs.IJeiUserInput;
import net.minecraft.network.chat.Component;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Optional;

/**
 * 「生成待办列表任务」单按钮控制器：成书图标，数量倍率在悬浮提示中展示与滚轮调整。
 *
 * <p>一个实例对应一条配方布局的生命周期（JEI 布局创建时生成）。</p>
 *
 * <p>交互模型：
 * <ul>
 * <li>悬浮按钮 → 提示框展示当前数量倍率，每帧续期悬停状态；</li>
 * <li>悬停期间滚轮上滚 +1 / 下滚 -1（{@link com.todolist.jei.bridge.ScreenScrollWatcher}
 * 经 fabric ScreenMouseEvents 监听并取消 JEI 翻页），提示框每帧回显；</li>
 * <li>左键点击 → 按当前倍率生成。</li>
 * </ul></p>
 *
 * <p>触发时机：JEI 对 {@code onPress} 有两条回调路径——按下瞬间的模拟路径
 * （{@code isSimulate()==true}）与释放路径（正常鼠标点击）。本控制器只响应释放路径，
 * 保证一次物理点击只触发一次。</p>
 */
public class RecipeTodoButtonController implements IIconButtonController {

    /** 日志。 */
    private static final Logger LOGGER = LoggerFactory.getLogger(RecipeTodoButtonController.class);

    /** 按钮所在的配方布局。 */
    private final IRecipeLayoutDrawable<?> layout;

    /** 与滚轮监听器共享的布局数量状态。 */
    private final RecipeQuantityState quantityState;

    /** 按钮图标（成书）。 */
    private final IDrawable icon;

    /** 上次悬浮提示刷新的时间戳（诊断用）。 */
    private long lastTooltipsMs;

    /**
     * 构造控制器：绑定布局、共享数量状态与图标。
     */
    public RecipeTodoButtonController(IRecipeLayoutDrawable<?> layout, RecipeQuantityState quantityState,
                                      IDrawable icon) {
        this.layout = layout;
        this.quantityState = quantityState;
        this.icon = icon;
    }

    /**
     * 初始化按钮视觉状态：设置成书图标。
     */
    @Override
    public void initState(IButtonState state) {
        state.setIcon(this.icon);
    }

    /**
     * 按钮悬浮提示：第一行功能说明，第二行展示当前目标数量与调整方式；每帧为悬停会话续期。
     */
    @Override
    public void getTooltips(ITooltipBuilder tooltip) {
        this.quantityState.touchHover(this.layout);
        tooltip.add(Component.translatable("gui.jei_todolist.button.generate_todo"));
        tooltip.add(Component.translatable("gui.jei_todolist.button.quantity_current",
            this.quantityState.get(this.layout)));
    }

    /**
     * 按下按钮：仅响应释放路径，按当前数量倍率生成。
     *
     * @return true 表示输入已处理，不再向 JEI 其他输入处理传播
     */
    @Override
    public boolean onPress(IJeiUserInput input) {
        if (input.isSimulate()) {
            LOGGER.info("[jei_todolist] onPress ignored (simulate path)");
            return true;
        }
        LOGGER.info("[jei_todolist] onPress handling (release path, quantity x{})",
            this.quantityState.get(this.layout));
        Optional<RecipeTaskJsonBuilder.GeneratedImport> payload =
            RecipeTaskJsonBuilder.buildImportJson(this.layout, this.quantityState.get(this.layout));
        if (payload.isEmpty()) {
            TodoDelivery.notifyNoOutput();
            return true;
        }
        return TodoDelivery.deliverImportJson(payload.get());
    }
}
