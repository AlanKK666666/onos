package nnnmc.seanet.controller.pofperf;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.net.ResponseCache;
import java.text.SimpleDateFormat;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Predicate;
import java.util.stream.Collectors;

import org.apache.commons.collections.CollectionUtils;
import org.apache.commons.collections.MapUtils;
import org.jboss.netty.bootstrap.ClientBootstrap;
import org.jboss.netty.channel.ChannelPipeline;
import org.jboss.netty.channel.ChannelPipelineFactory;
import org.jboss.netty.channel.Channels;
import org.jboss.netty.channel.socket.nio.NioClientSocketChannelFactory;
import org.onosproject.floodlightpof.protocol.statistics.OFPortStatisticsReply;
import org.onosproject.floodlightpof.protocol.*;
import org.onosproject.floodlightpof.protocol.OFPacketIn.OFPacketInReason;
import org.onosproject.floodlightpof.protocol.instruction.*;
import org.onosproject.floodlightpof.protocol.statistics.OFBlockStatisticsReply;
import org.onosproject.floodlightpof.protocol.statistics.OFBlockStatisticsRequest;
import org.onosproject.floodlightpof.protocol.statistics.OFFlowStatisticsReply;
import org.onosproject.floodlightpof.protocol.statistics.OFFlowStatisticsRequest;
import org.onosproject.floodlightpof.protocol.statistics.OFStatisticsType;
import org.onosproject.floodlightpof.protocol.statistics.OFTableStatisticsReply;
import org.onosproject.floodlightpof.protocol.statistics.OFTableStatisticsRequest;
import org.onosproject.floodlightpof.protocol.table.*;
import org.onosproject.floodlightpof.protocol.statistics.OFStatistics;
import org.onosproject.floodlightpof.protocol.statistics.OFQueueExpStats;
import org.onosproject.floodlightpof.protocol.statistics.OFQueueStatisticsReply;
import org.onosproject.floodlightpof.protocol.statistics.OFQueueStatsPropHeader;
import org.onosproject.floodlightpof.protocol.statistics.OFQueueStatsPropExperimenter;
import org.onosproject.net.flow.FlowRule;
import org.onosproject.pof.FieldId;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import nnnmc.seanet.controller.pofperf.util.TransUtil;

/*
GOTO_TABLE:
ofinstruction:t=GOTO_TABLE;l=16;ntid=29;fn=0;poff=0;match(0)=

SET_FIELD:
OFInstructionSetField [fieldSetting=;fid=1;ofst=0;len=48;val=a42305000001;mask=ffffffffffff],

PACKET_IN:
ofinstruction:t=PACKET_IN;l=16;rz=0x[0*7]1

OUTPUT:
OFInstructionOutput [pordIdValueType=0, outPutType=OUTP, metadataOffset=0, metadataLength=0, packetOffset=0, portId=2, portIdField=null]
*/

public class PofSwitchSimulator extends PofSwitch {
    public final static int FLOOD_PORT_ID = -5;


    public static String INSTRUCTION_TYPE_GOTO_TABLE="GOTO_TABLE";
    public static String INSTRUCTION_TYPE_SET_FIELD="OFInstructionSetField";
    public static String INSTRUCTION_TYPE_PACKET_IN="PACKET_IN";
    public static String INSTRUCTION_TYPE_OUTPUT="OFInstructionOutput";
    public static byte[] ISIS_DST_MAC_1 = {0x01, (byte) 0x80, (byte) 0xc2, 0x00, 0x00, 0x14};
    public static byte[] ISIS_DST_MAC_2 = {0x01, (byte) 0x80, (byte) 0xc2, 0x00, 0x00, 0x15};

    private ClientBootstrap bootstrap;
    private PofPerfConfig config;
    protected volatile List<PofChannel> channels = new CopyOnWriteArrayList<>();

    public static final boolean DIRECT_PACKET_IN_FLAG = false;

    protected List<PofSwitchPort> portList = new ArrayList<>();

    private final Logger log = LoggerFactory.getLogger(getClass());
    private static AtomicInteger idGen = new AtomicInteger(1000);

    public Map<Short, Map<Long, OFFlowMod>> tableMap = new ConcurrentHashMap<>();
    public Map<Long, OFInstructionBlockMod> instructionBlockModMap = new ConcurrentHashMap<>();
    public Map<Short, OFTableMod> tableModMap = new ConcurrentHashMap<>();
    protected Map<Integer, OFPortStatisticsReply> portState = new ConcurrentHashMap<>();
    protected Map<Integer, LocalDateTime> portStatsUpdateTimeMap = new ConcurrentHashMap<>();

    /**
     * table default instruction block cookie
     */
    public Map<Short, Long> tableDefaultIBlockCookieMap = new ConcurrentHashMap<>();

    public static long firstLLDPPacketOutTime = 0;
    public static long lastLLDPPacketInTime = 0;

    public PofSwitchSimulator() {
        super.setId(idGen.getAndIncrement());
        // i: Number of ports connected to each pofswitch
        for (int i = 0; i < PORT_NUM; i++) {
            portList.add(new PofSwitchPort(this, i));
        }
    }

    public PofSwitchSimulator(ClientBootstrap bootstrap, PofPerfConfig config) {
        this();
        this.bootstrap = bootstrap;
        this.config = config;
    }

    @Override
    public PofSwitchPort getPort(int i) {
        return portList.get(i);
    }

    @Override
    public void packetReceived(PofSwitchPort port, byte[] pkt) {
        if (pkt == null) {
            return;
        }
        if (getState() == PofSwitchState.ACTIVE) {
            if (DIRECT_PACKET_IN_FLAG) {
                //				if(pkt!=null) {
                //					System.out.println("sw:" + this.getId() + ",port=" + port.getId() + ",pkt=" + Ethernet.bytesToHex(pkt));
                //				}

                directPacketIn(port, pkt);

            } else {
                try {
                    //					byte[] dstMac = Arrays.copyOf(pkt, 6);
                    //					if(Arrays.equals(dstMac, ISIS_DST_MAC_1) || Arrays.equals(dstMac, ISIS_DST_MAC_2)) {
                    //						System.out.println("sw:" + this.getId() + ",port=" + port.getId() + ",pkt=" + Ethernet.bytesToHex(Arrays.copyOf(pkt, 128)));
                    //					}
                    //					if(pkt!=null) {
                    //						System.out.println("sw:" + this.getId() + ",port=" + port.getId() + ",pkt=" + Ethernet.bytesToHex(pkt));
                    //					}
                    processReceivedPacket(port, pkt);
                } catch(StackOverflowError e) {
                    System.out.println("StackOverflowError");
//	    		  System.out.println("####################table begin");
//	    		  System.out.println("**********************sw" + this.getId());
//	    		  if(this.tableMap.get((byte)7) != null) {
//		    		  for(OFFlowMod flowMod : this.tableMap.get((byte)7).values()) {
//		    			  System.out.println("----------table7");
//		    			  this.printFlowMod(flowMod);
//		    		  }
//	    		  }
//	    		  if(this.tableMap.get((byte)9) != null) {
//		    		  for(OFFlowMod flowMod : this.tableMap.get((byte)9).values()) {
//		    			  System.out.println("----------table9");
//		    			  this.printFlowMod(flowMod);
//		    		  }
//	    		  }
//	    		  System.out.println("####################table end");
                }

            }
        }
    }

    @Override
    public void sendPacket(PofSwitchPort port, byte[] pkt) {
        port.sendPacketDown(pkt);
    }

    @Override
    public int getState() {
        Optional<PofChannel> channelOpt = getMasterChannel();
        return channelOpt.map(PofChannel::getState).orElse(PofSwitchState.INIT);
    }

    private Optional<PofChannel> getMasterChannel() {
        return getChannel(pofChannel -> Objects.equals(pofChannel.getRole(), OFControllerRole.ROLE_MASTER));
    }

    protected PofChannel getChannel() {
        Optional<PofChannel> pofChannelOpt = getChannel(pofChannel -> Objects.equals(pofChannel.getRole(), OFControllerRole.ROLE_MASTER)
                && pofChannel.getState() == PofSwitchState.ACTIVE);
        if (!pofChannelOpt.isPresent()) {
            pofChannelOpt = getMasterChannel();
        }

        return pofChannelOpt.orElse(null);
    }

    protected Optional<PofChannel> getChannel(Predicate<PofChannel> filter) {
        return channels.stream().filter(filter).findFirst();
    }

    protected void writeMsg(List<OFMessage> msgList) {
        PofChannel pofChannel = getChannel();
        if (Objects.isNull(pofChannel)) {
            List<OFType> msgTypeList = msgList.stream().map(OFMessage::getType).collect(Collectors.toList());
            log.error("cannot find channel for {}", msgTypeList);
            return;
        }
        pofChannel.getChannel().write(msgList);
    }

    protected void writeMsg(OFMessage msg) {
        PofChannel pofChannel = getChannel();
        if (Objects.isNull(pofChannel)) {
            log.error("cannot find channel for {}", msg.getType());
            return;
        }
        pofChannel.getChannel().write(msg);
    }

    protected void sendFlowRemovedMsgToCtl(OFFlowMod flowMod) {
        List<OFMessage> msglist = new ArrayList<OFMessage>();

        OFFlowRemoved removeflow = new OFFlowRemoved();
        removeflow.setCookie(flowMod.getCookie());
        removeflow.setTableId(flowMod.getTableId());

        removeflow.setReason(FlowRule.FlowRemoveReason.DELETE);
        removeflow.setPriority((short) flowMod.getPriority());
        removeflow.setIdleTimeout((short) flowMod.getIdleTimeout());
        removeflow.setHardTimeout((short) flowMod.getHardTimeout());
        removeflow.setFlowMetadata(new byte[64]);
        msglist.add(removeflow);

        writeMsg(msglist);
    }

    @Override
    public void notifyInstructionBlockMod(OFInstructionBlockMod instructionBlockMod) {
        // boolean added = flowAdded(instructionBlockMod, OFFlowAdded.OFFlowType.BLOCK);
        // boolean added = flowFailed(instructionBlockMod, OFFlowAdded.OFFlowType.BLOCK);
        // if (!added) {
        //     return;
        // }
        instructionBlockModMap.put(instructionBlockMod.getCookie(), instructionBlockMod);
        {

            //					System.out.println("sw:" + this.getId() + "，接收 instructionBlockMod id= " +instructionBlockMod.getCookie() + " , "+ new Date());
            //					printInstructionBlockModBasicInfo(instructionBlockMod);
            //					printInstructionList(instructionBlockMod);
            //					System.out.println("sw:" + this.getId() + "," + instructionBlockModMap.keySet());
        }
    }

    @Override
    public void notifyTableMod(OFTableMod msg) {
        OFTableMod tableMod = msg;
        switch (tableMod.getCommand()) {
            case OFPTC_MODIFY:
            case OFPTC_ADD:
                // boolean added = flowAdded(tableMod, OFFlowAdded.OFFlowType.TABLE);
                // boolean added = flowFailed(tableMod, OFFlowAdded.OFFlowType.TABLE);
                // if (!added) {
                //     return;
                // }
                tableDefaultIBlockCookieMap.put(tableMod.getTableId(), tableMod.getDefaultIblockCookie());
                tableModMap.put(tableMod.getTableId(), tableMod);
                break;
            case OFPTC_DELETE:
                tableDefaultIBlockCookieMap.remove(tableMod.getTableId());
                tableModMap.remove(tableMod.getTableId());
                break;
        }
    }

    @Override
    public void multipartReply(OFMultipartRequest msg) {
        OFMultipartReply multipartReply = new OFMultipartReply();
        multipartReply.setXid(msg.getXid());
        multipartReply.setStatisticType(msg.getStatisticType());
        int index = 0;
        int len = 10;
        List<OFStatistics> lastReply = new ArrayList<>();
        List<OFStatistics> currentReply;
        while (true) {
            currentReply = getOfStatistics(msg, index, len);

            if (CollectionUtils.isEmpty(currentReply)) {
                multipartReply.setFlags(OFMultipartReply.OFStatisticsReplyFlags.REPLY_ONE.getTypeValue());
                multipartReply.setStatistics(lastReply);
                //	multipartReply.setLength(getLength(multipartReply));
                // 176
                writeMsg(multipartReply);
                index += len;
            } else {
                if (CollectionUtils.isNotEmpty(lastReply)) {
                    multipartReply.setFlags(OFMultipartReply.OFStatisticsReplyFlags.REPLY_MORE.getTypeValue());
                    multipartReply.setStatistics(lastReply);
//					multipartReply.setLength(getLength(multipartReply));
                    // 176
                    writeMsg(multipartReply);
                }
                index += len;
                lastReply = currentReply;
            }
            if (CollectionUtils.isEmpty(currentReply)) {
                break;
            }
        }
    }

    private List<OFStatistics> getOfStatistics(OFMultipartRequest msg, int index, int len) {
        OFStatisticsType statisticType = msg.getStatisticType();
        switch (statisticType){
            case QUEUE:
                return getQueueStats();
            case FLOW:
                return getFlowStats(msg, index, len);
            case TABLE:
                return getTableStats(msg, index, len);
            case BLOCK:
                return getInstrBlockStats(msg, index, len);
            case PORT:
                return getPortStats(msg, index, len);
            default:
                break;
        }
        return new ArrayList<>();
    }

    private List<OFStatistics> getPortStats(OFMultipartRequest msg, int index, int len) {
        List<OFStatistics> statistics = msg.getStatistics();
        List<OFStatistics> result = new ArrayList<>();
        int portSize = Math.min(portList.size() - index, len);

        //log.info("{} {}", index, len);
        for (int i = index; i < portSize + index; i++) {
            PofSwitchPort pofSwitchPort = portList.get(i);
            int portNumber = pofSwitchPort.getId();
            //log.info("port:{} total size:{}", portNumber, portSize);
            updatePortStats(portNumber);
            OFPortStatisticsReply reply = portState.get(portNumber);
            result.add(reply);
        }
        return result;
    }

    private void updatePortStats(int portNumber) {
        OFPortStatisticsReply stats = portState.computeIfAbsent(portNumber, port -> {
            OFPortStatisticsReply reply = new OFPortStatisticsReply();
            reply.setPortNumber(portNumber);
            return reply;
        });
        updatePortStats(stats);
    }

    private void updatePortStats(OFPortStatisticsReply reply) {
        int portNumber = reply.getPortNumber();

        long egressLoad = getEgressLoad(portNumber);// Kbps
        float packetLossRate = getPacketLossRate();

        LocalDateTime lastPortStatsTime = getPorStatsUpdateTime(portNumber);
        int bytesPerPkt = 150; // 150 bytes每个包
        int intervalSec = Objects.isNull(lastPortStatsTime) ? 3 : (int) Duration.between(lastPortStatsTime, LocalDateTime.now()).abs().getSeconds(); // 60s 统计间隔
        int pktPerSec = 100; // 100个包每秒
        int packetNum = intervalSec * pktPerSec;
        long bytes = egressLoad * intervalSec * 1000 / 8;
        long reTxPackets = (long) (packetLossRate * packetNum);

        reply.setDurationSec(reply.getDurationSec() + intervalSec);
        reply.setDurationNsec(reply.getDurationSec() * 1000);
        reply.setreceivePackets(reply.getreceivePackets() + packetNum);
        reply.setReceiveBytes(reply.getReceiveBytes() + bytes);
        reply.setTransmitPackets(reply.getTransmitPackets() + packetNum);
        reply.setTransmitBytes(reply.getTransmitBytes() + bytes);
        reply.setUpBandWidth(1);
        reply.setDownBandWidth(1);
        //reply.setHighRelTransmitPackets(reply.getHighRelTransmitPackets().orElse(0L) + packetNum);
        //reply.setHighRelRetransmitPackets(reply.getHighRelRetransmitPackets().orElse(0L) + reTxPackets);

        updatePorStatsUpdateTime(portNumber);
    }

    private LocalDateTime getPorStatsUpdateTime(Integer portNumber) {
        return portStatsUpdateTimeMap.get(portNumber);
    }

    private LocalDateTime updatePorStatsUpdateTime(Integer portNumber) {
        return portStatsUpdateTimeMap.put(portNumber, LocalDateTime.now());
    }

    private List<OFStatistics> getInstrBlockStats(OFMultipartRequest msg, int index, int len) {
        List<OFStatistics> statistics = msg.getStatistics();
        List<OFStatistics> result = new ArrayList<>();
        if (CollectionUtils.isNotEmpty(statistics)) {
            return result;
        }
        for (OFStatistics stats : statistics) {
            OFBlockStatisticsRequest request = (OFBlockStatisticsRequest) stats;
            OFInstructionBlockMod blockMod = instructionBlockModMap.get(request.getCookie());
            if (Objects.isNull(blockMod)) {
                continue;
            }
            OFBlockStatisticsReply reply = new OFBlockStatisticsReply();
            reply.setFlag(request.getFlag());
            reply.setCookie(blockMod.getCookie());
            if (request.getFlag() == 0) {
                // return detail
                reply.setRelatedTableId((byte) blockMod.getRelatedTableId());
                reply.setInsNum(blockMod.getInstructionNum());
                reply.setInstructionList(blockMod.getInstructionList());
            }
            result.add(reply);
        }
        if (CollectionUtils.isEmpty(result) || result.size() <= len) {
            return result;
        }
        result = result.stream().sorted((t, t1) -> {
            OFBlockStatisticsReply flow1 = (OFBlockStatisticsReply) t;
            OFBlockStatisticsReply flow2 = (OFBlockStatisticsReply) t1;
            return (int)(flow1.getCookie() - flow2.getCookie());
        }).collect(Collectors.toList());
        if (index > result.size() - 1) {
            return new ArrayList<>();
        }
        len = Math.min(len, result.size() - index);
        return result.subList(index, index + len);
    }

    private List<OFStatistics> getTableStats(OFMultipartRequest msg, int index, int len) {
        List<OFStatistics> statistics = msg.getStatistics();
        List<OFStatistics> result = new ArrayList<>();
        if (CollectionUtils.isNotEmpty(statistics)) {
            return result;
        }
        for (OFStatistics stats : statistics) {
            OFTableStatisticsRequest request = (OFTableStatisticsRequest) stats;
            short tableId = request.getTableId();
            if (tableId == (byte)0xff) {
                // 所有表
                List<OFTableStatisticsReply> reply = tableMap.keySet().stream()
                        .map(aTableId -> getTableStatsReply(request, aTableId))
                        .filter(Objects::nonNull)
                        .collect(Collectors.toList());
                result.addAll(reply);
            } else {
                OFTableStatisticsReply reply = getTableStatsReply(request, tableId);
                if (Objects.nonNull(reply)) {
                    result.add(reply);
                }
            }
        }
        if (CollectionUtils.isEmpty(result) || result.size() <= len) {
            return result;
        }

        result = result.stream().sorted((t, t1) -> {
            OFTableStatisticsReply flow1 = (OFTableStatisticsReply) t;
            OFTableStatisticsReply flow2 = (OFTableStatisticsReply) t1;
            return flow1.getTableId() - flow2.getTableId();
        }).collect(Collectors.toList());
        if (index > result.size() - 1) {
            return new ArrayList<>();
        }
        len = Math.min(len, result.size() - index);
        return result.subList(index, index + len);
    }

    private OFTableStatisticsReply getTableStatsReply(OFTableStatisticsRequest request, short tableId) {
        OFTableMod tableMod = tableModMap.get(tableId);
        if (Objects.isNull(tableMod)) {
            return null;
        }
        OFTableStatisticsReply reply = new OFTableStatisticsReply();
        reply.setFlag(request.getFlag());

        reply.setTableId((byte) tableMod.getTableId());
        reply.setCookie(tableMod.getCookie());
        reply.setBlockCookie(tableMod.getDefaultIblockCookie());
        reply.setType(tableMod.getTableType().getValue());
        reply.setMatchFieldNum((byte) 0);
        if (request.getFlag() == 0) {
            // return detail
            reply.setKeyLen((short) tableMod.getKeyLength());
            reply.setSize(tableMod.getTableSize());
            reply.setMatchFieldNum(tableMod.getMatchFieldNum());
            reply.setMatchFieldList(tableMod.getMatchFieldList());
            reply.setTableName(tableMod.getTableName());
        }
        return reply;
    }

    private List<OFStatistics> getFlowStats(OFMultipartRequest msg, int index, int len) {
        List<OFStatistics> statistics = msg.getStatistics();
        List<OFStatistics> result = new ArrayList<>();
        if (CollectionUtils.isEmpty(statistics)) {
            return result;
        }
        for (OFStatistics stats : statistics) {
            OFFlowStatisticsRequest request = (OFFlowStatisticsRequest) stats;
            short tableId = request.getTableId();
            List<OFFlowStatisticsReply> reply;
            if (tableId == (byte) 0xff) {
                // 所有表
                reply = tableMap.keySet().stream().sorted()
                        .map(aTableId -> getFlowStatsReply(request, aTableId))
                        .filter(CollectionUtils::isNotEmpty)
                        .flatMap(Collection::stream)
                        .filter(Objects::nonNull)
                        .collect(Collectors.toList());
            } else {
                reply = getFlowStatsReply(request, tableId);
            }
            if (CollectionUtils.isNotEmpty(reply)) {
                result.addAll(reply);
            }
        }
        if (CollectionUtils.isEmpty(result) || result.size() <= len) {
            return result;
        }
        result = result.stream().sorted((t, t1) -> {
            OFFlowStatisticsReply flow1 = (OFFlowStatisticsReply) t;
            OFFlowStatisticsReply flow2 = (OFFlowStatisticsReply) t1;
            return (int)(flow1.getCookie() - flow2.getCookie());
        }).collect(Collectors.toList());
        if (index > result.size() - 1) {
            return new ArrayList<>();
        }
        len = Math.min(len, result.size() - index);
        return result.subList(index, index + len);
    }

    private List<OFFlowStatisticsReply> getFlowStatsReply(OFFlowStatisticsRequest request, short tableId) {
        Map<Long, OFFlowMod> cookieFlowMap = tableMap.get(tableId);
        if (MapUtils.isEmpty(cookieFlowMap)) {
            return Collections.emptyList();
        }
        if (request.getCookie() == -1) {
            // 所有cookie
            return cookieFlowMap.keySet().stream()
                    .map(cookie -> doGetFlowStatsReply(request, cookie, cookieFlowMap))
                    .filter(Objects::nonNull)
                    .collect(Collectors.toList());
        }
        OFFlowStatisticsReply reply = doGetFlowStatsReply(request, request.getCookie(), cookieFlowMap);
        if (Objects.isNull(reply)) {
            return Collections.emptyList();
        }
        return Collections.singletonList(reply);
    }

    private static OFFlowStatisticsReply doGetFlowStatsReply(OFFlowStatisticsRequest request, long cookie, Map<Long, OFFlowMod> cookieFlowMap) {
        OFFlowMod flowMod = cookieFlowMap.get(cookie);
        if (Objects.isNull(flowMod)) {
            return null;
        }
        OFFlowStatisticsReply reply = new OFFlowStatisticsReply();
        reply.setFlag(request.getFlag());

        reply.setPriority((short) flowMod.getPriority());
        reply.setTableId((byte) flowMod.getTableId());
        reply.setCookie(flowMod.getCookie());
        reply.setBlockCookie(flowMod.getInstructionBlockCookie());
        reply.setFlowMetadataLen((short) 0);
        reply.setMatchFieldNum((byte) 0);
        if (request.getFlag() == 0) {
            // return detail
            reply.setFlowMetadataLen(flowMod.getFlowMetadataLen());
            reply.setMatchFieldNum(flowMod.getMatchFieldNum());
            reply.setMatchList(flowMod.getMatchList());
            reply.setIdleTimeout((short) flowMod.getIdleTimeout());
            reply.setHardTimeout((short) flowMod.getHardTimeout());
            reply.setFlowMetadata(flowMod.getFlowMetadata());
        }
        reply.setFlowFlags(flowMod.getFlags());
        return reply;
    }

    private static List<OFStatistics> getQueueStats() {
        List<OFStatistics> queueStats = new ArrayList<>();
        OFQueueStatisticsReply stat = getQueueStats(1);
        OFQueueStatisticsReply stat2 = getQueueStats(2);

        queueStats.add(stat);
        queueStats.add(stat2);
        return queueStats;
    }

    private static OFQueueStatisticsReply getQueueStats(int i) {
        OFQueueStatisticsReply stat = new OFQueueStatisticsReply();
        stat.setQueueId(i);
        stat.setPortNumber(i);
        stat.setDurationNanoSec(9000000);
        stat.setDurationSec(9 + i);
        stat.setTransmitBytes(9 + i);
        stat.setTransmitPackets(9 + i);
        stat.setTransmitErrors(9 + i);
        List<OFQueueStatsPropHeader> props = new ArrayList<>();
        OFQueueStatsPropExperimenter expProp = new OFQueueStatsPropExperimenter();
        expProp.setExperimenter(0);
        expProp.setExpType(OFQueueStatsPropHeader.OFQueueStatsPropType.QSPT_EXPERIMENTER.getValue());
        expProp.setExperimenterData(new OFQueueExpStats(10, 15));
        expProp.setLength((short) 20);
        OFQueueStatsPropExperimenter expProp1 = new OFQueueStatsPropExperimenter();
        expProp1.setExperimenter(0);
        expProp.setExpType(OFQueueStatsPropHeader.OFQueueStatsPropType.QSPT_EXPERIMENTER.getValue());
        expProp1.setLength((short) 12);
        props.add(expProp);
        props.add(expProp1);
        stat.setProperties(props);
        stat.setLength((short)getLength(stat));
        return stat;
    }

    private static int getLength(OFMultipartReply reply){
        int len = reply.getLength();
        len += reply.getStatistics().stream().mapToInt(OFStatistics::getLength).sum();
        return len;
    }

    private static int getLength(OFQueueStatisticsReply stat) {
        int len = OFQueueStatisticsReply.MINIMUM_LENGTH;
        len += stat.getProperties().stream().mapToInt(OFQueueStatsPropHeader::getLength).sum();
        return len;
    }

    @Override
    public void notifyFlowMod(OFFlowMod flowMod) {
        byte flowModCommand = flowMod.getCommand();
        OFFlowMod.OFFlowEntryCmd entryCmd = OFFlowMod.OFFlowEntryCmd.values()[flowModCommand];
        switch (entryCmd) {
            case OFPFC_ADD:
                short tableId = flowMod.getTableId();
                Map<Long, OFFlowMod> flowModMap = tableMap.get(tableId);
                if (flowModMap == null) {
                    flowModMap = new ConcurrentHashMap<Long, OFFlowMod>();
                    flowModMap.put(flowMod.getCookie(), flowMod);
                    tableMap.put(tableId, flowModMap);
                } else {
                    flowModMap.put(flowMod.getCookie(), flowMod);
                }
                break;
            case OFPFC_DELETE:
                //POFFC_DELETE
                tableId = flowMod.getTableId();
                flowModMap = tableMap.get(tableId);
                if (MapUtils.isNotEmpty(flowModMap)) {
                    flowModMap.remove(flowMod.getCookie());
                }
                break;
            default:
                break;
        }
    }

    private boolean flowAdded(OFMessage msg, OFFlowAdded.OFFlowType type) {
        OFFlowAdded flowAdded = new OFFlowAdded();

        switch(type) {
            case BLOCK:
            {
                OFInstructionBlockMod instructionBlockMod = (OFInstructionBlockMod) msg;
                OFInstructionBlockModBody ofInstructionBlockModBody = new OFInstructionBlockModBody();

                ofInstructionBlockModBody.setCommand(instructionBlockMod.getCommand());
                ofInstructionBlockModBody.setCookie(instructionBlockMod.getCookie());
                ofInstructionBlockModBody.setInstructionList(instructionBlockMod.getInstructionList());
                ofInstructionBlockModBody.setInstructionNum(instructionBlockMod.getInstructionNum());
                ofInstructionBlockModBody.setInstructionFactory(instructionBlockMod.getInstructionFactory());
                ofInstructionBlockModBody.setCookieMask(instructionBlockMod.getCookieMask());
                ofInstructionBlockModBody.setRelatedTableId(instructionBlockMod.getRelatedTableId());
                ofInstructionBlockModBody.setSlotId(instructionBlockMod.getSlotId());

                flowAdded.setData(ofInstructionBlockModBody);
                flowAdded.setFlowType(OFFlowAdded.OFFlowType.BLOCK);
                break;
            }
            case TABLE:
            {
                OFTableMod ofTableMod = (OFTableMod)msg;
                OFTableModBody ofTableModBody = new OFTableModBody();

                ofTableModBody.setTableId(ofTableMod.getTableId());
                ofTableModBody.setFlags(ofTableMod.getFlags());
                ofTableModBody.setCookie(ofTableMod.getCookie());
                ofTableModBody.setCookieMask(ofTableMod.getCookieMask());
                ofTableModBody.setDefaultIblockCookie(ofTableMod.getDefaultIblockCookie());
                ofTableModBody.setFlowMetadataLen(ofTableMod.getFlowMetadataLen());
                ofTableModBody.setTableSize(ofTableMod.getTableSize());
                ofTableModBody.setTableName(ofTableMod.getTableName());
                ofTableModBody.setMatchFieldNum(ofTableMod.getMatchFieldNum());
                ofTableModBody.setCommand(OFTableModBody.OFTableModCmd.values()[ofTableMod.getCommand().ordinal()]);
                ofTableModBody.setSlotId(ofTableMod.getSlotId());
                ofTableModBody.setKeyLength(ofTableMod.getKeyLength());
                ofTableModBody.setMatchFieldList(ofTableMod.getMatchFieldList());
                ofTableModBody.setTableType(ofTableMod.getTableType());
                flowAdded.setData(ofTableModBody);
                flowAdded.setFlowType(OFFlowAdded.OFFlowType.TABLE);

                break;
            }
            case ENTRY:
            {
                OFFlowMod ofFlowMod = (OFFlowMod)msg;
                OFFlowModBody ofFlowModBody = new OFFlowModBody();
                ofFlowModBody.setCookie(ofFlowMod.getCookie());
                ofFlowModBody.setPriority(ofFlowMod.getPriority());
                ofFlowModBody.setFlags(ofFlowMod.getFlags());
                ofFlowModBody.setTableId(ofFlowMod.getTableId());
                ofFlowModBody.setFlowMetadataLen(ofFlowMod.getFlowMetadataLen());
                ofFlowModBody.setIdleTimeout(ofFlowMod.getIdleTimeout());
                ofFlowModBody.setHardTimeout(ofFlowMod.getHardTimeout());
                ofFlowModBody.setMatchFieldNum(ofFlowMod.getMatchFieldNum());
                ofFlowModBody.setCookie(ofFlowMod.getCookie());
                ofFlowModBody.setCookieMask(ofFlowMod.getCookieMask());
                ofFlowModBody.setCounterCookie(ofFlowMod.getCounterCookie());
                ofFlowModBody.setInstructionBlockCookie(ofFlowMod.getInstructionBlockCookie());
                ofFlowModBody.setMatchList(ofFlowMod.getMatchList());
                ofFlowModBody.setFlowMetadata(ofFlowMod.getFlowMetadata());
                ofFlowModBody.setCookieMask(ofFlowMod.getCookieMask());
                ofFlowModBody.setCommand(ofFlowMod.getCommand());
                flowAdded.setData(ofFlowModBody);
                flowAdded.setFlowType(OFFlowAdded.OFFlowType.ENTRY);

                break;
            }

            default:
                break;
        }

        flowAdded.setXid(msg.getXid() + 1);

//		flowAdded.setLength(msg.getLength() + 16);
        writeMsg(flowAdded);
        return true;
    }

    private boolean flowFailed(OFMessage msg, OFFlowAdded.OFFlowType type) {
        OFFlowFailed flowFailed = new OFFlowFailed();
//		flowFailed.setData(msg);
        flowFailed.setXid(msg.getXid() + 1);
        flowFailed.setFlowType(type);
        flowFailed.setCode(0);
        flowFailed.setLength(msg.getLength() + 16);
        writeMsg(flowFailed);
        return false;
    }

    public synchronized void printFlowMod(OFFlowMod flowMod) {
        System.out.println("*********************");
        System.out.println("PofSwitchId=" + this.getId());
        System.out.println("OFFlowMod, tableId="+flowMod.getTableId()
                + ",instructionBlockCookie=" + flowMod.getInstructionBlockCookie()
                + ",flowMod.getCookie()="+flowMod.getCookie()
                + ",priority=" + flowMod.getPriority()
                + ",flowMod.getMatchFieldNum()=" + flowMod.getMatchFieldNum());
        OFInstructionBlockMod instructionBlockMod = instructionBlockModMap.get(flowMod.getInstructionBlockCookie());
        printInstructionBlockModBasicInfo(instructionBlockMod);
        System.out.println("---------------------MatchList:");
        for(OFMatchX matchFiled : flowMod.getMatchList()) {
            System.out.println(matchFiled.toString());
        }
        System.out.println("---------------------InstructionList:");
        printInstructionList(instructionBlockMod);
        System.out.println("*********************");
    }

    public void printInstructionBlockModBasicInfo(OFInstructionBlockMod instructionBlockMod) {
        if(instructionBlockMod==null) {
            return;
        }
        System.out.println("OFInstructionBlockMod, instructionBlockMod.getCookie()=" + instructionBlockMod.getCookie()
                + ",instructionBlockMod.getInstructionNum()=" + instructionBlockMod.getInstructionNum());
    }

    public void printInstructionList(OFInstructionBlockMod instructionBlockMod) {
        if(instructionBlockMod == null) {
            return;
        }

        for(OFInstruction instruction : instructionBlockMod.getInstructionList()) {
            System.out.println(instruction.toString());
        }
    }

    public void directPacketIn(PofSwitchPort port,byte[] pkt) {
        List<OFMessage> msglist = new ArrayList<OFMessage>();
        OFPacketIn packetIn=new OFPacketIn();
        packetIn.setBufferId(0xffffffff);
        packetIn.setTotalLength((short)pkt.length);
        packetIn.setReason(OFPacketInReason.OFPR_NO_MATCH);
        packetIn.setTableId((byte)0);
        packetIn.setCookie(System.nanoTime());
        packetIn.setDeviceId(this.getId());
        packetIn.setSlotId((short)0);
        packetIn.setPortId((short)port.getId());
        packetIn.setPacketData(pkt);

        msglist.add(packetIn);
        writeMsg(msglist);

        if(config.isEnableRecordForLLDP()) {
            long currentTime = System.nanoTime();
            if(currentTime > lastLLDPPacketInTime) {
                lastLLDPPacketInTime = currentTime;
            }
        }
    }

    public boolean isPacketMatch(List<OFMatchX> matchList, byte[] pkt) {
        for(OFMatchX ofMatchX : matchList) {
            if(ofMatchX.getFieldId() == FieldId.PACKET) {
                int offset = ofMatchX.getOffset()/8;
                int length = ofMatchX.getLength()/8;
                byte[] value = ofMatchX.getValue();
                byte[] mask = ofMatchX.getMask();
                byte[] pktByte = Arrays.copyOfRange(pkt, offset, offset+length);
                byte[] valueWithMask = addMask(value, mask);
                byte[] pktByteWithMask = addMask(pktByte, mask);
                if(!Arrays.equals(valueWithMask, pktByteWithMask)) {
                    return false;
                }
            } else if (ofMatchX.getFieldId() == FieldId.INPORT) {
                //to do，实现匹配fieldId为1的情况
            } else {
                //to do，实现匹配fieldId非2的情况
//				System.out.println("------->to impl:"+ofMatchX.getFieldId());
            }
        }
        return true;
    }

    public byte[] addMask(byte[] byte1, byte[] byte2) {
        if(byte1.length != byte2.length) {
            log.error("addMask, the length of the two arrays is different");
            return null;
        }
        byte[] result = new byte[byte1.length];
        for(int i = 0; i < byte1.length; i++) {
            result[i] = (byte) (byte1[i] & byte2[i]);
        }
        return result;
    }

    public OFInstructionBlockMod getInstructionBlockModByFlowMod(OFFlowMod flowMod) {
        if(flowMod == null) {
            System.out.println("getInstructionBlockModByFlowMod, flowMod is null");
            return null;
        }
        return instructionBlockModMap.get(flowMod.getInstructionBlockCookie());
    }

    public OFFlowMod getOFFlowModWithHighestPriority(List<OFFlowMod> flowMods) {
        return Collections.max(flowMods, new Comparator<OFFlowMod>() {
            @Override
            public int compare(OFFlowMod o1, OFFlowMod o2) {
                return Integer.compare(o1.getPriority(), o2.getPriority());
            }
        });
    }

    public void processTable(short s, byte[] pkt, PofSwitchPort port, byte[] oriPkt) {
        System.out.println("processTable tabId:"+s+" tid:"+Thread.currentThread().getId());
        //查找流表进行匹配，查找最高优先级的匹配flowMod
        Map<Long, OFFlowMod> flowEntries = tableMap.get(s);
        if(flowEntries == null || flowEntries.size() == 0) {
            log.debug("tableid " + s + " is null");
            return;
        }
        //对流表项进行遍历，进行域匹配
        List<OFFlowMod> matchedFlowMods = new LinkedList<OFFlowMod>();
        for(OFFlowMod flowMod : flowEntries.values()) {
            List<OFMatchX> matchList = flowMod.getMatchList();
            if(isPacketMatch(matchList, pkt)) {
                matchedFlowMods.add(flowMod);
            }
        }

        if (matchedFlowMods.size() == 0) {
            //无表项匹配，尝试获取出其默认指令块
            OFInstructionBlockMod defaultInstructionBlockMod = getDefaultInstructionBlockMod(s);

            if (defaultInstructionBlockMod == null) {
                System.out.println("no matchedFlowMods");
            } else {
                //执行默认指令块
                processInstructions(pkt, defaultInstructionBlockMod, s, port, null, oriPkt);
            }
            return;
        }
        //多个匹配时，取最高优先级项
        OFFlowMod flowModWithHighestPriority = getOFFlowModWithHighestPriority(matchedFlowMods);

        //对包执行instruction
        OFInstructionBlockMod instructionBlockMod = getInstructionBlockModByFlowMod(flowModWithHighestPriority);
        if(instructionBlockMod == null) {
            System.out.println("sw:" + this.getId() + ",process table, instructionBlockMod is null. cookie ="
                    + flowModWithHighestPriority.getInstructionBlockCookie());
            System.out.println("sw:" + this.getId() + ",instructionBlockModMap=" + instructionBlockModMap.keySet());
        }

        byte[] flowMetadata = flowModWithHighestPriority.getFlowMetadata();
        processInstructions(pkt, instructionBlockMod, s, port,flowMetadata,oriPkt);
    }

    /**
     * 获取流表的默认指令块
     * @param tableIndex tableIndex
     * @return 默认指令块
     */
    private OFInstructionBlockMod getDefaultInstructionBlockMod(short tableIndex) {
        Optional<Long> defaultIblockCookieOptional = Optional.ofNullable(tableDefaultIBlockCookieMap.get(tableIndex));
        if (defaultIblockCookieOptional.isPresent()) {
            log.info("[getDefaultInstructionBlockMod] tableIndex:{} use default iblock",tableIndex);
            return instructionBlockModMap.get(defaultIblockCookieOptional.get());
        }
        return null;
    }

    /**
     * 获取出默认表项
     *
     * @param tableIndex  表号
     * @param flowModEntries 表项列表
     */
    private OFFlowMod getTableDefaultOFFlowMod(short tableIndex, Map<Long, OFFlowMod> flowModEntries) {
        //默认操作项
        Optional<Long> optional = Optional.ofNullable(tableDefaultIBlockCookieMap.get(tableIndex));
        if (optional.isPresent()) {
            OFFlowMod ofFlowMod = new OFFlowMod();
            ofFlowMod.setInstructionBlockCookie(optional.get());
            return ofFlowMod;
        }
        return null;
    }

    public byte[] replaceByteArray(byte[] originBytes, int offset, byte[] replaceBytes, int length) {
        if(replaceBytes.length != length) {
            log.error("replaceByteArray, replaceBytes's length is not equal to given length");
            return originBytes;
        }
        for(int i = 0; i < length; i++) {
            originBytes[offset+i] = replaceBytes[i];
        }
        return originBytes;
    }

    public void processInstructions(byte[] pkt, OFInstructionBlockMod instructionBlockMod, short currentTableId, PofSwitchPort port, byte[] flowMetadata, byte[] oriPkt) {
        if(instructionBlockMod == null) {
            System.out.println("processInstructions, no instructionBlockMod");
            return;
        }
        int skipCount = 0;
        for (OFInstruction instruction : instructionBlockMod.getInstructionList()) {
            if (skipCount > 0) {
//				System.out.println("skipCount:" + skipCount + ".skip instruction type:" + instruction.getType());
                skipCount--;
                continue;
            }else {
//				System.out.println("excute instruction type:" + instruction.getType());
            }
            switch (instruction.getType()) {
                case BRANCH:
                    OFInstructionBranch instructionBranch = (OFInstructionBranch) instruction;
                    //如果operand1 = operand2，执行接下来的指令。如果operand1 与operand2不相等，则跳过指定的指令数，skip_instruction_num为正往后跳，为负往前跳
                    if (instructionBranch.getOperand1Field() != instructionBranch.getOperand2Field()) {
                        skipCount = instructionBranch.getSkipInstructionNum();
                    } else {
                        //todo impl
                        System.out.println("BRANCH unsupported type");
                    }
                    break;
                case SET_PACKET_OFFSET:
                    //设置数据包的窗口偏移，新的偏移可以从立即数或数据包或metadata中取值
                    OFInstructionSetPacketOffset instructionSetPacketOffset = (OFInstructionSetPacketOffset) instruction;
                    if (instructionSetPacketOffset.getOffsetType() == (byte) 0) {
                        //Value 0 means new packet offset is immediate value
                        //The new packet window offset, byte unit.
                        int offsetValue = instructionSetPacketOffset.getOffsetValue();
                        System.out.println("offsetValue:"+offsetValue);
                        byte[] setBytes = new byte[pkt.length - offsetValue];
                        System.arraycopy(pkt, offsetValue, setBytes, 0, setBytes.length);
                        pkt = setBytes;
                    } else {
                        //todo impl
                        System.out.println("SET_PACKET_OFFSET unsupported type");
                    }
                    break;
                case GOTO_TABLE:
                    OFInstructionGotoTable instructionGotoTable = (OFInstructionGotoTable) instruction;
                    processTable(instructionGotoTable.getValue(), pkt, port, oriPkt);
                    break;
                case PACKET_IN:
                    List<OFMessage> msglist = new ArrayList<OFMessage>();
                    OFPacketIn packetIn = new OFPacketIn();
                    packetIn.setBufferId(0xffffffff);
                    packetIn.setTotalLength((short) oriPkt.length);
                    packetIn.setReason(OFPacketInReason.OFPR_NO_MATCH);
                    packetIn.setTableId((short) currentTableId);
                    packetIn.setCookie(System.nanoTime());
                    packetIn.setDeviceId(this.getId());
                    packetIn.setSlotId((short) 0);
                    packetIn.setPortId((short) port.getId());
                    packetIn.setPacketData(oriPkt);
                    msglist.add(packetIn);
                    writeMsg(msglist);
                    break;
//			case SET_FIELD:
//				OFInstructionSetField instructionSetField = (OFInstructionSetField)instruction;
//				OFMatch20 ofMatch20 = instructionSetField.getField();
//				if(ofMatch20.getFieldId() == 1) {
//					byte[] setBytes = addMask(ofMatch20.getValue(), ofMatch20.getMask());
//					replaceByteArray(pkt, ofMatch20.getOffset()/8, setBytes, ofMatchX.getLength()/8);
//				} else {
//					//to do，实现fieldId非1的setfield处理情况
//				}
//				break;
                case OUTPUT:
                    OFInstructionOutput ins = (OFInstructionOutput) instruction;
                    //取portId值
                    // 0: immediate value; 1: packet/metadata field
                    int portId = 0;
                    if (ins.getPordIdValueType() == (byte) 0) {
                        portId = ins.getPortId();
                    } else if (ins.getPordIdValueType() == (byte) 1) {
                        OFMatch20 oFMatch20 = ins.getPortIdField();
                        byte[] outputPortIdBytes = getFieldByOFMatch20(oFMatch20, flowMetadata);
                        portId = TransUtil.bytesToInt(outputPortIdBytes);
                    }
//				System.out.println("deviceId : "+this.getId()+" OUTPUT :"+portId+", ins.getPordIdValueType()="+ins.getPordIdValueType());

                    if (portId == FLOOD_PORT_ID) {
                        for (int d = 0; d < PORT_NUM; d++) {
                            sendPacket(getPort(d), oriPkt);
                        }
                    } else {
                        sendPacket(getPort(portId), oriPkt);
                    }
                    break;
                case SET_FIELD_FROM_METADATA:
                    //从metadata中取值并设置为数据包{offset，length}内的值,bit unit
                    OFInstructionSetFieldFromMetadata setFieldFromMetadata = (OFInstructionSetFieldFromMetadata) instruction;
                    OFMatch20 field = setFieldFromMetadata.getFieldSetting();
                    //取set值;1byte=8bit
                    byte[] setBytes = new byte[field.getLength() / 8];
                    switch (setFieldFromMetadata.getMetadataType()) {
                        case FLOW_METADATA:
                            System.arraycopy(flowMetadata, setFieldFromMetadata.getMetadataOffset() / 8, setBytes, 0, setBytes.length);
                            break;
                        default:
                            System.out.println("SET_FIELD_FROM_METADATA unsupported metadataType:"+setFieldFromMetadata.getMetadataType());
                            break;
                    }

                    //set值填充对象
                    if (field.getFieldId() == FieldId.PACKET) {
                        replaceByteArray(oriPkt, field.getOffset() / 8, setBytes, setBytes.length);
                    } else {
                        System.out.println("SET_FIELD_FROM_METADATA unsupported fieldId:" + field.getFieldId());
                    }
                    break;
                case CALCULATE_FIELD:
                    OFInstructionCalculateField calculateField = (OFInstructionCalculateField) instruction;
                    /* The type of source operand. Value 0 means
                     * immediate value and value 1 means packet/metadta
                     * field. */
                    OFInstructionCalculateField.OFCalcType calcType = calculateField.getCalcType();
                    int calcValue = calculateField.getSrcValue();
                    OFMatch20 desField = calculateField.getDesField();
                    if (calcType == OFInstructionCalculateField.OFCalcType.OFPCT_SUBTRACT) {
                        byte[] ttlBytes = getFieldByOFMatch20(desField,oriPkt);
                        ttlBytes[0] = (byte) (ttlBytes[0]-calcValue);
                        replaceByteArray(oriPkt, desField.getOffset() / 8, ttlBytes, ttlBytes.length);
                    } else {
                        log.error("[CALCULATE_FIELD] unsupport calc type");
                    }
                    break;
                default:
                    System.out.println("");
                    break;
            }

        }
    }

    public byte[] getFieldByOFMatch20(OFMatch20 oFMatch20, byte[] pktData) {
        byte[] bytes = new byte[oFMatch20.getLength()/8];
        switch(oFMatch20.getFieldId()) {
            case (short)FieldId.FLOW_METADATA:
                System.arraycopy(pktData, oFMatch20.getOffset()/8, bytes, 0, bytes.length);
                break;
            case (short) FieldId.PACKET:
                System.arraycopy(pktData, oFMatch20.getOffset()/8, bytes, 0, bytes.length);
                break;
            default:
                break;
        }
        return bytes;
    }

    public void processReceivedPacket(PofSwitchPort port, byte[] pkt) {
        if (tableMap.size() == 0) {
            log.debug("tableMap is null, no flow entry has been delivered");
            return;
        }
        // original pkt
        byte[] oriPkt = new byte[pkt.length];
        System.arraycopy(pkt, 0, oriPkt, 0, pkt.length);
        processTable((short) 0, pkt, port, oriPkt);
    }

    @Override
    public void start() {
        List<String> ipList = parseIpList(config);
        for (String ip : ipList) {
            PofChannel pofChannel = new PofChannel(this, ip, config.getPort(), false, bootstrap);
            channels.add(pofChannel);
            pofChannel.open();
        }
    }

    private List<String> parseIpList(PofPerfConfig config) {
        List<String> result = new ArrayList<>();
        String ipStr = config.getIp();
        String[] ipArr = ipStr.split(",");
        for (String ip : ipArr) {
            result.add(ip.trim());
        }
        return result;
    }

    @Override
    public void stop() {
        for (PofChannel channel : channels) {
            if (channel != null) {
                channel.close();
                channels.remove(channel);
            }
        }
    }

    public static void main(String[] args) {
        ClientBootstrap bootstrap = null;
        try {
            PofPerfConfig config = new PofPerfConfig();
            config.setIp("192.168.9.92");

            bootstrap = new ClientBootstrap(new NioClientSocketChannelFactory(Executors.newCachedThreadPool(), Executors.newCachedThreadPool(), config.getThreads()));
            bootstrap.setPipelineFactory(new ChannelPipelineFactory() {
                @Override
                public ChannelPipeline getPipeline() throws Exception {
                    return Channels.pipeline(new PofMessageDecoder(), new PofMessageEncoder(), new PofChannelHandler());
                }
            });

            // Start the connection attempt.
            PofSwitch s = new PofSwitchSimulator(bootstrap, config);

            s.start();

            Thread.sleep(2000);
            processCmd(s);

//			Thread.sleep(5000);
//			s.stop();
//			bootstrap.shutdown();
        } catch (Exception e) {
            e.printStackTrace();
        }

    }

    private static void processCmd(PofSwitch s) {
        InputStreamReader is = new InputStreamReader(System.in);
        BufferedReader br = new BufferedReader(is);
        while (true) {
            System.out.println("Please Enter Command:(example:close or connect)");
            SimpleDateFormat sdf = new SimpleDateFormat("yyyy/MM/dd HH:mm:ss");

            try {
                String cmd = br.readLine().trim().toLowerCase();
                System.out.println("The Command Is:" + cmd);
                switch (cmd) {
                    case "close":
                    {
                        s.stop();
                        System.out.println("****** shutdown sw time:" + sdf.format(new Date()));
                    }
                    break;

                    case "connect":
                    {
                        s.start();
                        System.out.println("****** connect time:" + sdf.format(new Date()));
                    }
                    break;

                    default:
                        break;
                }
            } catch (IOException e) {
                e.printStackTrace();
            }

        }
    }

    @Override
    public void packetInPacket(byte[] pkt, short portId, short tableId) {
        List<OFMessage> msglist = new ArrayList<OFMessage>();
        OFPacketIn packetIn=new OFPacketIn();
        packetIn.setBufferId(0xffffffff);
        packetIn.setTotalLength((short)pkt.length);
        packetIn.setReason(OFPacketInReason.OFPR_NO_MATCH);
        packetIn.setTableId(tableId);
        packetIn.setCookie(System.nanoTime());
        packetIn.setDeviceId(this.getId());
        packetIn.setSlotId((short) 0);
        packetIn.setPortId(portId);
        packetIn.setPacketData(pkt);

        msglist.add(packetIn);
        writeMsg(msglist);
    }

    @Override
    public void notifyPacketOut(OFPacketOut packetOut) {
        List<OFInstruction> insList = packetOut.getInstructionList();
        for (int i = 0; i < insList.size(); i++) {
            OFInstruction ins = insList.get(i);
            if (OFInstructionType.OUTPUT.equals(ins.getType())) {
                OFInstructionOutput insOutput = (OFInstructionOutput) ins;
                if (insOutput.getPortId() == FLOOD_PORT_ID) {
                    for (int j = 0; j < PORT_NUM; j++) {
                        sendPacket(getPort(j), packetOut.getPacketData());
                    }
                } else {
                    sendPacket(getPort(insOutput.getPortId()), packetOut.getPacketData());
                }
            }

        }

        if (config.isEnableRecordForLLDP()) {
            if (firstLLDPPacketOutTime == 0) {
                firstLLDPPacketOutTime = System.nanoTime();
            }
        }
    }
}























