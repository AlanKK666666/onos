package nnnmc.seanet.controller.pofperf.testcases.multicast;

import com.google.common.collect.Sets;
import org.apache.commons.lang3.tuple.Pair;
import nnnmc.seanet.controller.pofperf.*;
import nnnmc.seanet.controller.pofperf.util.TransUtil;
import org.apache.commons.collections.CollectionUtils;

import java.time.format.DateTimeFormatter;
import java.util.Random;
import org.jboss.netty.bootstrap.ClientBootstrap;
import org.jboss.netty.channel.ChannelPipeline;
import org.jboss.netty.channel.ChannelPipelineFactory;
import org.jboss.netty.channel.Channels;
import org.jboss.netty.channel.socket.nio.NioClientSocketChannelFactory;
import org.joda.time.LocalDateTime;
import org.onlab.packet.*;
//import org.onosproject.floodlightpof.protocol.OFFlowMod;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.util.*;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

public class TestMulticastWithTopoConcurrency {
    private static Map<PofSwitchSimulator4Multicast,Ip6Address> edgeList = new HashMap<>();
    private static int edgeNum;

    private static ScheduledExecutorService executorService = Executors.newScheduledThreadPool(15);
    private static Set<byte[]> seaIds = Sets.newConcurrentHashSet();
    private static Set<byte[]> seaIdsEdges = Sets.newConcurrentHashSet();
    private static int maxSeaIdNum = 2000;
    private static int beginSeaIdNum = 0;

    static class RequestTask implements Runnable {
        private AtomicInteger sendNum;
        private Pair<PofSwitchSimulator4Multicast,Ip6Address> edgeSwitch;
        private boolean otheredges = false;
        private static int seaIdNumPreTask = 0;
        private AtomicInteger edgesRequestNum;

        private ScheduledFuture<?> scheduledFuture;


        private RequestTask() {
        }

        public RequestTask(Pair<PofSwitchSimulator4Multicast,Ip6Address> edgeSwitch, int beginSeaIdNum, int seaIdNumPreTask) {
            this.edgeSwitch = edgeSwitch;
            sendNum = new AtomicInteger(beginSeaIdNum);
            this.otheredges=false;
            this.seaIdNumPreTask = seaIdNumPreTask;
        }


        public RequestTask(Pair<PofSwitchSimulator4Multicast,Ip6Address> edgeSwitch, int beginSeaIdNum, boolean otheredges) {
            this.edgeSwitch = edgeSwitch;
            sendNum = new AtomicInteger(beginSeaIdNum);
            this.otheredges=true;
            this.edgesRequestNum  = new AtomicInteger(0);
            this.seaIdNumPreTask = 0;
        }

        public RequestTask(Pair<PofSwitchSimulator4Multicast,Ip6Address> edgeSwitch, int beginSeaIdNum, int seaIdNumPreTask, boolean otheredges) {
            this.edgeSwitch = edgeSwitch;
            sendNum = new AtomicInteger(beginSeaIdNum);
            this.otheredges=true;
            this.edgesRequestNum  = new AtomicInteger(0);
            this.seaIdNumPreTask = seaIdNumPreTask;
        }

        @Override
        public void run() {
            if (sendNum.get() - beginSeaIdNum >= maxSeaIdNum) {
                if (Objects.nonNull(scheduledFuture) && !scheduledFuture.isCancelled()) {
                    System.out.println("request over:"+edgesRequestNum.get());
                    scheduledFuture.cancel(false);
                }
                return;
            }
            if (Objects.nonNull(scheduledFuture) && scheduledFuture.isCancelled()) {
                return;
            }

            byte[] prefix = new byte[]{0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, (byte) 0x00, (byte) 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00};

            for(int j=0;j<seaIdNumPreTask;j++) {
                int eid = sendNum.getAndIncrement();
                byte[] seaId = new byte[20];
                System.arraycopy(prefix, 0, seaId, 0, prefix.length);
                System.arraycopy(TransUtil.toBytes(eid), 0, seaId, seaId.length - TransUtil.toBytes(eid).length, TransUtil.toBytes(eid).length);

                if (!otheredges) {
                    IPacket requestPkt = getRequestPkt(edgeSwitch, eid);
                    edgeSwitch.getLeft().packetInPacket(requestPkt.serialize(), (short) 1, (short) 45);
                    seaIds.add(seaId);
                    System.out.println("send request:"+eid);
                    /*
                    try {
                        Thread.sleep(2);
                    } catch (Exception e) {
                        e.printStackTrace();
                    }

                     */
                } else {
                    for (PofSwitchSimulator4Multicast s : edgeList.keySet()) {
                        IPacket requestPktEdge = getRequestPkt(Pair.of(s, edgeList.get(s)), eid);
                        s.packetInPacket(requestPktEdge.serialize(), (short) 1, (short) 45);
                        edgesRequestNum.incrementAndGet();
                        seaIdsEdges.add(seaId);
                        //System.out.println("edge request:"+eid);
                        try {
                            Thread.sleep(2);
                        } catch (Exception e) {
                            e.printStackTrace();
                        }


                    }
                }
            }


        }

        public void setScheduledFuture(ScheduledFuture<?> scheduledFuture) {
            this.scheduledFuture = scheduledFuture;
        }
    }

    static class HeartbeatTask implements Runnable {
        private PofSwitchSimulator4Multicast edgeSwitch;
        private Ip6Address edgeSwitchIp;

        private HeartbeatTask() {
        }

        public HeartbeatTask(PofSwitchSimulator4Multicast edgeSwitch) {
            this.edgeSwitch = edgeSwitch;
        }

        public HeartbeatTask(PofSwitchSimulator4Multicast edgeSwitch,Ip6Address edgeSwitchIp) {
            this.edgeSwitch = edgeSwitch;
            this.edgeSwitchIp = edgeSwitchIp;
        }

        @Override
        public void run() {
            if(edgeSwitch!=null) {
                if (CollectionUtils.isEmpty(seaIds)) {
                    return;
                }
                for (byte[] seaId : seaIds) {
                    IPacket heartbeatPkt = getHeartbeatPkt(edgeSwitchIp, seaId);
                    edgeSwitch.packetInPacket(heartbeatPkt.serialize(), (short) 1, (short) 45);
                }
            }else {
                if (CollectionUtils.isEmpty(seaIdsEdges)) {
                    return;
                }
                for (byte[] seaId : seaIdsEdges) {
                    for (PofSwitchSimulator4Multicast s : edgeList.keySet()) {
                        IPacket heartbeatPktEdge = getHeartbeatPkt(edgeList.get(s), seaId);
                        s.packetInPacket(heartbeatPktEdge.serialize(), (short) 1, (short) 45);
                    }
                }
            }
        }
    }


    static class PruneTask implements Runnable {
        private static AtomicInteger sendNum = new AtomicInteger(beginSeaIdNum);
        private static int seaIdNumPreTask = 0;
        private Pair<PofSwitchSimulator4Multicast,Ip6Address> edgeSwitch;

        private ScheduledFuture<?> scheduledFuture;

        private PruneTask() {
        }
        public PruneTask(Pair<PofSwitchSimulator4Multicast,Ip6Address> edgeSwitch, int seaIdNumPreTask) {
            this.edgeSwitch = edgeSwitch;
            this.sendNum = new AtomicInteger(beginSeaIdNum);
            this.seaIdNumPreTask = seaIdNumPreTask;
        }
        @Override
        public void run() {
            if (CollectionUtils.isEmpty(seaIds)||seaIds.isEmpty()||sendNum.get()>= maxSeaIdNum) {
                if (Objects.nonNull(scheduledFuture) && !scheduledFuture.isCancelled()) {
                    System.out.println("seaids is empty,prune over");
                    scheduledFuture.cancel(false);
                }
                return;
            }

            if (Objects.nonNull(scheduledFuture) && scheduledFuture.isCancelled()) {
                return;
            }
            byte[] prefix = new byte[]{0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, (byte) 0x00, (byte) 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00};
            for(int j=0;j<seaIdNumPreTask;j++) {
                int eid = sendNum.getAndIncrement();
                byte[] seaId = new byte[20];
                System.arraycopy(prefix, 0, seaId, 0, prefix.length);
                System.arraycopy(TransUtil.toBytes(eid), 0, seaId, seaId.length - TransUtil.toBytes(eid).length, TransUtil.toBytes(eid).length);
                IPacket prunePkt = getPrunePkt(edgeSwitch.getRight(),seaId);
                edgeSwitch.getLeft().packetInPacket(prunePkt.serialize(), (short) 1, (short) 45);
                //System.out.println(LocalDateTime.now(DateTimeFormatter.ofPattern("HH:mm:ss.SSS"))+" send prune:"+eid);
                seaIds.remove(seaId);
            }
                //sendPrune(edgeSwitch.getLeft(), edgeSwitch.getRight(), seaIdNumPreTask);
            System.out.println("send prune over");
        }

        public void setScheduledFuture(ScheduledFuture<?> scheduledFuture) {
            this.scheduledFuture = scheduledFuture;
        }

    }

    private static byte[] mergeByteArrays(byte[]... arrays) {
        ByteArrayOutputStream outputStream = new ByteArrayOutputStream();

        try {
            for (byte[] array : arrays) {
                outputStream.write(array);
            }
        } catch (IOException e) {
            e.printStackTrace();
        }

        return outputStream.toByteArray();
    }

    private static IPacket getRequestPkt(Pair<PofSwitchSimulator4Multicast,Ip6Address> edgeSwitch,int num) {
        return getRequestPkt(edgeSwitch,TransUtil.toBytes(num));
    }

    private static IPacket getRequestPkt(Pair<PofSwitchSimulator4Multicast,Ip6Address> edgeSwitch,byte[] eid) {
        byte[] prefix = new byte[]{0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, (byte) 0x00, (byte) 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00};
        byte[] seaId = new byte[20];
        System.arraycopy(prefix, 0, seaId, 0, prefix.length);
        System.arraycopy(eid, 0, seaId, seaId.length - eid.length, eid.length);

        byte[] switchIp = edgeSwitch.getRight().toOctets();

        byte[] requestBytes1 = new byte[]{0x00, 0x00, 0x2c, 0x40,
                0x20, 0x06, 0x44, 0x00,
                0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, (byte) 0x00, (byte) 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, eid[0], eid[1], eid[2],
                // 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00
        };

        // 0x20, 0x01, 0x00, 0x01, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x01,
        byte[] requestBytes2 = new byte[]{0x01, 0x01, 0x00, 0x00,
                0x00, 0x00, 0x00, 0x10, 0x20, 0x01, 0x00, 0x03, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x01,
                0x00, 0x02, 0x00, 0x10, 0x65, 0x66, 0x67, 0x68, 0x69, 0x43, 0x44, 0x45, 0x46, 0x47, 0x48, 0x61, 0x62, 0x63, 0x64, 0x65,
                0x00, 0x06, 0x00, 0x01, 0x01};

        byte[] requestBytes = mergeByteArrays(requestBytes1, switchIp, requestBytes2);

        System.arraycopy(seaId, 0, requestBytes, 8, seaId.length);
        requestBytes[2] = (byte) 44;// requestBytes.length;
        return new Ethernet()
                .setDestinationMACAddress("A4:23:05:01:01:01")
                .setSourceMACAddress("20:0d:b0:ca:29:7d")
                .setEtherType(Ethernet.TYPE_IPV6)
                .setPayload(new IPv6()
                        .setSourceAddress(Ip6Address.valueOf("::").toOctets())
                        .setDestinationAddress(switchIp)
                        .setNextHeader((byte) 0x92)
                        .setPayload(new Data(requestBytes))
                );
    }

    private static IPacket getHeartbeatPkt(Ip6Address dstIP,byte[] seaId) {
        byte[] switchIp = dstIP.toOctets();

        byte[] heartbeatBytes1 = new byte[]{0x00, 0x00, 0x2c, 0x40,
                0x20, 0x06, 0x44, 0x00,
                0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, (byte) 0x00, (byte) 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, seaId[0], seaId[1], seaId[2],
                // 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00
        };

        byte[] heartbeatBytes2 = new byte[]{
                0x01, 0x07, 0x00, 0x00};

        byte[] heartbeatBytes = mergeByteArrays(heartbeatBytes1, switchIp, heartbeatBytes2);

        System.arraycopy(seaId, 0, heartbeatBytes, 8, seaId.length);

        heartbeatBytes[2] = (byte) 44;// heartbeatBytes.length;
        return new Ethernet()
                .setDestinationMACAddress("A4:23:05:01:01:01")
                .setSourceMACAddress("20:0d:b0:ca:29:7d")
                .setEtherType(Ethernet.TYPE_IPV6)
                .setPayload(new IPv6()
                        .setSourceAddress(Ip6Address.valueOf("::").toOctets())
                        .setDestinationAddress(dstIP.toOctets())
                        .setNextHeader((byte) 0x92)
                        .setPayload(new Data(heartbeatBytes))
                );
    }

    private static IPacket getPrunePkt(Ip6Address dstIP,byte[] seaId) {
        byte[] pruneBytes1 = new byte[]{0x00, 0x00, 0x2c, 0x40,
                0x20, 0x06, 0x44, 0x00,
                0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, (byte) 0x00, (byte) 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, seaId[0], seaId[1], seaId[2],
                // 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00
        };

        byte[] pruneBytes2 = new byte[]{0x01, 0x05, 0x00, 0x00};

        byte[] pruneBytes = mergeByteArrays(pruneBytes1, dstIP.toOctets(), pruneBytes2);
        System.arraycopy(seaId, 0, pruneBytes, 8, seaId.length);

        pruneBytes[2] = (byte) 44;// pruneBytes.length;
        return new Ethernet()
                .setDestinationMACAddress("A4:23:05:01:01:01")
                .setSourceMACAddress("20:0d:b0:ca:29:7d")
                .setEtherType(Ethernet.TYPE_IPV6)
                .setPayload(new IPv6()
                        .setSourceAddress(Ip6Address.valueOf("::").toOctets())
                        .setDestinationAddress(dstIP.toOctets())
                        .setNextHeader((byte) 0x92)
                        .setPayload(new Data(pruneBytes))
                );
    }

    private void sendBandwidthQueryACK(PofSwitchSimulator pofSwitchSimulator,Ip6Address srcIp6Address,Ip6Address dstIp6Address){
        System.out.println("bandwidth query srcip:"+srcIp6Address.toString()+" dstip:"+dstIp6Address.toString()+" deviceid:"
                +pofSwitchSimulator.getId());
        //send bandwidth query ack
        byte[] bandwidthAckBytes1 = new byte[]{0x00, 0x00, 0x2c, 0x40,
                0x20, 0x06, 0x44, 0x00,
                0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, (byte) 0x00, (byte) 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00,
                //0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00
        };


        byte[] bandwidthAckBytes2 = new byte[]{0x01, 0x0b, 0x00, 0x00, 0x00, 0x06, 0x00, 0x01, 0x01, 0x00, 0x11, 0x00, 0x10};

        double upBandwidthLoadRate = 0.17;
        double downBandwidthLoadRate = 0.28;
        byte[] upBandwidthLoadRateBytes = ByteBuffer.allocate(Long.BYTES).putDouble(upBandwidthLoadRate).array();
        byte[] downBandwidthLoadRateBytes = ByteBuffer.allocate(Long.BYTES).putDouble(downBandwidthLoadRate).array();

        byte[] bandwidthAckBytes = mergeByteArrays(bandwidthAckBytes1,dstIp6Address.toOctets(),bandwidthAckBytes2,upBandwidthLoadRateBytes,downBandwidthLoadRateBytes);


        bandwidthAckBytes[2] = (byte) 44;// bandwidthAckBytes.length;
        IPacket bandwidthAckPkt = new Ethernet()
                .setDestinationMACAddress("A4:23:05:03:03:01")
                .setSourceMACAddress("20:0d:b0:ca:29:7d")
                .setEtherType(Ethernet.TYPE_IPV6)
                .setPayload(new IPv6()
                        .setSourceAddress(dstIp6Address.toOctets())
                        .setDestinationAddress(srcIp6Address.toOctets())
                        .setNextHeader((byte) 0x92)
                        .setPayload(new Data(bandwidthAckBytes))
                );
        pofSwitchSimulator.packetInPacket(bandwidthAckPkt.serialize(), (short) 2, (short) 0);
    }

    private static void sendPrune(PofSwitchSimulator4Multicast edgeSwitch,Ip6Address edgeSwitchIP,int seaIdNumPreTask) {
        Iterator<byte[]> iterator = seaIds.iterator();
        int j=0;
        while (iterator.hasNext()) {
            if(seaIdNumPreTask!=0 && j==seaIdNumPreTask){
                return;
            }
            byte[] seaId = iterator.next();
            //System.out.println("send prune:"+seaId[seaId.length-1]+";j:"+j+";seaIdNumPreTask:"+seaIdNumPreTask);
            IPacket prunePkt = getPrunePkt(edgeSwitchIP,seaId);
            edgeSwitch.packetInPacket(prunePkt.serialize(), (short) 1, (short) 45);
            iterator.remove();
            j++;
        }

    }
                        /*
            System.out.println("####################table begin");
            System.out.println("**********************sw" + s1.getId());

            Byte[] keyArray = s1.tableMap.keySet().stream().sorted().toArray(Byte[]::new);
            for (Byte item : keyArray) {
                for (OFFlowMod flowMod : s1.tableMap.get(item).values()) {
                    System.out.println("----------table" + item);
                    s1.printFlowMod(flowMod);
                }
            }
            System.out.println("#################### table end");

            Map<Long, OFFlowMod> cookieFlowMap = s1.tableMap.get(0);
            if (MapUtils.isNotEmpty(cookieFlowMap)) {
                Collection<OFFlowMod> values = cookieFlowMap.values();
                System.out.println("table31 size:" + values.size());
                // 遍历并打印每个值
                for (OFFlowMod value : values) {
                    s1.printFlowMod(value);
                }
            }else {
                Map<Short, Map<Long, OFFlowMod>>  tableMap = s1.tableMap;
                Set<Short> values = tableMap.keySet();
                System.out.println("table size:" + values.size());
                // 遍历并打印每个值
                for (Short value : values) {
                    System.out.println("table:" + value);

                }
            }

             */

    public static void main(String[] args) {
        ClientBootstrap bootstrap = null;
        try {
            Scanner scannerLine = new Scanner(System.in);
            System.out.print("input controllerIp: ");
            String controllerIp = "192.168.150.210";//scannerLine.nextLine();
            System.out.println("test multicast controllerIp: " + controllerIp);


            System.out.println("input controller port");
            int controllerPort = 6643;//scannerLine.nextInt();
            System.out.println("controller port: " + controllerPort);

            PofPerfConfig config = new PofPerfConfig();
            config.setThreads(6);
            config.setIp(controllerIp);
            config.setPort(controllerPort);
            // scannerLine.close();

            bootstrap = new ClientBootstrap(new NioClientSocketChannelFactory(Executors.newCachedThreadPool(), Executors.newCachedThreadPool(), config.getThreads()));
            bootstrap.setPipelineFactory(new ChannelPipelineFactory() {
                @Override
                public ChannelPipeline getPipeline() throws Exception {
                    return Channels.pipeline(new PofMessageDecoder(), new PofMessageEncoder(), new PofChannelHandler());
                }
            });

            // scannerLine.nextLine();

            System.out.print("input just edge request(2:both first and other edges,1:other edges,0:first): ");
            int justEdge = 0;//scannerLine.nextInt();
            System.out.println("just edge request: " + justEdge);
            // System.out.print("input begin device id: ");
            int testDeviceId = 1;// scannerLine.nextInt();
            // System.out.println("begin device id: " + testDeviceId);

            System.out.print("input ext 4 little nodes(1:enabled,0:disabled): ");
            int extLittlenodesEnabled = 1;//scannerLine.nextInt();
            System.out.println("extLittlenodesEnabled: " + extLittlenodesEnabled);

            System.out.print("input little nodes egressLoad(Kbps): ");
            int egressLoad = 0;//scannerLine.nextInt();
            System.out.println("egressLoad: " + egressLoad + " Kbps");

            System.out.print("input nodes packet loss rate: ");
            float packetLossRate = 0;//scannerLine.nextFloat();
            System.out.println("packetLossRate: " + packetLossRate);

            Ip6Address ip6Address1 = Ip6Address.valueOf("2001:1::1");
            Ip6Address ip6Address2 = Ip6Address.valueOf("2001::1005:666");
            Ip6Address ip6Address3 = Ip6Address.valueOf("2001:3::1");

            List<PofSwitchSimulator4Multicast> switchList = new ArrayList<PofSwitchSimulator4Multicast>();

            PofSwitchSimulator4Multicast s1 = null;
            PofSwitchSimulator4Multicast s2 = null;
            PofSwitchSimulator4Multicast s3 = null;

            if(justEdge!=1) {
                s1 = new PofSwitchSimulator4Multicast(bootstrap, config);
                s2 = new PofSwitchSimulator4Multicast(bootstrap, config);
                s3 = new PofSwitchSimulator4Multicast(bootstrap, config);
                s1.setId(testDeviceId);
                s2.setId(testDeviceId + 1);
                s3.setId(testDeviceId + 2);
                s1.setIp6Address(ip6Address1);
                s2.setIp6Address(ip6Address2);
                s3.setIp6Address(ip6Address3);
                switchList.add(s1);
                switchList.add(s2);
                switchList.add(s3);
            }

            if(extLittlenodesEnabled!=0){
                PofSwitchSimulator4Multicast s21 = null;
                PofSwitchSimulator4Multicast s22 = null;
                PofSwitchSimulator4Multicast s23 = null;
                PofSwitchSimulator4Multicast s24 = null;
                s21 = new PofSwitchSimulator4Multicast(bootstrap, config);
                s22 = new PofSwitchSimulator4Multicast(bootstrap, config);
                s23 = new PofSwitchSimulator4Multicast(bootstrap, config);
                s24 = new PofSwitchSimulator4Multicast(bootstrap, config);
                s21.setId(0x21);
                s22.setId(0x22);
                s23.setId(0x23);
                s24.setId(0x24);
                Ip6Address ip6Address21 = Ip6Address.valueOf("2001::1005:661");
                Ip6Address ip6Address22 = Ip6Address.valueOf("2001::1005:662");
                Ip6Address ip6Address23 = Ip6Address.valueOf("2001::1005:663");
                Ip6Address ip6Address24 = Ip6Address.valueOf("2001::1005:664");
                s21.setIp6Address(ip6Address21);
                s22.setIp6Address(ip6Address22);
                s23.setIp6Address(ip6Address23);
                s24.setIp6Address(ip6Address24);
                switchList.add(s21);
                switchList.add(s22);
                switchList.add(s23);
                switchList.add(s24);
            }

            // add edge devices
            String ipv6Address = "2001:11::";
            if(justEdge!=0) {
                System.out.print("input edge device num: ");
                edgeNum = scannerLine.nextInt();
                System.out.println("edge device num: " + edgeNum);

                for (int j = 1; j <= edgeNum; j++) {
                    String ipv6Str = ipv6Address + Integer.toHexString(testDeviceId + 15 + j);
                    Ip6Address ip6Address = Ip6Address.valueOf(ipv6Str);
                    int edgeDeviceId = testDeviceId + 15 + j;
                    System.out.println("edgeDeviceId[" + j + "]=" + edgeDeviceId + ";ip6Address=" + ipv6Str);
                    PofSwitchSimulator4Multicast s = new PofSwitchSimulator4Multicast(bootstrap, config);
                    s.setId(edgeDeviceId);
                    s.setIp6Address(ip6Address);
                    edgeList.put(s, ip6Address);
                    switchList.add(s);
                }
            }


            //            s1.getPort(1).setObj(s2.getPort(1));
            //            s2.getPort(1).setObj(s1.getPort(1));
            //            s2.getPort(2).setObj(s3.getPort(1));
            //            s3.getPort(1).setObj(s2.getPort(2));

            for (PofSwitchSimulator4Multicast s : switchList) {
                if (s != null) {
                    s.setEgressLoad(egressLoad);
                    s.setPacketLossRate(packetLossRate);
                    s.start();
                }
                try {
                    Thread.sleep(200);
                } catch (InterruptedException e) {
                    // TODO Auto-generated catch block
                    e.printStackTrace();
                }
            }

            scannerLine.nextLine();
            System.out.print("input begin eid no: ");
            beginSeaIdNum = 1;//scannerLine.nextInt();
            System.out.println("begin eid no: " + beginSeaIdNum);

            System.out.print("input maxSeaIdNum: ");
            maxSeaIdNum = scannerLine.nextInt();
            System.out.println("maxSeaIdNum: " + maxSeaIdNum);

            System.out.print("input seaIdNum in one Task(no request interval): ");
            int seaIdNumPreTask = scannerLine.nextInt();
            System.out.println("seaIdNumPreTask: " + seaIdNumPreTask);

            System.out.print("input Task interval(micro seconds(1000 * ms)): ");
            int requestInterval = scannerLine.nextInt();
            System.out.println("Task interval: " + requestInterval);

            System.out.print("input heartbeat enabled(1:enabled,0:disabled): ");
            int sendheartbeat = 1;//scannerLine.nextInt();
            System.out.println("sendheartbeat: " + sendheartbeat);

            System.out.print("input test num: ");
            int testnum = scannerLine.nextInt();
            System.out.println("test num: " + testnum);

            System.out.print("input test with no input(>0:interval ms,0:disabled): ");
            int noScannerLine = scannerLine.nextInt();
            System.out.println("noScannerLine: " + noScannerLine);

            int noScannerLineTestnum = 1;
            if(noScannerLine!=0){
                System.out.print("input no input test num: ");
                noScannerLineTestnum = scannerLine.nextInt();
                System.out.println("noScannerLineTestnum: " + noScannerLineTestnum);
            }

            /*
            System.out.print("input set little node to indirectload(1:enabled,0:disabled): ");
            int setindirectload = scannerLine.nextInt();
            System.out.println("setindirectload: " + setindirectload);

             */

/*
            List<ScheduledFuture<?>> scheduledFutureList = new ArrayList<ScheduledFuture<?>>();
            for(PofSwitchSimulator4Multicast s:edgeList.keySet()) {
                HeartbeatTask heartbeatTaskEdge = new HeartbeatTask(s,edgeList.get(s));
                ScheduledFuture<?> heartbeatTaskFutureEdge = executorService.scheduleAtFixedRate(heartbeatTaskEdge, 2, 10, TimeUnit.SECONDS);
                scheduledFutureList.add(heartbeatTaskFutureEdge);
            }

 */

            scannerLine.nextLine();
            int eidno = beginSeaIdNum;
            for(int i=0;i<testnum;i++) {
                System.out.println("按确认开始第" + i + "次测试");
                scannerLine.nextLine();
                for (int j = 0; j < noScannerLineTestnum; j++,i++) {
                    System.out.println(new LocalDateTime() + "------testnum:" + i);
                    ScheduledFuture<?> heartbeatTaskFuture = null;
                    ScheduledFuture<?> heartbeatTaskFutureEdge = null;
                    if (sendheartbeat == 1) {
                        if (justEdge != 1) {
                            HeartbeatTask heartbeatTask = new HeartbeatTask(s1, ip6Address1);
                            heartbeatTaskFuture = executorService.scheduleAtFixedRate(heartbeatTask, 10, 10, TimeUnit.SECONDS);
                        }
                        if (justEdge != 0) {
                            if (!edgeList.keySet().isEmpty()) {
                                HeartbeatTask heartbeatTaskEdge = new HeartbeatTask(null, null);
                                heartbeatTaskFutureEdge = executorService.scheduleAtFixedRate(heartbeatTaskEdge, 10, 10, TimeUnit.SECONDS);
                            }
                        }
                    }

                    eidno = beginSeaIdNum;

                    if (i == 0) {
                        sendPrune(s1, ip6Address1, 0);
                    }
                    seaIds.clear();
                    seaIdsEdges.clear();
                    if (justEdge != 1) {
                        RequestTask requestTask = new RequestTask(Pair.of(s1, ip6Address1), beginSeaIdNum, seaIdNumPreTask);
                        ScheduledFuture<?> requestTaskFuture = executorService.scheduleWithFixedDelay(requestTask, 1000, requestInterval, TimeUnit.MICROSECONDS);
                        requestTask.setScheduledFuture(requestTaskFuture);
                    }

                    if (justEdge != 0) {
                        System.out.println("按确认其它边缘设备开始发request");
                        if (noScannerLine == 0) {
                            scannerLine.nextLine();
                        } else {
                            Random random = new Random();
                            int sleepTime = random.nextInt(noScannerLine);
                            try {
                                Thread.sleep(sleepTime);
                            } catch (InterruptedException e) {
                                System.err.println("Sleep was interrupted.");
                            }
                        }

                        // add edges
                        RequestTask requestTaskEdge = new RequestTask(Pair.of(edgeList.keySet().iterator().next(), edgeList.get(edgeList.keySet().iterator().next())), beginSeaIdNum, seaIdNumPreTask, true);
                        ScheduledFuture<?> requestTaskFutureEdge = executorService.scheduleWithFixedDelay(requestTaskEdge, 1000, requestInterval, TimeUnit.MICROSECONDS);
                        requestTaskEdge.setScheduledFuture(requestTaskFutureEdge);
                                    /*
                    for(PofSwitchSimulator4Multicast s:edgeList.keySet()) {
                        System.out.println("edgeip:" + edgeList.get(s).toString());
                        RequestTask requestTaskEdge = new RequestTask(Pair.of(s,edgeList.get(s)), beginSeaIdNum);
                        ScheduledFuture<?> requestTaskFutureEdge = executorService.scheduleAtFixedRate(requestTaskEdge, 10, 10, TimeUnit.MILLISECONDS);
                        requestTaskEdge.setScheduledFuture(requestTaskFutureEdge);
                    }

                     */
                    }

                    if (justEdge != 1) {
                        System.out.println("按确认边缘设备1开始发剪枝");
                        if (noScannerLine == 0) {
                            scannerLine.nextLine();
                        } else {
                            Random random = new Random();
                            int sleepTime = random.nextInt(noScannerLine);
                            try {
                                Thread.sleep(noScannerLine);
                            } catch (InterruptedException e) {
                                System.err.println("Sleep was interrupted.");
                            }
                        }
                        if (sendheartbeat == 1) {
                            heartbeatTaskFuture.cancel(true);
                        }
                        PruneTask pruneTask = new PruneTask(Pair.of(s1, ip6Address1), seaIdNumPreTask);
                        ScheduledFuture<?> pruneTaskFuture = executorService.scheduleAtFixedRate(pruneTask, 1000, requestInterval, TimeUnit.MICROSECONDS);
                        pruneTask.setScheduledFuture(pruneTaskFuture);

                        //sendPrune(s1, ip6Address1,seaIdNumPreTask);
                        System.out.println("边缘设备1剪枝完毕");
                    }
                    if (justEdge != 0 && !edgeList.isEmpty()) {
                        System.out.println("按确认其它边缘设备开始发剪枝");
                        if (noScannerLine == 0) {
                            scannerLine.nextLine();
                        } else {
                            Random random = new Random();
                            int sleepTime = random.nextInt(noScannerLine);
                            try {
                                Thread.sleep(noScannerLine);
                            } catch (InterruptedException e) {
                                System.err.println("Sleep was interrupted.");
                            }
                        }
                        for (PofSwitchSimulator4Multicast s : edgeList.keySet()) {
                            if (sendheartbeat == 1) {
                                heartbeatTaskFutureEdge.cancel(true);
                            }
                            //sendPrune(s, edgeList.get(s));
                            PruneTask pruneTask = new PruneTask(Pair.of(s, edgeList.get(s)), seaIdNumPreTask);
                            ScheduledFuture<?> pruneTaskFuture = executorService.scheduleAtFixedRate(pruneTask, 1000, requestInterval, TimeUnit.MICROSECONDS);
                            pruneTask.setScheduledFuture(pruneTaskFuture);
                        }
                        System.out.println("其它边缘设备剪枝完毕");
                    }
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }
}
