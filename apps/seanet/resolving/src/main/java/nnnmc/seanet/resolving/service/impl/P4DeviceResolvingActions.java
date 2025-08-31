package nnnmc.seanet.resolving.service.impl;

import nnnmc.seanet.controller.api.FlowRuleCache;
import nnnmc.seanet.resolving.bean.ResolvingLogoff;
import nnnmc.seanet.resolving.bean.ResolvingQuery;
import nnnmc.seanet.resolving.bean.ResolvingRegister;
import nnnmc.seanet.resolving.dao.DeviceInterfDAO;
import nnnmc.seanet.resolving.service.DeviceResolvingActions;
import nnnmc.seanet.resolving.service.PacketSendService;
import nnnmc.seanet.resolving.util.AppConfig;
import nnnmc.seanet.resolving.util.AppContextUtil;
import nnnmc.seanet.resolving.util.ByteUtil;
import nnnmc.seanet.resolving.util.DeviceUtil;
import nnnmc.seanet.resolving.util.RequestUtil;
import org.onlab.packet.IpAddress;
import org.onlab.packet.VlanId;
import org.onosproject.net.DeviceId;
import org.onosproject.net.flow.DefaultFlowRule;
import org.onosproject.net.flow.DefaultTrafficSelector;
import org.onosproject.net.flow.DefaultTrafficTreatment;
import org.onosproject.net.flow.FlowRule;
import org.onosproject.net.flow.FlowRuleService;
import org.onosproject.net.flow.criteria.PiCriterion;
import org.onosproject.net.intf.Interface;
import org.onosproject.net.packet.PacketService;
import org.onosproject.net.pi.runtime.PiAction;
import org.onosproject.net.pi.runtime.PiActionParam;
import org.onosproject.pipelines.basic.P4InfoConstants;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * @author puhaiyang
 * @since 2022/12/6 13:13
 * 设备解析命令--P4DeviceResolvingActions,p4
 */
public class P4DeviceResolvingActions implements DeviceResolvingActions {
    private final Logger log = LoggerFactory.getLogger(getClass());
    private final PacketService packetService;
    private final FlowRuleService flowRuleService;
    private final FlowRuleCache flowEntrySentCache = new FlowRuleCache();
    private static final int DEFAULT_PRIORITY = 1000;
    private final PacketSendService packetSendService;
    public static final VlanId OUTER_RELAY_VLAN = VlanId.NONE;


    public P4DeviceResolvingActions(PacketService packetService, FlowRuleService flowRuleService) {
        this.packetService = packetService;
        this.flowRuleService = flowRuleService;
        this.packetSendService = new PacketSendService(packetService);
    }

    private FlowRule addUdpEntry(DeviceId deviceId, int port) {
        PiCriterion.Builder piCriterionBuilder = PiCriterion.builder()
                .matchExact(P4InfoConstants.UDP_DST_PORT, port);

        PiAction.Builder piTableActionBuilder = PiAction.builder();

        piTableActionBuilder.withId(P4InfoConstants.UDP_PUNT_TO_CPU)
                .withParameter(new PiActionParam(P4InfoConstants.AC_TABLE_ID, P4InfoConstants.UDP));

        FlowRule flowRule = DefaultFlowRule.builder()
                .forDevice(deviceId)
                .forTable(P4InfoConstants.INGRESS_UDP_UDP)
                .fromApp(AppContextUtil.getAppId())
                .withPriority(DEFAULT_PRIORITY)
                .withSelector(DefaultTrafficSelector.builder().matchPi(piCriterionBuilder.build()).build())
                .withTreatment(DefaultTrafficTreatment.builder().piTableAction(piTableActionBuilder.build()).build())
                .makePermanent()
                .build();

        log.info("addUdpEntry: {}", flowRule);
        return flowRule;
    }

    @Override
    public void resPacketIn(DeviceId deviceId) {
        //下发表项,packet_in。udp表中数据上报给交换机
        FlowRule udpEntry = addUdpEntry(deviceId, AppConfig.resolvingClientPort);
        flowRuleService.applyFlowRules(udpEntry);
        //添加到缓存
        flowEntrySentCache.add(udpEntry);
    }

    @Override
    public void registerPacketOut(DeviceId deviceId, Interface interf) {
        IpAddress ipAddress = DeviceUtil.getIpv6Addr(interf);
        //生成一个注册对象
        ResolvingRegister resolvingRegister = genResolvingRegister(ipAddress);
        log.info("[registerPacketOut] pkt:{} ip:{}", resolvingRegister.serialize(), ipAddress);
        //进行发送
        packetSendService.doUdpPacketOut(deviceId, interf, resolvingRegister);
        //进行绑定
        DeviceInterfDAO.bindDeviceInterf(deviceId, interf);
        log.info("registerPacketOut deviceId:{} port:{}", deviceId.toString(), interf.connectPoint());
    }

    @Override
    public void queryPacketOut(DeviceId deviceId, Interface interf) {
        ResolvingQuery resolvingQuery = new ResolvingQuery();
        resolvingQuery.setRequestId(RequestUtil.genRequestId());
        byte[] eidBytes = AppConfig.eidName.getBytes();
        System.arraycopy(eidBytes, 0, resolvingQuery.getEid(), 0, eidBytes.length);
        byte[] cidBytes = ByteUtil.integerToBytes(AppConfig.cidName);
        System.arraycopy(cidBytes, 0, resolvingQuery.getCid(), 0, cidBytes.length);
        //执行发送
        packetSendService.doUdpPacketOut(deviceId, interf, resolvingQuery);
    }


    private static ResolvingRegister genResolvingRegister(IpAddress ipAddress) {
        ResolvingRegister resolvingRegister = new ResolvingRegister();
        resolvingRegister.setRequestId((RequestUtil.genRequestId()));
        //eid
        byte[] eidBytes = AppConfig.eidName.getBytes();
        System.arraycopy(eidBytes, 0, resolvingRegister.getEid(), 0, eidBytes.length);
        //cid
        byte[] cidBytes = ByteUtil.integerToBytes(AppConfig.cidName);
        System.arraycopy(cidBytes, 0, resolvingRegister.getCid(), 0, cidBytes.length);
        //地址信息
        byte[] addressBytes = ipAddress.getIp6Address().toOctets();
        System.arraycopy(addressBytes, 0, resolvingRegister.getNa(), 0, addressBytes.length);
        //时间戳
        resolvingRegister.setTimestamp(RequestUtil.timestampSecods());
        return resolvingRegister;
    }

    @Override
    public void logoffPacketOut(DeviceId deviceId, Interface interf) {
        ResolvingLogoff resolvingLogoff = new ResolvingLogoff();
        resolvingLogoff.setRequestId(RequestUtil.genRequestId());
        //获取出设备的ip
        IpAddress ipaddr = DeviceInterfDAO.getDeviceIpaddr(deviceId);
        log.info("[logoffPacketOut] ipaddr deviceId:{} ipaddr:{}", deviceId, ipaddr);
        resolvingLogoff.setEidCidNa(AppConfig.genEidCidNa(ipaddr));
        resolvingLogoff.setTimestamp(RequestUtil.timestampSecods());
        //进行发送
        packetSendService.doUdpPacketOut(deviceId, interf, resolvingLogoff);
        //解除绑定
        DeviceInterfDAO.unbindDeviceInterf(deviceId);
    }

}
