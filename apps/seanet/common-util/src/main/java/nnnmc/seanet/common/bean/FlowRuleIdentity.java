package nnnmc.seanet.common.bean;

import org.onosproject.net.DeviceId;
import org.onosproject.net.flow.FlowId;
import org.onosproject.net.flow.FlowRule;
import org.onosproject.net.flow.TableId;

import java.util.Objects;

/**
 * @author puhaiyang
 * @since 2023/12/05 13:33
 * FlowRuleIdentity,唯一标识一条FlowRule
 */
public class FlowRuleIdentity {
    /**
     * tableId
     */
    private final TableId tableId;
    /**
     * flowId
     */
    private final FlowId flowId;
    /**
     * deviceId
     */
    private final DeviceId deviceId;

    public FlowRuleIdentity(TableId tableId, FlowId flowId, DeviceId deviceId) {
        this.tableId = tableId;
        this.flowId = flowId;
        this.deviceId = deviceId;
    }

    public static FlowRuleIdentity valueOf(FlowRule flowRule) {
        if (flowRule == null) {
            throw new IllegalArgumentException("flowRule can not be null");
        }
        return new FlowRuleIdentity(flowRule.table(), flowRule.id(), flowRule.deviceId());
    }

    public TableId getTableId() {
        return tableId;
    }

    public FlowId getFlowId() {
        return flowId;
    }

    public DeviceId getDeviceId() {
        return deviceId;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        FlowRuleIdentity that = (FlowRuleIdentity) o;
        return Objects.equals(tableId, that.tableId) && Objects.equals(flowId, that.flowId) && Objects.equals(deviceId, that.deviceId);
    }

    @Override
    public int hashCode() {
        return Objects.hash(tableId, flowId, deviceId);
    }

    @Override
    public String toString() {
        return "FlowRuleIdentity{" +
                "tableId=" + tableId +
                ", flowId=" + flowId +
                ", deviceId=" + deviceId +
                '}';
    }
}
