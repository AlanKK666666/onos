package org.onosproject.store.flow.impl;

import org.onosproject.net.DeviceId;
import org.onosproject.net.flow.FlowId;
import org.onosproject.net.flow.TableId;

import java.util.Objects;

/**
 * <pre>
 *  flowrule 缓存key定义，由deviceid，tableid，flowid组成
 * <pre/>
 *
 * @author luliangwei
 * @date 2023/12/5
 * @since SeaCentralCtl 1.4.0
 **/
public class FlowRuleCacheKey {

    private DeviceId deviceId;

    private TableId tableId;

    private FlowId flowId;

    public FlowRuleCacheKey(DeviceId deviceId, TableId tableId, FlowId flowId) {
        this.deviceId = deviceId;
        this.tableId = tableId;
        this.flowId = flowId;
    }

    public DeviceId getDeviceId() {
        return deviceId;
    }

    public TableId getTableId() {
        return tableId;
    }

    public FlowId getFlowId() {
        return flowId;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        FlowRuleCacheKey that = (FlowRuleCacheKey) o;
        return deviceId.equals(that.deviceId) && tableId.equals(that.tableId) && flowId.equals(that.flowId);
    }

    @Override
    public int hashCode() {
        return Objects.hash(deviceId, tableId, flowId);
    }
}
