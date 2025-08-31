package nnnmc.seanet.overlay.flowrulesender;

import nnnmc.seanet.overlay.OverlayUtil;
import org.onosproject.net.Device;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import org.onosproject.net.DeviceId;
import org.onosproject.net.flow.FlowRule;
import org.onosproject.net.host.InterfaceIpAddress;
import org.onosproject.net.intf.Interface;
import org.onlab.packet.Ip6Address;
import org.onlab.packet.IpAddress;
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
import java.util.stream.Stream;


/**
 * 本地链路表项下发/删除任务
 * 构造单个ip的任务时需检查ip是否是本设备的
 */
public class LocalIpEntryTask extends FlowRuleTask{
    private static final Logger log = LoggerFactory.getLogger(LocalIpEntryTask.class);

    private Ip6Address localIp = null;
    private boolean add ;
    /**
     * 构造函数 构造设备所有ip的表项下发/删除任务
     *
     * @param deviceId 目标设备
     * @param add 添加为true 删除为false
     */
    public LocalIpEntryTask(DeviceId deviceId, boolean add) {
        super(TaskType.LOCAL_IP_ENTRY_TASK, deviceId);
        this.add = add;
    }

    /**
     * 构造函数 构造设备单一ip的表项下发/删除任务
     *
     * @param deviceId 目标设备
     */
    public LocalIpEntryTask(DeviceId deviceId, Ip6Address localIp, boolean add) {
        super(TaskType.LOCAL_IP_ENTRY_TASK, deviceId);
        this.localIp = localIp;
        this.add = add;
    }

    @Override
    protected List<FlowRuleList> generatRules() {
        List<FlowRuleList> allRule = new ArrayList<>();
        if(!OverlayUtil.getInstance().isDeviceReady(deviceId)){
            return allRule;
        }
        FlowRuleList ruleList = new FlowRuleList(add);
        if(localIp == null){//有localIp则为单条表项任务
            OverlayUtil.getInstance().getInterfaceService().getInterfacesByDeviceId(deviceId).forEach(intf -> {
                ruleList.addAll(getEntry(intf));
            });
        }else{
            ruleList.addRule(FlowRuleBuilder.buildOverlayLocalIpFlowEntry(deviceId,localIp));
        }
        allRule.add(ruleList);
        return allRule;
    }

    /**
     * 将intf上每个ipv6地址转化成45表localIp表项
     * @param intf
     * @return
     */
    private List<FlowRule> getEntry(Interface intf){
        List<FlowRule> entrys = new ArrayList<>();
        List<InterfaceIpAddress> intfIpAddresses = intf.ipAddressesList();
        for(InterfaceIpAddress ip : intfIpAddresses){
            if(ip.ipAddress().isIp6()){
                entrys.add(FlowRuleBuilder.buildOverlayLocalIpFlowEntry(deviceId,ip.ipAddress().getIp6Address()));
            }
        }
        return entrys;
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
