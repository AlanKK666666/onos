package org.onosproject.net.flow;

import org.onosproject.core.ApplicationId;
import org.onosproject.net.DeviceId;

import java.util.List;
import java.util.function.Function;

/**
 * FlowRuleDatabaseService
 *
 * @author puhaiyang
 */
public interface FlowRuleDatabaseService {
    /**
     * addFlowEntry
     *
     * @param rule rule
     */
    void addFlowEntry(FlowEntry rule);

    /**
     * removeFlowEntry
     *
     * @param rule rule
     * @return FlowEntry
     */
    FlowEntry removeFlowEntry(FlowEntry rule);

    /**
     * getFlowEntry
     *
     * @param deviceId deviceId
     * @param tableId  tableId
     * @param flowId   flowId
     * @return FlowEntry
     */
    FlowEntry getFlowEntry(DeviceId deviceId, TableId tableId, FlowId flowId);

    /**
     * updateFlowEntryState
     *
     * @param deviceId deviceId
     * @param tableId  tableId
     * @param flowId   flowId
     * @param state    state
     * @return modify count
     */
    long updateFlowEntryState(DeviceId deviceId, TableId tableId, FlowId flowId, FlowEntry.FlowEntryState state);

    /**
     * updateFlowEntryStateWithErr
     *
     * @param deviceId deviceId
     * @param tableId  tableId
     * @param flowId   flowId
     * @param state    state
     * @param errType  errType
     * @param errCode  errCode
     * @return long
     */
    long updateFlowEntryStateWithErr(DeviceId deviceId, TableId tableId, FlowId flowId, FlowEntry.FlowEntryState state, Integer errType, Integer errCode);

    /**
     * countByDeviceId
     *
     * @param deviceId deviceId
     * @return count
     */
    long countByDeviceId(DeviceId deviceId);

    /**
     * getFlowEntries
     *
     * @param deviceId deviceId
     * @return FlowEntries
     */
    List<FlowEntry> getFlowEntries(DeviceId deviceId);

    /**
     * removeFlowEntryByAppid
     *
     * @param deviceId deviceId
     * @param appId    appId
     * @return void
     */
    Void removeFlowEntryByAppid(DeviceId deviceId, ApplicationId appId);

    /**
     * dropByDeviceId
     *
     * @param deviceId deviceId
     */
    void dropByDeviceId(DeviceId deviceId);

    /**
     * countByDeviceidTableid
     *
     * @param deviceId deviceId
     * @param tableId  tableId
     * @return count
     */
    long countByDeviceidTableid(DeviceId deviceId, TableId tableId);

    /**
     * 注册序列化器
     *
     * @param function function
     */
    void registerEncoder(Function<Object, byte[]> function);

    /**
     * 注册反序列化器
     *
     * @param function function
     */
    void registerDecoder(Function<byte[], Object> function);

    /**
     * 获取数据库的所有flowRule
     *
     * @return  返回数据库中所有设备的flowRule列表
     */
    List<FlowEntry> getFlowEntrys();
}
