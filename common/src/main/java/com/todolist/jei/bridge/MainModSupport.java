package com.todolist.jei.bridge;

import com.todolist.jei.platform.PlatformSupport;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.function.Consumer;

/**
 * 主模组能力探测与调用入口：所有跨模组调用都先做存在性判断，再进入隔离桥。
 *
 * <p>元数据声明的主模组下限是 1.4.4，运行时仍用能力探测而不是版本号：开发构建的版本号可能滞后或超前，
 * 按版本号判断会误判。实际门槛是「能否加载 {@code ClientImportSupport} 且通道可用」。</p>
 */
public final class MainModSupport {

    /** 日志。 */
    private static final Logger LOGGER = LoggerFactory.getLogger(MainModSupport.class);

    /** 主模组 modid。 */
    private static final String MAIN_MOD_ID = "todolist";

    /** 回执监听是否已注册（插件注册阶段只注册一次）。 */
    private static boolean receiptListenerRegistered;

    /**
     * 工具类不允许实例化。
     */
    private MainModSupport() {
    }

    /**
     * 主模组是否已加载。
     */
    public static boolean isPresent() {
        return PlatformSupport.isModLoaded(MAIN_MOD_ID);
    }

    /**
     * 是否可以使用主模组导入通道（主模组在场且通道可用）。
     */
    public static boolean isImportAvailable() {
        if (!isPresent()) {
            return false;
        }
        try {
            return MainModImportBridge.isAvailable();
        } catch (Throwable throwable) {
            LOGGER.warn("[jei_todolist] 主模组导入通道探测失败", throwable);
            return false;
        }
    }

    /**
     * 发送导入请求；不可用时返回 false，由调用方走兜底通道。
     *
     * @param json            导入文档 JSON 文本
     * @param projectSelector 目标项目选择器，null 表示按服务端默认规则
     */
    public static boolean requestImport(String json, String projectSelector) {
        if (!isPresent()) {
            return false;
        }
        try {
            return MainModImportBridge.requestImport(json, projectSelector);
        } catch (Throwable throwable) {
            LOGGER.warn("[jei_todolist] 主模组导入请求发送失败", throwable);
            return false;
        }
    }

    /**
     * 注册导入回执监听（仅注册一次）；主模组缺席时静默跳过。
     *
     * @param listener 回执处理器
     */
    public static void ensureReceiptListener(Consumer<ImportOutcome> listener) {
        if (receiptListenerRegistered || !isPresent()) {
            return;
        }
        try {
            MainModImportBridge.addReceiptListener(listener);
            receiptListenerRegistered = true;
        } catch (Throwable throwable) {
            LOGGER.warn("[jei_todolist] 主模组导入回执监听注册失败", throwable);
        }
    }
}
