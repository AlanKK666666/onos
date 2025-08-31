package nnnmc.seanet.controller.iproute.util;

import nnnmc.seanet.common.constants.CommonConstants;
import nnnmc.seanet.controller.iproute.bean.InterfaceId;
import org.onlab.packet.Ethernet;
import org.onlab.packet.IpPrefix;
import org.onlab.packet.MacAddress;
import org.onosproject.net.DeviceId;
import org.onosproject.pof.FlowModTreatment;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * @author puhaiyang
 * @since 2023/11/14 17:07
 * AppFlowRuleBuilder,app内部自己的FlowRuleBuilder
 */
public class AppFlowRuleBuilder {
    private final static Logger log = LoggerFactory.getLogger(AppFlowRuleBuilder.class);
    private final static int VLAN_OFFSET = 18;
    private static final int IDP = 0x92;
    private static int iraTableId = 15;
    private static final int SCMPv6 = 0x41;
    private static final int SCMP_ID = 0x00;
    private static final int IPV6_OFFSET = 40;
    private static final int seanetTableId = 10;
    private static final int NATv4TableId = 5;
    private static final int NATv6TableId = 7;
    private static final int ofib1TableId = 45;
    private static final int ethernTable = 0;
    private static final int highRelReceiveTable = 65;
    private static final int highRelSendTable = 96;
    private static final int dispatchTable = 0;
    private static final int kni = 512;

    /**
     * 创建指导转发规则表项
     */
    public static FlowModTreatment buildForwardFlowModTreatment(DeviceId deviceId, IpPrefix dstPrefix, MacAddress nexthopMacAddress, InterfaceId egressInterface, boolean isDefaultRoute, int index) {
        log.debug("buildForwardFlowModTreatment deviceId={}, dstPrefix={},egressInterface={},index:{} start", deviceId, dstPrefix, egressInterface, index);
        long blockCookie = 0;
        //IPv6
        if (dstPrefix.isIp6()) {
            blockCookie = CommonConstants.IPV6_NEIGH_INSBLOCK;
        } else {
            //IPv4
            blockCookie = CommonConstants.IPV4_NEIGH_INSBLOCK;
        }

        //指定指令块与index
        FlowModTreatment flowModTreatment = new FlowModTreatment(blockCookie, index);
        flowModTreatment.setFlowmetadaLen(23);

        //set dstMac 0-5
        flowModTreatment.putBytes2FlowMetadata(0, nexthopMacAddress.toBytes());

        //set srcMac 6-11
        flowModTreatment.putBytes2FlowMetadata(6, egressInterface.mac().toBytes());

        //VLAN
        if (egressInterface.vlan().id() != Ethernet.VLAN_UNTAGGED) {
            //set vlanID 13-16
            flowModTreatment.putShort2FlowMetadata(13, Ethernet.TYPE_VLAN);
            flowModTreatment.putShort2FlowMetadata(15, egressInterface.vlan().id());
        }

        //output 17-20
        flowModTreatment.putInt2FlowMetadata(17, (int) egressInterface.port().toLong());

        //默认路由
        if(isDefaultRoute){
            flowModTreatment.putByte2FlowMetadata(21,(byte)0x01);
        }else{
            flowModTreatment.putByte2FlowMetadata(21,(byte)0x00);
        }
        //出口带vlan标识
        if (egressInterface.vlan().id() == Ethernet.VLAN_UNTAGGED){
            flowModTreatment.putByte2FlowMetadata(22,(byte)0x00);
        }else{
            flowModTreatment.putByte2FlowMetadata(22,(byte)0x01);
        }

        return flowModTreatment;
    }

}
