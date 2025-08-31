package nnnmc.seanet.multicast.task;

import nnnmc.seanet.multicast.bean.AppConfig;
import nnnmc.seanet.multicast.handler.MsgContext;
import nnnmc.seanet.multicast.task.consumer.ReselectNodeConsumer;
import nnnmc.seanet.multicast.utils.ClusterHelper;
import nnnmc.seanet.multicast.packet.MulticastCtlMsg;
import nnnmc.seanet.multicast.service.MulticastService;
import nnnmc.seanet.multicast.task.consumer.CtlMsgTaskConsumer;
import org.apache.commons.collections.CollectionUtils;
import org.onosproject.net.Device;
import org.onosproject.net.DeviceId;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Date;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.atomic.AtomicBoolean;

public class MulticastCtlTaskEle {
    private static final Logger log = LoggerFactory.getLogger(MulticastCtlTaskEle.class);

    private TaskKey taskKey;
    private Device.ISPType isp;
    private MulticastCtlMsg msg;
    private volatile Date sendTime = new Date();

    private final AtomicBoolean taskValid = new AtomicBoolean(true);
    private final ConcurrentLinkedQueue<CtlMsgTaskConsumer<MulticastService, MulticastCtlTaskEle>> consumerQueue = new ConcurrentLinkedQueue<>();

    private MulticastCtlTaskEle() {
    }

    public static MulticastCtlTaskEle valueOf(TaskKey taskKey, Device.ISPType isp, MulticastCtlMsg msg) {
        if (Objects.isNull(taskKey) || Objects.isNull(isp) || Objects.isNull(msg) || Objects.isNull(msg.getMsgType())) {
            log.error("init param invalid");
            throw new RuntimeException("init param invalid");
        }
        MulticastCtlTaskEle task = new MulticastCtlTaskEle();
        task.taskKey = taskKey;
        task.isp = isp;
        task.msg = msg;
        return task;
    }

    public boolean taskValid() {
        return taskValid.get() && CollectionUtils.isNotEmpty(consumerQueue);
    }

    public void invalidTask() {
        taskValid.set(false);
    }

    private boolean isTimeout() {
        return System.currentTimeMillis() >= sendTime.getTime() + AppConfig.getCtlMsgTaskInterval();
    }

    public boolean canConsumer() {
        boolean timeout = isTimeout();
        log.debug("{} lastProcessTime:{}, taskValid:{}, timeout:{}", taskKey, sendTime, taskValid, timeout);
        return taskValid() && timeout;
    }

    public MulticastCtlMsg getMsg() {
        return msg;
    }

    public TaskKey getTaskKey() {
        return taskKey;
    }

    public Device.ISPType getIsp() {
        return isp;
    }

    public void setSendTime(Date sendTime) {
        this.sendTime = sendTime;
    }

    private void updateSendTime() {
        this.sendTime = new Date();
    }

    public Date getSendTime() {
        return sendTime;
    }

    public boolean needReselectNode() {
        for (CtlMsgTaskConsumer<MulticastService, MulticastCtlTaskEle> consumer : consumerQueue) {
            if (consumer instanceof ReselectNodeConsumer) {
                return true;
            }
        }
        return false;
    }

    public MsgContext buildMsgContext() {
        return MsgContext.createContext(taskKey.getDeviceId(), this.getMsg(), taskKey.getDstNode());
    }

    public MulticastCtlTaskEle addConsumer(List<CtlMsgTaskConsumer<MulticastService, MulticastCtlTaskEle>> consumers) {
        if (CollectionUtils.isEmpty(consumers)) {
            return this;
        }
        this.consumerQueue.addAll(consumers);
        return this;
    }

    public void consume(MulticastService multicastService) {
        if (CollectionUtils.isEmpty(consumerQueue)) {
            return;
        }
        CtlMsgTaskConsumer<MulticastService, MulticastCtlTaskEle> consumer;
        synchronized (this.consumerQueue) {
            if (CollectionUtils.isEmpty(consumerQueue)) {
                log.info("consumer empty");
                return;
            }
            consumer = consumerQueue.peek();
            if (Objects.isNull(consumer)) {
                log.warn("{} first consumer is null", taskKey);
                return;
            }
            if (!consumer.consumerValid()) {
                // 未消费时已经失效，则删除 再重新拿头元素
                log.info("head consumer invalid {}", consumer.getConsumerType());
                consumerQueue.remove(consumer);
                consumer = consumerQueue.peek();
            }
        }
        if (Objects.isNull(consumer) || !consumer.consumerValid()) {
            log.info("{} consumer invalid", taskKey);
            return;
        }
        boolean result = consumer.accept(multicastService, this);
        // 执行成功再更新时间
        if (result) {
            updateSendTime();
        }
        boolean consumerValid = consumer.consumerValid();
        synchronized (this.consumerQueue) {
            if (!consumerValid) {
                consumerQueue.remove(consumer);
                log.debug("{} remove invalid consumer:{}, remaining:{}", taskKey, consumer.getConsumerType(), consumerQueue);
            }
        }
        // 当前未执行，且失效，则执行下一个
        if (!result && !consumerValid && taskValid()) {
            log.info("{} consume next", taskKey);
            consume(multicastService);
        }
    }

    public void removeConsumer(Set<CtlMsgTaskConsumer.Type> consumers) {
        if (CollectionUtils.isEmpty(consumers)) {
            return;
        }
        if (!taskValid()) {
            log.info("task invalid:{}", taskKey);
            return;
        }
        consumerQueue.forEach(consumer -> {
            if (consumers.contains(consumer.getConsumerType())) {
                consumerQueue.remove(consumer);
                updateSendTime();
            }
        });
    }

    public void setConsumerTryNum(CtlMsgTaskConsumer.Type consumerType, int tryNum) {
        consumerQueue.forEach(consumer -> {
            if (Objects.equals(consumer.getConsumerType(), consumerType)) {
                consumer.changeTryNum(tryNum);
                if (!consumer.consumerValid()) {
                    consumerQueue.remove(consumer);
                }
            }
        });
    }

    public void addConsumerSelectedDevice(Set<DeviceId> deviceIds) {
        consumerQueue.forEach(consumer -> {
            if (consumer instanceof ReselectNodeConsumer) {
                ((ReselectNodeConsumer) consumer).addSelectedDevice(deviceIds);
                if (!consumer.consumerValid()) {
                    consumerQueue.remove(consumer);
                }
            }
        });
    }

    public void addSelectedExtDevice(Set<DeviceId> deviceIds) {
        consumerQueue.forEach(consumer -> {
            if (consumer instanceof ReselectNodeConsumer) {
                ((ReselectNodeConsumer) consumer).addSelectedExtDevice(deviceIds);
                if (!consumer.consumerValid()) {
                    consumerQueue.remove(consumer);
                }
            }
        });
    }
}
