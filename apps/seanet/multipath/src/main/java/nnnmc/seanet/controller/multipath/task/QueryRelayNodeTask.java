package nnnmc.seanet.controller.multipath.task;

import nnnmc.seanet.controller.multipath.service.MultipathFlowRuleService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * 查询中继节点信息的定时任务
 *
 * @author fany
 * @since 2024/03/07
 **/
public class QueryRelayNodeTask implements Runnable {
    private final Logger LOGGER = LoggerFactory.getLogger(getClass());

    private final MultipathFlowRuleService multipathFlowRuleService;

    public QueryRelayNodeTask(MultipathFlowRuleService multipathFlowRuleService) {
        this.multipathFlowRuleService = multipathFlowRuleService;
    }

    @Override
    public void run() {
        multipathFlowRuleService.updateEntryAfterResolve();
    }

}
