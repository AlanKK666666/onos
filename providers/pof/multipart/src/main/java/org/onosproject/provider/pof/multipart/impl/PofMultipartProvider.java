package org.onosproject.provider.pof.multipart.impl;

import org.onosproject.floodlightpof.protocol.*;
import org.onosproject.floodlightpof.protocol.statistics.OFQueueStatisticsReply;
import org.onosproject.net.multipart.*;
import org.onosproject.pof.controller.PofEventListener;
import org.osgi.service.component.annotations.Activate;
import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.annotations.Deactivate;
import org.osgi.service.component.annotations.Modified;
import org.osgi.service.component.annotations.Reference;
import org.osgi.service.component.annotations.ReferenceCardinality;
import com.google.common.collect.Lists;

import org.onosproject.floodlightpof.protocol.statistics.OFQueueStatisticsRequest;
import org.onosproject.floodlightpof.protocol.statistics.OFFlowStatisticsRequest;
import org.onosproject.floodlightpof.protocol.statistics.OFTableStatisticsRequest;
import org.onosproject.floodlightpof.protocol.statistics.OFBlockStatisticsRequest;
import org.onosproject.floodlightpof.protocol.statistics.OFStatistics;
import org.onosproject.floodlightpof.protocol.statistics.OFStatisticsType;
import org.onosproject.net.DeviceId;
import org.onosproject.net.provider.AbstractProvider;
import org.onosproject.net.provider.ProviderId;
import org.onosproject.pof.controller.Dpid;
import org.onosproject.pof.controller.PofController;
import org.onosproject.pof.controller.PofSwitch;
import org.slf4j.Logger;

import java.util.Collections;
import java.util.List;
import java.util.stream.Collectors;
import org.onosproject.pof.controller.PofEventListener;
import org.onosproject.pof.controller.PofSwitch;
import org.onosproject.pof.controller.PofSwitchListener;
import org.onosproject.pof.controller.RoleState;
import org.onosproject.floodlightpof.protocol.table.OFFlowTableResource;
import static org.slf4j.LoggerFactory.getLogger;
import org.onlab.util.Tools;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import static org.onlab.util.Tools.groupedThreads;

import static org.onosproject.provider.pof.multipart.impl.OsgiPropertyConstants.*;
import org.osgi.service.component.ComponentContext;
import java.util.Dictionary;
import static com.google.common.base.Strings.isNullOrEmpty;
import static org.onlab.util.Tools.get;
import org.onosproject.cfg.ComponentConfigService;


@Component(immediate = true,
        property = {
                statsEnabled + ":Boolean=" + DEFAULT_STATS_ENABLED,
        })
public class PofMultipartProvider extends AbstractProvider implements MultipartProvider {
    private final Logger log = getLogger(getClass());

    private ExecutorService executor;

    @Reference(cardinality = ReferenceCardinality.MANDATORY)
    protected MultipartProviderRegistry providerRegistry;

    @Reference(cardinality = ReferenceCardinality.MANDATORY)
    protected PofController controller;

    @Reference(cardinality = ReferenceCardinality.MANDATORY)
    protected ComponentConfigService componentConfigService;

    private MultipartProviderService providerService;

    private boolean statsEnabled = DEFAULT_STATS_ENABLED;

    public PofMultipartProvider() {
        super(new ProviderId("pof", "org.onosproject.provider.pof"));
    }

    private final InternalDeviceProvider listener = new InternalDeviceProvider();


    @Activate
    public void activate(ComponentContext context) {
        providerService = providerRegistry.register(this);
        controller.addListener(listener);
        executor = Executors.newSingleThreadExecutor(groupedThreads("onos/provider/pofMultipartProvider", "build-%d", log));
        componentConfigService.registerProperties(getClass());
        modified(context);
        log.info("Started");
    }

    @Deactivate
    public void deactivate() {
        providerRegistry.unregister(this);
        providerService = null;
        controller.removeListener(listener);
        componentConfigService.unregisterProperties(getClass(), false);
        executor.shutdown();
        log.info("Stopped");
    }

    @Modified
    public void modified(ComponentContext context) {
        Dictionary<?, ?> properties = context.getProperties();

        boolean newStatsEnabled;
        String s = get(properties, "statsEnabled");
        newStatsEnabled = isNullOrEmpty(s) ? statsEnabled : Boolean.parseBoolean(s.trim());

        if (newStatsEnabled != statsEnabled) {

            statsEnabled = newStatsEnabled;

        }

        log.info("Settings: statsEnabled={}", statsEnabled);
    }

    @Override
    public int sendMultipartReq(MultipartReqInfo reqInfo) {
        DeviceId deviceId = reqInfo.sendThrough();
        if (!deviceId.toString().startsWith(this.id().scheme() + ":")) {
            throw new IllegalArgumentException("Don't know how to handle Device " + deviceId.toString());
        }

        Dpid dpid = Dpid.dpid(deviceId.uri());
        PofSwitch sw = controller.getSwitch(dpid);
        if (sw == null) {
            log.warn("Device {} isn't available?", deviceId);
            return -1;
        }
        OFMultipartRequest request = buildMultipartReq(sw, reqInfo);
        sw.sendMsg(request);
        log.info("send multipart request:{}", request);
        return request.getXid();
    }

    private OFMultipartRequest buildMultipartReq(PofSwitch sw, MultipartReqInfo reqInfo) {
        OFMultipartRequest request = (OFMultipartRequest) sw.factory().getOFMessage(OFType.MULTIPART_REQUEST);
        request.setType(OFType.MULTIPART_REQUEST);
        request.setFlags(reqInfo.flags().getTypeValue());
        OFStatisticsType ofStatType = OFStatisticsType.valueOf(reqInfo.type().getTypeValue(), OFType.MULTIPART_REQUEST);
        request.setStatisticType(ofStatType);
        List<Object> body = reqInfo.body();
        List<OFStatistics> collect = Collections.emptyList();
        switch (ofStatType) {
            case QUEUE:
                collect = buildQueueStatsList(sw, ofStatType, body);
                break;
            case FLOW:
                collect = buildFlowStatsList(sw, ofStatType, body);
                break;
            case TABLE:
                collect = buildTableStatsList(sw, ofStatType, body);
                break;
            case BLOCK:
                collect = buildBlockStatsList(sw, ofStatType, body);
                break;
            default:
                log.warn("the OFStatisticsType:{} is not support yet.", ofStatType);
                break;
        }
        request.setStatistics(collect);
        request.setLength(getLenForMultipartRequest(request));
        return request;
    }

    private int getLenForMultipartRequest(OFMultipartRequest request) {
        int len = 0;
        if (request == null) {
            return len;
        }
        len += request.getLength();
        List<OFStatistics> statistics = request.getStatistics();
        if (statistics == null || statistics.isEmpty()) {
            return len;
        }
        len += statistics.stream().mapToInt(OFStatistics::getLength).sum();
        return len;
    }

    private static List<OFStatistics> buildQueueStatsList(PofSwitch sw, OFStatisticsType ofStatType, List<Object> body) {
        if (body == null || body.isEmpty()) {
            throw new IllegalArgumentException("multipart request body is empty.");
        }
        return body.stream().map(obj -> {
            if (!obj.getClass().isAssignableFrom(QueueReqBody.class)) {
                throw new IllegalArgumentException("multipart request body invalid.");
            }
            OFQueueStatisticsRequest ofStat = (OFQueueStatisticsRequest) sw.factory().getStatistics(OFType.MULTIPART_REQUEST, ofStatType);
            ofStat.setQueueId(((QueueReqBody) obj).getQueueId());
            ofStat.setPortNumber(((QueueReqBody) obj).getPortNumber());
            return (OFStatistics) ofStat;
        }).collect(Collectors.toList());
    }

    private static List<OFStatistics> buildFlowStatsList(PofSwitch sw, OFStatisticsType ofStatType, List<Object> body) {
        if (body == null || body.isEmpty()) {
            throw new IllegalArgumentException("multipart request body is empty.");
        }
        return body.stream().map(obj -> {
            if (!obj.getClass().isAssignableFrom(FlowReqBody.class)) {
                throw new IllegalArgumentException("multipart request body invalid.");
            }
            OFFlowStatisticsRequest ofStat = (OFFlowStatisticsRequest) sw.factory().getStatistics(OFType.MULTIPART_REQUEST, ofStatType);
            ofStat.setTableId((byte)((FlowReqBody) obj).getTableId());
            ofStat.setCookie(((FlowReqBody) obj).getCookie());
            ofStat.setCookieMask(((FlowReqBody) obj).getCookieMask());
            return (OFStatistics) ofStat;
        }).collect(Collectors.toList());
    }

    private static List<OFStatistics> buildTableStatsList(PofSwitch sw, OFStatisticsType ofStatType, List<Object> body) {
        if (body == null || body.isEmpty()) {
            throw new IllegalArgumentException("multipart request body is empty.");
        }
        return body.stream().map(obj -> {
            if (!obj.getClass().isAssignableFrom(TableReqBody.class)) {
                throw new IllegalArgumentException("multipart request body invalid.");
            }
            OFTableStatisticsRequest ofStat = (OFTableStatisticsRequest) sw.factory().getStatistics(OFType.MULTIPART_REQUEST, ofStatType);
            ofStat.setTableId((byte)((TableReqBody) obj).getTableId());
            return (OFStatistics) ofStat;
        }).collect(Collectors.toList());
    }

    private static List<OFStatistics> buildBlockStatsList(PofSwitch sw, OFStatisticsType ofStatType, List<Object> body) {
        if (body == null || body.isEmpty()) {
            throw new IllegalArgumentException("multipart request body is empty.");
        }
        return body.stream().map(obj -> {
            if (!obj.getClass().isAssignableFrom(BlockReqBody.class)) {
                throw new IllegalArgumentException("multipart request body invalid.");
            }
            OFBlockStatisticsRequest ofStat = (OFBlockStatisticsRequest) sw.factory().getStatistics(OFType.MULTIPART_REQUEST, ofStatType);
            ofStat.setCookie(((BlockReqBody) obj).getCookie());
            ofStat.setCookieMask(((BlockReqBody) obj).getCookieMask());
            return (OFStatistics) ofStat;
        }).collect(Collectors.toList());
    }

    private class InternalDeviceProvider implements PofSwitchListener {

        @Override
        public void switchAdded(Dpid dpid) {
            if (providerService == null) {
                return;
            }

            if(!statsEnabled){
                return;
            }
            executor.execute(() -> {
                PofSwitch sw = controller.getSwitch(dpid);
                statsRequest(sw);
            });

        }

        @Override
        public void switchRemoved(Dpid dpid) {

        }

        @Override
        public void handleConnectionUp(Dpid dpid){

        }

        @Override
        public void switchChanged(Dpid dpid) {
        }

        @Override
        public void portChanged(Dpid dpid, OFPortStatus status) {
        }

        @Override
        public void setTableResource(Dpid dpid, OFFlowTableResource msg){

        }

        @Override
        public void receivedRoleReply(Dpid dpid, RoleState requested, RoleState response) {
        }
    }

    private void statsRequest(PofSwitch sw) {
        //设备上线，查询flow_stats
        OFMultipartRequest flowRequest = (OFMultipartRequest) sw.factory().getOFMessage(OFType.MULTIPART_REQUEST);
        flowRequest.setType(OFType.MULTIPART_REQUEST);
        flowRequest.setFlags((byte)0);
        flowRequest.setStatisticType(OFStatisticsType.valueOf((short)1, OFType.MULTIPART_REQUEST));

        OFFlowStatisticsRequest flowStat = new OFFlowStatisticsRequest();
        flowStat.setTableId((byte)0xffff);
        flowStat.setFlag((byte)0);
        flowStat.setCookie(0xffffffffffffffffL);
        flowStat.setCookieMask(0xffffffffffffffffL);
        List<OFStatistics> flowCollect = Lists.newArrayList();
        flowCollect.add(flowStat);
        flowRequest.setStatistics(flowCollect);
        sw.sendMsg(flowRequest);

        //查询table_stats
        OFMultipartRequest tableRequest = (OFMultipartRequest) sw.factory().getOFMessage(OFType.MULTIPART_REQUEST);
        tableRequest.setType(OFType.MULTIPART_REQUEST);
        tableRequest.setFlags((byte)0);
        tableRequest.setStatisticType(OFStatisticsType.valueOf((short)3, OFType.MULTIPART_REQUEST));

        OFTableStatisticsRequest tableStat = new OFTableStatisticsRequest();
        tableStat.setTableId((byte)0xffff);
        tableStat.setFlag((byte)0);
        List<OFStatistics> tableCollect = Lists.newArrayList();
        tableCollect.add(tableStat);
        tableRequest.setStatistics(tableCollect);
        sw.sendMsg(tableRequest);

        //查询block
        OFMultipartRequest blockRequest = (OFMultipartRequest) sw.factory().getOFMessage(OFType.MULTIPART_REQUEST);
        blockRequest.setType(OFType.MULTIPART_REQUEST);
        blockRequest.setFlags((byte)0);
        blockRequest.setStatisticType(OFStatisticsType.valueOf((short)20, OFType.MULTIPART_REQUEST));

        OFBlockStatisticsRequest blockStat = new OFBlockStatisticsRequest();
        blockStat.setFlag((byte)0);
        blockStat.setCookie(0xffffffffffffffffL);
        blockStat.setCookieMask(0xffffffffffffffffL);
        List<OFStatistics> blockCollect = Lists.newArrayList();
        blockCollect.add(blockStat);
        blockRequest.setStatistics(blockCollect);
        sw.sendMsg(blockRequest);
    }
}
