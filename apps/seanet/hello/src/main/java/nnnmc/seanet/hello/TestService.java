package nnnmc.seanet.hello;

import org.onosproject.alarm.AlarmInfo;
import org.onosproject.alarm.ApplicationAlarmService;
import org.onosproject.alarm.IAlarmType;
import org.onosproject.net.DeviceId;
import org.onosproject.net.flow.FlowTableIndexService;
import org.onosproject.task.ScheduleTask;
import org.onosproject.task.TaskExecuteService;
import org.onosproject.task.TaskPriority;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.List;
import java.util.concurrent.TimeUnit;

/**
 * <pre>
 *
 * <pre/>
 *
 * @author luliangwei
 * @date 2023/11/21
 * @since SeaCentralCtl 1.4.0
 **/
public class TestService {

    private static final Logger LOGGER = LoggerFactory.getLogger(TestService.class);

    private TaskExecuteService service;

    private FlowTableIndexService indexService;

    private ApplicationAlarmService alarmService;

    public TestService(TaskExecuteService service,
                       FlowTableIndexService indexService,
                       ApplicationAlarmService alarmService) {
        this.service = service;
        this.indexService = indexService;
        this.alarmService = alarmService;
    }

    public void test() {
        testOneceTask();

        testOnceDelay();

        testScheduleTask();

        testIndex();
    }

    public void testSendAlarm() {
        AlarmInfo info = new AlarmInfo(TestAlarmType.TEST_ONOS_TYPE, AlarmInfo.AlarmLevel.CRITICAL, "hello测试告警");
        alarmService.sendAlarm(info);
    }

    public void testIndex() {
        List<Long> indexs = indexService.getAvaliableIndexs(DeviceId.deviceId("pof:0000000000000001"), 30, 10,0,9);
        List<Long> indexs2 = indexService.getAvaliableIndexs(DeviceId.deviceId("pof:0000000000000001"), 30, 10,0,9);
        long next1 = indexService.getNextAvaliableIndex(DeviceId.deviceId("pof:0000000000000001"), 30,10,11);
        long next2 = indexService.getNextAvaliableIndex(DeviceId.deviceId("pof:0000000000000001"), 30,10,11);
        long next3 = indexService.getNextAvaliableIndex(DeviceId.deviceId("pof:0000000000000001"), 30,10,11);

        LOGGER.info("task test========index={}, indexs2={}", indexs, indexs2);
        LOGGER.info("task test========next1={}, next2={}, next3={}", next1, next2, next3);

        for (int i = 0; i < 20000; i++) {
            long start = System.currentTimeMillis();
            long nextIndex = indexService.getNextAvaliableIndex(DeviceId.deviceId("pof:0000000000000001"), 34);
            long cost = System.currentTimeMillis() - start;
            LOGGER.info("============index={}, cost={}", nextIndex, cost);

        }
    }

    /**
     * 测试一次性任务
     */
    public void testOneceTask() {
        for (int i=0; i < 100; i++) {
            final int val = i;
            try {
                service.schedule(() -> {
                    LOGGER.info("task test==========执行一次任务, i={}", val);
                });
            } catch (Exception e) {
                LOGGER.error(e.getMessage(), e);
            }
        }
    }

    public ScheduleTask testScheduleTask() {
        try {
            return service.scheduleAtFixedRate(() -> {
                LOGGER.info("task test=====================执行定时任务1,5s执行一次");
            }, 10, 5, TimeUnit.SECONDS);
        } catch (Exception e) {
            LOGGER.error(e.getMessage(), e);
        }
        return null;
    }

    public ScheduleTask testScheduleTask2() {

        return service.scheduleAtFixedRate(() -> {
            LOGGER.info("task test=====================执行定时任务2，4s执行一次");
            try {
                Thread.sleep(5 * 1000);
                throw new NullPointerException("测试异常抛出");
            } catch (Exception e) {
                throw new RuntimeException(e);
            }
        }, 15, 4, TimeUnit.SECONDS);
    }

    public ScheduleTask testScheduleTask3() {
        return service.scheduleAtFixedRate(()->{
            LOGGER.info("task test=====================执行定时任务3，3s执行一次");
            try {
                Thread.sleep(5*1000);
            } catch (InterruptedException e) {
                throw new RuntimeException(e);
            }
        }, 20, 3, TimeUnit.SECONDS);
    }

    public ScheduleTask testScheduleTask4() {
        return service.scheduleAtFixedRate(()-> {
            LOGGER.info("task test=====================执行定时任务4，5s执行一次");
            try {
                Thread.sleep(6*1000);
            } catch (InterruptedException e) {
                throw new RuntimeException(e);
            }
        }, 10, 5, TimeUnit.SECONDS);
    }

    public void testOnceDelay() {
        try {
            for (int i=0; i<5;i++) {
                final int val = i;
                service.schedule(() -> {
                    LOGGER.info("task test======执行一次性延迟任务,延迟 i={}", val);
                }, (i + 1)* 5, TimeUnit.SECONDS);
            }
        } catch (Exception e) {
            LOGGER.error(e.getMessage(), e);
        }
    }

    public void testNewPool() {
        service.execute(()->{
            LOGGER.info("execute task level 9");
        }, TaskPriority.LEVEL_9);

        for(int i=0;i<100;i++) {
            service.execute(() ->{
                LOGGER.info("execute task level 4");
                try {
                    Thread.sleep(2 * 1000);
                } catch (InterruptedException e) {
                    throw new RuntimeException(e);
                }
            }, TaskPriority.LEVEL_4);
        }
    }

    private enum  TestAlarmType implements IAlarmType {
        TEST_ONOS_TYPE(1001, "测试", "seanet.transnet.alarm[TestAlarmSend]", "测试标题");

        private final int alarmId;

        private final String alarmKey;

        private final String alarmCategory;

        private final String alarmTitle;

        private TestAlarmType(int alarmId, String alarmCategory, String alarmKey, String alarmTitle) {
            this.alarmId = alarmId;
            this.alarmCategory = alarmCategory;
            this.alarmTitle = alarmTitle;
            this.alarmKey = alarmKey;
        }
        @Override
        public int getAlarmId() {
            return this.alarmId;
        }

        @Override
        public String getAlarmKey() {
            return this.alarmKey;
        }

        @Override
        public String getAlarmCategory() {
            return this.alarmCategory;
        }

        @Override
        public String getAlarmTitle() {
            return this.alarmTitle;
        }
    }
}
