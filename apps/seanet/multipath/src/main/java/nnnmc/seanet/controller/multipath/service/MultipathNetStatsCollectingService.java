package nnnmc.seanet.controller.multipath.service;

import nnnmc.seanet.controller.multipath.Packet.CustomInfo;
import nnnmc.seanet.controller.multipath.Packet.IdpHeader;
import nnnmc.seanet.controller.multipath.Packet.NetStatDetectionMessage;
import nnnmc.seanet.controller.multipath.Packet.ScmpIdHeader;
import nnnmc.seanet.controller.multipath.beans.AppConfig;
import nnnmc.seanet.controller.multipath.beans.CustomInfoType;
import nnnmc.seanet.controller.multipath.beans.MultipathConsts;
import nnnmc.seanet.controller.multipath.beans.MultipathCtlPktType;
import nnnmc.seanet.controller.multipath.beans.PathRtt;
import nnnmc.seanet.controller.multipath.beans.PktLossQueryInFo;
import nnnmc.seanet.controller.multipath.beans.PktLossStats;
import nnnmc.seanet.controller.multipath.beans.RelayNextHop;
import nnnmc.seanet.controller.multipath.beans.RttProbInfo;
import nnnmc.seanet.controller.multipath.beans.SeaId;
import nnnmc.seanet.controller.multipath.cache.MultipathNetStatsCache;
import nnnmc.seanet.controller.multipath.util.MultipathCommonUtil;
import org.onlab.packet.Ethernet;
import org.onlab.packet.IPacket;
import org.onlab.packet.Ip6Address;
import org.onosproject.floodlightpof.protocol.OFMatch20;
import org.onosproject.floodlightpof.protocol.instruction.OFInstructionGotoTable;
import org.onosproject.floodlightpof.protocol.instruction.OFInstructionSetPacketOffset;
import org.onosproject.mastership.MastershipService;
import org.onosproject.net.DeviceId;
import org.onosproject.net.device.DeviceService;
import org.onosproject.net.flow.DefaultTrafficTreatment;
import org.onosproject.net.flow.FlowRuleService;
import org.onosproject.net.flow.TrafficTreatment;
import org.onosproject.net.intf.Interface;
import org.onosproject.net.intf.InterfaceService;
import org.onosproject.net.multipart.DefaultMultipartReqInfo;
import org.onosproject.net.multipart.FlowReqBody;
import org.onosproject.net.multipart.MultipartReqInfo;
import org.onosproject.net.multipart.MultipartRequestService;
import org.onosproject.net.packet.DefaultOutboundPacket;
import org.onosproject.net.packet.OutboundPacket;
import org.onosproject.net.packet.PacketService;
import org.onosproject.pof.FieldId;
import org.onosproject.pof.InstructionTreatment;
import org.onosproject.task.ScheduleTask;
import org.onosproject.task.TaskExecuteService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.math.BigInteger;
import java.nio.ByteBuffer;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.TimeUnit;

import static nnnmc.seanet.controller.multipath.beans.MultipathConsts.IDP_OFFSET_IN_PACKETMETADATA;

/**
 * <pre>
 * 功能：
 *  1、创建并管理定时任务，周期性发送探测包
 *  2、提供接口添加和删除探测路径
 *  3、提供cli接口配置探测周期
 *
 * <pre/>
 *
 * @author xiewei
 * @date 2024/6/28
 * @since SeaCentralCtl 1.4.0
 **/
public class MultipathNetStatsCollectingService {
    private final Logger LOGGER = LoggerFactory.getLogger(getClass());
    private HashMap<DeviceId, RttProbInfo> rttCollectingPathMap = new HashMap<>();//存探测路径
    private HashMap<Ip6Address, PktLossQueryInFo> pktLossQueryIpMap = new HashMap<>();//存探测IP对
    private MultipathNetStatsCache netStats;
    private ScheduleTask detectionTask = null;
    private short detectionRound = 0;
    private short pendingSequenceNumber = 0;

    protected FlowRuleService flowRuleService;

    protected MastershipService mastershipService;

    protected TaskExecuteService taskExecuteService;

    protected PacketService packetService;

    protected DeviceService deviceService;

    protected InterfaceService interfaceService;

    protected MultipartRequestService multipartRequestService;

    public MultipathNetStatsCollectingService(){};

    public MultipathNetStatsCollectingService(FlowRuleService flowRuleService, MastershipService mastershipService, TaskExecuteService taskExecuteService, PacketService packetService, DeviceService deviceService, InterfaceService interfaceService, MultipartRequestService multipartRequestService){
        this.netStats = new MultipathNetStatsCache(this);
        this.flowRuleService = flowRuleService;
        this.mastershipService = mastershipService;
        this.taskExecuteService = taskExecuteService;
        this.packetService = packetService;
        this.deviceService = deviceService;
        this.interfaceService = interfaceService;
        this.multipartRequestService = multipartRequestService;
    };


    public void start(){
        updateTaskInterval();
    }

    public void updateTaskInterval(){
        if (Objects.nonNull(detectionTask)){
            detectionTask.cancel();
        }
        detectionTask = taskExecuteService.scheduleAtFixedRate(()->NetStatsCollectionTask(),0,AppConfig.getDetectionInterval(), TimeUnit.MILLISECONDS);
    }

    public  void test() {
        Ip6Address extAddr = Ip6Address.valueOf("2101:db8::1");
        SeaId auxSeaId = SeaId.ZERO_SEAID;
        int mIra = 1;
        int emi = 1;
        List<List<Ip6Address>> nextHop = List.of(
                List.of(Ip6Address.valueOf("2001:db8::1"), Ip6Address.valueOf("2001:db8::2")),
                List.of(Ip6Address.valueOf("2001:db8::3"), Ip6Address.valueOf("2001:db8::4"))
        );
        RelayNextHop relayNextHop1 = new RelayNextHop(extAddr,auxSeaId,mIra,emi,nextHop);
        RelayNextHop relayNextHop2 = new RelayNextHop(extAddr,auxSeaId,mIra,emi,nextHop);
        int hashValue = Objects.hash(extAddr, auxSeaId, mIra, emi, nextHop);
        int hashValue1 = relayNextHop1.hashCode();
        int hashValue2 = relayNextHop2.hashCode();
        boolean a = relayNextHop1.equals(relayNextHop2);
        boolean b = Objects.equals(relayNextHop1,relayNextHop2);
        HashMap<RelayNextHop,Ip6Address> relayMap = new HashMap<>();
        relayMap.put(relayNextHop1,Ip6Address.ZERO);
        boolean c = relayMap.containsKey(relayNextHop1);
        relayMap.put(relayNextHop1,Ip6Address.valueOf("2100::1"));
        boolean d = relayMap.containsKey(relayNextHop2);
        relayMap.put(relayNextHop2,Ip6Address.valueOf("2200::1"));
        System.out.println("Hash value: " + hashValue);
        System.out.println("Hash value1: " + hashValue1);
        System.out.println("Hash value2: " + hashValue2);
    }

    private void testInjection(){
        DeviceId deviceId = DeviceId.deviceId("pof:00000000000003ee");
        Ip6Address srcIp = Ip6Address.valueOf("2001:1006:200:beef::2");
        Ip6Address extAddr = Ip6Address.valueOf("2001:2014:200:beef::2");
        SeaId auxId = SeaId.valueOf("d6fcbe8495089d7525882f7a84b12e80e1ab8c46");
        List<List<Ip6Address>> paths = new ArrayList<>();
        paths.add(Arrays.asList(Ip6Address.valueOf("2100::1"), Ip6Address.valueOf("2100::2")));
        paths.add(Arrays.asList(Ip6Address.valueOf("2200::1"), Ip6Address.valueOf("2200::2")));
        RelayNextHop relayNextHop = new RelayNextHop(extAddr,auxId,2,2,paths);
        addNetStatsTarget(deviceId,srcIp,relayNextHop);
    }
    public void stop(){
        detectionTask.cancel();
    }

    public synchronized boolean addNetStatsTarget(DeviceId deviceId, Ip6Address srcPeIp, RelayNextHop relayNextHop){
        LOGGER.info("adding netstats collecting target. device {}, srcPe {}, relay {}",deviceId,srcPeIp,relayNextHop);
        if(netStats.addNetStatsTarget(deviceId,srcPeIp,relayNextHop)){
            addRttCollectingTarget(deviceId,relayNextHop,srcPeIp);
            addPktLossCollectingTarget(deviceId,srcPeIp,relayNextHop);
            LOGGER.info("target added");
            return true;
        }
        return false;
    }
//    public  boolean addNetStatsTarget(DeviceId deviceId,  RelayNextHop relayNextHop){
//        Ip6Address srcIp = getRelaySrcIp(deviceId,relayNextHop);
//        return addNetStatsTarget(deviceId,srcIp,relayNextHop);
//    }
    public void addRttCollectingTarget(DeviceId deviceId, RelayNextHop relayNextHop, Ip6Address srcPeIp){
        RttProbInfo probInfo = rttCollectingPathMap.get(deviceId);
        if(probInfo != null){
            probInfo.addRelayNextHop(relayNextHop,srcPeIp);
        }else{
            rttCollectingPathMap.put(deviceId,new RttProbInfo(relayNextHop,srcPeIp,deviceId));
        }
    }
    public void addPktLossCollectingTarget(DeviceId deviceId, Ip6Address srcPeIp, RelayNextHop relayNextHop){
        List<List<Ip6Address>> pathSet = relayNextHop.getNextHop();
        for(List<Ip6Address> path : pathSet){
            if(path == null){
                continue;
            }
            Ip6Address srcIp = srcPeIp;
            for(Ip6Address ip : path){
                pktLossQueryIpMap.putIfAbsent(srcIp,new PktLossQueryInFo(deviceId,ip));
                pktLossQueryIpMap.get(srcIp).addQueryIp(ip);
                srcIp = ip;
            }
            pktLossQueryIpMap.putIfAbsent(srcIp,new PktLossQueryInFo(deviceId,relayNextHop.getExtAddr()));
            pktLossQueryIpMap.get(srcIp).addQueryIp(relayNextHop.getExtAddr());
        }
    }
    //TODO 实现网络状态cache的删除，目前只删了探测列表
    public synchronized boolean delNetStatsTarget(DeviceId deviceId, Ip6Address srcPeIp, RelayNextHop relayNextHop){
        if(netStats.delPathRttMap(deviceId,relayNextHop) && netStats.delPktLossRateMap(srcPeIp,relayNextHop)){
            delPktLossCollectingTarget(deviceId,srcPeIp,relayNextHop);
            delRttCollectingTarget(deviceId,relayNextHop);

            return true;
        }
        return false;
    }

    //TODO 实现网络状态cache的删除，目前只删了探测列表
    public  boolean delNetStatsTarget(DeviceId deviceId, RelayNextHop relayNextHop){
//        if(netStats.delPathRttMap(deviceId,relayNextHop) && netStats.delPktLossRateMap(srcPeIp,relayNextHop)){
//            delPktLossCollectingTarget(deviceId,srcPeIp,relayNextHop);
//            delRttCollectingTarget(deviceId,relayNextHop);
//
//            return true;
//        }
//        return false;
        Ip6Address srcPeIp = getRelaySrcIp(deviceId,relayNextHop);
        delPktLossCollectingTarget(deviceId,srcPeIp,relayNextHop);
        delRttCollectingTarget(deviceId,relayNextHop);
        return true;

    }
    public void delRttCollectingTarget(DeviceId deviceId, RelayNextHop relayNextHop){
        RttProbInfo probInfo = rttCollectingPathMap.get(deviceId);
        if(probInfo != null){
            probInfo.delRelayNextHop(relayNextHop,getSrcPeIp(deviceId,relayNextHop));
            if(probInfo.isEmpty()){
                rttCollectingPathMap.remove(deviceId);
            }
        }else{
            rttCollectingPathMap.remove(deviceId);
        }
    }

    public void delPktLossCollectingTarget(DeviceId deviceId, Ip6Address srcPeIp, RelayNextHop relayNextHop){
        List<List<Ip6Address>> pathSet = relayNextHop.getNextHop();
        for(List<Ip6Address> path : pathSet){
            if(path == null){
                continue;
            }
            Ip6Address srcIp = srcPeIp;
            for(Ip6Address ip : path){
                PktLossQueryInFo pktLossQueryinfo = pktLossQueryIpMap.get(srcIp);
                if(pktLossQueryinfo == null){
                    pktLossQueryIpMap.remove(srcIp);
                    srcIp = ip;
                    continue;
                }
                pktLossQueryinfo.delQueryIp(ip);
                if(pktLossQueryinfo.isEmpty()){
                    pktLossQueryIpMap.remove(srcIp);
                }
                srcIp = ip;
            }
            PktLossQueryInFo pktLossQueryinfo = pktLossQueryIpMap.get(srcIp);
            if(pktLossQueryinfo == null){
                pktLossQueryIpMap.remove(srcIp);
                continue;
            }
            pktLossQueryinfo.delQueryIp(relayNextHop.getExtAddr());
            if(pktLossQueryinfo.isEmpty()){
                pktLossQueryIpMap.remove(srcIp);
            }
        }
    }

    public void sendRttCollectingPkt(DeviceId deviceId, RelayNextHop relayNextHop, List<Ip6Address> path){
        Ip6Address srcIp = getSrcPeIp(deviceId,relayNextHop);
        if (Objects.isNull(srcIp)) {
            LOGGER.info("the srcIP is null for deviceId {}, {}", deviceId, relayNextHop.toString());
            return;
        }
        Ip6Address extAddr = relayNextHop.getExtAddr();
        Ip6Address dstIp = path.stream().findFirst().orElse(extAddr);//path为空时为基准路径
        int emi = relayNextHop.getEmi();
        SeaId dstSeaId = SeaId.ZERO_SEAID;
        SeaId auxSeaId = relayNextHop.getAuxSeaId();
        Set<CustomInfo> customInfos = new HashSet<>();
        int mIra = relayNextHop.getmIra();
        int uIra = 1;
        if(path.isEmpty()){//基准路径不进行换na
            mIra = 0;
            uIra = 0;
        }
        customInfos.add(CustomInfo.valueOf(CustomInfoType.RTT_TIME_STAMP,new byte[CustomInfoType.RTT_TIME_STAMP.getDataLen()]));
        Ethernet ethernet = NetStatDetectionMessage.buildPacket(MultipathCtlPktType.REQUEST,dstSeaId,srcIp ,dstIp, mIra, uIra, emi, extAddr, auxSeaId, path, srcIp,extAddr,customInfos, getSequenceNumber());
        OutboundPacket pkt = getOutboundPacket(deviceId,ethernet);
        packetService.emit(pkt);
    }
    public void sendPktLossCollectingPkt(DeviceId outDevice, Ip6Address targetIp, Set<Ip6Address> dstIpSet){
        SeaId seaId = SeaId.ZERO_SEAID;
        Set<CustomInfo> customInfos = new HashSet<>();
        ByteBuffer bb = ByteBuffer.allocate(CustomInfoType.PKT_LOSS.getDataLen());
        for(Ip6Address ip : dstIpSet){
            if(ip == null){
                continue;
            }
            bb.clear();
            bb.put(ip.toOctets());
            CustomInfo customInfo = CustomInfo.valueOf(CustomInfoType.PKT_LOSS,bb.array());
            customInfos.add(customInfo);
        }
        Ethernet ethernet = NetStatDetectionMessage.buildPacket(MultipathCtlPktType.REQUEST,seaId,Ip6Address.ZERO,targetIp,0,0,0,targetIp,seaId,new ArrayList<>(),Ip6Address.ZERO,targetIp,customInfos,getSequenceNumber());
        OutboundPacket pkt = getOutboundPacket(outDevice,ethernet);
        packetService.emit(pkt);
    }

    public short getSequenceNumber(){
        return detectionRound;
    }

    public boolean isSequenceNumberValid(short sequenceNumber){
        return sequenceNumber == pendingSequenceNumber;
    }
    public void detectionRoundIncrease(){
        if(detectionRound == Short.MAX_VALUE){
            detectionRound = 0;
        }else{
            detectionRound+=1;
        }
    }

    public void NetStatsCollectionTask(){
        //更换valid sequenceNumber
        pendingSequenceNumber = getSequenceNumber();
        //rtt detection
        for(Map.Entry<DeviceId, RttProbInfo> deviceProbInfo : rttCollectingPathMap.entrySet()){
            DeviceId deviceId = deviceProbInfo.getKey();
            RttProbInfo rttProbInfo = deviceProbInfo.getValue();
            for(RelayNextHop relayNextHop : rttProbInfo.getRelayNetHopSet()){
                for(List<Ip6Address> path : relayNextHop.getNextHop()){
                    if(path == null){
                        continue;
                    }
                    sendRttCollectingPkt(deviceId,relayNextHop,path);
                    LOGGER.info("RTT PROB send.device {} relay {}",deviceId,relayNextHop);
                }
                sendRttCollectingPkt(deviceId,relayNextHop,new ArrayList<>());
                LOGGER.info("RTT PROB Underlay send.device {} relay {}",deviceId,relayNextHop);
            }
        }
        //pktLoss detection
        for(Map.Entry<Ip6Address, PktLossQueryInFo> entry : pktLossQueryIpMap.entrySet()){
            PktLossQueryInFo queryInFo = entry.getValue();
            Ip6Address srcIp = entry.getKey();
            DeviceId deviceId = findLocalDeviceWithIp(srcIp);
            if(deviceId != null){//设备在控制域内
                //TODO 直接查flowrule信息获取丢包数
                updatePktLoss4LocalDevice(deviceId,srcIp,queryInFo.getQueryIps());
                LOGGER.info("RTT multipart send.device {} srcip {} query ips {}",deviceId,srcIp,queryInFo.getQueryIps());
            }else{
                //不在控制域内
                sendPktLossCollectingPkt(queryInFo.getSrcDevice(), srcIp, queryInFo.getQueryIps());
            }
        }
        detectionRoundIncrease();
    }

    private Ip6Address getSrcPeIp(DeviceId deviceId, RelayNextHop relayNextHop){
        return rttCollectingPathMap.getOrDefault(deviceId,new RttProbInfo()).getRelaySrc(relayNextHop);
    }

    /**
     * 获取基准路径时延，超过2个周期没有更新时延或没有查询到则返回-1
     * @param deviceId
     * @param relayNextHop
     * @return
     */
    public long getUnderlayRtt(DeviceId deviceId, RelayNextHop relayNextHop){
        List<PathRtt> pathsRtt = netStats.getPathRtt(deviceId,relayNextHop);
        if(pathsRtt == null || pathsRtt.isEmpty()){
            return -1;
        }
        PathRtt rttInfo = pathsRtt.get(pathsRtt.size()-1);
        if(rttInfo == null){
            return -1;
        }
        long curtime = System.currentTimeMillis();
        if(curtime - rttInfo.getTimeStamp()>2*AppConfig.getDetectionInterval()){
            return -1;
        }else {
            return rttInfo.getRtt();
        }
    }

    /**
     * 获取所有路径Rtt，返回列表末尾为基准路径，其余路径时延下标与relayNextHop中路径下标一一对应
     * @param deviceId
     * @param relayNextHop
     * @return 无探测任务时返回null，为收集到数据的路径rtt为null
     */
    public List<Long> getRelayRtt(DeviceId deviceId, RelayNextHop relayNextHop){
        List<PathRtt> pathsRtt = netStats.getPathRtt(deviceId,relayNextHop);
        if(pathsRtt == null || pathsRtt.isEmpty()){
            return null;
        }
        List<Long> rttList = new ArrayList<>();
        long curtime = System.currentTimeMillis();
        long expireTime = 2*AppConfig.getDetectionInterval();
        for(PathRtt rttInfo : pathsRtt){
            if(rttInfo == null || curtime - rttInfo.getTimeStamp()> expireTime){
                rttList.add(null);
            }else{
                rttList.add(rttInfo.getRtt());
            }
        }
        return rttList;
    }
    public List<Double> getRelayPktLoss(DeviceId deviceId, RelayNextHop relayNextHop){
        RttProbInfo rttProbInfo = rttCollectingPathMap.get(deviceId);
        if(rttProbInfo == null){
            return null;
        }
        Ip6Address srcIp = rttProbInfo.getRelaySrc(relayNextHop);
        if(srcIp == null){
            return null;
        }
        List<Double> pktLossNums = netStats.getPathsMaxPktLossRate(srcIp,relayNextHop);
        return pktLossNums;
    }

    public Ip6Address getRelaySrcIp(DeviceId deviceId, RelayNextHop relayNextHop){
        RttProbInfo rttProbInfo = rttCollectingPathMap.get(deviceId);
        if(rttProbInfo == null){
            return null;
        }
        Ip6Address srcIp = rttProbInfo.getRelaySrc(relayNextHop);
        return srcIp;
    }

    public void updatePktLoss4LocalDevice(DeviceId deviceId, Ip6Address srcIp,Set<Ip6Address> targetIpSet){
        LOGGER.info("updatePktLoss4LocalDevice; deviceId {}, srcIp {}, targetIpSet {} ",deviceId,srcIp,targetIpSet.toString());
        sendPktLossQueryPof(deviceId);//发送全量查询
    }
    public void sendPktLossQueryPof(DeviceId deviceId){
        createFlowStatsReq(deviceId);
    }

    private  void createFlowStatsReq(DeviceId deviceId) {
        FlowReqBody req = new FlowReqBody((short)96, (short) 0, 0xFFFFFFFFFFFFFFFFL, 0xFFFFFFFFFFFFFFFFL);
        List<Object> reqList = new ArrayList<>();
        reqList.add((Object)req);
        multipartRequestService.sendMultipartReq(new DefaultMultipartReqInfo(deviceId, MultipartReqInfo.QueryType.FLOW, MultipartReqInfo.RequestFlag.REPLY_ONE, reqList));
    }

    public void updatePktLossOnFlowModChange(Ip6Address srcIp, Ip6Address dstIp, long sampleTotal, long samplePktLoss, long timeStamp){
        netStats.updatePktLoss(srcIp,dstIp,sampleTotal,samplePktLoss,timeStamp);
    }
    /**
     * 查找控制内包含srcIp的设备
     * @param srcIp
     * @return
     */
    public DeviceId findLocalDeviceWithIp(Ip6Address srcIp){//暂不支持重复Ip或多局域网情况
        Set<Interface> interfaces = interfaceService.getInterfacesByIp(srcIp);
        if(interfaces.size()>1){
            LOGGER.warn("have duplicate Ip in the same controll space!! pkt loss detection may be unreliable! duplicated Ip {}", srcIp);
        }
        Interface localInterface = interfaces.stream().filter(anInterface -> deviceService.isAvailable(anInterface.connectPoint().deviceId())).findFirst().orElse(null);
        if(localInterface != null){
            return localInterface.connectPoint().deviceId();
        }else {
            return null;
        }
    }

    public void updateNetStatsFromMsg(DeviceId deviceId, NetStatDetectionMessage msg){
        ScmpIdHeader scmpId = msg.getScmpIdHeader();
        if(scmpId.getMucmpType() == MultipathCtlPktType.REPLY){
            Set<CustomInfo> customInfos = scmpId.getCustomInfos();
            if(isRttCustomInfo(customInfos)){
                updateRttFromMsg(deviceId,msg,customInfos);
            }
            if(isPktLossCustomInfo(customInfos)){
                updatePktLossFromMsg(msg, customInfos);
            }
        }
    }

    public void replyCtlMessage(DeviceId deviceId,NetStatDetectionMessage ctlMsg, Ip6Address srcIp, Ip6Address dstIp){
        SeaId seaId = ctlMsg.getDstSeaId();
        ScmpIdHeader scmpIdHeader = ctlMsg.getScmpIdHeader();
        Ip6Address targetIp = scmpIdHeader.getMtpDst();
        Set<CustomInfo> customInfos = scmpIdHeader.getCustomInfos();
        byte[] ipTemp = new byte[16];
        ByteBuffer converter = ByteBuffer.allocate(8);
        for(CustomInfo customInfo : customInfos){
            ByteBuffer bb  = ByteBuffer.wrap(customInfo.getValue());
            converter.clear();
            bb.get(ipTemp);
            Ip6Address queryIp = Ip6Address.valueOf(ipTemp);
            PktLossStats pktLossStat = netStats.getPktLossStat(targetIp, queryIp);
            bb.put(MultipathCommonUtil.getLower4ByteOfLong(pktLossStat.getPktTotal()));
            bb.put(MultipathCommonUtil.getLower4ByteOfLong(pktLossStat.getLostPkt()));
            bb.put(MultipathCommonUtil.getLower4ByteOfLong(pktLossStat.getTimeStamp()));
        }
        Ethernet ethernet = NetStatDetectionMessage.buildPacket(MultipathCtlPktType.REPLY,seaId,dstIp,srcIp,0,0,0,srcIp,seaId,new ArrayList<>(),srcIp,dstIp,customInfos,getSequenceNumber());
        OutboundPacket pkt = getOutboundPacket(deviceId,ethernet);
    }
    public void updatePktLossFromMsg(NetStatDetectionMessage msg, Set<CustomInfo> customInfos){
        ScmpIdHeader scmpIdHeader = msg.getScmpIdHeader();
        Ip6Address srcIp = scmpIdHeader.getMtpSrc();
        IdpHeader idpHeader = msg.getIdpHeader();
        byte[] ipBytes = new byte[16];
        byte[] pktNum = new byte[4];
        byte[] timeStampBytes = new byte[4];
        for(CustomInfo customInfo : customInfos){
            byte[] pktLossInfo = customInfo.getValue();
            ByteBuffer bb = ByteBuffer.wrap(pktLossInfo);
            bb.get(ipBytes);
            Ip6Address dstIp = Ip6Address.valueOf(ipBytes);
            bb.get(pktNum);
            long sampledPktTotal = MultipathCommonUtil.byteArrayToUnsignedInt(pktNum);
            bb.get(pktNum);
            long sampledPktLoss = MultipathCommonUtil.byteArrayToUnsignedInt(pktNum);
            bb.get(timeStampBytes);
            long timeStamp = MultipathCommonUtil.byteArrayToUnsignedInt(timeStampBytes);
            netStats.updatePktLoss(srcIp,dstIp,sampledPktTotal,sampledPktLoss,timeStamp);
        }
    }

    public boolean isRttCustomInfo(Set<CustomInfo> customInfos){
        Optional<CustomInfo> customInfoOptional = customInfos.stream().findFirst();
        if(customInfoOptional.isPresent()){
            CustomInfoType type = customInfoOptional.get().getType();
            if (type == CustomInfoType.RTT_TIME_STAMP){
                return true;
            }
        }
        return false;
    }

    public boolean isPktLossCustomInfo(Set<CustomInfo> customInfos){
        Optional<CustomInfo> customInfoOptional = customInfos.stream().findFirst();
        if(customInfoOptional.isPresent()){
            CustomInfoType type = customInfoOptional.get().getType();
            if (type == CustomInfoType.PKT_LOSS){
                return true;
            }
        }
        return false;
    }

    public void updateRttFromMsg(DeviceId deviceId, NetStatDetectionMessage msg, Set<CustomInfo> customInfos){
        ScmpIdHeader scmpIdHeader = msg.getScmpIdHeader();
        Ip6Address extAddr = scmpIdHeader.getMtpDst();
        IdpHeader idpHeader = msg.getIdpHeader();
        List<SeaId> auxSeaIds = idpHeader.getAuxSeaIds();
        SeaId auxId = auxSeaIds.get(0);
        List<Ip6Address> path = new ArrayList<>();
        for (int i = auxSeaIds.size()-1; i>0; i--){
            SeaId auxIp = auxSeaIds.get(i);
            ByteBuffer bb = ByteBuffer.wrap(auxIp.getSeaId());
            bb.position(4);
            byte[] ipBytes = new byte[16];
            bb.get(ipBytes);
            Ip6Address ip = Ip6Address.valueOf(ipBytes);
            path.add(ip);
        }
        int mIra = idpHeader.getMIrA();
        int emi = idpHeader.getEmi();
        CustomInfo timeStampInfo = customInfos.stream().findFirst().get();
        byte[] timeStamps = timeStampInfo.getValue();
        ByteBuffer bb = ByteBuffer.wrap(timeStamps);
        byte[] timeBit = new byte[8];
        bb.get(timeBit);
        BigInteger sendTime = MultipathCommonUtil.byteArray2Unsigned(timeBit);
        bb.get(timeBit);
        BigInteger recieveTime = MultipathCommonUtil.byteArray2Unsigned(timeBit);
        LOGGER.debug("sendTime={}, recieveTime={}", sendTime, recieveTime);
        long rtt = recieveTime.subtract(sendTime).longValue();
        netStats.updateRtt(deviceId,extAddr,auxId,mIra,emi,path,rtt,System.currentTimeMillis());
    }

    private OutboundPacket getOutboundPacket(DeviceId deviceId, IPacket packet) {

        TrafficTreatment.Builder builder = DefaultTrafficTreatment.builder();
        InstructionTreatment treatment = new InstructionTreatment();
        int gotoTable = MultipathConsts.OFIB1_TABLE_ID;
        OFMatch20 idpOffset = new OFMatch20(FieldId.PACKET_METADATA,IDP_OFFSET_IN_PACKETMETADATA,8);
        treatment.addInstruction(new OFInstructionSetPacketOffset(idpOffset));
        treatment.addInstruction(new OFInstructionGotoTable(gotoTable));
        builder.extension(treatment, deviceId);

        return new DefaultOutboundPacket(deviceId, builder.build(), ByteBuffer.wrap(packet.serialize()));
    }
}
