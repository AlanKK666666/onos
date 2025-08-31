package nnnmc.seanet.controller.pofperf.testcase;

import java.lang.reflect.Field;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.TimerTask;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;

import nnnmc.seanet.controller.pofperf.util.GetRandomIP;
import nnnmc.seanet.controller.pofperf.util.NamedThreadFactory;
import nnnmc.seanet.controller.pofperf.util.RandomUtil;
import org.apache.commons.beanutils.ConvertUtils;
import org.jboss.netty.bootstrap.ClientBootstrap;
import org.jboss.netty.channel.ChannelPipeline;
import org.jboss.netty.channel.ChannelPipelineFactory;
import org.jboss.netty.channel.Channels;
import org.jboss.netty.channel.socket.nio.NioClientSocketChannelFactory;
import org.onlab.packet.Data;
import org.onlab.packet.Ethernet;
import org.onlab.packet.ICMP;
import org.onlab.packet.IPv4;
import org.onlab.packet.Ip4Address;
import org.onlab.packet.MacAddress;
import org.onlab.util.Tools;
import org.onosproject.floodlightpof.protocol.OFFlowAdded;
import org.onosproject.floodlightpof.protocol.OFFlowMod;

import nnnmc.seanet.controller.pofperf.Host;
import nnnmc.seanet.controller.pofperf.PofChannelHandler;
import nnnmc.seanet.controller.pofperf.PofMessageDecoder;
import nnnmc.seanet.controller.pofperf.PofMessageEncoder;
import nnnmc.seanet.controller.pofperf.PofSwitch;
import nnnmc.seanet.controller.pofperf.PofSwitchPort;
import nnnmc.seanet.controller.pofperf.SimplePofSwitch;
import org.onosproject.floodlightpof.protocol.OFMessage;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;


/**
 * 测试控制器收到PacketIn后下发FlowMod的延时
 */
public class TestPacketInFlowMod {
    protected Logger log = LoggerFactory.getLogger(getClass());
    private String ip = "192.168.233.131";
    public List<String> controllerIps = new ArrayList<>();
    public int controllerPort = 6643;
    public int rate = 1000;
    public long time = 30;
    public int deviceNum = 10;
    public long total = deviceNum * rate * time;

    public int executionInterval = 10;
    public int executionTimes = 10;
    protected int staticsInterval = 5;

    public AtomicLong packetInTimeTotal = new AtomicLong(0);
    public AtomicLong flowModTimeTotal = new AtomicLong(0);

    public AtomicLong packetInCount = new AtomicLong(0);
    public AtomicLong flowModCount = new AtomicLong(0);
    public AtomicInteger idGen = new AtomicInteger(0);
    protected CountDownLatch deviceActiveLatch;
    protected CountDownLatch exeFinishLatch;
    protected AtomicBoolean runningFlag = new AtomicBoolean(false);

    private volatile long lastPacketInCount = 0;
    private volatile long lastFlowModCount = 0;
    private volatile long lastTime = System.currentTimeMillis();
    private volatile long lastPacketInTime = 0;

    protected ScheduledExecutorService executor;
    protected ScheduledExecutorService statisticsExecutor;
    protected static ClientBootstrap bootstrap;
    private List<SimplePofSwitch> switchList;
    private static Ip4Address senderIp = Ip4Address.valueOf(GetRandomIP.getRandomIP());
    private static MacAddress senderMac = MacAddress.valueOf(RandomUtil.getRandomMac());
    private static Ip4Address targetIp = Ip4Address.valueOf(GetRandomIP.getRandomIP());

    public static void main(String[] args) {
        TestPacketInFlowMod testFlowMod = new TestPacketInFlowMod();
        testFlowMod.initConfig(args);

        testFlowMod.startTest(null, null);
        bootstrap.shutdown();
    }

    public void initExecutor(ScheduledExecutorService executor, ScheduledExecutorService statisticsExecutor) {
        if (Objects.isNull(executor)) {
            this.executor = Executors.newScheduledThreadPool(Runtime.getRuntime().availableProcessors() / 2,
                    new NamedThreadFactory("packetSender"));
        } else {
            this.executor = executor;
        }
        if (Objects.isNull(statisticsExecutor)) {
            this.statisticsExecutor = Executors.newSingleThreadScheduledExecutor(new NamedThreadFactory("resultCounter"));
        } else {
            this.statisticsExecutor = statisticsExecutor;
        }
    }

    public boolean isRunning() {
        return runningFlag.get();
    }

    public void startTest(Map<String, String> config, ScheduledExecutorService executor, ScheduledExecutorService statisticsExecutor) {
        initConfig(config);
        startTest(executor, statisticsExecutor);
    }

    private void startTest(ScheduledExecutorService executor, ScheduledExecutorService statisticsExecutor) {
        log.info("start test flowMod...");
        deviceActiveLatch = new CountDownLatch(deviceNum);

        initExecutor(executor, statisticsExecutor);
        try {
            // bootstrap
            bootstrap = getClientBootstrap();

            switchList = addSwitch(bootstrap);

            boolean allActive = deviceActiveLatch.await(200, TimeUnit.SECONDS);

            initCounter();

            if (!allActive) {
                stopConnection();
                log.error("status error, test end");
                return;
            } else {
                for (int i = 0; i < deviceNum; i++) {
                    PofSwitch pofSwitch = switchList.get(i);
                    TimerTask task = new TimerTask() {
                        @Override
                        public void run() {
                            execute(pofSwitch);
                        }
                    };

                    this.executor.scheduleAtFixedRate(task, 100, executionInterval, TimeUnit.MILLISECONDS);
                }
            }

            this.statisticsExecutor.scheduleAtFixedRate(this::calculateResult, 1, staticsInterval, TimeUnit.SECONDS);
            runningFlag.set(true);

            // awaitFinish();
        } catch (Exception e) {
            e.printStackTrace();
            log.error(e.getMessage());
            stopConnection();
        }
    }

    private ClientBootstrap getClientBootstrap() {
        if (Objects.nonNull(bootstrap)) {
            return bootstrap;
        }
        ClientBootstrap bootstrap = new ClientBootstrap(
                new NioClientSocketChannelFactory(Executors.newCachedThreadPool(new NamedThreadFactory("nettyBoss")),
                        Executors.newCachedThreadPool(new NamedThreadFactory("nettyWorker")),
                        Runtime.getRuntime().availableProcessors() / 2));
        bootstrap.setPipelineFactory(new ChannelPipelineFactory() {
            @Override
            public ChannelPipeline getPipeline() throws Exception {
                return Channels.pipeline(new PofMessageDecoder(), new PofMessageEncoder(), new PofChannelHandler());
            }
        });
        return bootstrap;
    }

    private void initCounter() {
        lastPacketInCount = 0;
        lastFlowModCount = 0;
        lastTime = System.currentTimeMillis();
        lastPacketInTime = 0;

        packetInTimeTotal.set(0);
        flowModTimeTotal.set(0);

        packetInCount.set(0);
        flowModCount.set(0);
    }

    private void calculateResult() {
        SimpleDateFormat sdf = new SimpleDateFormat("yyyy/MM/dd HH:mm:ss");

        long curTime = System.currentTimeMillis();
        long curPacketInCount = packetInCount.get();
        long curFlowModCount = flowModCount.get();

        Date date = new Date();
        log.info(sdf.format(date) + " packetIn rate: " + (curPacketInCount - lastPacketInCount) * 1000D / (curTime - lastTime) + "/s");
        log.info(sdf.format(date) + " flowMod rate: " + (curFlowModCount - lastFlowModCount) * 1000D / (curTime - lastTime) + "/s");

        lastTime = curTime;
        lastPacketInCount = curPacketInCount;
        lastFlowModCount = curFlowModCount;

        if (curFlowModCount >= total && executor.isShutdown()) {
            calculateDelay(curFlowModCount);
        }

        if (total != 0 && curFlowModCount >= total) {
            log.info("execute total num:{}.", total);
            executor.shutdownNow();
        }
        if (executor.isTerminated() || statisticsExecutor.isTerminated()) {
            log.info("executor shutdown.");
        }
    }

    private void calculateDelay(long curFlowModCount) {
        SimpleDateFormat sdf = new SimpleDateFormat("yyyy/MM/dd HH:mm:ss");
        long packetInTime = packetInTimeTotal.get();
        long flowModTime = flowModTimeTotal.get();
        log.info(sdf.format(new Date()) + " flowMod avg delay: " + (flowModTime - packetInTime) * 1.0D / (1000D * 1000D * curFlowModCount) + "s");
    }

    public void awaitFinish() {
        while (!executor.isTerminated() || !statisticsExecutor.isTerminated()) {
            Tools.delay(100);
        }
    }

    public void stopConnection() {
        log.info("stop connection.");
        if (executor != null) {
            executor.shutdownNow();
        }
        calculateDelay(flowModCount.get());
        if (statisticsExecutor != null) {
            statisticsExecutor.shutdownNow();
        }
        awaitFinish();
        Tools.delay(2000);
        stopSwitch(switchList);
        // bootstrap.shutdown();
        runningFlag.set(false);
        log.info("test flowMod end.");
    }

    private void stopSwitch(List<SimplePofSwitch> switchList) {
        if (switchList == null) {
            return;
        }
        for (int i = 0; i < switchList.size(); i++) {
            PofSwitch pofSwitch = switchList.get(i);
            pofSwitch.stop();
            Tools.delay(100);
        }
    }

    private List<SimplePofSwitch> addSwitch(ClientBootstrap bootstrap) {
        ArrayList<SimplePofSwitch> switchList = new ArrayList<>();
        SimplePofSwitch.init();
        for (int i = 0; i < deviceNum; i++) {
            SimplePofSwitch pofSwitch = new SimplePofSwitch(1000 + i + 1, 2, controllerIps, controllerPort, true, bootstrap) {
                @Override
                public void notifyFlowMod(OFFlowMod msg) {
                    if (lastPacketInTime == 0) {
                        return;
                    }
                    packetInTimeTotal.addAndGet(lastPacketInTime);
                    flowModTimeTotal.addAndGet(System.nanoTime() / 1000);
                    flowModCount.addAndGet(1);
                    OFFlowAdded flowAdded = new OFFlowAdded();
//                    flowAdded.setData(msg);
                    flowAdded.setXid(msg.getXid() + 1);
                    flowAdded.setFlowType(OFFlowAdded.OFFlowType.ENTRY);
                    flowAdded.setLength(msg.getLength() + 16);
//                    this.sendFlowAdded(flowAdded);
                }

                @Override
                public void notifyActive() {
                    deviceActiveLatch.countDown();
                }
            };
            pofSwitch.start();
            switchList.add(pofSwitch);
        }
        return switchList;
    }


    private void convertIpStrToList() {
        controllerIps.clear();
        if (!ip.contains(",")) {
            controllerIps.add(ip.trim());
            return;
        }
        for (String ipStr : ip.split(",")) {
            controllerIps.add(ipStr.trim());
        }
    }

    private void initConfig(Map<String, String> config) {
        for (String key : config.keySet()) {
            setFieldByName(key, config.get(key));
        }
        if (!config.containsKey("total")) {
            total = deviceNum * rate * time;
        }
        initTaskRate();
        convertIpStrToList();
        logProperties();
    }

    private void initConfig(String[] args) {
        if (args.length >= 4) {
            rate = Integer.valueOf(args[0]);
            time = Long.valueOf(args[1]);
            total = deviceNum * rate * time;
            controllerIps.add(args[2]);
            controllerPort = Integer.valueOf(args[3]);
        } else {
            convertIpStrToList();
        }

        initTaskRate();
        logProperties();
    }

    private void initTaskRate() {
        if (rate >= 1000) {
            executionInterval = 1;
            executionTimes = rate / 1000;
        } else if (rate >= 100) {
            executionInterval = 10;
            executionTimes = rate / 100;
        } else if (rate >= 10) {
            executionInterval = 100;
            executionTimes = rate / 10;
        } else {
            executionInterval = 1000;
            executionTimes = rate;
        }
    }

    private void logProperties() {
        StringBuilder logInfo = new StringBuilder();
        ArrayList<Object> values = new ArrayList<>();
        for (Field field : this.getClass().getDeclaredFields()) {
            field.setAccessible(true);
            if (!field.getType().isPrimitive() && !field.getType().isAssignableFrom(String.class)) {
                continue;
            }
            try {
                values.add(field.get(this));
                if (!logInfo.toString().isEmpty()) {
                    logInfo.append(", ");
                }
                logInfo.append(field.getName()).append("={}");
            } catch (IllegalAccessException e) {
                log.error("get field value failed:{}", field.getName());
            }
        }
        log.info(logInfo.toString(), values.toArray());
    }

    private void setFieldByName(String key, String value) {
        try {
            Field field = this.getClass().getDeclaredField(key);
            field.setAccessible(true);
            field.set(this, ConvertUtils.convert(value, field.getType()));
        } catch (NoSuchFieldException | IllegalAccessException e) {
        }
    }

    public void execute(PofSwitch pofSwitch) {
        if (executor.isShutdown()) {
            return;
        }
        for (int i = 0; i < executionTimes; i++) {
            if (total == 0 || packetInCount.get() < total) {
                if (executor.isShutdown()) {
                    return;
                }
                PofSwitchPort port = pofSwitch.getPort(0);

                // Ethernet ethRequest = buildIcmp();
                Ethernet arpRequest = Host.buildArpRequest(senderMac.toBytes(), senderIp.toOctets(), targetIp.toOctets(),
                        Ethernet.VLAN_UNTAGGED, Ethernet.VLAN_UNTAGGED);
                Ethernet arpReply = Host.buildArpReply(senderIp, senderMac, arpRequest);

                packetInCount.incrementAndGet();
                lastPacketInTime = System.nanoTime() / 1000;

                port.sendPacketUp(arpReply.serialize());
            }
        }
    }

    private Ethernet buildIcmp() {
        ICMP icmpRequest = new ICMP();

        icmpRequest.setPayload(new Data(new byte[32]));
        icmpRequest.setIcmpType(ICMP.TYPE_ECHO_REQUEST);
        icmpRequest.setIcmpCode(ICMP.CODE_ECHO_REPLY);
        icmpRequest.setChecksum((short) 0);

        Ethernet ethRequest = new Ethernet();
        IPv4 ipRequest = new IPv4();

        ipRequest.setDestinationAddress("10.0.0.1");
        ipRequest.setSourceAddress("10.0.0.2");
        ipRequest.setTtl((byte) 64);
        ipRequest.setChecksum((short) 0);
        ipRequest.setProtocol(IPv4.PROTOCOL_ICMP);
        ipRequest.setPayload(icmpRequest);

        ethRequest.setEtherType(Ethernet.TYPE_IPV4);
        int id = idGen.getAndIncrement();
        ethRequest.setDestinationMACAddress(mac(id));
        ethRequest.setSourceMACAddress(new byte[]{0x00, 0x01, 0x02, 0x03, 0x04, 0x05});
        ethRequest.setPayload(ipRequest);
        return ethRequest;
    }

    private static byte[] mac(int id) {
        byte[] result = new byte[]{0x00, 0x01, 0x00, 0x00, 0x00, 0x00};
        result[2] = (byte) ((id >> 24) * 0x0FF);
        result[3] = (byte) ((id >> 16) * 0x0FF);
        result[4] = (byte) ((id >> 8) * 0x0FF);
        result[5] = (byte) ((id >> 0) * 0x0FF);
        return result;
    }
}
