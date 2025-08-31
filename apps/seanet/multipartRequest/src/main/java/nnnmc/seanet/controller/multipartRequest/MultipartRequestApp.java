package nnnmc.seanet.controller.multipartRequest;

import nnnmc.seanet.controller.multipartRequest.cache.MultipartReplyCache;
import org.apache.karaf.shell.api.action.lifecycle.Service;
import org.onlab.util.Tools;
import org.onosproject.cfg.ComponentConfigService;
import org.onosproject.cluster.ClusterService;
import org.onosproject.cluster.NodeId;
import org.onosproject.core.ApplicationId;
import org.onosproject.core.CoreService;
import org.onosproject.floodlightpof.protocol.OFMessage;
import org.onosproject.floodlightpof.protocol.OFMultipartReply;
import org.onosproject.floodlightpof.protocol.OFType;
import org.onosproject.floodlightpof.protocol.statistics.OFStatistics;
import org.onosproject.floodlightpof.protocol.statistics.OFStatisticsType;
import org.onosproject.mastership.MastershipService;
import org.onosproject.net.DeviceId;
import org.onosproject.net.multipart.DefaultMultipartReqInfo;
import org.onosproject.net.multipart.MultipartRequestService;
import org.onosproject.pof.controller.Dpid;
import org.onosproject.pof.controller.PofController;
import org.onosproject.pof.controller.PofEventListener;
import org.osgi.service.component.ComponentContext;
import org.osgi.service.component.annotations.Activate;
import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.annotations.Deactivate;
import org.osgi.service.component.annotations.Modified;
import org.osgi.service.component.annotations.Reference;
import org.osgi.service.component.annotations.ReferenceCardinality;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Collections;
import java.util.Dictionary;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.atomic.AtomicInteger;

import static nnnmc.seanet.controller.multipartRequest.OsgiPropertyConstants.QUERY_INTERVAL_TIME_DEFAULT_MS;
import static nnnmc.seanet.controller.multipartRequest.OsgiPropertyConstants.WAIT_TIMEOUT_DEFAULT_MS;
import static nnnmc.seanet.controller.multipartRequest.OsgiPropertyConstants.queryIntervalTime;
import static nnnmc.seanet.controller.multipartRequest.OsgiPropertyConstants.waitTimeout;

/**
 * support for multipartRequest
 */
@Component(immediate = true, service = MultipartStatsService.class, property = {
        waitTimeout + ":Integer=" + WAIT_TIMEOUT_DEFAULT_MS,
        queryIntervalTime + ":Integer=" + QUERY_INTERVAL_TIME_DEFAULT_MS,
})
@Service
public class MultipartRequestApp implements MultipartStatsService {
    private final Logger log = LoggerFactory.getLogger(getClass());
    private ApplicationId appId;

    @Reference(cardinality = ReferenceCardinality.MANDATORY)
    protected CoreService coreService;

    @Reference(cardinality = ReferenceCardinality.MANDATORY)
    protected ComponentConfigService componentConfigService;

    @Reference(cardinality = ReferenceCardinality.MANDATORY)
    protected ClusterService clusterService;

    @Reference(cardinality = ReferenceCardinality.MANDATORY)
    protected PofController controller;

    @Reference(cardinality = ReferenceCardinality.MANDATORY)
    protected MastershipService mastershipService;

    @Reference(cardinality = ReferenceCardinality.MANDATORY)
    protected MultipartRequestService multipartRequestService;

    private InternalPofEventListener pofEventListener = new InternalPofEventListener();
    private final AtomicInteger xidAtomic = new AtomicInteger(1);

    private NodeId local;

    protected int waitTimeoutMs = WAIT_TIMEOUT_DEFAULT_MS;

    protected int intervalTimeMs = QUERY_INTERVAL_TIME_DEFAULT_MS;

    protected String waitTimeout = OsgiPropertyConstants.waitTimeout;

    protected String queryIntervalTime = OsgiPropertyConstants.queryIntervalTime;

    @Activate
    public void activate(ComponentContext context) {
        appId = coreService.registerApplication("org.onosproject.multipartRequest");
        local = clusterService.getLocalNode().id();
        componentConfigService.registerProperties(getClass());

        modified(context);

        MultipartReplyCache.clearCache();
        controller.addEventListener(pofEventListener);
        log.debug("activate.");
    }

    @Deactivate
    public void deactivate(ComponentContext context) {
        controller.removeEventListener(pofEventListener);
        componentConfigService.unregisterProperties(getClass(), false);
        MultipartReplyCache.clearCache();
        log.info("deactivate.");
    }

    @Modified
    public void modified(ComponentContext context) {
        readComponentConfiguration(context);
    }

    private void readComponentConfiguration(ComponentContext context) {
        Dictionary<?, ?> properties = context.getProperties();
        waitTimeoutMs = Tools.getIntegerProperty(properties, waitTimeout, WAIT_TIMEOUT_DEFAULT_MS);
        intervalTimeMs = Tools.getIntegerProperty(properties, queryIntervalTime, QUERY_INTERVAL_TIME_DEFAULT_MS);
    }

    @Override
    public List<OFStatistics> queryQueueStats(DeviceId deviceId, int portNo, int queueId) {
        NodeId master = mastershipService.getMasterFor(deviceId);
        if (!Objects.equals(local, master)) {
            return null;
        }
        DefaultMultipartReqInfo reqInfo = new DefaultMultipartReqInfo(deviceId);
        int xid = multipartRequestService.sendMultipartReq(reqInfo);
        log.info("multipart request xid:{}", xid);

        // query reply
        OFMultipartReply reply = queryReply(xid, OFStatisticsType.QUEUE);
        if (reply == null) {
            return Collections.emptyList();
        }
        return reply.getStatistics();
    }

    private OFMultipartReply queryReply(int xid, OFStatisticsType statisticsType) {
        OFMultipartReply reply;
        int remainTime = waitTimeoutMs;
        do {
            reply = MultipartReplyCache.queryReply(xid, statisticsType);
            if (reply != null) {
                break;
            }
            try {
                Thread.sleep(intervalTimeMs);
            } catch (InterruptedException e) {
                log.error("query task is interrupted.");
                break;
            }
            remainTime -= intervalTimeMs;
        } while (remainTime > 0);
        return reply;
    }

    private class InternalPofEventListener implements PofEventListener {
        @Override
        public void handleMessage(Dpid dpid, OFMessage msg) {
            if (msg.getType() != OFType.MULTIPART_REPLY) {
                return;
            }
            OFMultipartReply reply = (OFMultipartReply) msg;
            MultipartReplyCache.pushReply(reply);
        }
    }
}
