package com.todolist.jei.generate;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.todolist.jei.generate.RecipeImportDocumentBuilder.BuiltDocument;
import com.todolist.jei.generate.RecipeImportDocumentBuilder.SlotSnapshot;
import com.todolist.jei.generate.RecipeImportDocumentBuilder.TextProvider;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

/**
 * {@link RecipeImportDocumentBuilder} 的离线自测入口（无外部测试框架与 MC 运行时依赖）。
 *
 * <p>覆盖：空产出、同物品合并、饱和加法与饱和乘法、tag 与组件变体目标判定、
 * 非标签多候选说明与 500 条单批上限。</p>
 */
public final class RecipeImportDocumentBuilderTestMain {

    /** 确定性文案提供者：避免依赖 MC 客户端语言文件。 */
    private static final TextProvider TEST_TEXTS = new TextProvider() {
        /**
         * 返回确定性的收集任务标题。
         */
        @Override
        public String collectTitle(String itemMarkup, int count) {
            return "Collect " + itemMarkup + " x" + count;
        }

        /**
         * 返回确定性的多候选材料说明。
         */
        @Override
        public String multiCandidateNote() {
            return "MULTI_CANDIDATE_NOTE";
        }
    };

    /**
     * 工具类不允许实例化。
     */
    private RecipeImportDocumentBuilderTestMain() {
    }

    /**
     * 顺序执行全部离线测试用例；任一断言失败即抛出异常并以非零退出码结束。
     */
    public static void main(String[] args) {
        testEmptyOutputReturnsEmpty();
        testMergeSameItemAndMultiplier();
        testTagInputAndOutputIgnoresTag();
        testVariantTargetsAndEmptyVariantNormalization();
        testMultiCandidateDescriptionRules();
        testSaturatedArithmeticAndMultiplierFloor();
        testMaxTasksLimit500();
        System.out.println("[PASS] RecipeImportDocumentBuilderTestMain: 7/7 tests passed");
    }

    /**
     * 校验产出槽为空或不含有效物品时返回 empty。
     */
    private static void testEmptyOutputReturnsEmpty() {
        Optional<BuiltDocument> none = RecipeImportDocumentBuilder.build(
            List.of(),
            List.of(itemSlot("minecraft:oak_planks", 8)),
            1,
            TEST_TEXTS
        );
        assertTrue(none.isEmpty(), "空产出列表应返回 empty");

        Optional<BuiltDocument> zeroCount = RecipeImportDocumentBuilder.build(
            List.of(new SlotSnapshot(null, "minecraft:chest", null, 0, 1)),
            List.of(itemSlot("minecraft:oak_planks", 8)),
            1,
            TEST_TEXTS
        );
        assertTrue(zeroCount.isEmpty(), "数量为 0 的产出槽应返回 empty");
    }

    /**
     * 校验跨槽位同物品合并（E11）、插入保序与倍率乘法。
     */
    private static void testMergeSameItemAndMultiplier() {
        List<SlotSnapshot> outputs = List.of(
            new SlotSnapshot(null, null, null, 0, 0),
            itemSlot("minecraft:torch", 4)
        );
        List<SlotSnapshot> inputs = List.of(
            itemSlot("minecraft:coal", 1),
            new SlotSnapshot(null, null, null, 0, 0),
            itemSlot("minecraft:stick", 1),
            itemSlot("minecraft:coal", 2)
        );

        BuiltDocument doc = RecipeImportDocumentBuilder.build(outputs, inputs, 3, TEST_TEXTS)
            .orElseThrow(() -> new AssertionError("应生成有效导入文档"));
        assertEquals(3, doc.taskCount(), "应包含 1 条目标 + 2 种材料");

        JsonObject root = JsonParser.parseString(doc.json()).getAsJsonObject();
        assertEquals(RecipeImportDocumentBuilder.FORMAT_VERSION, root.get("formatVersion").getAsInt(), "格式版本应为 1");

        JsonArray tasks = root.getAsJsonArray("tasks");
        assertEquals(3, tasks.size(), "tasks 数组长度应为 3");

        JsonObject target = tasks.get(0).getAsJsonObject();
        assertEquals("target", target.get("id").getAsString(), "首条任务 ID 应为 target");
        assertTrue(!target.has("parentId"), "目标任务不应有 parentId");
        assertTrue(!target.has("description"), "目标任务不应有 description");
        assertEquals("Collect [item:minecraft:torch] x12", target.get("title").getAsString(), "目标标题应乘以倍率");
        assertTrigger(target, "minecraft:torch", 12);

        JsonObject m0 = tasks.get(1).getAsJsonObject();
        assertEquals("m0", m0.get("id").getAsString(), "首条材料 ID 应为 m0");
        assertEquals("target", m0.get("parentId").getAsString(), "材料 parentId 应为 target");
        assertEquals("Collect [item:minecraft:coal] x9", m0.get("title").getAsString(), "煤炭跨槽位合计 3 x 3 = 9");
        assertTrigger(m0, "minecraft:coal", 9);

        JsonObject m1 = tasks.get(2).getAsJsonObject();
        assertEquals("m1", m1.get("id").getAsString(), "第二条材料 ID 应为 m1");
        assertTrigger(m1, "minecraft:stick", 3);
    }

    /**
     * 校验输入槽物品标签生成 #tag 且不附多候选说明；输出槽忽略标签只取展示物品。
     */
    private static void testTagInputAndOutputIgnoresTag() {
        List<SlotSnapshot> outputs = List.of(
            new SlotSnapshot("minecraft:chests", "minecraft:chest", null, 1, 3)
        );
        List<SlotSnapshot> inputs = List.of(
            new SlotSnapshot("minecraft:planks", "minecraft:oak_planks", null, 1, 8),
            new SlotSnapshot("minecraft:planks", null, null, 0, 8),
            new SlotSnapshot("minecraft:planks", "minecraft:birch_planks", null, 6, 8)
        );

        BuiltDocument doc = RecipeImportDocumentBuilder.build(outputs, inputs, 2, TEST_TEXTS)
            .orElseThrow(() -> new AssertionError("应生成有效导入文档"));
        assertEquals(2, doc.taskCount(), "同类 tag 跨槽应合并为 1 条材料任务");

        JsonArray tasks = JsonParser.parseString(doc.json()).getAsJsonObject().getAsJsonArray("tasks");
        JsonObject target = tasks.get(0).getAsJsonObject();
        assertTrigger(target, "minecraft:chest", 2);

        JsonObject m0 = tasks.get(1).getAsJsonObject();
        assertTrue(!m0.has("description"), "tag 目标不应附加 tag_note 说明");
        assertEquals("Collect [item:#minecraft:planks] x16", m0.get("title").getAsString(),
            "tag 标题应使用 [item:#tag] 且空展示槽按数量 1 计入（1+1+6=8, x2=16）");
        assertTrigger(m0, "#minecraft:planks", 16);
    }

    /**
     * 校验组件变体保留 {@code id[组件=SNBT]}、不同变体独立成键，以及空变体归约为裸 ID。
     */
    private static void testVariantTargetsAndEmptyVariantNormalization() {
        assertEquals("minecraft:iron_ingot",
            RecipeImportDocumentBuilder.formatItemTarget("minecraft:iron_ingot", null), "null 变体应保持裸 ID");
        assertEquals("minecraft:iron_ingot",
            RecipeImportDocumentBuilder.formatItemTarget("minecraft:iron_ingot", ""), "空串变体应保持裸 ID");
        assertEquals("minecraft:iron_ingot",
            RecipeImportDocumentBuilder.formatItemTarget("minecraft:iron_ingot", "{}"), "空复合包裹应保持裸 ID");
        assertEquals("minecraft:iron_ingot",
            RecipeImportDocumentBuilder.formatItemTarget("minecraft:iron_ingot", "[]"), "空组件包裹应保持裸 ID");

        String healingVariant = "[minecraft:potion_contents={potion:\"minecraft:healing\"}]";
        String awkwardVariant = "[minecraft:potion_contents={potion:\"minecraft:awkward\"}]";
        List<SlotSnapshot> outputs = List.of(
            new SlotSnapshot(null, "minecraft:potion", healingVariant, 1, 1)
        );
        List<SlotSnapshot> inputs = List.of(
            new SlotSnapshot(null, "minecraft:potion", awkwardVariant, 1, 1),
            new SlotSnapshot(null, "minecraft:potion", awkwardVariant, 2, 1),
            new SlotSnapshot(null, "minecraft:potion", "[]", 1, 1),
            itemSlot("minecraft:glistering_melon_slice", 1)
        );

        BuiltDocument doc = RecipeImportDocumentBuilder.build(outputs, inputs, 1, TEST_TEXTS)
            .orElseThrow(() -> new AssertionError("应生成有效导入文档"));
        assertEquals(4, doc.taskCount(), "不同组件变体与裸物品应分别成键");

        JsonArray tasks = JsonParser.parseString(doc.json()).getAsJsonObject().getAsJsonArray("tasks");
        assertTrigger(tasks.get(0).getAsJsonObject(), "minecraft:potion" + healingVariant, 1);
        assertEquals("Collect [item:minecraft:potion" + healingVariant + "] x1",
            tasks.get(0).getAsJsonObject().get("title").getAsString(), "目标标题应完整保留变体且不 HTML 转义");
        assertTrigger(tasks.get(1).getAsJsonObject(), "minecraft:potion" + awkwardVariant, 3);
        assertTrigger(tasks.get(2).getAsJsonObject(), "minecraft:potion", 1);
        assertTrigger(tasks.get(3).getAsJsonObject(), "minecraft:glistering_melon_slice", 1);
    }

    /**
     * 校验非标签多候选输入的说明文案规则：任一合并槽位多候选即附 description，单候选不附。
     */
    private static void testMultiCandidateDescriptionRules() {
        List<SlotSnapshot> outputs = List.of(itemSlot("minecraft:furnace", 1));
        List<SlotSnapshot> inputs = List.of(
            new SlotSnapshot(null, "minecraft:cobblestone", null, 4, 1),
            new SlotSnapshot(null, "minecraft:cobblestone", null, 4, 3),
            new SlotSnapshot(null, "minecraft:iron_ingot", null, 1, 1)
        );

        BuiltDocument doc = RecipeImportDocumentBuilder.build(outputs, inputs, 1, TEST_TEXTS)
            .orElseThrow(() -> new AssertionError("应生成有效导入文档"));
        JsonArray tasks = JsonParser.parseString(doc.json()).getAsJsonObject().getAsJsonArray("tasks");

        JsonObject cobble = tasks.get(1).getAsJsonObject();
        assertTrigger(cobble, "minecraft:cobblestone", 8);
        assertTrue(cobble.has("description"), "含多候选槽位时应附加 description");
        assertEquals("MULTI_CANDIDATE_NOTE", cobble.get("description").getAsString(), "说明文案应来自 TextProvider");

        JsonObject iron = tasks.get(2).getAsJsonObject();
        assertTrue(!iron.has("description"), "单候选材料不应附加 description");
    }

    /**
     * 校验饱和加法、饱和乘法防溢出，以及非法倍率（<=0）按 1 兜底。
     */
    private static void testSaturatedArithmeticAndMultiplierFloor() {
        assertEquals(Integer.MAX_VALUE,
            RecipeImportDocumentBuilder.saturatedAdd(Integer.MAX_VALUE - 5, 100), "饱和加法应钳制到 Integer.MAX_VALUE");
        assertEquals(Integer.MAX_VALUE,
            RecipeImportDocumentBuilder.saturatedMultiply(64, 99_999_999), "大倍率乘法应钳制到 Integer.MAX_VALUE");
        assertEquals(0,
            RecipeImportDocumentBuilder.saturatedMultiply(-5, 10), "负乘积应钳制到 0");

        List<SlotSnapshot> outputs = List.of(itemSlot("minecraft:gold_block", 64));
        List<SlotSnapshot> inputs = List.of(
            itemSlot("minecraft:gold_ingot", Integer.MAX_VALUE - 10),
            itemSlot("minecraft:gold_ingot", 100)
        );
        BuiltDocument overflowDoc = RecipeImportDocumentBuilder.build(outputs, inputs, 99_999_999, TEST_TEXTS)
            .orElseThrow(() -> new AssertionError("应生成有效导入文档"));
        JsonArray overflowTasks = JsonParser.parseString(overflowDoc.json()).getAsJsonObject().getAsJsonArray("tasks");
        assertTrigger(overflowTasks.get(0).getAsJsonObject(), "minecraft:gold_block", Integer.MAX_VALUE);
        assertTrigger(overflowTasks.get(1).getAsJsonObject(), "minecraft:gold_ingot", Integer.MAX_VALUE);

        BuiltDocument zeroMultiplierDoc = RecipeImportDocumentBuilder.build(
            List.of(itemSlot("minecraft:stick", 4)),
            List.of(itemSlot("minecraft:oak_planks", 2)),
            0,
            TEST_TEXTS
        ).orElseThrow(() -> new AssertionError("倍率 0 应回退按 1 构建"));
        JsonArray floorTasks = JsonParser.parseString(zeroMultiplierDoc.json()).getAsJsonObject().getAsJsonArray("tasks");
        assertTrigger(floorTasks.get(0).getAsJsonObject(), "minecraft:stick", 4);
        assertTrigger(floorTasks.get(1).getAsJsonObject(), "minecraft:oak_planks", 2);
    }

    /**
     * 校验单批 500 条任务上限（1 条目标任务 + 最多 499 条材料子任务）。
     */
    private static void testMaxTasksLimit500() {
        List<SlotSnapshot> inputs = new ArrayList<>();
        for (int i = 0; i < 520; i++) {
            inputs.add(itemSlot("example:item_" + i, 1));
        }

        BuiltDocument doc = RecipeImportDocumentBuilder.build(
            List.of(itemSlot("example:mega_output", 1)),
            inputs,
            1,
            TEST_TEXTS
        ).orElseThrow(() -> new AssertionError("应生成有效导入文档"));

        assertEquals(RecipeImportDocumentBuilder.MAX_TASKS, doc.taskCount(), "总任务数应截断至 500");
        JsonArray tasks = JsonParser.parseString(doc.json()).getAsJsonObject().getAsJsonArray("tasks");
        assertEquals(500, tasks.size(), "tasks 数组应恰好包含 500 条");
        assertEquals("target", tasks.get(0).getAsJsonObject().get("id").getAsString(), "第 0 条应为 target");
        assertEquals("m0", tasks.get(1).getAsJsonObject().get("id").getAsString(), "第 1 条应为 m0");
        assertEquals("m498", tasks.get(499).getAsJsonObject().get("id").getAsString(), "末条应为 m498");
        assertTrigger(tasks.get(499).getAsJsonObject(), "example:item_498", 1);
    }

    /**
     * 构造普通单候选物品槽位快照。
     */
    private static SlotSnapshot itemSlot(String itemId, int count) {
        return new SlotSnapshot(null, itemId, null, count, 1);
    }

    /**
     * 断言任务对象的 ITEM_COLLECT 触发器目标与目标数量。
     */
    private static void assertTrigger(JsonObject task, String expectedTarget, int expectedCount) {
        JsonObject trigger = task.getAsJsonObject("trigger");
        assertEquals("ITEM_COLLECT", trigger.get("type").getAsString(), "触发器类型应为 ITEM_COLLECT");
        assertEquals(expectedTarget, trigger.get("target").getAsString(), "触发器目标不匹配");
        assertEquals(expectedCount, trigger.get("targetCount").getAsInt(), "触发器数量不匹配");
    }

    /**
     * 断言条件为真。
     */
    private static void assertTrue(boolean condition, String message) {
        if (!condition) {
            throw new AssertionError(message);
        }
    }

    /**
     * 断言两值相等。
     */
    private static void assertEquals(Object expected, Object actual, String message) {
        if (!Objects.equals(expected, actual)) {
            throw new AssertionError(message + " (expected=" + expected + ", actual=" + actual + ")");
        }
    }
}
