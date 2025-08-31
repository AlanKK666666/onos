package nnnmc.seanet.stealth.flow;

import nnnmc.seanet.common.constants.CommonConstants;
import nnnmc.seanet.stealth.config.StealthConfigObject;
import org.onlab.packet.IpAddress;
import org.onosproject.core.ApplicationId;
import org.onosproject.net.DeviceId;
import org.onosproject.net.flow.DefaultTrafficSelector;
import org.onosproject.net.flow.DefaultTrafficTreatment;
import org.onosproject.net.flow.FlowRule;
import org.onosproject.net.flow.TrafficSelector;
import org.onosproject.net.flow.TrafficTreatment;
import org.onosproject.pof.*;
import nnnmc.seanet.stealth.consts.StealthPropertyConst;

import java.nio.ByteBuffer;

/**
 *
 * 处理表项
 *
 * @author liqiang
 * @date 2023/11/22
 *
 **/
public class StealthEntryHelper {
  public static byte[] getTable20FlowMeta(int probNumerator, int probDenominator, int nextNodeNum) {
    ByteBuffer buffer = ByteBuffer.allocate(9);
    // 1byte acton offset
    buffer.put((byte) (CommonConstants.EXTADDR_TABLE_STEALTH_INS_OFFSET & 0xff));
    // 2byte 存放随机结果
    buffer.putShort((short) 0);
    // 1byte 分子
    buffer.put((byte) (probNumerator & 0xff));
    // 分母
    buffer.put((byte) (probDenominator & 0xff));
    // 下一跳数
    buffer.putShort((short) (nextNodeNum & 0xffff));
    // ttl
    buffer.put((byte) 0);
    // 保留字段，现在用来存储随机数和分子的比较结果
    buffer.put((byte) 0);
    return buffer.array();
  }

  public static FlowRule getStealthTable20Entry(
          ApplicationId appId, DeviceId deviceId, StealthConfigObject stealthConfigObject) {
    //construct selector
    OFMatchXSelector selector = new OFMatchXSelector();
    selector.addOFMatchX("IrA_Type", FieldId.PACKET_METADATA, 3 * 8, 4, "02", "0f");
    // mvp目前不需要这个
    //    selector.addOFMatchX("ext_na", FieldId.PACKET_METADATA, 60 * 8, 16 * 8,
    //            "00000000000000000000000000000000", "FFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFF");

    TrafficSelector.Builder trafficSelectorBuilder = DefaultTrafficSelector.builder().extension(selector, deviceId);

    //construct treatment
    FlowModTreatment flowModTreatment = new FlowModTreatment(CommonConstants.EXTADDR_INSBLOCK);
    flowModTreatment.setFlowmetadaLen(9);
    flowModTreatment.setBytes2FlowMetadata(getTable20FlowMeta(stealthConfigObject.getProbNumerator(),
            stealthConfigObject.getProbDenominator(), stealthConfigObject.getNextNodeNum()));
    TrafficTreatment.Builder trafficTreatmentBuilder = DefaultTrafficTreatment.builder().extension(flowModTreatment, deviceId);
    // ttl 0
    return new PofFlowRuleBuilder()
            .fromApp(appId)
            .forDevice(deviceId)
            .forTable(StealthPropertyConst.EXT_ADDR_TABLE_ID)
            .withTreatment(trafficTreatmentBuilder.build())
            .withSelector(trafficSelectorBuilder.build())
            .withPriority(CommonConstants.BASE_PRIORITY)
            .makePermanent()
            .build();
  }

  public static byte[] getTable25FlowMeta() {
    ByteBuffer buffer = ByteBuffer.allocate(6);
    // 1byte acton offset
    buffer.put((byte) (CommonConstants.SEAID_TABLE_STEALTH_INS_OFFSET & 0xff));
    buffer.put((byte) (1 & 0xff));
    // 2byte 存放随机结果
    buffer.putShort((short)0);
    // 这里隐匿的index默认是从2048开始的
    buffer.putShort((short) (StealthPropertyConst.STEALTH_IP_CHANGE_TABLE_INDEX_OFFSET & 0xffff));
    return buffer.array();
  }

  public static FlowRule getStealthTable25Entry(
          ApplicationId appId, DeviceId deviceId, StealthConfigObject stealthConfigObject) {

    //construct selector
    OFMatchXSelector selector = new OFMatchXSelector();
    selector.addOFMatchX("IrA_Type", FieldId.PACKET_METADATA, 3 * 8, 4, "02", "0f");
    selector.addOFMatchX("AUX_SEAID", FieldId.PACKET_METADATA, 0 * 8, 20 * 8,
            stealthConfigObject.getSeaId(), "FFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFF");
    TrafficSelector.Builder trafficSelectorBuilder = DefaultTrafficSelector.builder().extension(selector, deviceId);
    //construct treatment
    FlowModTreatment flowModTreatment = new FlowModTreatment(CommonConstants.SEAID_INSBLOCK);
    flowModTreatment.setFlowmetadaLen(6);
    flowModTreatment.setBytes2FlowMetadata(getTable25FlowMeta());
    TrafficTreatment.Builder trafficTreatmentBuilder = DefaultTrafficTreatment.builder().extension(flowModTreatment, deviceId);

    return new PofFlowRuleBuilder()
            .fromApp(appId)
            .forDevice(deviceId)
            .forTable(StealthPropertyConst.SEA_ID_TABLE_ID)
            .withTreatment(trafficTreatmentBuilder.build())
            .withSelector(trafficSelectorBuilder.build())
            .withPriority(CommonConstants.BASE_PRIORITY)
            .makePermanent()
            .build();
  }
  public static byte[] getTable30FlowMeta(IpAddress ipAddress){
    byte[] ipv6Bytes = ipAddress.toOctets();
    byte[] flowMetaData = new byte[17];
    System.arraycopy(ipv6Bytes, 0,flowMetaData,0,16);
    return  flowMetaData;
  }
 public static FlowRule getStealthTable30Entry(ApplicationId appId, DeviceId deviceId, IpAddress ipAddress, int index){
  OFMatchXSelector selector = new OFMatchXSelector();

  FlowModTreatment flowModTreatment = new FlowModTreatment(CommonConstants.IP_CHANGE_INSBLOCK, index);
  flowModTreatment.setFlowmetadaLen(17);
  flowModTreatment.setBytes2FlowMetadata(getTable30FlowMeta(ipAddress));

  TrafficSelector.Builder trafficSelectorBuilder = DefaultTrafficSelector.builder().extension(selector,deviceId);

  //construct treatment
  TrafficTreatment.Builder trafficTreatmentBuilder = DefaultTrafficTreatment.builder().extension(flowModTreatment,deviceId);

  return new PofFlowRuleBuilder()
          .withCookie(index)
          .fromApp(appId)
          .forDevice(deviceId)
          .forTable(StealthPropertyConst.IP_CHANGE_TABLE_ID)
          .withTreatment(trafficTreatmentBuilder.build())
          .withSelector(trafficSelectorBuilder.build())
          .withPriority(CommonConstants.BASE_PRIORITY)
          .makePermanent()
          .build();
  }
}
