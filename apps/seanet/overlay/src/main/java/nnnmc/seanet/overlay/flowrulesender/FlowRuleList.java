package nnnmc.seanet.overlay.flowrulesender;

import org.onosproject.net.flow.FlowRule;

import java.util.ArrayList;
import java.util.List;

/**
 * <pre>
 *
 * <pre/>
 *
 * @author xiewei
 * @date 2024/1/9
 * @since SeaCentralCtl 1.4.0
 **/
public class FlowRuleList {
    private boolean add;
    private List<FlowRule> flowRuleList = new ArrayList<>();
    public FlowRuleList(boolean add){
        this.add = add;
    };
    public FlowRuleList(boolean add,List<FlowRule> rules){
        this.add =add;
        this.flowRuleList.addAll(rules);
    }
    public boolean isAdd(){
        return add;
    }
    public List<FlowRule> getRules(){
        return flowRuleList;
    }

    public void addRule(FlowRule flowRule){
        flowRuleList.add(flowRule);
    }

    public void addAll(List<FlowRule> flowRules){
        for (FlowRule flowRule : flowRules) {
            flowRuleList.add(flowRule);
        }
    }

}
