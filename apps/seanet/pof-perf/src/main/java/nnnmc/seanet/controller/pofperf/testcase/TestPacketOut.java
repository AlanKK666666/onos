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
import java.util.concurrent.atomic.AtomicLong;

import nnnmc.seanet.controller.pofperf.util.NamedThreadFactory;
import org.apache.commons.beanutils.ConvertUtils;
import org.apache.commons.collections.CollectionUtils;
import org.jboss.netty.bootstrap.ClientBootstrap;
import org.jboss.netty.channel.ChannelPipeline;
import org.jboss.netty.channel.ChannelPipelineFactory;
import org.jboss.netty.channel.Channels;
import org.jboss.netty.channel.socket.nio.NioClientSocketChannelFactory;
import org.onlab.packet.Ethernet;

import org.onlab.util.Tools;
import org.onosproject.floodlightpof.protocol.OFFlowMod;

import org.onosproject.floodlightpof.protocol.OFPacketOut;
import org.onosproject.floodlightpof.protocol.instruction.OFInstruction;
import org.onosproject.floodlightpof.protocol.instruction.OFInstructionOutput;
import org.onosproject.floodlightpof.protocol.instruction.OFInstructionType;
import nnnmc.seanet.controller.pofperf.Host;
import nnnmc.seanet.controller.pofperf.PofChannelHandler;
import nnnmc.seanet.controller.pofperf.PofMessageDecoder;
import nnnmc.seanet.controller.pofperf.PofMessageEncoder;
import nnnmc.seanet.controller.pofperf.PofSwitch;
import nnnmc.seanet.controller.pofperf.SimplePofSwitch;
import nnnmc.seanet.controller.pofperf.util.GetRandomIP;
import nnnmc.seanet.controller.pofperf.util.RandomUtil;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class TestPacketOut {
    protected Logger log = LoggerFactory.getLogger(getClass());

    //"192.168.150.130,192.168.150.131,192.168.150.132"
    protected String ip = "192.168.140.15";
    public List<String> controllerIps = new ArrayList<>();
    public int controllerPort = 6643;

    public boolean enableReplyArp = false;
    public int rate = 1;
    public long time = 30;
    public int deviceNum = 10;
    public long total = deviceNum * rate * time;

    public int executionInterval = 10;
    public int executionTimes = 10;
    protected int staticsInterval = 5;

    public AtomicLong packetInTimeTotal = new AtomicLong(0);
    public AtomicLong packetOutTimeTotal = new AtomicLong(0);
    public AtomicLong flowModTimeTotal = new AtomicLong(0);

    public AtomicLong packetInCount = new AtomicLong(0);
    public AtomicLong packetOutCount = new AtomicLong(0);
    public AtomicLong flowModCount = new AtomicLong(0);
    protected CountDownLatch deviceActiveLatch;
    protected CountDownLatch exeFinishLatch;
    protected AtomicBoolean runningFlag = new AtomicBoolean(false);

    private volatile long lastPacketInCount = 0;
    private volatile long lastPacketOutCount = 0;
    private volatile long lastFlowModCount = 0;
    private volatile long lastTime = System.currentTimeMillis();
    private volatile long lastPacketInTime = 0;

    protected ScheduledExecutorService executor;
    protected ScheduledExecutorService statisticsExecutor;
    protected static ClientBootstrap bootstrap;
    protected static List<SimplePofSwitch> switchList;
    protected static List<Host> h1List;
    protected static List<Host> h2List;

    public static void main(String[] args) {
        TestPacketOut testPacketOut = new TestPacketOut();
        testPacketOut.initConfig(args);

        testPacketOut.startTest(null, null);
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
        log.info("start...");

        deviceActiveLatch = new CountDownLatch(deviceNum);
        initExecutor(executor, statisticsExecutor);
        try {
            // bootstrap
            bootstrap = getClientBootstrap();

//			String localIpAddr = InetAddress.getLocalHost().getHostAddress().toString();
//			String flagId = localIpAddr.split("\\.")[3];
//			int localIpAddrLastchar = Integer.parseInt(flagId.substring(flagId.length()-1, flagId.length()));
//			AtomicInteger idGen = new AtomicInteger(localIpAddrLastchar*1000+1000);

            addHost(enableReplyArp);
            switchList = addSwitchAndHost(bootstrap, h1List, h2List);

            boolean allActive = deviceActiveLatch.await(200, TimeUnit.SECONDS);

            // getMasterSize(switchList);
            initCounter();

            if (!allActive) {
                stopConnection();
                log.error("status error, test end");
                return;
            } else {
                for (int i = 0; i < deviceNum; i++) {
                    PofSwitch pofSwitch = switchList.get(i);
                    Host h1 = h1List.get(i);
                    Host h2 = h2List.get(i);
                    TimerTask packetInTask = new Task(pofSwitch, h1, h2);
                    this.executor.scheduleAtFixedRate(packetInTask, 100, executionInterval, TimeUnit.MILLISECONDS);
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

    private void getMasterSize(List<SimplePofSwitch> switchList) throws InterruptedException {
        while (controllerIps.size() > 1) {
            int master[] = new int[controllerIps.size()];
            for (int i = 0; i < deviceNum; i++) {
                SimplePofSwitch pofSwitch = switchList.get(i);
                String masterIp = pofSwitch.getMaster();
                if (masterIp != null) {
                    for (int j = 0; j < controllerIps.size(); j++) {
                        if (masterIp.equals(controllerIps.get(j))) {
                            master[j]++;
                        }
                    }
                }
            }
            int max = 0;
            int min = Integer.MAX_VALUE;
            for (int j = 0; j < controllerIps.size(); j++) {
                if (max < master[j]) {
                    max = master[j];
                }
                if (min > master[j]) {
                    min = master[j];
                }
            }
            log.info("max = " + max + " min = " + min);
            if (max - min <= 1) {
                break;
            }
            Thread.sleep(5000);
        }
    }

    private void initCounter() {
        lastPacketInCount = 0;
        lastPacketOutCount = 0;
        lastFlowModCount = 0;
        lastTime = System.currentTimeMillis();
        lastPacketInTime = 0;

        packetInTimeTotal.set(0);
        packetOutTimeTotal.set(0);
        flowModTimeTotal.set(0);

        packetInCount.set(0);
        packetOutCount.set(0);
        flowModCount.set(0);
    }

    private void calculateResult() {

        SimpleDateFormat sdf = new SimpleDateFormat("yyyy/MM/dd HH:mm:ss");

        long curTime = System.currentTimeMillis();
        long curPacketInCount = packetInCount.get();
        long curPacketOutCount = packetOutCount.get();
        long curFlowModCount = flowModCount.get();

        Date date = new Date();
        log.info(sdf.format(date) + " packetIn rate: " + (curPacketInCount - lastPacketInCount) * 1000D / (curTime - lastTime) + "/s");
        log.info(sdf.format(date) + " packetOut rate: " + (curPacketOutCount - lastPacketOutCount) * 1000D / (curTime - lastTime) + "/s");
        if (enableReplyArp) {
            log.info(sdf.format(date) + " flowMod rate: " + (curFlowModCount - lastFlowModCount) * 1000D / (curTime - lastTime) + "/s");
        }

        lastTime = curTime;
        lastPacketInCount = curPacketInCount;
        lastPacketOutCount = curPacketOutCount;
        lastFlowModCount = curFlowModCount;


        if (enableReplyArp && executor.isShutdown()) {
            calculateFlowModDelay(curFlowModCount);
        }

        if (executor.isShutdown()) {
            calculatePktOutDelay(curPacketOutCount);
        }

        if (enableReplyArp) {
            if (total != 0 && (curFlowModCount >= total) && (curPacketOutCount >= total)) {
                executor.shutdownNow();
            }
        } else {
            if (total != 0 && curPacketOutCount >= total) {
                executor.shutdownNow();
            }
        }

        if (executor.isTerminated() || statisticsExecutor.isTerminated()) {
            log.info("executor shutdown.");
        }
    }

    private void calculatePktOutDelay(long curPacketOutCount) {
        SimpleDateFormat sdf = new SimpleDateFormat("yyyy/MM/dd HH:mm:ss");
        long packetInTime = packetInTimeTotal.get();
        long packetOutTime = packetOutTimeTotal.get();
        log.info(sdf.format(new Date()) + " packetOut avg delay: " + (packetOutTime - packetInTime) * 1.0D / (1000D * 1000D * curPacketOutCount) + "s");
    }

    private void calculateFlowModDelay(long curFlowModCount) {
        SimpleDateFormat sdf = new SimpleDateFormat("yyyy/MM/dd HH:mm:ss");
        long packetInTime = packetInTimeTotal.get();
        long flowModTime = flowModTimeTotal.get();
        log.info(sdf.format(new Date()) + " flowMod avg delay: " + (flowModTime - packetInTime) * 1.0D / (1000D * 1000D * curFlowModCount) + "s");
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

    private void initConfig(String[] args) {
        if (args.length >= 6) {
            if (args[0].equals("false")) {
                enableReplyArp = false;
            } else {
                enableReplyArp = true;
            }
            deviceNum = Integer.valueOf(args[1]);
            rate = Integer.valueOf(args[2]);
            time = Long.valueOf(args[3]);
            for (int i = 0; i < args.length - 5; i++) {
                controllerIps.add(args[4 + i]);
            }
            controllerPort = Integer.valueOf(args[args.length - 1]);
            total = deviceNum * rate * time;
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
        calculatePktOutDelay(packetOutCount.get());
        // calculateFlowModDelay(flowModCount.get());
        if (statisticsExecutor != null) {
            statisticsExecutor.shutdownNow();
        }
        awaitFinish();
        Tools.delay(2000);
        stopSwitch(switchList);
        // bootstrap.shutdown();
        runningFlag.set(false);
        log.info("test packetOut end.");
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

    private void addHost(boolean enableReplyArp) {
        if (CollectionUtils.isEmpty(h1List)) {
            h1List = new ArrayList<>();
        }
        if (CollectionUtils.isEmpty(h2List)) {
            h2List = new ArrayList<>();
        }
        for (int i = 0; i < deviceNum; i++) {
            if (CollectionUtils.isEmpty(h1List) || h1List.size() < deviceNum) {
                Host h1 = new Host(GetRandomIP.getRandomIP(), RandomUtil.getRandomMac());
                h1.setReplyArp(enableReplyArp);
                h1List.add(h1);
            }
            if (CollectionUtils.isEmpty(h2List) || h2List.size() != deviceNum) {
                Host h2 = new Host(GetRandomIP.getRandomIP(), RandomUtil.getRandomMac());
                h2.setReplyArp(enableReplyArp);
                h2List.add(h2);
            }
        }
    }

    private List<SimplePofSwitch> addSwitchAndHost(ClientBootstrap bootstrap, List<Host> h1List, List<Host> h2List) {
        ArrayList<SimplePofSwitch> switchList = new ArrayList<>(deviceNum);
        SimplePofSwitch.init();
        for (int i = 0; i < deviceNum; i++) {
            SimplePofSwitch pofSwitch = new TestPacketOutPofswitch(1 + i + 1000, 2, controllerIps, controllerPort, true, bootstrap);

            Host h1 = h1List.get(i);
            h1.setReplyArp(enableReplyArp);
            h1.connect(pofSwitch.getPort(0));

            Host h2 = h2List.get(i);
            h2.connect(pofSwitch.getPort(1));
            h2.setReplyArp(enableReplyArp);

            pofSwitch.start();

            switchList.add(pofSwitch);
        }
        return switchList;
    }

    public void execute(PofSwitch pofSwitch, Host h1, Host h2) {
        if (executor.isShutdown()) {
            return;
        }
        for (int i = 0; i < executionTimes; i++) {
            if (total == 0 || packetInCount.get() < total) {
                if (executor.isShutdown()) {
                    return;
                }
                doExecute(pofSwitch, h1, h2);
            }
        }
    }

    private void doExecute(PofSwitch pofSwitch, Host h1, Host h2) {
        packetInCount.incrementAndGet();
        lastPacketInTime = System.nanoTime() / 1000;
        h1.arp(h2.getIp(), Ethernet.VLAN_UNTAGGED, Ethernet.VLAN_UNTAGGED);
    }

    class TestPacketOutPofswitch extends SimplePofSwitch {
        public TestPacketOutPofswitch(int id, int portNum, List<String> controllerIps, int port, boolean reconnect, ClientBootstrap bootstrap) {
            super(id, portNum, controllerIps, port, reconnect, bootstrap);
        }

        @Override
        public void notifyPacketOut(OFPacketOut msg) {
            if (lastPacketInTime == 0) {
                return;
            }
            packetInTimeTotal.addAndGet(lastPacketInTime);
            packetOutTimeTotal.addAndGet(System.nanoTime() / 1000);
            packetOutCount.addAndGet(1);

            OFPacketOut packetOut = (OFPacketOut) msg;
            List<OFInstruction> insList = packetOut.getInstructionList();
            for (int i = 0; i < insList.size(); i++) {
                OFInstruction ins = insList.get(i);
                if (OFInstructionType.OUTPUT.equals(ins.getType())) {
                    OFInstructionOutput insOutput = (OFInstructionOutput) ins;
                    sendPacket(getPort(insOutput.getPortId()), packetOut.getPacketData());
                }
            }
        }

        @Override
        public void notifyFlowMod(OFFlowMod msg) {
            flowModTimeTotal.addAndGet(System.nanoTime() / 1000);
            flowModCount.addAndGet(1);
        }

        @Override
        public void notifyActive() {
            deviceActiveLatch.countDown();
        }
    }

    class Task extends TimerTask {
        private PofSwitch pofSwitch;
        private Host h1;
        private Host h2;

        public Task(PofSwitch pofSwitch, Host h1, Host h2) {
            this.pofSwitch = pofSwitch;
            this.h1 = h1;
            this.h2 = h2;
        }

        @Override
        public void run() {
            execute(pofSwitch, h1, h2);
        }
    }
}
