package nnnmc.seanet.tempflowrule.initial;

import org.onosproject.net.DeviceId;

/**
 * @author puhaiyang
 * @since 2022/12/19 14:41
 * TableInitial
 */
public interface TableInitial {
    /**
     * 指令块初始化
     */
    void initInstructionBlock(DeviceId deviceId);

    /**
     * 流表初始化
     */
    void initTable(DeviceId deviceId);

    /**
     * 表项初始化
     */
    void initTableEntries(DeviceId deviceId);
}
