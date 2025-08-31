package nnnmc.seanet.controller.iproute.service.impl;

import com.googlecode.concurrenttrees.radix.node.concrete.DefaultByteArrayNodeFactory;
import com.googlecode.concurrenttrees.radixinverted.ConcurrentInvertedRadixTree;
import com.googlecode.concurrenttrees.radixinverted.InvertedRadixTree;
import nnnmc.seanet.common.util.CommonUtil;
import nnnmc.seanet.common.util.IpNetUtil;
import nnnmc.seanet.controller.iproute.bean.RibEntry;
import nnnmc.seanet.controller.iproute.dao.DeviceRibDao;
import nnnmc.seanet.controller.iproute.service.RibService;
import nnnmc.seanet.controller.iproute.service.RouteService;
import org.apache.karaf.shell.api.action.lifecycle.Service;
import org.onlab.packet.IpAddress;
import org.onlab.packet.IpPrefix;
import org.onlab.util.Tools;
import org.onosproject.mastership.MastershipService;
import org.onosproject.net.DeviceId;
import org.onosproject.net.host.InterfaceIpAddress;
import org.onosproject.net.intf.Interface;
import org.onosproject.net.intf.InterfaceService;
import org.onosproject.store.service.mongo.DocumentEvent;
import org.onosproject.store.service.mongo.DocumentEventListener;
import org.osgi.service.component.annotations.Activate;
import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.annotations.Deactivate;
import org.osgi.service.component.annotations.Reference;
import org.osgi.service.component.annotations.ReferenceCardinality;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

/**
 * @author puhaiyang
 * @since 2023/11/9 17:13
 * DefaultRibService
 */
@Service
@Component(immediate = true, service = RibService.class)
public class RibServiceImpl implements RibService {
    private static final Logger log = LoggerFactory.getLogger(RibServiceImpl.class);

    @Reference(cardinality = ReferenceCardinality.MANDATORY)
    protected RouteService routeService;
    @Reference(cardinality = ReferenceCardinality.MANDATORY)
    protected DeviceRibDao deviceRibDAO;
    @Reference(cardinality = ReferenceCardinality.MANDATORY)
    protected InterfaceService interfaceService;
    @Reference(cardinality = ReferenceCardinality.MANDATORY)
    protected MastershipService mastershipService;

    protected DocumentEventListener documentEventListener;

    private static class RibRecordEventListener implements DocumentEventListener {
        private final MastershipService mastershipService;
        private final RouteService routeService;

        public RibRecordEventListener(MastershipService mastershipService, RouteService routeService) {
            this.mastershipService = mastershipService;
            this.routeService = routeService;
        }

        @Override
        public void event(DocumentEvent event) {
            log.debug("ribRecord event={}", event);
            switch (event.type()) {
                case INSERT:
                    RibEntry addedRibEntry = RibEntry.valueOf(event.newValue());
                    if (addedRibEntry == null) {
                        log.error("addedRibEntry convert failed,value={}", event);
                        return;
                    }
                    DeviceId addedDeviceId = addedRibEntry.deviceId();
                    if (mastershipService.isLocalMaster(addedDeviceId)) {
                        log.info("rib added,rib={}", addedRibEntry);
                        //rib记录新增,下发表项
                        routeService.installRouteTable(addedRibEntry);
                    }
                    break;
                case UPDATE:
                    RibEntry updatedRibEntry = RibEntry.valueOf(event.newValue());
                    if (updatedRibEntry == null) {
                        log.error("updatedRibEntry convert failed,value={}", event);
                        return;
                    }
                    DeviceId updatedDeviceId = updatedRibEntry.deviceId();
                    if (mastershipService.isLocalMaster(updatedDeviceId)) {
                        log.info("rib updated,rib={}", updatedRibEntry);
                        //rib记录更新;删除后再更新
                        routeService.uninstallRouteTable(updatedRibEntry);
                        routeService.installRouteTable(updatedRibEntry);
                    }
                    break;
                case REMOVE:
                    RibEntry removedRibEntry = RibEntry.valueOf(event.oldValue());
                    if (removedRibEntry == null) {
                        log.error("removedRibEntry convert failed,value={}", event);
                        return;
                    }
                    DeviceId removedDeviceId = removedRibEntry.deviceId();
                    if (mastershipService.isLocalMaster(removedDeviceId)) {
                        log.info("rib removed,rib={}", removedRibEntry);
                        //uninstall route table
                        routeService.uninstallRouteTable(removedRibEntry);
                    }
                    break;
                default:
                    log.info("unknown event={}", event);
                    break;
            }
        }
    }

    @Activate
    public void activate() {
        log.info("ribService activate start");
        initListener();
        log.info("ribService activate end");
    }

    @Override
    public void initListener() {
        log.info("initListener post");
        if (documentEventListener == null) {
            documentEventListener = new RibRecordEventListener(mastershipService, routeService);
        }
        deviceRibDAO.addListener(documentEventListener);
        log.info("initListener success");
    }

    @Deactivate
    public void deactivate() {
        log.info("ribService deactivate start");
        deviceRibDAO.removeListener(documentEventListener);
        log.info("ribService deactivate start");
    }


    @Override
    public Set<RibEntry> list(DeviceId deviceId) {
        return new HashSet<>(deviceRibDAO.getRibList(deviceId));
    }

    @Override
    public void add(RibEntry entry) {
        deviceRibDAO.add(entry);
    }

    @Override
    public boolean addWithCheck(String uri, String prefixString, String nextHopString) throws IllegalArgumentException {
        DeviceId deviceId = DeviceId.deviceId(uri);
        IpPrefix prefix = IpPrefix.valueOf(prefixString);
        IpAddress nextHop = IpAddress.valueOf(nextHopString);

        //判断某个IP在接口的同一子网中
        if (!IpNetUtil.subnetContains(interfaceService.getInterfacesByDeviceId(deviceId), nextHop)) {
            throw new IllegalArgumentException("nextHop subnet matching failed,ip=" + nextHop);
        }
        //进行添加
        add(new RibEntry(deviceId, RibEntry.Source.STATIC, prefix, nextHop));
        return true;
    }


    @Override
    public void del(RibEntry entry) {
        log.info("del rib.entry={}", entry);
        deviceRibDAO.delete(entry);
    }

    @Override
    public Optional<RibEntry> longestPrefixMatch(DeviceId deviceId, IpAddress hostIpAddress) {
        //call dao,get longestPrefix
        InvertedRadixTree<RibEntry> routeTable = new ConcurrentInvertedRadixTree<>(new DefaultByteArrayNodeFactory());
        //put to routeTable
        deviceRibDAO.getRibList(deviceId)
                .forEach(ribEntry -> routeTable.put(CommonUtil.createBinaryString(ribEntry.prefix()), ribEntry));
        // reduces to the last element in the stream
        return Tools.stream(routeTable.getValuesForKeysPrefixing(CommonUtil.createBinaryString(hostIpAddress.toIpPrefix())))
                .reduce((a, b) -> b);
    }

    @Override
    public void addDelDirectRoute(DeviceId deviceId, Interface intf, boolean install) {
        log.info("addDelDirectRoute,did={},intf={},install={}", deviceId, intf, install);
        List<InterfaceIpAddress> interfaceIpAddresses = intf.ipAddressesList();
        for (InterfaceIpAddress intfIp : interfaceIpAddresses) {
            RibEntry ribEntry = new RibEntry(deviceId, RibEntry.Source.DIRECT, intfIp.subnetAddress(), null);
            if (install) {
                add(ribEntry);
            } else {
                del(ribEntry);
            }
        }
    }

    @Override
    public Optional<RibEntry> find(RibEntry ribEntry) {
        return Optional.ofNullable(deviceRibDAO.find(ribEntry));
    }

    @Override
    public void clear() {
        Set<RibEntry> list = list(null);
        log.info("prepare clear ribEntry,total={}", list.size());
        for (RibEntry ribEntry : list) {
            log.info("del ribEntry={}", ribEntry);
            // delete from database and flowTable
            del(ribEntry);
        }
    }
}
