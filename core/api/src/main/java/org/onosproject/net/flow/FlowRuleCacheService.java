package org.onosproject.net.flow;

import org.onosproject.core.ApplicationId;
import org.onosproject.net.DeviceId;
import org.onosproject.net.flow.oldbatch.FlowRuleBatchEvent;
import org.onosproject.net.flow.oldbatch.FlowRuleBatchOperation;
import org.onosproject.store.Store;

import java.util.List;

/**
 * <pre>
 *
 * <pre/>
 *
 * @author luliangwei
 * @date 2024/1/9
 * @since SeaCentralCtl 1.4.0
 **/
public interface FlowRuleCacheService extends Store<FlowRuleBatchEvent, FlowRuleCacheDelegate> {

    /**
     * 获取FlowRule的数量
     *
     * @return  所有的FlowRule数量
     */
    int getFlowRuleCount();

    /**
     * 获取设备上的FlowRule数量
     *
     * @param deviceId  指定设备ID
     * @return  对应设备上的FlowRule数量
     */
    int getFlowRuleCount(DeviceId deviceId);

    /**
     * 获取指定设备上指定状态的FlowRule数量
     *
     * @param deviceId  设备ID
     * @param state     状态
     * @return  获取指定设备上指定状态的FlowRule
     */
    int getFlowRuleCount(DeviceId deviceId, FlowEntry.FlowEntryState state);

    /**
     * 根据FlowRule，获取对应FlowEntry信息
     *
     * @param rule  flowrule
     * @return  flowentry
     */
    FlowEntry getFlowEntry(FlowRule rule);

    /**
     * 查询设备上的FlowEntry信息，并返回一个不可变的列表，列表中的元素都是cache中的副本元素。
     *
     * @param deviceId  设备ID
     * @return  flowEntry列表
     */
    List<FlowEntry> getFlowEntries(DeviceId deviceId);

    /**
     * 批量添加FlowRule到缓存中
     *
     * @param operation     批量操作
     */
    void storeBatch(FlowRuleBatchOperation operation);

    /**
     * 删除flowRule，此时该Flowrule还存在缓存中，但是已经被标记为PENDING_REMOVE状态，异步更新状态到db
     *
     * @param flowRule  待删除的flowrule
     */
    void deleteFlowRule(FlowRule flowRule);

    /**
     * Marks a flow rule as PENDING_ADD during retry.
     * <p>
     * Emits flow_update event if the state is changed
     *
     * 该方法实际没用
     *
     * @param rule the flow rule that is retrying
     * @return flow_updated event, or null if nothing updated
     */
    FlowRuleEvent pendingFlowRule(FlowEntry rule);

    /**
     * web查询使用，不影响业务
     *
     * @param deviceId  设备ID
     * @return  统计信息
     */
    Iterable<TableStatisticsEntry> getTableStatistics(DeviceId deviceId);

    /**
     * 更新统计信息，不影响业务
     *
     * @param deviceId   device identifier
     * @param tableStats list of table statistics
     */
    void updateTableStatistics(DeviceId deviceId, List<TableStatisticsEntry> tableStats);

    /**
     * 实际使用不到，不影响业务
     *
     * @param event flow rule batch event
     */
    void batchOperationComplete(FlowRuleBatchEvent event);

    /**
     * 真实移除缓存中的FlowRule，异步删除db
     *
     * @param flowEntry，删除结果，true-成功；false-失败
     */
    boolean removeFlowRule(FlowEntry flowEntry);

    /**
     * 真实删除缓存中对应设备上的所有Flowntry数据，异步删除db
     *
     * @param deviceId  设备ID
     * @return  删除结果，ture-成功；false-失败
     */
    boolean purgeFlowRule(DeviceId deviceId);

    /**
     * 根据设备ID和应用ID清除缓存中的flowrule，异步删除db
     *
     * @param deviceId  设备ID
     * @param appId     应用id
     * @return  删除结果
     */
    boolean purgeFlowRule(DeviceId deviceId, ApplicationId appId);

    /**
     * 更新flowEntry状态，异步更新db状态
     *
     * @param deviceId  设备ID
     * @param tableId   表ID
     * @param flowId    flowId
     * @param state     状态
     * @return  更新结果
     */
    boolean updateFlowEntryState(DeviceId deviceId, TableId tableId, FlowId flowId, FlowEntry.FlowEntryState state);

    /**
     * 更新flowEntry状态，异步更新db
     *
     * @param deviceId      设备ID
     * @param tableId       表ID
     * @param flowId        flowId
     * @param state         状态
     * @param errType       交换机返回的错误类型
     * @param errCode       交换机返回的错误状态码
     * @return  更新结果
     */
    boolean updateFlowEntryStateWithError(DeviceId deviceId, TableId tableId, FlowId flowId,
                                          FlowEntry.FlowEntryState state, Integer errType, Integer errCode);

    /**
     * 缓存中如果不存在，则添加到缓存；如果存在，则更新缓存
     *
     * @param rule  待添加或者更新的
     */
    void addOrUpdateFlowRule(FlowEntry rule);
}
