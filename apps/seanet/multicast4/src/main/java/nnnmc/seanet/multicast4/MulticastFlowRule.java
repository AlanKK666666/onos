package nnnmc.seanet.multicast4;

import nnnmc.seanet.multicast4.DeviceInfo;
import nnnmc.seanet.multicast4.MST;
import nnnmc.seanet.multicast4.MFT;
import nnnmc.seanet.multicast4.Util;
import nnnmc.seanet.multicast4.HexUtil;
import nnnmc.seanet.controller.api.FlowRuleCache;

import org.onosproject.net.DeviceId;
import java.io.ByteArrayOutputStream;
import java.nio.ByteBuffer;
import java.util.Arrays;
import java.util.HashMap;
import java.util.Set;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import org.onosproject.core.ApplicationId;

import org.onosproject.net.flow.DefaultFlowEntry;
import org.onosproject.net.flow.DefaultTrafficSelector;
import org.onosproject.net.flow.DefaultTrafficTreatment;
import org.onosproject.net.flow.DeviceFlowTableEvent;
import org.onosproject.net.flow.DeviceFlowTableListener;
import org.onosproject.net.flow.DeviceFlowTableService;
import org.onosproject.net.flow.FlowEntry;
import org.onosproject.net.flow.FlowRule;
import org.onosproject.net.flow.FlowRuleEvent;
import org.onosproject.net.flow.FlowRuleListener;
import org.onosproject.net.flow.FlowRuleOperations;
import org.onosproject.net.flow.FlowRuleService;
import org.onosproject.net.flow.FlowRuleStore;
import org.onosproject.net.flow.TrafficSelector;
import org.onosproject.net.flow.TrafficTreatment;
import org.onosproject.net.flow.criteria.ExtensionCriterion;
import org.onosproject.net.flow.criteria.Criterion.Type;

import org.onosproject.net.flow.TableId;
import org.onosproject.net.flow.IndexTableId;

import org.onosproject.net.packet.PacketService;

import org.onosproject.floodlightpof.protocol.*;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class MulticastFlowRule {
    private final Logger log = LoggerFactory.getLogger(getClass());

    protected FlowRuleCache flowEntrySentCache = new FlowRuleCache();
    //deviceid
    protected DeviceId flowrule_deviceId;

    protected FlowRuleService flowRuleService;

    protected PacketService packetService;

    protected ApplicationId appId;

    public MulticastFlowRule(DeviceId deviceId,FlowRuleService in_flowRuleService,PacketService in_packetService,ApplicationId in_appId){
        flowrule_deviceId = deviceId;
        flowEntrySentCache.clear();
        flowRuleService = in_flowRuleService;
        packetService = in_packetService;
        appId = in_appId;
    }

    public void initializeEntries(DeviceId deviceId, boolean isAdded,int dnorbn,Set<String> deviceipList) {

    }

    public void removeEntries(DeviceId deviceId, String deviceIp) {}

    public boolean isMulticastTable(DeviceId deviceId,int tableId){
        return false;
    }

    public int getFirstTableId(){
        return 0;
    }

    public int getFIBTableId(){
        return 0;
    }

    public int getFlowRuleNum(DeviceId deviceId){

        return flowEntrySentCache.size(deviceId);
    }

    public void addSeacastDataEntry(DeviceInfo deviceinfo, String mcastEid, MFT mftinfo, String deviceipstr, MST rpmst,Set<MFT> mftlist){

    }
    public void removeSeacastDataEntry(DeviceId deviceId, MFT mftinfo, String deviceipstr,MST rpmst){

    }

    public void addNxtIP(DeviceInfo deviceinfo, int index, String nxtip){

    }

    public void removeOldFlowRules(DeviceId deviceId) {
        log.info("[multicast][removeOldFlowRules] DeviceId {} flowEntrySentCache {}!",deviceId,flowEntrySentCache.size(deviceId));
        Set<FlowRule> entryRemoveSet = flowEntrySentCache.remove(deviceId);
        //log.info("{},{}",(entryRemoveSet != null),(!entryRemoveSet.isEmpty()));
        if ((entryRemoveSet != null) && (!entryRemoveSet.isEmpty())) {
            for (FlowRule flowRule : entryRemoveSet) {
                //log.info("[multicast][removeOldFlowRules] before rebuild the {} removeFlowRules {}!",deviceId,flowRule);
                flowRuleService.removeFlowRules(flowRule);
            }

        } else {
            //log.debug("[multicast][removeOldFlowRules] {} The original table {} is empty, no need to delete entries",deviceId,tableId);
        }
    }

    public void packetOut(DeviceId deviceId, int tableId, ByteBuffer packet) {
    }
}
