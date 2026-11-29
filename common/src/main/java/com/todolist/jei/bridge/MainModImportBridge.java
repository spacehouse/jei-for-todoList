package com.todolist.jei.bridge;

import java.util.function.Consumer;

/**
 * 主模组导入 API 的隔离桥：本类直接引用主模组类型，只允许在主模组存在时加载。
 *
 * <p>调用方必须先经 {@link MainModSupport#isPresent()} 判定；未安装主模组时不要触碰本类，
 * 否则会触发 {@code NoClassDefFoundError}。所有入口都兜底捕获 {@link Throwable}，
 * 避免主模组 API 变化或通道缺失拖垮附属。</p>
 */
final class MainModImportBridge {

    /**
     * 工具类不允许实例化。
     */
    private MainModImportBridge() {
    }

    /**
     * 当前客户端与服务端是否具备导入通道。
     */
    static boolean isAvailable() {
        try {
            return com.todolist.client.ClientImportSupport.isAvailable();
        } catch (Throwable throwable) {
            return false;
        }
    }

    /**
     * 发送导入请求。
     *
     * @param json            导入文档 JSON 文本
     * @param projectSelector 目标项目选择器，null 表示按服务端默认规则
     * @return 请求已交给平台发送时返回 true
     */
    static boolean requestImport(String json, String projectSelector) {
        try {
            return com.todolist.client.ClientImportSupport.requestImport(json, projectSelector);
        } catch (Throwable throwable) {
            return false;
        }
    }

    /**
     * 注册回执监听，并转换为主模组无关的 {@link ImportOutcome}。
     */
    static void addReceiptListener(Consumer<ImportOutcome> listener) {
        com.todolist.client.ClientImportSupport.addReceiptListener(receipt ->
            listener.accept(new ImportOutcome(
                receipt.success(), receipt.code(), receipt.projectId(),
                receipt.total(), receipt.parentCount(), receipt.subtaskCount(), receipt.errors())));
    }
}
