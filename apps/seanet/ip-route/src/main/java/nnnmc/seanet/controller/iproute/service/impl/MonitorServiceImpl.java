package nnnmc.seanet.controller.iproute.service.impl;

import com.google.common.collect.Maps;
import nnnmc.seanet.controller.iproute.bean.GatewayProbe;
import nnnmc.seanet.controller.iproute.bean.SystemEnv;
import nnnmc.seanet.controller.iproute.dao.GatewayProbeDao;
import nnnmc.seanet.controller.iproute.dao.SystemEnvDao;
import nnnmc.seanet.controller.iproute.service.MonitorService;
import nnnmc.seanet.controller.iproute.service.PacketSendService;
import nnnmc.seanet.controller.iproute.service.PingService;
import nnnmc.seanet.controller.iproute.service.RouteService;
import nnnmc.seanet.controller.iproute.service.SystemService;
import nnnmc.seanet.controller.iproute.service.impl.probe.GatewayProbeProcessor;
import nnnmc.seanet.controller.iproute.service.impl.probe.HostProbeProcessor;
import nnnmc.seanet.controller.iproute.service.impl.probe.ProbeProcessor;
import nnnmc.seanet.controller.iproute.util.ConfigUtil;
import org.apache.commons.collections.CollectionUtils;
import org.apache.karaf.shell.api.action.lifecycle.Service;
import org.onlab.packet.IpAddress;
import org.onosproject.net.DeviceId;
import org.onosproject.net.host.HostAdminService;
import org.osgi.service.component.ComponentContext;
import org.osgi.service.component.annotations.Activate;
import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.annotations.Deactivate;
import org.osgi.service.component.annotations.Reference;
import org.osgi.service.component.annotations.ReferenceCardinality;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Date;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/**
 * @author puhaiyang
 * @since 2023/12/01 11:54
 * MonitorServiceImpl
 */
@Service
@Component(service = MonitorService.class)
public class MonitorServiceImpl implements MonitorService {
    private final Logger log = LoggerFactory.getLogger(MonitorServiceImpl.class);
    @Reference(cardinality = ReferenceCardinality.MANDATORY)
    protected PacketSendService packetSendService;
    @Reference(cardinality = ReferenceCardinality.MANDATORY)
    protected PingService pingService;
    @Reference(cardinality = ReferenceCardinality.MANDATORY)
    protected SystemService systemService;
    @Reference(cardinality = ReferenceCardinality.MANDATORY)
    protected GatewayProbeDao gatewayProbeDao;
    @Reference(cardinality = ReferenceCardinality.MANDATORY)
    protected SystemEnvDao systemEnvDao;
    @Reference(cardinality = ReferenceCardinality.MANDATORY)
    protected RouteService routeService;
    @Reference(cardinality = ReferenceCardinality.MANDATORY)
    protected HostAdminService hostAdminService;

    /**
     * 探测处理器，true为host;false为gateway
     */
    private final Map<Boolean, ProbeProcessor> probeProcessorMap = Maps.newConcurrentMap();

    @Activate
    public void activate(ComponentContext context) {
        // init processor
        probeProcessorMap.put(true, new GatewayProbeProcessor(hostAdminService, systemService.getHostProviderService(), systemService, routeService));
        probeProcessorMap.put(false, new HostProbeProcessor(hostAdminService, systemService.getHostProviderService(), systemService, routeService));
    }

    @Deactivate
    public void deactivate(ComponentContext context) {
        probeProcessorMap.clear();
    }

    @Override
    public void gatewayReachableProbe(DeviceId deviceId, Set<IpAddress> gatewayIps, Set<IpAddress> hostIps) {
        log.debug("gatewayReachableProbe start deviceId={}", deviceId);
        Set<IpAddress> probeIps = new HashSet<>(gatewayIps);
        probeIps.addAll(hostIps);
        if (CollectionUtils.isEmpty(probeIps)) {
            return;
        }
        probeIps.forEach(ipAddress -> {
            GatewayProbe gatewayProbe = gatewayProbeDao.get(deviceId, ipAddress);
            if (gatewayProbe != null) {
                //gateway也可能是host，须使用gatewayIps进行判断
                boolean isGatewayProbe = gatewayIps.contains(ipAddress);
                ProbeProcessor probeProcessor = probeProcessorMap.get(isGatewayProbe);
                if (gatewayProbe.getState() >= ConfigUtil.gatewayAlarmThreshold) {
                    //unReachable
                    probeProcessor.processUnReachable(deviceId, ipAddress);
                    //一轮不可达后，删除对应的探测数据避免数据残留
                    gatewayProbeDao.del(gatewayProbe);
                } else {
                    //reachable
                    probeProcessor.processReachable(deviceId, ipAddress);
                    updateCurrentState(gatewayProbe);
                    //update
                    gatewayProbeDao.update(gatewayProbe);
                }
            } else {
                gatewayProbe = new GatewayProbe(deviceId, ipAddress);
                updateCurrentState(gatewayProbe);
                //update
                gatewayProbeDao.add(gatewayProbe);
            }
        });
        log.debug("gatewayReachableProbe prepare sendArp deviceId={}", deviceId);
        //send arpNdp
        packetSendService.sendArpNdp(deviceId, probeIps);
        log.debug("gatewayReachableProbe end deviceId={}", deviceId);
    }

    @Override
    public void systemEnvReachableProbe(DeviceId deviceId, IpAddress ipAddress) {
        boolean reachable = pingService.pingWithReachableProbe(deviceId, ipAddress);
        if (!reachable) {
            log.error("deviceId={} to dstAddr={} unReachable", deviceId, ipAddress);
        }
    }

    @Override
    public void addSystemEnv(DeviceId deviceId, IpAddress ipAddress) {
        systemEnvDao.add(new SystemEnv(deviceId, 0, ipAddress));
    }

    @Override
    public void delSystemEnv(DeviceId deviceId, IpAddress hostIp) {
        systemEnvDao.del(new SystemEnv(deviceId, 0, hostIp));
    }

    @Override
    public List<SystemEnv> listSystemEnv(DeviceId deviceId) {
        return systemEnvDao.list(new SystemEnv(deviceId, 0, null));
    }

    private static void updateCurrentState(GatewayProbe gatewayProbe) {
        Integer state = Optional.ofNullable(gatewayProbe.getState()).orElse(0);
        gatewayProbe.setState(state + 1);
        gatewayProbe.setProbeTime(new Date());
    }
}
