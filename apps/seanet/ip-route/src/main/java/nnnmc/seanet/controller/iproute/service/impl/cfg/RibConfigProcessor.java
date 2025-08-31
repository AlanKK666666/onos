package nnnmc.seanet.controller.iproute.service.impl.cfg;

import com.fasterxml.jackson.core.type.TypeReference;
import nnnmc.seanet.controller.iproute.bean.RibEntry;
import nnnmc.seanet.controller.iproute.bean.cfg.CfgUptResult;
import nnnmc.seanet.controller.iproute.bean.cfg.RibCfg;
import nnnmc.seanet.controller.iproute.service.RibService;
import org.apache.commons.collections.CollectionUtils;
import org.onlab.packet.IpAddress;
import org.onlab.packet.IpPrefix;
import org.onosproject.net.DeviceId;

import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * @author puhaiyang
 * @since 2024/2/4 13:45
 * RibConfigProcessor
 */
@Deprecated
public class RibConfigProcessor extends BaseConfigProcessor<RibCfg, RibEntry> {
    private final RibService ribService;

    public RibConfigProcessor(RibService ribService) {
        this.ribService = ribService;
    }

    @Override
    protected TypeReference<List<RibCfg>> getTypeReference() {
        return new TypeReference<>() {
        };
    }

    @Override
    protected void clearConfig() {
        ribService.clear();
    }

    @Override
    protected void processAddList(List<RibCfg> addList) {
        addOrUpdate(addList, "add");
    }

    private void addOrUpdate(List<RibCfg> addList, String cmd) {
        addList.forEach(ribCfg -> {
            try {
                DeviceId deviceId = DeviceId.deviceId(ribCfg.getDeviceId());
                IpPrefix prefix = IpPrefix.valueOf(ribCfg.getPrefix());
                IpAddress nextHop = IpAddress.valueOf(ribCfg.getNextHop());
                // find
                RibEntry ribEntry = new RibEntry(deviceId, RibEntry.Source.STATIC, prefix, nextHop);
                Optional<RibEntry> dbRibEntry = ribService.find(ribEntry);
                if (dbRibEntry.isPresent()) {
                    // exist,do nothing
                    log.debug(cmd + " already exist,doNothing,rib={}", ribEntry);
                } else {
                    log.debug(cmd + " add rib={}", ribEntry);
                    // add
                    ribService.addWithCheck(ribCfg.getDeviceId(), ribCfg.getPrefix(), ribCfg.getNextHop());
                }
            } catch (Exception e) {
                log.error(cmd + " rib fail,ribCfg={},err={}", ribCfg.toString(), e.getMessage());
            }
        });
    }

    @Override
    protected void processUpdateList(List<RibCfg> updateList) {
        addOrUpdate(updateList, "update");
    }

    @Override
    protected void processDeleteList(List<RibEntry> deleteList) {
        deleteList.forEach(ribEntry -> {
            log.info("del rib={}", ribEntry);
            ribService.del(ribEntry);
        });
    }

    @Override
    protected CfgUptResult<RibCfg, RibEntry> getCfgUptResult(List<RibCfg> cfgList) {
        CfgUptResult<RibCfg, RibEntry> cfgUptResult = new CfgUptResult<>();
        Set<RibEntry> existRibList = ribService.list(null);
        if (CollectionUtils.isEmpty(existRibList)) {
            // 原配置文件为空，则本次全是新增的
            cfgUptResult.setAddList(cfgList);
            return cfgUptResult;
        }
        // 全放到add中，是否为update由add处理方法自行处理
        cfgUptResult.getUpdateList().addAll(cfgList);

        Set<RibEntry> cfgRibEntrySet = toRibEntrySet(cfgList);
        // 由于数据变更引起的不进行删除，由update自行删除
        existRibList.removeIf(existRib -> cfgRibEntrySet.stream()
                .anyMatch(cfgRIb -> Objects.equals(cfgRIb.toRibIdentitiyMap(), existRib.toRibIdentitiyMap()))
        );
        // 过滤出直连路由，不删除直连路由
        Set<RibEntry> delRibList = existRibList.stream().filter(ribEntry -> ribEntry.nextHop() != null).collect(Collectors.toSet());
        // 原配置列表与当前配置列表key作差集，结果为应删除的数据
        cfgUptResult.getDeleteList().addAll(delRibList);

        return cfgUptResult;
    }

    private Set<RibEntry> toRibEntrySet(List<RibCfg> cfgList) {
        Set<RibEntry> ribEntries = new HashSet<>();
        for (RibCfg ribCfg : cfgList) {
            DeviceId deviceId = DeviceId.deviceId(ribCfg.getDeviceId());
            IpPrefix prefix = IpPrefix.valueOf(ribCfg.getPrefix());
            IpAddress nextHop = IpAddress.valueOf(ribCfg.getNextHop());
            // add
            ribEntries.add(new RibEntry(deviceId, RibEntry.Source.STATIC, prefix, nextHop));
        }
        return ribEntries;
    }
}
