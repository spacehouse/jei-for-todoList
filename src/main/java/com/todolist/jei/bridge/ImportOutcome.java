package com.todolist.jei.bridge;

import java.util.List;

/**
 * 与主模组解耦的导入回执：只保留附属需要的字段。
 *
 * <p>主模组的 {@code TaskImportPackets.Receipt} 是 record，直接引用会让主模组缺席时
 * 类加载失败；这里转换成本地类型，外层代码只依赖本类。</p>
 *
 * @param success      是否成功
 * @param code         机器可读结果码（主模组协议定义）
 * @param projectId    实际落库的目标项目 ID，未分组时为 null
 * @param total        导入任务总数
 * @param parentCount  顶层任务数
 * @param subtaskCount 子任务数
 * @param errors       技术格式错误明细
 */
public record ImportOutcome(boolean success,
                            String code,
                            String projectId,
                            int total,
                            int parentCount,
                            int subtaskCount,
                            List<String> errors) {
}
