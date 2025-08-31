package nnnmc.seanet.idp.flow;

import nnnmc.seanet.common.constants.CommonConstants;
import nnnmc.seanet.idp.consts.PropertyConst;
import nnnmc.seanet.idp.utils.ByteUtil;
import org.onlab.packet.IpAddress;
import org.onosproject.core.ApplicationId;
import org.onosproject.net.DeviceId;
import org.onosproject.net.flow.DefaultTrafficSelector;
import org.onosproject.net.flow.DefaultTrafficTreatment;
import org.onosproject.net.flow.FlowRule;
import org.onosproject.net.flow.TrafficSelector;
import org.onosproject.net.flow.TrafficTreatment;
import org.onosproject.pof.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.nio.ByteBuffer;

/**
 *
 * 流表的下发
 *
 * @author liqiang
 * @date 2023/11/22
 * @since SeaCentralCtl 1.4.0
 **/
public class IdpFlowRuleHelper {
    private static final Logger log = LoggerFactory.getLogger(IdpFlowRuleHelper.class);



    public static byte[] getTable30FlowMeta(IpAddress ipAddress){
        byte[] ipv6Bytes = ipAddress.toOctets();
        byte[] flowMetaData = new byte[17];
        System.arraycopy(ipv6Bytes, 0,flowMetaData,0,16);
        return  flowMetaData;
    }
    public static FlowRule getTable30Entry(ApplicationId appId,DeviceId deviceId, IpAddress nextNode, int index, int  softTimeOut){
        OFMatchXSelector selector = new OFMatchXSelector();

        FlowModTreatment flowModTreatment = new FlowModTreatment(CommonConstants.IP_CHANGE_INSBLOCK, index);
        flowModTreatment.setFlowmetadaLen(17);
        flowModTreatment.setBytes2FlowMetadata(getTable30FlowMeta(nextNode));

        TrafficSelector.Builder trafficSelectorBuilder = DefaultTrafficSelector.builder().extension(selector,deviceId);

        //construct treatment
        TrafficTreatment.Builder trafficTreatmentBuilder = DefaultTrafficTreatment.builder().extension(flowModTreatment,deviceId);

        return new PofFlowRuleBuilder()
                .withCookie(index)
                .fromApp(appId)
                .forDevice(deviceId)
                .forTable(PropertyConst.IP_CHANGE_TABLE_ID)
                .withTreatment(trafficTreatmentBuilder.build())
                .withSelector(trafficSelectorBuilder.build())
                .withIdleTimeout(softTimeOut)
                .withPriority(CommonConstants.BASE_PRIORITY)
                .build();
    }

    /**
     * 获取流表flowMetaData
     */
    public static byte[] getTable25FlowMeta(int index) {
        ByteBuffer buffer = ByteBuffer.allocate(2 + 4);
        // 1byte acton offset
        buffer.put((byte) (CommonConstants.SEAID_TABLE_STEALTH_INS_OFFSET & 0xff));
        buffer.put((byte) (1));
        buffer.putShort((short)(0));
        buffer.putShort((short) (index & 0xffff));
        return buffer.array();
    }

    /**
     * 指定seaId
     * @param appId 应用id
     * @param deviceId 设备id
     * @param seaId seaId
     * @param index 对应的下一个节点
     * @param softTimeOut 超时
     * @return 返回表项
     */
    public static FlowRule getTable25Entry(ApplicationId appId,DeviceId deviceId,String seaId,int index,int softTimeOut){
        //construct selector
        OFMatchXSelector selector = new OFMatchXSelector();
        selector.addOFMatchX("IrA_Type", FieldId.PACKET_METADATA, 3 * 8, 4, "02", "0f");
        selector.addOFMatchX("AUX_SEAID", FieldId.PACKET_METADATA, 0 * 8, 20 * 8,
                seaId, "FFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFF");
        TrafficSelector.Builder trafficSelectorBuilder = DefaultTrafficSelector.builder().extension(selector, deviceId);
        //construct treatment
        FlowModTreatment flowModTreatment = new FlowModTreatment(CommonConstants.SEAID_INSBLOCK);
        flowModTreatment.setFlowmetadaLen(6);
        flowModTreatment.setBytes2FlowMetadata(getTable25FlowMeta(index));
        TrafficTreatment.Builder trafficTreatmentBuilder = DefaultTrafficTreatment.builder().extension(flowModTreatment, deviceId);
        // 这里需要比隐匿的包先匹配才行
        return new PofFlowRuleBuilder()
                .fromApp(appId)
                .forDevice(deviceId)
                .forTable(PropertyConst.SEA_ID_TABLE_ID)
                .withTreatment(trafficTreatmentBuilder.build())
                .withSelector(trafficSelectorBuilder.build())
                .withIdleTimeout(softTimeOut)
                .withPriority(CommonConstants.BASE_PRIORITY+100)
                .build();
    }
}
