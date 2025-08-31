package org.onosproject.store.flow.impl;

import org.onosproject.core.ApplicationId;
import org.onosproject.net.flow.FlowEntry;

/**
 * <pre>
 *  FlowEntry入库的动作，这些动作需要放到一个队列中，异步取出后再入库，
 *  解决交换机离线之后，仍然有很多线程在执行堆积的任务，从而导致数据库有
 *  很多废弃的脏数据。
 * <pre/>
 *
 * @author luliangwei
 * @date 2024/1/20
 * @since SeaCentralCtl 1.4.0
 **/
public class FlowRuleDbOperation {

    private DBAction action;

    private FlowEntry flowEntry;

    private ApplicationId appId;

    public FlowRuleDbOperation(ApplicationId appId, DBAction action) {
        this.appId = appId;
        this.action = action;
    }

    public FlowRuleDbOperation(FlowEntry entry, DBAction action) {
        this.flowEntry = entry;
        this.action = action;
    }

    public DBAction getAction() {
        return action;
    }

    public FlowEntry getFlowEntry() {
        return flowEntry;
    }

    public ApplicationId getAppId() {
        return appId;
    }

    /**
     * FlowEntry需要在数据库执行的动作，这些动作只是为了表明，应该调用哪个数据库的接口
     */
    enum DBAction {
        /**
         * 新增动作，代表FlowEntry添加到数据库
         */
        ADD,
        /**
         * 删除动作，代表FlowEntry需要从数据库删除
         */
        DELETE,
        /**
         * 根据APPID删除
         */
        DELETE_BY_APPID,
        /**
         * 更新所有，代表更新FlowEntry的多个字段
         */
        UPDATE_ALL,
        /**
         * 更新状态，代表只更新FlowEntry的状态
         */
        UPDATE_STATE,
        /**
         * 更新状态和错误类型，错误码
         */
        UPDATE_WITH_ERROR;
    }
}
