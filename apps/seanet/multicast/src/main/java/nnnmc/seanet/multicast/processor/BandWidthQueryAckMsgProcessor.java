package nnnmc.seanet.multicast.processor;

import nnnmc.seanet.multicast.bean.DeviceNodeInfo;
import nnnmc.seanet.multicast.bean.MulticastSeaIdInfo;
import nnnmc.seanet.multicast.constant.CustomInfoType;
import nnnmc.seanet.multicast.handler.MsgContext;
import nnnmc.seanet.multicast.packet.CustomInfo;
import nnnmc.seanet.multicast.packet.MulticastCtlMsg;
import nnnmc.seanet.multicast.utils.MsgUtil;
import org.onosproject.net.Device;
import org.onosproject.net.Province;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.nio.ByteBuffer;
import java.util.Collections;
import java.util.List;

public class BandWidthQueryAckMsgProcessor extends MulticastCtlMsgProcessor {

    private final Logger log = LoggerFactory.getLogger(getClass());

    @Override
    public List<MsgContext> whenNull(MsgContext msgContext, MulticastSeaIdInfo seaIdInfo) {
        return handleBandWidthQueryAck(msgContext,seaIdInfo);
    }

    @Override
    public List<MsgContext> whenQuerying(MsgContext msgContext, MulticastSeaIdInfo seaIdInfo){
        return handleBandWidthQueryAck(msgContext, seaIdInfo);
    }

    @Override
    public List<MsgContext> whenQueried(MsgContext msgContext, MulticastSeaIdInfo seaIdInfo){
        return handleBandWidthQueryAck(msgContext, seaIdInfo);
    }

    @Override
    public List<MsgContext> whenIdle(MsgContext msgContext, MulticastSeaIdInfo seaIdInfo) {
        return handleBandWidthQueryAck(msgContext, seaIdInfo);
    }

    @Override
    public List<MsgContext> whenSendJoin(MsgContext msgContext, MulticastSeaIdInfo seaIdInfo) {
        return handleBandWidthQueryAck(msgContext, seaIdInfo);
    }

    @Override
    public List<MsgContext> whenSuccessful(MsgContext msgContext, MulticastSeaIdInfo seaIdInfo) {
        return handleBandWidthQueryAck(msgContext, seaIdInfo);
    }

    private List<MsgContext> handleBandWidthQueryAck(MsgContext msgContext, MulticastSeaIdInfo seaIdInfo) {
        if (!checkParamValid(msgContext)) {
            log.error("param invalid.");
            return Collections.emptyList();
        }
        MulticastCtlMsg msg = msgContext.getMsg();
        if (!msg.checkCustomInfo(CustomInfoType.BANDWIDTH)&&
                !msg.checkCustomInfo(CustomInfoType.ISP)) {
            log.error("{} BANDWIDTH in customInfos invalid, ignore. from {}", msgContext.getDeviceId(), msgContext.receiveFrom());
            return Collections.emptyList();
        }

        final double[] upBandwidthLoadRate = {-1};
        final double[] downBandwidthLoadRate = {-1};
        msg.getCustomInfo(CustomInfoType.BANDWIDTH)
                .map(CustomInfo::getValue)
                .ifPresent(bytes -> {
                    ByteBuffer dataBuffer = ByteBuffer.wrap(bytes);
                    byte[] receiveBytes = new byte[8];
                    byte[] sentBytes = new byte[8];
                    try {
                        dataBuffer.get(receiveBytes);
                        dataBuffer.get(sentBytes);
                        upBandwidthLoadRate[0] = ByteBuffer.wrap(receiveBytes).getDouble();
                        downBandwidthLoadRate[0] = ByteBuffer.wrap(sentBytes).getDouble();
                    } catch (Exception e) {
                        log.warn("error when get BANDWIDTH_INFO:{}", e.getMessage());
                    }
                });
        byte isp = MsgUtil.getIsp(msg);
        if (upBandwidthLoadRate[0] == -1 || downBandwidthLoadRate[0] == -1) {
            log.error("BANDWIDTH_INFO in customInfos invalid, ignore");
            return Collections.emptyList();
        }
        int provinceCode = MsgUtil.getCustomInfoIntValue(msg, CustomInfoType.PROVINCE);
        Province province = Province.getProvinceByCode(provinceCode);
        int lossRate = MsgUtil.getCustomInfoIntValue(msg, CustomInfoType.LOSS_RATE);
        log.debug("{},receive BandWidthQueryACK from {},{},{},{}, {}", msgContext.getDeviceId(), msgContext.receiveFrom().getIpValue(),
                upBandwidthLoadRate[0], downBandwidthLoadRate[0], isp, province);

        DeviceNodeInfo nodeInfo = DeviceNodeInfo.infoBuilder()
                .ip6Address(msgContext.receiveFrom().getIpValue())
                .ispType(Device.ISPType.typeOf(isp))
                .upBandwidthLoadRate((float) upBandwidthLoadRate[0])
                .downBandwidthLoadRate((float) downBandwidthLoadRate[0])
                .packetLossRate(lossRate)
                .province(province)
                .build();

        multicastService.updateLittleNodeInfo(nodeInfo);
        return Collections.emptyList();
    }
}
