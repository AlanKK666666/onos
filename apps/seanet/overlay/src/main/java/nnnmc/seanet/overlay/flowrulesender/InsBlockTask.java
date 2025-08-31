package nnnmc.seanet.overlay.flowrulesender;

import nnnmc.seanet.overlay.OverlayUtil;
import org.onosproject.net.Device;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import org.onosproject.net.DeviceId;
import org.onosproject.net.flow.FlowRule;
import org.onosproject.floodlightpof.protocol.OFMatch20;
import org.onosproject.floodlightpof.protocol.OFModFlags;
import org.onosproject.floodlightpof.protocol.instruction.*;
import org.onosproject.floodlightpof.protocol.table.OFTableType;
import org.onosproject.pof.TableModTreatment;
import org.onosproject.pof.FlowModTreatment;
import org.onosproject.pof.FlowRuleType;
import org.onosproject.pof.OFMatchXSelector;
import org.onosproject.pof.OFMatch20Selector;
import org.onosproject.pof.PofFlowRuleBuilder;
import org.onosproject.pof.FieldId;
import org.onosproject.pof.InstructionBlockModTreatment;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;


/**
 * 指令块下发任务，实现指令块的下发，收到flowRule事件时判断是否结束
 *
 * @author xiewei
 * @date 2023/11/23
 * @since SeaCentralCtl 1.4.0
 **/
public class InsBlockTask extends FlowRuleTask{
    private static final Logger log = LoggerFactory.getLogger(InsBlockTask.class);
    /**
     * 构造函数
     *
     * @param deviceId 目标设备
     */
    public InsBlockTask(DeviceId deviceId) {
        super(TaskType.INSBLOCK_TASK, deviceId);
    }

    @Override
    protected List<FlowRuleList> generatRules() {
        List<FlowRuleList> allRule = new ArrayList<>();
        if(!OverlayUtil.getInstance().isDeviceReady(deviceId)){
            return allRule;
        }
        FlowRuleList ruleList = new FlowRuleList(true);
        ruleList.addRule(FlowRuleBuilder.buildOfib1EntryInsBlock(deviceId));
        ruleList.addRule(FlowRuleBuilder.buildOfib2EntryInsBlock(deviceId));
        ruleList.addRule(FlowRuleBuilder.buildOfib3EntryInsBlock(deviceId));
        ruleList.addRule(FlowRuleBuilder.buildOfib1LocalIpEntryInsBlock(deviceId));
        allRule.add(ruleList);
        return allRule;
    }

    /**
     * 无需修改，返回0
     * @return 成功
     */
    @Override
    protected int changeConfig() {
        return 0;
    }
}
