package com.todolist.jei.generate;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * 任务导入文档（JSON v1）纯逻辑构建器：不依赖 Minecraft 或 JEI 运行时，可直接离线单测。
 *
 * <p>负责将配方槽位快照（产出槽与输入槽）按既有规则聚合为 todoList 导入文档：
 * <ul>
 * <li>目标写法：允许标签时优先 {@code #namespace:path}，带变体时为 {@code id[变体]}（1.21 线组件语法），其余裸 ID；</li>
 * <li>材料合并：按目标串跨槽位保序合并求和（E11 语义），全部生成 {@code ITEM_COLLECT}（E12 语义）；</li>
 * <li>多候选提示：仅对非标签且多候选的输入槽附加说明文案；</li>
 * <li>安全边界：数量加法与倍率乘法均为饱和运算（钳制至 {@code Integer.MAX_VALUE}），单批上限 500 条。</li>
 * </ul></p>
 */
public final class RecipeImportDocumentBuilder {

    /** 导入格式版本号（主模组 v1/v2 导入器均接受 v1 文档）。 */
    public static final int FORMAT_VERSION = 1;

    /** 导入格式单批任务上限（含目标任务与材料子任务，与主模组 TaskImporter.MAX_TASKS 一致）。 */
    public static final int MAX_TASKS = 500;

    /** JSON 序列化：禁用 HTML 转义并美化输出，便于人工检查。 */
    private static final Gson GSON = new GsonBuilder().disableHtmlEscaping().setPrettyPrinting().create();

    /**
     * 单个配方槽位的纯数据快照（与 JEI / MC 类型解耦）。
     *
     * @param itemTagId              物品标签 ID（不带前导 #），非物品标签槽位时为 null
     * @param displayedItemId        展示物品资源 ID（如 {@code minecraft:chest}），空槽位为 null 或空串
     * @param displayedVariant       展示物品变体串（含包裹括号，如 {@code [minecraft:potion_contents={potion:"minecraft:healing"}]}），无变体为 null 或空串
     * @param displayedCount         展示物品单次数量，空槽位为 0
     * @param distinctCandidateCount 该槽位内去重后的候选物品种类数
     */
    public record SlotSnapshot(String itemTagId,
                               String displayedItemId,
                               String displayedVariant,
                               int displayedCount,
                               int distinctCandidateCount) {
    }

    /**
     * 槽位解析结果：触发器目标串、单次数量、候选种类数、是否为标签目标。
     *
     * @param target         触发器目标串（空串表示无有效物品）
     * @param count          单次配方消耗 / 产出数量
     * @param candidateCount 候选物品种类数
     * @param tagTarget      是否通过物品标签生成（决定是否省略多候选说明）
     */
    public record SlotTarget(String target, int count, int candidateCount, boolean tagTarget) {
    }

    /**
     * 生成结果：导入 JSON 文本与任务条数。
     *
     * @param json      导入 JSON 文本
     * @param taskCount 本批任务总数（含目标根任务与材料子任务）
     */
    public record BuiltDocument(String json, int taskCount) {
    }

    /**
     * 本地化文案提供者：运行时由 MC {@code I18n} 提供，单测可替换为确定性实现。
     */
    public interface TextProvider {
        /**
         * 格式化单条收集任务标题。
         *
         * @param itemMarkup 物品标记（如 {@code [item:minecraft:chest]}）
         * @param count      收集数量
         * @return 任务标题文本
         */
        String collectTitle(String itemMarkup, int count);

        /**
         * 返回非标签多候选材料的说明文案。
         *
         * @return 说明文本
         */
        String multiCandidateNote();
    }

    /**
     * 工具类不允许实例化。
     */
    private RecipeImportDocumentBuilder() {
    }

    /**
     * 根据产出槽位与输入槽位快照构建导入 JSON。
     *
     * @param outputSlots  产出槽位快照列表（按序取首个有效产出）
     * @param inputSlots   输入槽位快照列表（逐槽解析并按目标串合并）
     * @param multiplier   配方执行倍率（小于 1 时按 1 处理）
     * @param textProvider 标题与说明文案提供者
     * @return 构建结果；无有效产出时返回 empty
     */
    public static Optional<BuiltDocument> build(List<SlotSnapshot> outputSlots,
                                                List<SlotSnapshot> inputSlots,
                                                int multiplier,
                                                TextProvider textProvider) {
        int safeMultiplier = Math.max(1, multiplier);
        SlotTarget output = resolveSlot(outputSlots, false);
        if (output.target().isEmpty()) {
            return Optional.empty();
        }
        int outputCount = saturatedMultiply(output.count(), safeMultiplier);

        // 直接材料：按目标串跨槽位合并求和（tag 目标与变体目标分别成键），
        // 并记录该目标是否存在非标签的多候选输入
        Map<String, Integer> materials = new LinkedHashMap<>();
        Map<String, Boolean> multiCandidate = new LinkedHashMap<>();
        if (inputSlots != null) {
            for (SlotSnapshot slot : inputSlots) {
                SlotTarget input = resolveSlot(List.of(slot), true);
                if (input.target().isEmpty()) {
                    continue;
                }
                materials.merge(input.target(), input.count(), RecipeImportDocumentBuilder::saturatedAdd);
                multiCandidate.merge(input.target(), !input.tagTarget() && input.candidateCount() > 1,
                    (oldValue, newValue) -> oldValue || newValue);
            }
        }

        JsonObject root = new JsonObject();
        root.addProperty("formatVersion", FORMAT_VERSION);
        JsonArray tasks = new JsonArray();
        tasks.add(collectTask("target", output.target(), outputCount, null, false, textProvider));
        int index = 0;
        for (Map.Entry<String, Integer> entry : materials.entrySet()) {
            if (tasks.size() >= MAX_TASKS) {
                break;
            }
            String id = "m" + index++;
            boolean multi = Boolean.TRUE.equals(multiCandidate.get(entry.getKey()));
            tasks.add(collectTask(id, entry.getKey(), saturatedMultiply(entry.getValue(), safeMultiplier),
                "target", multi, textProvider));
        }
        root.add("tasks", tasks);
        return Optional.of(new BuiltDocument(GSON.toJson(root), tasks.size()));
    }

    /**
     * 解析一组槽位快照：允许标签时优先取物品标签目标，否则取第一个非空展示物品。
     *
     * @param slots    槽位快照列表
     * @param allowTag 是否允许生成 {@code #tag} 目标（产物槽位为 false）
     * @return 解析结果；全部无效时返回空目标
     */
    public static SlotTarget resolveSlot(List<SlotSnapshot> slots, boolean allowTag) {
        if (slots == null) {
            return new SlotTarget("", 0, 0, false);
        }
        for (SlotSnapshot slot : slots) {
            if (slot == null) {
                continue;
            }
            if (allowTag && slot.itemTagId() != null && !slot.itemTagId().isEmpty()) {
                int count = slot.displayedCount() > 0 ? slot.displayedCount() : 1;
                return new SlotTarget("#" + slot.itemTagId(), count, slot.distinctCandidateCount(), true);
            }
            if (slot.displayedItemId() != null && !slot.displayedItemId().isEmpty() && slot.displayedCount() > 0) {
                String target = formatItemTarget(slot.displayedItemId(), slot.displayedVariant());
                return new SlotTarget(target, slot.displayedCount(), slot.distinctCandidateCount(), false);
            }
        }
        return new SlotTarget("", 0, 0, false);
    }

    /**
     * 拼装物品触发目标串：无有效变体时返回裸 ID，带非空变体串时返回 {@code id[变体]}。
     *
     * <p>变体串由上层按目标 MC 线的语法整段提供（含包裹括号）；空包裹（{@code "{}"}/{@code "[]"}）
     * 一律归约为裸 ID。</p>
     *
     * @param itemId 物品资源 ID
     * @param variant 变体串（含包裹括号），可为 null / 空串 / {@code "{}"} / {@code "[]"}
     * @return 触发目标串
     */
    public static String formatItemTarget(String itemId, String variant) {
        if (variant == null || variant.isEmpty() || "{}".equals(variant) || "[]".equals(variant)) {
            return itemId;
        }
        return itemId + variant;
    }

    /**
     * 饱和加法：两正数相加超出 int 上限时钳制为 {@link Integer#MAX_VALUE}。
     *
     * @param a 加数 A
     * @param b 加数 B
     * @return 饱和求和结果
     */
    public static int saturatedAdd(int a, int b) {
        long sum = (long) a + (long) b;
        return (int) Math.min(Math.max(sum, 0L), Integer.MAX_VALUE);
    }

    /**
     * 饱和乘法：count × multiplier 用 long 运算，超出 int 正数上限时钳制为 {@link Integer#MAX_VALUE}。
     *
     * @param count      单次数量
     * @param multiplier 倍率
     * @return 饱和乘积
     */
    public static int saturatedMultiply(int count, int multiplier) {
        long product = (long) count * (long) multiplier;
        return (int) Math.min(Math.max(product, 0L), Integer.MAX_VALUE);
    }

    /**
     * 构建单条 ITEM_COLLECT 收集任务 JSON 对象。
     */
    private static JsonObject collectTask(String id, String target, int count, String parentId,
                                          boolean multiCandidate, TextProvider textProvider) {
        JsonObject task = new JsonObject();
        task.addProperty("id", id);
        if (parentId != null) {
            task.addProperty("parentId", parentId);
        }
        task.addProperty("title", textProvider.collectTitle("[item:" + target + "]", count));
        if (multiCandidate) {
            task.addProperty("description", textProvider.multiCandidateNote());
        }
        JsonObject trigger = new JsonObject();
        trigger.addProperty("type", "ITEM_COLLECT");
        trigger.addProperty("target", target);
        trigger.addProperty("targetCount", count);
        task.add("trigger", trigger);
        return task;
    }
}
