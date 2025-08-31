package nnnmc.seanet.controller.pofperf.testcase;

import nnnmc.seanet.controller.pofperf.util.NamedThreadFactory;
import org.onlab.util.Tools;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.io.InputStream;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import java.util.Properties;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicLong;

public class ContinuousTest {
    protected static Logger log = LoggerFactory.getLogger(ContinuousTest.class);
    private static final String configFile = "config.properties";
    private static final String TEST_MODE = "testMode";
    private static final String TEST_MODE_ALL = "all";
    private static final String TEST_MODE_PACKET_OUT = "packetOut";
    private static final String TEST_MODE_FLOW_MOD = "flowMod";
    private static final String SWITCH_TEST_MODE_TIME= "switchTestModeTime";
    private static final String RATE = "rate";
    private static int rate = 1000;
    private static int executePeriodPreTask = 10; //每个任务执行10分钟，切换
    private static final int RECORD_INTERVAL = 10; // 10秒查询一次任务状态
    private static AtomicLong executeTime;
    private static Map config;

    private static ScheduledExecutorService executor;
    private static  ScheduledExecutorService statisticsExecutor;
    private static ScheduledExecutorService timer;
    private static final Map<String, Class> testModeMap;

    private static TestPacketInFlowMod flowModTest;
    private static TestPacketOut packetOutTest;

    static {
        testModeMap = new HashMap<>();
        testModeMap.put(TEST_MODE_PACKET_OUT, TestPacketOut.class);
        testModeMap.put(TEST_MODE_FLOW_MOD, TestPacketInFlowMod.class);
    }

    public static void main(String[] args) {
        flowModTest = new TestPacketInFlowMod();
        packetOutTest = new TestPacketOut();
        // 获取配置
        config = getConfig();
        initCurrentConfig(config);
        initExecutor();

        String testMode = (String) config.get(ContinuousTest.TEST_MODE);

        if (!testModeMap.containsKey(testMode)) {
            testMode = TEST_MODE_ALL;
        }
        runTest(testMode);
        while (true) {
            if (0 != Integer.parseInt((String)config.get("total"))) {
                if (executor.isTerminated()) {
                    break;
                }
            }
            Tools.delay(5000);
        }
    }

    private static void runTest(String testMode) {
        if (TEST_MODE_ALL.equalsIgnoreCase(testMode)) {
            executeTime = new AtomicLong();
            if (Objects.isNull(timer)) {
                timer = Executors.newSingleThreadScheduledExecutor(new NamedThreadFactory("switchWorker"));
                timer.scheduleWithFixedDelay(ContinuousTest::switchWork, 20, RECORD_INTERVAL, TimeUnit.SECONDS);
            }
            packetOutTest.startTest(config, executor, statisticsExecutor);
            // flowModTest.startTest(config, executor, statisticsExecutor);
        } else {
            Class<?> clazz = testModeMap.get(testMode);
            if (clazz.isAssignableFrom(flowModTest.getClass())) {
                flowModTest.startTest(config, executor, statisticsExecutor);
            } else if (clazz.isAssignableFrom(packetOutTest.getClass())){
                packetOutTest.startTest(config, executor, statisticsExecutor);
            }
        }
    }

    private static void initExecutor() {
        executor = Executors.newScheduledThreadPool(Runtime.getRuntime().availableProcessors()/2,
                new NamedThreadFactory("packetSender"));
        statisticsExecutor = Executors.newSingleThreadScheduledExecutor(new NamedThreadFactory("resultCounter"));
    }

    private static void switchWork() {
        long currentTime = executeTime.addAndGet(RECORD_INTERVAL);
        if (currentTime < executePeriodPreTask * 60) {
            return;
        }
        log.info("start to switch work.");
        try {
            // 切换任务
            if (flowModTest.isRunning()) {
                flowModTest.stopConnection();
                Tools.delay(2000);
                initExecutor();
                log.info("start to switch to test packetOut.");
                config.put(RATE, String.valueOf(rate));
                packetOutTest.startTest(config, executor, statisticsExecutor);
            } else if (packetOutTest.isRunning()) {
                packetOutTest.stopConnection();
                Tools.delay(2000);
                initExecutor();
                log.info("start to switch to test flowMod.");
                config.put(RATE, String.valueOf(rate / 10));
                flowModTest.startTest(config, executor, statisticsExecutor);
            } else {
                executor.shutdownNow();
                statisticsExecutor.shutdownNow();
                Tools.delay(2000);
                initExecutor();
                log.info("start a new work.");
                config.put(RATE, String.valueOf(rate / 10));
                flowModTest.startTest(config, executor, statisticsExecutor);
            }
            System.gc();
        } catch (RuntimeException e) {
            e.printStackTrace();
            log.error(e.getMessage());
        } finally {
            executeTime.set(0);
        }
    }

    private static Map getConfig() {
        Properties defaultProperties = new Properties();
        try {
            InputStream inputStream = ClassLoader.getSystemResourceAsStream(configFile);
            defaultProperties.load(inputStream);
            Properties runProperties = System.getProperties();
            runProperties.forEach((key, value) -> {
                if (defaultProperties.containsKey(key)) {
                    log.info("set properties :{}={}", key, value);
                    defaultProperties.setProperty((String) key, (String) value);
                }
            });
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
        return defaultProperties;
    }

    private static void initCurrentConfig(Map configs) {
        executePeriodPreTask = Integer.parseInt((String) configs.get(SWITCH_TEST_MODE_TIME));
        rate = Integer.parseInt((String) configs.get(RATE));
        log.info("{}={}", SWITCH_TEST_MODE_TIME, executePeriodPreTask);
    }

}
