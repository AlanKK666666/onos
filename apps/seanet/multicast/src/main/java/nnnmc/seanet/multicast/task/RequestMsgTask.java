package nnnmc.seanet.multicast.task;

import nnnmc.seanet.multicast.bean.MulticastSeaIdInfo;
import nnnmc.seanet.multicast.constant.MulticastState;
import nnnmc.seanet.multicast.factory.MulticastCtlMsgProcessorFactory;
import nnnmc.seanet.multicast.handler.MsgContext;
import nnnmc.seanet.multicast.packet.MulticastCtlMsg;
import nnnmc.seanet.multicast.processor.MulticastCtlMsgProcessor;
import nnnmc.seanet.multicast.service.impl.MulticastServiceImpl;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;

public class RequestMsgTask implements Runnable {
    private static final Logger log = LoggerFactory.getLogger(RequestMsgTask.class);

    private final AtomicBoolean validFlag = new AtomicBoolean(true);
    private final AtomicInteger tryNum = new AtomicInteger();

    private static final int MAX_CONSUME_TIMES = 1;

    private MulticastCtlTaskEle taskEle;

    private RequestMsgTask() {
    }

    public RequestMsgTask(MulticastCtlTaskEle taskEle) {
        this.taskEle = taskEle;
    }

    @Override
    public void run() {
        if (!consumerValid()) {
            log.warn("this consumer not valid, try num:{}", tryNum.get());
            return;
        }
        MulticastCtlMsg msg = taskEle.getMsg();
        MsgContext context = MsgContext.createContext(taskEle.getTaskKey().getDeviceId(),
                taskEle.getTaskKey().getDstNode(), msg);

        // SeaIdInfo不存在，则不调用处理器
        MulticastServiceImpl multicastService = MulticastServiceImpl.getInstance();
        multicastService.updateMulticastState(context.getDeviceId(), msg.getDstSeaId(), MulticastState.Queried, MulticastState.Querying);

        Optional<MulticastCtlMsgProcessor> processor = MulticastCtlMsgProcessorFactory.getMsgProcessor(msg.getMsgType());
        if (processor.isEmpty()) {
            log.warn("cannot find any processor for {}", msg.getMsgType());
            return;
        }

        MulticastSeaIdInfo tempInfo = multicastService.querySeaIdInfo(context.getDeviceId(), msg.getDstSeaId());
        if (Objects.isNull(tempInfo) || tempInfo.getMulticastState().equals(MulticastState.NULL)) {
            log.info("seaepTask isCanceled by prune:{},{}", context.getDeviceId(), msg.getDstSeaId());
            return;
        }

        log.debug("start to process msg {}, {} {}", msg.getMsgType(), context.getDeviceId(), msg.getDstSeaId());
        tryNum.incrementAndGet();
        processor.get().process(context);
        invalidConsumer();
    }

    public boolean consumerValid() {
        return validFlag.get() && !isTryMaxTimes();
    }

    public void invalidConsumer() {
        this.validFlag.set(false);
    }

    public int getMaxTryTimes() {
        return MAX_CONSUME_TIMES;
    }

    public boolean isTryMaxTimes() {
        return tryNum.get() >= getMaxTryTimes();
    }
}
