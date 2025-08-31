package org.onosproject.provider.pof.flow.impl;

//import org.jboss.netty.util.HashedWheelTimer;
import com.google.common.collect.Lists;
import org.onlab.util.Timer;
import io.netty.util.Timeout;
import io.netty.util.TimerTask;
import org.onosproject.floodlightpof.protocol.OFType;
import org.onosproject.floodlightpof.protocol.OFMultipartRequest;
import org.onosproject.floodlightpof.protocol.statistics.OFFlowStatisticsRequest;
import org.onosproject.floodlightpof.protocol.statistics.OFStatisticsType;
import org.onosproject.floodlightpof.protocol.statistics.OFTableStatisticsRequest;
import org.onosproject.floodlightpof.protocol.statistics.OFStatistics;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicLong;
import org.slf4j.Logger;

import java.util.List;

import static org.slf4j.LoggerFactory.getLogger;
import org.onosproject.pof.controller.PofSwitch;
import org.onosproject.pof.controller.RoleState;

public class FlowStatisticsCollector implements TimerTask{
    private final PofSwitch sw;
    private final Logger log = getLogger(getClass());
    private int refreshInterval;
    private final AtomicLong xidAtomic = new AtomicLong(1);

    private Timeout timeout;
    private volatile boolean stopped;

    /**
     * Creates a FlowStatisticsCollector object.
     *
     * @param sw Open Flow switch
     * @param interval time interval for collecting flow and table statistic
     */
    public FlowStatisticsCollector(PofSwitch sw, int interval) {
        this.sw = sw;
        this.refreshInterval = interval;
    }

    @Override
    public void run(Timeout to) throws Exception {
        if (stopped || timeout.isCancelled()) {
            return;
        }
        log.trace("Collecting stats for {}", sw.getStringId());

        sendMutipartRequest();

        if (!stopped && !timeout.isCancelled()) {
            log.debug("Scheduling stats collection in {} seconds for {}",
                    this.refreshInterval, this.sw.getStringId());
            timeout.timer().newTimeout(this, refreshInterval, TimeUnit.SECONDS);
        }
    }

    synchronized void adjustPollInterval(int pollInterval) {
        this.refreshInterval = pollInterval;
//         task.cancel();
//         task = new InternalTimerTask();
//         timer.scheduleAtFixedRate(task, pollInterval * SECONDS, pollInterval * 1000);
    }

    /**
     * Sends port statistic request to switch.
     */
    private void sendMutipartRequest() {
        if (sw.getRole() != RoleState.MASTER) {
            return;
        }

        //设备上线，查询flow_stats
        OFMultipartRequest flowRequest = (OFMultipartRequest) sw.factory().getOFMessage(OFType.MULTIPART_REQUEST);
        flowRequest.setType(OFType.MULTIPART_REQUEST);
        flowRequest.setFlags((byte)0);
        flowRequest.setStatisticType(OFStatisticsType.valueOf((short)1, OFType.MULTIPART_REQUEST));

        OFFlowStatisticsRequest flowStat = new OFFlowStatisticsRequest();
        flowStat.setTableId((byte)96);
        flowStat.setFlag((byte)0);
        flowStat.setCookie(0xffffffffffffffffL);
        flowStat.setCookieMask(0xffffffffffffffffL);
        List<OFStatistics> flowCollect = Lists.newArrayList();
        flowCollect.add(flowStat);
        flowRequest.setStatistics(flowCollect);
        sw.sendMsg(flowRequest);

        //查询table_stats
//        OFMultipartRequest tableRequest = (OFMultipartRequest) sw.factory().getOFMessage(OFType.MULTIPART_REQUEST);
//        tableRequest.setType(OFType.MULTIPART_REQUEST);
//        tableRequest.setFlags((byte)0);
//        tableRequest.setStatisticType(OFStatisticsType.valueOf((short)3, OFType.MULTIPART_REQUEST));
//
//        OFTableStatisticsRequest tableStat = new OFTableStatisticsRequest();
//        tableStat.setTableId((byte)0xffff);
//        tableStat.setFlag((byte)0);
//        List<OFStatistics> tableCollect = Lists.newArrayList();
//        tableCollect.add(tableStat);
//        tableRequest.setStatistics(tableCollect);
//        sw.sendMsg(tableRequest);

    }

    /**
     * Starts the collector.
     */
    public synchronized void start() {
        log.info("Starting Port Stats collection thread for {}", sw.getStringId());
        stopped = false;
        timeout = Timer.newTimeout(this, 1, TimeUnit.SECONDS);
    }

    /**
     * Stops the collector.
     */
    public synchronized void stop() {
        log.info("Stopping Port Stats collection thread for {}", sw.getStringId());
        stopped = true;
        timeout.cancel();
    }
}
