package nnnmc.seanet.controller.api;

import java.util.Map;
import java.util.Set;
import java.util.List;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArraySet;
import org.onosproject.net.DeviceId;
import org.onosproject.net.flow.FlowRule;

public class FlowRuleCache {
	
	// private Map<Long, FlowRule> map = new ConcurrentHashMap<Long, FlowRule>();
	private Map<DeviceId, Map<Long, FlowRule>> map = new ConcurrentHashMap<DeviceId, Map<Long, FlowRule>>();
	
    
	public FlowRuleCache() {
	}
	
	public synchronized void add(FlowRule rule) {
		if(rule!=null) {
			DeviceId deviceId = rule.deviceId();
			Map<Long, FlowRule> flowRuleMap = map.get(deviceId);
			if(flowRuleMap == null) {
				flowRuleMap = new ConcurrentHashMap<Long, FlowRule>();
				flowRuleMap.put(rule.id().value(), rule);
				map.put(deviceId, flowRuleMap);
			}else {
				flowRuleMap.put(rule.id().value(), rule);
			}
		}		
	}
	public synchronized void addAll(List<FlowRule> rules){
		for(FlowRule rule : rules){
			add(rule);
		}

	}
	
	public synchronized void remove(FlowRule rule) {
		if(rule!=null) {
			DeviceId deviceId = rule.deviceId();
			Map<Long, FlowRule> flowRuleMap = map.get(deviceId);
			if((flowRuleMap == null) || (flowRuleMap.size() == 0)) {
				return;
			}
			
			if(flowRuleMap.containsKey(rule.id().value())){
				flowRuleMap.remove(rule.id().value());
			}

		}				
	}
	
	
	public synchronized int size(DeviceId deviceId) {
		
		Map<Long, FlowRule> flowRuleMap = map.get(deviceId);
		if((flowRuleMap == null) || (flowRuleMap.size() == 0)) {
			return 0;
		}
		
		return flowRuleMap.size();
	}
	
	public synchronized void clear() {
		map.clear();
	}

	public synchronized boolean isEmpty() {		
		return map.isEmpty();
	}
	
	public synchronized boolean contains(FlowRule rule) {		
		if(rule == null) {
			return false;
		}
		
		DeviceId deviceId = rule.deviceId();
		Map<Long, FlowRule> flowRuleMap = map.get(deviceId);
		
		if((flowRuleMap == null) || (flowRuleMap.size() == 0)) {
			return false;
		}
		
		return flowRuleMap.containsKey(rule.id().value());
	}   
	
	public synchronized boolean contrains(FlowRuleCache flowRuleCache,DeviceId deviceId) {		
		if(flowRuleCache == null) {
			return false;
		}
		
        Map<Long, FlowRule> flowRuleMap = map.get(deviceId);
		
		if((flowRuleMap == null) || (flowRuleMap.size() == 0)) {
			return false;
		}
		
		for(FlowRule rule : flowRuleMap.values()) {
    		if(rule.deviceId().equals(deviceId)) {
    			if(!flowRuleCache.contains(rule)) {
    				return false;
    			}
    		}
    	}
		return true;
	} 

	
	public synchronized Set<FlowRule> remove(DeviceId deviceId) {
		Set<FlowRule> removeSet = new CopyOnWriteArraySet<>();
		
		Map<Long, FlowRule> flowRuleMap = map.get(deviceId);
		if((flowRuleMap == null) || (flowRuleMap.size() == 0)) {
			return removeSet;
		}
		
    	for(FlowRule rule : flowRuleMap.values()) {
    		removeSet.add(rule);
    	}
    	map.remove(deviceId, flowRuleMap);
    	
    	return removeSet;
    }
	

	public synchronized Set<FlowRule> getFlowRuleSet() {
		
        Set<DeviceId> deviceIdSet = map.keySet();
        Set<FlowRule> flowRuleSet = new CopyOnWriteArraySet<>();

    	for(DeviceId deviceId : deviceIdSet) {
    		Map<Long, FlowRule> flowRuleMap = map.get(deviceId);
    		if((flowRuleMap != null) && (flowRuleMap.size() != 0)) {
    			for(FlowRule rule : flowRuleMap.values()) {
        			flowRuleSet.add(rule);
        		}
    		}
    	}
   		
    	return flowRuleSet;
    }
	
	public synchronized FlowRule getFlowRuleByCookie(DeviceId deviceId, long cookie) {

		Map<Long, FlowRule> flowRuleMap = map.get(deviceId);
		if ((flowRuleMap == null) || (flowRuleMap.size() == 0)) {
			return null;
		}

		return flowRuleMap.get(cookie);
	}
	
}
