package com.todolist.jei.bridge;

import com.todolist.jei.generate.RecipeTaskJsonBuilder;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.toasts.SystemToast;
import net.minecraft.network.chat.Component;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;

/**
 * 投递层：把任务导入 JSON 送抵 todoList 主模组。
 *
 * <p>主通道（首选）：主模组导入网络包。调用 {@link MainModSupport#requestImport}，
 * 由服务端落库并回执 {@link ImportOutcome}，结果以系统 Toast 提示。该通道不检查命令权限，
 * 适用非作弊单人、专用服与局域网客机。</p>
 *
 * <p>兜底通道（主模组缺席、版本不含导入包或通道不可用）：固定单文件覆盖写
 * {@code config/jei_todolist/import.json}，单人 / 局域网主机直发 {@code /todo import} 命令，
 * 否则把完整命令复制进剪贴板。</p>
 */
public final class TodoDelivery {

    /** 日志。 */
    private static final Logger LOGGER = LoggerFactory.getLogger(TodoDelivery.class);

    /** 导出目录名（config/jei_todolist/）。 */
    private static final String EXPORT_DIR = "jei_todolist";

    /** 固定导出文件名：每次生成覆盖写，避免时间戳文件堆积。 */
    private static final String EXPORT_FILE = "import.json";

    /** 主模组 modid（兜底通道的直通检测用）。 */
    private static final String MAIN_MOD_ID = "todolist";

    /** 聊天命令包长度上限（ServerboundChatCommandPacket 256 字符）。 */
    private static final int MAX_COMMAND_LENGTH = 256;

    /** 系统 Toast 的 token：借用 PERIODIC_NOTIFICATION 这一中性 id，避免与原版各专用提示互踩。 */
    private static final SystemToast.SystemToastIds TOAST_TOKEN = SystemToast.SystemToastIds.PERIODIC_NOTIFICATION;

    /** 导入结果码 → 失败原因文案键；未命中时直接展示结果码。 */
    private static final Map<String, String> RECEIPT_REASON_KEYS = Map.of(
        "validation_failed", "gui.jei_todolist.import.reason.validation_failed",
        "project_not_found", "gui.jei_todolist.import.reason.project_not_found",
        "project_not_personal", "gui.jei_todolist.import.reason.project_not_personal",
        "project_not_allowed", "gui.jei_todolist.import.reason.project_not_allowed",
        "project_required", "gui.jei_todolist.import.reason.project_required",
        "scope_mismatch", "gui.jei_todolist.import.reason.scope_mismatch",
        "storage_failed", "gui.jei_todolist.import.reason.storage_failed",
        "storage_unavailable", "gui.jei_todolist.import.reason.storage_unavailable",
        "parse_failed", "gui.jei_todolist.import.reason.parse_failed",
        "invalid_request", "gui.jei_todolist.import.reason.invalid_request"
    );

    private TodoDelivery() {
    }

    /**
     * 投递导入 JSON：优先走主模组导入网络包；不可用时回退文件 + 命令通道。
     *
     * @return 投递是否成功（作为按钮按下处理结果）
     */
    public static boolean deliverImportJson(RecipeTaskJsonBuilder.GeneratedImport payload) {
        if (MainModSupport.requestImport(payload.json(), null)) {
            LOGGER.info("[jei_todolist] 已通过主模组导入包提交 {} 条任务", payload.taskCount());
            return true;
        }
        return deliverByCommand(payload);
    }

    /**
     * 兜底投递：覆盖写固定文件；可直通时程序化发送导入命令，否则复制命令进剪贴板。
     */
    private static boolean deliverByCommand(RecipeTaskJsonBuilder.GeneratedImport payload) {
        try {
            Path dir = FabricLoader.getInstance().getConfigDir().resolve(EXPORT_DIR);
            Files.createDirectories(dir);
            Path file = dir.resolve(EXPORT_FILE);
            Files.writeString(file, payload.json(), StandardCharsets.UTF_8);
            String importPath = file.toString().replace('\\', '/');
            String command = "/todo import \"" + importPath + "\"";
            Minecraft minecraft = Minecraft.getInstance();
            if (canAutoImport(minecraft, command)) {
                // sendCommand 接收不带前导斜杠的命令本体；结果由主模组的聊天回显反馈，不再弹 Toast（避免重复提示）
                minecraft.player.connection.sendCommand(command.substring(1));
            } else {
                minecraft.keyboardHandler.setClipboard(command);
                toast("gui.jei_todolist.message.saved", "gui.jei_todolist.message.saved_clip",
                    payload.taskCount());
            }
            return true;
        } catch (IOException e) {
            LOGGER.error("写入 todoList 导入 JSON 失败", e);
            toast("gui.jei_todolist.message.write_failed", null, e.toString());
            return false;
        }
    }

    /**
     * 是否可程序化直发导入命令：单人 / 局域网主机（集成服务端在同一 JVM，能读客户端本地文件）
     * 且主模组在场、玩家就绪、命令长度不超聊天命令包上限。专用服读不到客户端本地文件，走兜底。
     */
    private static boolean canAutoImport(Minecraft minecraft, String command) {
        return minecraft.getSingleplayerServer() != null
            && FabricLoader.getInstance().isModLoaded(MAIN_MOD_ID)
            && minecraft.player != null
            && command.length() <= MAX_COMMAND_LENGTH;
    }

    /**
     * 处理主模组导入回执：成功提示导入条数，失败按结果码提示原因。
     *
     * @param outcome 导入回执
     */
    public static void onImportReceipt(ImportOutcome outcome) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft == null || outcome == null) {
            return;
        }
        if (outcome.success()) {
            toast("gui.jei_todolist.message.import_success", null, outcome.total());
            return;
        }
        LOGGER.warn("[jei_todolist] 导入失败 code={} errors={}", outcome.code(), outcome.errors());
        SystemToast failure = SystemToast.multiline(
            minecraft,
            TOAST_TOKEN,
            Component.translatable("gui.jei_todolist.message.import_failed"),
            reasonFor(outcome.code())
        );
        minecraft.getToasts().addToast(failure);
    }

    /**
     * 结果码 → 本地化失败原因；未知结果码原样展示，便于排查。
     */
    private static Component reasonFor(String code) {
        String key = code == null ? null : RECEIPT_REASON_KEYS.get(code);
        if (key != null) {
            return Component.translatable(key);
        }
        return Component.translatable("gui.jei_todolist.import.reason.unknown", code == null ? "" : code);
    }

    /**
     * 提示当前配方没有产物物品。
     */
    public static void notifyNoOutput() {
        toast("gui.jei_todolist.message.no_output", null);
    }

    /**
     * 弹出原版系统 Toast（右上角，渲染在 Screen 之上、自动消失、不进聊天记录）。
     *
     * @param lineKey 第二行文案键；为 null 时只显示标题行
     */
    private static void toast(String titleKey, String lineKey, Object... args) {
        Component title = Component.translatable(titleKey, args);
        SystemToast toast = lineKey == null
            ? new SystemToast(TOAST_TOKEN, title, null)
            : SystemToast.multiline(Minecraft.getInstance(), TOAST_TOKEN,
                title, Component.translatable(lineKey));
        Minecraft.getInstance().getToasts().addToast(toast);
    }
}
