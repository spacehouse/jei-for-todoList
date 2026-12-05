package com.todolist.jei.generate;

import mezz.jei.api.gui.IRecipeLayoutDrawable;
import mezz.jei.api.gui.ingredient.IRecipeSlotView;
import mezz.jei.api.gui.ingredient.IRecipeSlotsView;
import mezz.jei.api.recipe.RecipeIngredientRole;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * 配方布局 → 任务导入格式（JSON）构建器（JEI / MC 适配入口）。
 *
 * <p>从 JEI {@link IRecipeLayoutDrawable} 提取产物与输入槽位快照，并委派给与 MC 运行时无关的
 * {@link RecipeImportDocumentBuilder} 完成目标判定、材料合并、饱和乘法与 JSON 序列化。</p>
 *
 * <p>目标写法与主模组 {@code TriggerTarget} 一致：tag 输入写 {@code #namespace:path}，
 * 带 NBT 的物品按配方给出的变体写 {@code namespace:path{nbt}}（不筛选 NBT 键），
 * 其余写裸物品 ID。tag 目标需要主模组 1.4.4 及以上（触发器与标题 markup 同时支持）。</p>
 */
public final class RecipeTaskJsonBuilder {

    /** 运行时文案提供者：桥接原版客户端 {@link I18n}。 */
    private static final RecipeImportDocumentBuilder.TextProvider I18N_TEXT_PROVIDER =
        new RecipeImportDocumentBuilder.TextProvider() {
            /**
             * 通过客户端本地化键生成收集任务标题。
             */
            @Override
            public String collectTitle(String itemMarkup, int count) {
                return I18n.get("gui.jei_todolist.task.collect", itemMarkup, count);
            }

            /**
             * 通过客户端本地化键获取多候选材料说明。
             */
            @Override
            public String multiCandidateNote() {
                return I18n.get("gui.jei_todolist.task.tag_note");
            }
        };

    /**
     * 一次生成产物：导入 JSON 文本 + 任务条数（供投递层提示用）。
     *
     * @param json      导入 JSON 文本
     * @param taskCount 任务总数
     */
    public record GeneratedImport(String json, int taskCount) {
    }

    /**
     * 工具类不允许实例化。
     */
    private RecipeTaskJsonBuilder() {
    }

    /**
     * 从配方布局构建导入 JSON。
     *
     * <p>倍率语义 = 「按该配方做 multiplier 次」：目标数量与材料消耗同步 ×multiplier，精确整除。
     * 乘法用 long 运算并钳制在 int 正数上限，防御大倍率 × 大槽位数量的溢出。</p>
     *
     * @param layout     JEI 配方布局
     * @param multiplier 目标数量倍率（≥1，来自悬停调整）
     * @return JSON 与任务条数；布局没有产物物品时返回 empty
     */
    public static Optional<GeneratedImport> buildImportJson(IRecipeLayoutDrawable<?> layout, int multiplier) {
        IRecipeSlotsView slotsView = layout.getRecipeSlotsView();
        List<RecipeImportDocumentBuilder.SlotSnapshot> outputs =
            snapshotSlots(slotsView.getSlotViews(RecipeIngredientRole.OUTPUT));
        List<RecipeImportDocumentBuilder.SlotSnapshot> inputs =
            snapshotSlots(slotsView.getSlotViews(RecipeIngredientRole.INPUT));
        return RecipeImportDocumentBuilder.build(outputs, inputs, multiplier, I18N_TEXT_PROVIDER)
            .map(doc -> new GeneratedImport(doc.json(), doc.taskCount()));
    }

    /**
     * 将 JEI 槽位视图列表转换为纯数据快照列表。
     */
    private static List<RecipeImportDocumentBuilder.SlotSnapshot> snapshotSlots(List<IRecipeSlotView> slotViews) {
        List<RecipeImportDocumentBuilder.SlotSnapshot> snapshots = new ArrayList<>(slotViews.size());
        for (IRecipeSlotView view : slotViews) {
            snapshots.add(snapshotSlot(view));
        }
        return snapshots;
    }

    /**
     * 提取单个 JEI 槽位的物品标签、展示物品、SNBT、数量与候选物品去重数。
     */
    private static RecipeImportDocumentBuilder.SlotSnapshot snapshotSlot(IRecipeSlotView view) {
        List<ItemStack> all = view.getItemStacks().toList();
        ItemStack displayed = view.getDisplayedItemStack()
            .orElseGet(() -> all.isEmpty() ? ItemStack.EMPTY : all.get(0));

        String itemTagId = null;
        Optional<TagKey<?>> tagKey = view.getTagKey();
        if (tagKey.isPresent() && tagKey.get().registry().equals(Registries.ITEM)) {
            itemTagId = tagKey.get().location().toString();
        }

        if (displayed.isEmpty()) {
            return new RecipeImportDocumentBuilder.SlotSnapshot(itemTagId, null, null, 0, all.size());
        }

        String id = itemId(displayed);
        var tag = displayed.getTag();
        String snbt = (tag == null || tag.isEmpty()) ? null : tag.toString();
        long distinctCandidates = all.stream()
            .map(RecipeTaskJsonBuilder::itemId)
            .distinct()
            .count();
        return new RecipeImportDocumentBuilder.SlotSnapshot(
            itemTagId, id, snbt, displayed.getCount(), (int) distinctCandidates);
    }

    /**
     * 物品栈 → 资源 ID 字符串（如 minecraft:iron_ingot）。
     */
    private static String itemId(ItemStack stack) {
        ResourceLocation key = BuiltInRegistries.ITEM.getKey(stack.getItem());
        return key.toString();
    }
}
