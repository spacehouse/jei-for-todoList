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

/**
 * 投递层：把任务导入 JSON 送抵 todoList 主模组（C 双通道设计）。
 *
 * <p>直通模式（单人 / 局域网主机 + 主模组在场）：固定单文件覆盖写 {@code config/jei_todolist/import.json}
 * 后，客户端程序化直发 {@code /todo import} 命令包（等价玩家敲命令，不经过聊天框），任务直接落库，
 * Toast 提示「已自动导入」。</p>
 *
 * <p>兜底模式（未检测到主模组 / 专用服）：完整导入命令复制进系统剪贴板，由玩家自行粘贴执行。
 * 两种模式都以原版系统 Toast 弹出提示（右上角，渲染在 Screen 之上、自动消失、不进聊天记录）。</p>
 *
 * <p>提示路径统一为正斜杠并带引号：brigadier 的 string() 参数把 {@code \} 当转义序列
 * （{@code \M} 之类直接报错），带空格路径必须加引号，{@code /} 则 Path.of 原生接受。</p>
 */
public final class TodoDelivery {

    /** 日志。 */
    private static final Logger LOGGER = LoggerFactory.getLogger(TodoDelivery.class);

    /** 导出目录名（config/jei_todolist/）。 */
    private static final String EXPORT_DIR = "jei_todolist";

    /** 固定导出文件名：每次生成覆盖写，避免时间戳文件堆积。 */
    private static final String EXPORT_FILE = "import.json";

    /** 主模组 modid（直通模式检测用）。 */
    private static final String MAIN_MOD_ID = "todolist";

    /** 聊天命令包长度上限（ServerboundChatCommandPacket 256 字符）。 */
    private static final int MAX_COMMAND_LENGTH = 256;

    /** 系统 Toast 的 token：借用 PERIODIC_NOTIFICATION 这一中性 id，避免与原版各专用提示互踩。 */
    private static final SystemToast.SystemToastIds TOAST_TOKEN = SystemToast.SystemToastIds.PERIODIC_NOTIFICATION;

    private TodoDelivery() {
    }

    /**
     * 投递导入 JSON：覆盖写固定文件；可直通时程序化发送导入命令，否则复制命令进剪贴板兜底。
     *
     * @return 投递是否成功（作为按钮按下处理结果）
     */
    public static boolean deliverImportJson(RecipeTaskJsonBuilder.GeneratedImport payload) {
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
                toast("gui.jei_todolist.message.saved", "gui.jei_todolist.message.saved_clip", payload.taskCount());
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
