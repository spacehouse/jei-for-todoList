package com.todolist.jei.generate;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import mezz.jei.api.gui.IRecipeLayoutDrawable;
import mezz.jei.api.gui.ingredient.IRecipeSlotView;
import mezz.jei.api.gui.ingredient.IRecipeSlotsView;
import mezz.jei.api.recipe.RecipeIngredientRole;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * 配方布局 → 任务导入格式（JSON v1）构建器。
 *
 * <p>语义沿用主模组材料反推已定稿规则（feat-material-task-generation.md §0.3）：
 * MVP 为「单条配方」粒度——目标物与其直接材料各生成一条「收集」任务，
 * 全部挂 ITEM_COLLECT 触发器（E12 一律收集语义），标题用 {@code [item:...]} markup 渲染物品。</p>
 *
 * <p>tag 多候选输入（如箱子可由任意木板合成）：材料按 JEI 当前显示物品记录（所见即所得），
 * 并在任务 description 注明「存在多种可选物品，可在待办界面编辑更换」；
 * tag 级收集触发器属主模组能力，见设计文档 §5。</p>
 */
public final class RecipeTaskJsonBuilder {

    /** 导入格式版本号（feat-task-import-format.md v1）。 */
    private static final int FORMAT_VERSION = 1;

    /** 导入格式单批任务上限（与主模组 TaskImporter 的 MAX_TASKS 一致）。 */
    private static final int MAX_TASKS = 500;

    /** JSON 序列化：禁用 HTML 转义并美化输出，便于人工检查。 */
    private static final Gson GSON = new GsonBuilder().disableHtmlEscaping().setPrettyPrinting().create();

    /**
     * 一次生成产物：导入 JSON 文本 + 任务条数（供投递层提示用）。
     */
    public record GeneratedImport(String json, int taskCount) {
    }

    /**
     * 单个材料槽的解析结果：显示物品与候选物品数。
     */
    private record SlotItem(ItemStack stack, int candidateCount) {
    }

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

        SlotItem output = resolveSlot(slotsView.getSlotViews(RecipeIngredientRole.OUTPUT));
        if (output.stack().isEmpty()) {
            return Optional.empty();
        }
        String outputId = itemId(output.stack());
        int outputCount = saturatedMultiply(output.stack().getCount(), multiplier);

        // 直接材料：跨槽位同物品合并求和（沿用主模组 E11 同物品合并语义），
        // 并记录该物品是否存在多候选（tag 输入）
        Map<String, Integer> materials = new LinkedHashMap<>();
        Map<String, Boolean> multiCandidate = new LinkedHashMap<>();
        for (IRecipeSlotView slot : slotsView.getSlotViews(RecipeIngredientRole.INPUT)) {
            SlotItem input = resolveSlot(List.of(slot));
            if (input.stack().isEmpty()) {
                continue;
            }
            materials.merge(itemId(input.stack()), input.stack().getCount(), Integer::sum);
            multiCandidate.merge(itemId(input.stack()), input.candidateCount() > 1, (oldV, newV) -> oldV || newV);
        }

        JsonObject root = new JsonObject();
        root.addProperty("formatVersion", FORMAT_VERSION);
        JsonArray tasks = new JsonArray();
        tasks.add(collectTask("target", outputId, outputCount, null, false));
        int index = 0;
        for (Map.Entry<String, Integer> entry : materials.entrySet()) {
            if (tasks.size() >= MAX_TASKS) {
                break;
            }
            String id = "m" + index++;
            boolean multi = Boolean.TRUE.equals(multiCandidate.get(entry.getKey()));
            tasks.add(collectTask(id, entry.getKey(), saturatedMultiply(entry.getValue(), multiplier), "target", multi));
        }
        root.add("tasks", tasks);
        return Optional.of(new GeneratedImport(GSON.toJson(root), tasks.size()));
    }

    /**
     * 构建一条「收集」任务：目标物任务（parentId 为 null）或材料子任务。
     *
     * @param multiCandidate 该材料是否为 tag 多候选输入（决定是否附加说明 description）
     */
    private static JsonObject collectTask(String id, String itemId, int count, String parentId, boolean multiCandidate) {
        JsonObject task = new JsonObject();
        task.addProperty("id", id);
        if (parentId != null) {
            task.addProperty("parentId", parentId);
        }
        task.addProperty("title", I18n.get("gui.jei_todolist.task.collect", "[item:" + itemId + "]", count));
        if (multiCandidate) {
            task.addProperty("description", I18n.get("gui.jei_todolist.task.tag_note"));
        }
        JsonObject trigger = new JsonObject();
        trigger.addProperty("type", "ITEM_COLLECT");
        trigger.addProperty("target", itemId);
        trigger.addProperty("targetCount", count);
        task.add("trigger", trigger);
        return task;
    }

    /**
     * 解析一组槽位：取第一个非空的展示物品，并统计该槽候选物品数（按物品 ID 去重）。
     */
    private static SlotItem resolveSlot(List<IRecipeSlotView> slotViews) {
        for (IRecipeSlotView view : slotViews) {
            List<ItemStack> all = view.getItemStacks().toList();
            ItemStack displayed = view.getDisplayedItemStack()
                .orElseGet(() -> all.isEmpty() ? ItemStack.EMPTY : all.get(0));
            if (!displayed.isEmpty()) {
                long candidates = all.stream()
                    .map(s -> BuiltInRegistries.ITEM.getKey(s.getItem()).toString())
                    .distinct()
                    .count();
                return new SlotItem(displayed, (int) candidates);
            }
        }
        return new SlotItem(ItemStack.EMPTY, 0);
    }

    /**
     * 物品栈 → 资源 ID 字符串（如 minecraft:iron_ingot）。
     */
    private static String itemId(ItemStack stack) {
        ResourceLocation key = BuiltInRegistries.ITEM.getKey(stack.getItem());
        return key.toString();
    }

    /**
     * 饱和乘法：count × multiplier 用 long 运算，超出 int 正数上限时钳制为 Integer.MAX_VALUE。
     */
    private static int saturatedMultiply(int count, int multiplier) {
        long product = (long) count * (long) multiplier;
        return (int) Math.min(product, Integer.MAX_VALUE);
    }
}
