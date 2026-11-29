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
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.ItemStack;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * 配方布局 → 任务导入格式（JSON）构建器。
 *
 * <p>语义沿用主模组材料反推已定稿规则（feat-material-task-generation.md §0.3）：
 * MVP 为「单条配方」粒度——目标物与其直接材料各生成一条「收集」任务，
 * 全部挂 ITEM_COLLECT 触发器（E12 一律收集语义），标题用 {@code [item:...]} markup 渲染物品。</p>
 *
 * <p>目标写法与主模组 {@code TriggerTarget} 一致：tag 输入写 {@code #namespace:path}，
 * 带 NBT 的物品按配方给出的变体写 {@code namespace:path{nbt}}（不筛选 NBT 键），
 * 其余写裸物品 ID。tag 目标需要主模组 1.4.4 及以上（触发器与标题 markup 同时支持）。</p>
 */
public final class RecipeTaskJsonBuilder {

    /** 导入格式版本号（feat-task-import-format.md v1/v2 均接受 v1 文档）。 */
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
     * 单个槽位的解析结果：触发器目标串、单次配方消耗 / 产出数量、候选物品数、是否为 tag 目标。
     */
    private record SlotTarget(String target, int count, int candidateCount, boolean tagTarget) {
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

        SlotTarget output = resolveSlot(slotsView.getSlotViews(RecipeIngredientRole.OUTPUT), false);
        if (output.target().isEmpty()) {
            return Optional.empty();
        }
        int outputCount = saturatedMultiply(output.count(), multiplier);

        // 直接材料：按目标串跨槽位合并求和（tag 目标与变体目标分别成键），
        // 并记录该目标是否存在多候选（非 tag 的多候选仍是所见即所得的提示场景）
        Map<String, Integer> materials = new LinkedHashMap<>();
        Map<String, Boolean> multiCandidate = new LinkedHashMap<>();
        for (IRecipeSlotView slot : slotsView.getSlotViews(RecipeIngredientRole.INPUT)) {
            SlotTarget input = resolveSlot(List.of(slot), true);
            if (input.target().isEmpty()) {
                continue;
            }
            materials.merge(input.target(), input.count(), Integer::sum);
            multiCandidate.merge(input.target(), !input.tagTarget() && input.candidateCount() > 1,
                (oldValue, newValue) -> oldValue || newValue);
        }

        JsonObject root = new JsonObject();
        root.addProperty("formatVersion", FORMAT_VERSION);
        JsonArray tasks = new JsonArray();
        tasks.add(collectTask("target", output.target(), outputCount, null, false));
        int index = 0;
        for (Map.Entry<String, Integer> entry : materials.entrySet()) {
            if (tasks.size() >= MAX_TASKS) {
                break;
            }
            String id = "m" + index++;
            boolean multi = Boolean.TRUE.equals(multiCandidate.get(entry.getKey()));
            tasks.add(collectTask(id, entry.getKey(), saturatedMultiply(entry.getValue(), multiplier),
                "target", multi));
        }
        root.add("tasks", tasks);
        return Optional.of(new GeneratedImport(GSON.toJson(root), tasks.size()));
    }

    /**
     * 构建一条「收集」任务：目标物任务（parentId 为 null）或材料子任务。
     *
     * @param target         触发器目标串（裸 ID / #tag / id{nbt}）
     * @param multiCandidate 是否为非 tag 的多候选输入（决定是否附加说明 description）
     */
    private static JsonObject collectTask(String id, String target, int count, String parentId,
                                          boolean multiCandidate) {
        JsonObject task = new JsonObject();
        task.addProperty("id", id);
        if (parentId != null) {
            task.addProperty("parentId", parentId);
        }
        task.addProperty("title", I18n.get("gui.jei_todolist.task.collect", "[item:" + target + "]", count));
        if (multiCandidate) {
            task.addProperty("description", I18n.get("gui.jei_todolist.task.tag_note"));
        }
        JsonObject trigger = new JsonObject();
        trigger.addProperty("type", "ITEM_COLLECT");
        trigger.addProperty("target", target);
        trigger.addProperty("targetCount", count);
        task.add("trigger", trigger);
        return task;
    }

    /**
     * 解析一组槽位：tag 槽位（allowTag 时）优先取标签目标，否则取第一个非空展示物品，
     * 带 NBT 时拼成 {@code id{nbt}} 变体目标。
     *
     * @param allowTag 是否允许生成 tag 目标（产物槽位不生成）
     */
    private static SlotTarget resolveSlot(List<IRecipeSlotView> slotViews, boolean allowTag) {
        for (IRecipeSlotView view : slotViews) {
            List<ItemStack> all = view.getItemStacks().toList();
            ItemStack displayed = view.getDisplayedItemStack()
                .orElseGet(() -> all.isEmpty() ? ItemStack.EMPTY : all.get(0));
            if (allowTag) {
                Optional<TagKey<?>> tagKey = view.getTagKey();
                if (tagKey.isPresent() && tagKey.get().registry().equals(Registries.ITEM)) {
                    int count = displayed.isEmpty() ? 1 : displayed.getCount();
                    return new SlotTarget("#" + tagKey.get().location(), count, all.size(), true);
                }
            }
            if (!displayed.isEmpty()) {
                long candidates = all.stream()
                    .map(stack -> BuiltInRegistries.ITEM.getKey(stack.getItem()).toString())
                    .distinct()
                    .count();
                return new SlotTarget(targetOf(displayed), displayed.getCount(), (int) candidates, false);
            }
        }
        return new SlotTarget("", 0, 0, false);
    }

    /**
     * 物品栈 → 触发器目标串：无 NBT 时为裸资源 ID，有 NBT 时按配方给出的变体拼上 SNBT。
     */
    private static String targetOf(ItemStack stack) {
        String id = itemId(stack);
        var tag = stack.getTag();
        return tag == null || tag.isEmpty() ? id : id + tag.toString();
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
