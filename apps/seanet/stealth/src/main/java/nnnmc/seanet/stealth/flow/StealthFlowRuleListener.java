package nnnmc.seanet.stealth.flow;


import org.onosproject.core.ApplicationId;
import org.onosproject.net.flow.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import org.onosproject.net.flow.FlowRuleEvent;



/**
 *
 * 流表的监听
 *
 * @author liqiang
 * @data 2023/11/22
 * @since SeaCentralCtl 1.4.0
 **/

public class StealthFlowRuleListener implements FlowRuleListener {


  private static final Logger log = LoggerFactory.getLogger(StealthFlowRuleListener.class);

  private final ApplicationId appId;

  public StealthFlowRuleListener(
          ApplicationId appId
  ){
    this.appId = appId;
  }


  @Override
  public void event(FlowRuleEvent event) {
    switch (event.type()) {
      case RULE_REMOVED:
        FlowRule rule = event.subject();
        if (rule.appId() == appId.id()) {
          log.debug("Flow Removed for app stealth, id:{}, table:{} device:{}",
                  rule.id(), rule.table() ,rule.deviceId());
        }
        break;
      case RULE_ADDED:
        // 将添加的保存起来
        FlowRule entry = event.subject();
        if (entry.appId() == appId.id()){
          log.debug("Flow Added for app stealth, id:{}, table:{} device:{}",
                  entry.id(), entry.table(), entry.deviceId() );
        }
        break;
      default:
        break;
    }
  }

}
