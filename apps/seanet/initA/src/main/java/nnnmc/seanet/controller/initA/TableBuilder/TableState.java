package nnnmc.seanet.controller.initA.TableBuilder;

import org.onosproject.core.ApplicationId;
import org.onosproject.net.DeviceId;
import org.onosproject.net.flow.FlowRule;

import java.util.ArrayList;
import java.util.Iterator;

public abstract class TableState {
    private FlowRule currentFlowRule;
    private boolean end;
    private ArrayList<FlowRuleBuilder> entries = new ArrayList<>();
    public Iterator<FlowRuleBuilder> it;

    @FunctionalInterface
    public interface FlowRuleBuilder { FlowRule buildEntry(DeviceId deviceId, ApplicationId appId); }

    public TableState(){};

    public FlowRule nextFlowRule(DeviceId deviceId, ApplicationId appId){
        if(it.hasNext()){
            setCurrentFlowRule(it.next().buildEntry(deviceId, appId));
            return getCurrentFlowRule();
        }else{
            setCurrentFlowRule(null);
            return null;
        }
    };

    abstract TableState getNextState();

    public FlowRule getCurrentFlowRule(){ return this.currentFlowRule; }

    public boolean isEnd(){ return this.end; }

    public void end(){ this.end = true; }

    public void setCurrentFlowRule(FlowRule currentFlowRule) { this.currentFlowRule = currentFlowRule; }

    public void addFlowRuleBuilder(FlowRuleBuilder flowRuleBuilder){ entries.add(flowRuleBuilder); }

    public Iterator<FlowRuleBuilder> initIterator() { return it = entries.iterator(); }

    public boolean hasNextFlowRule(){ return it.hasNext(); }

    public boolean checkCurrentFlowRule(FlowRule flowRule){
        if(currentFlowRule == null){ return false; }
        return currentFlowRule.equals(flowRule);
    }
}
