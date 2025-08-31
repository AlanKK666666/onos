package nnnmc.seanet.multicast.cli;


import nnnmc.seanet.multicast.bean.MulticastSeaIdInfo;
import nnnmc.seanet.multicast.bean.SeaId;
import nnnmc.seanet.multicast.constant.MulticastState;
import nnnmc.seanet.multicast.seaep.SeaepMsgCtx;
import nnnmc.seanet.multicast.seaep.SeaepService;
import nnnmc.seanet.multicast.seaep.SeaepServiceImply;
import nnnmc.seanet.multicast.service.MulticastService;
import nnnmc.seanet.multicast.service.impl.MulticastServiceImpl;
import org.apache.commons.collections.CollectionUtils;
import org.apache.commons.collections.MapUtils;
import org.apache.commons.lang3.StringUtils;
import org.apache.karaf.shell.api.action.Command;
import org.apache.karaf.shell.api.action.Option;
import org.apache.karaf.shell.api.action.lifecycle.Service;
import org.onosproject.cli.AbstractShellCommand;
import org.onosproject.net.DeviceId;

import java.util.Collection;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

/**
 * @author heyishuai
 * @since 2024/01/12 15:30
 * QuerySeaIdInfoCommand
 */
@Service
@Command(scope = "onos", name = "multicast-seaId-query", description = "query multicast seaIdInfo")
public class QuerySeaIdInfoCommand extends AbstractShellCommand {
    @Option(name = "-a", aliases = "--all",
            description = "all deviceId to query",
            required = false, multiValued = false)
    private boolean allDevices = false;

    @Option(name = "-d", aliases = "--deviceId",
            description = "deviceId to query",
            required = false, multiValued = false)
    private String deviceIdStr = "";

    @Option(name = "-s", aliases = "--seaId",
            description = "seaId to query",
            required = false, multiValued = false)
    private String seaIdStr = "";

    @Option(name = "-c", aliases = "--count",
            description = "false if only output total num of all seaIds",
            required = false, multiValued = false)
    private boolean detail = false;

    @Option(name = "-e", aliases = "--seaepnum",
            description = "query seaepMsgCache num",
            required = false, multiValued = false)
    private boolean seaepMsgCacheNum = false;

    @Override
    protected void doExecute() {
        MulticastService multicastService = MulticastServiceImpl.getInstance();

        DeviceId deviceId = null;
        try {
            if (StringUtils.isNotBlank(deviceIdStr)) {
                deviceId = DeviceId.deviceId(deviceIdStr);
            }
        } catch (Exception e) {
            print("%s %s", "deviceId invalid:", deviceIdStr);
            return;
        }

        SeaId seaId = null;
        try {
            if (StringUtils.isNotBlank(seaIdStr)) {
                seaId = SeaId.valueOf(seaIdStr);
            }
        } catch (Exception e) {
            print("%s %s", "seaId invalid:", seaIdStr);
            return;
        }

        //查询seaepMsgCache中数量
        if(seaepMsgCacheNum){
            printSeaepMsgCacheNum(multicastService);
            return;
        }

        Collection<MulticastSeaIdInfo> seaIdInfos;
        if (Objects.nonNull(deviceId) && Objects.nonNull(seaId)) {
            MulticastSeaIdInfo seaIdInfo = multicastService.querySeaIdInfo(deviceId, seaId);
            if (Objects.isNull(seaIdInfo)) {
                print("dont exist seaIdInfo for %s %s", deviceIdStr, seaIdStr);
                return;
            }
            seaIdInfos = Collections.singletonList(seaIdInfo);
        } else {
            DeviceId finalDeviceId = deviceId;
            SeaId finalSeaId = seaId;
            seaIdInfos = multicastService.queryAllSeaIdInfo().stream()
                    .filter(seaIdInfo -> {
                        boolean result = true;
                        if (Objects.nonNull(finalDeviceId)) {
                            result = Objects.equals(finalDeviceId, seaIdInfo.getDeviceId());
                        } else if (Objects.nonNull(finalSeaId)) {
                            result = Objects.equals(finalSeaId, seaIdInfo.getSeaId());
                        }
                        //默认只显示源PE的组播组信息
                        if(!allDevices && !multicastService.isSourcePe(seaIdInfo.getDeviceId())){
                            result = false;
                        }
                        return result;
                    }).collect(Collectors.toList());
        }

        if (CollectionUtils.isEmpty(seaIdInfos)) {
            print("dont exist seaIdInfo for %s %s", deviceIdStr, seaIdStr);
            return;
        }
        Map<SeaId, List<MulticastSeaIdInfo>> seaIdInfoMap = seaIdInfos.stream()
                .collect(Collectors.groupingBy(MulticastSeaIdInfo::getSeaId));
        Map<DeviceId, Long> deviceSeaIdMap = seaIdInfos.stream().collect(Collectors.groupingBy(MulticastSeaIdInfo::getDeviceId,
                Collectors.counting()));
        Map<DeviceId, Map<MulticastState, Long>> deviceStateCount = seaIdInfos.stream().collect(Collectors.groupingBy(MulticastSeaIdInfo::getDeviceId,
                Collectors.groupingBy(MulticastSeaIdInfo::getMulticastState, Collectors.counting())));

        print("total seaId num: %s", seaIdInfoMap.size());
        if (MapUtils.isNotEmpty(deviceSeaIdMap)) {
            deviceSeaIdMap.forEach((device, seaIdNum) -> {
                boolean sourcePe = multicastService.isSourcePe(device);
                boolean littleNode = multicastService.isLittleNode(device);
                print("%s(sourcePE:%s littleNode:%s) have seaId num: %s", device.toString(), sourcePe, littleNode, seaIdNum);
                Map<MulticastState, Long> stateCount = deviceStateCount.get(device);
                if (MapUtils.isEmpty(stateCount)) {
                    return;
                }
                stateCount.forEach((state, count) -> {
                    print("    %s seaId num: %s", state, count);
                });
                });
        }

        if (!detail) {
            return;
        }

        int i = 1;
        for (Map.Entry<SeaId, List<MulticastSeaIdInfo>> entry : seaIdInfoMap.entrySet()) {
            print("%s", i++);
            entry.getValue().forEach(seaIdInfo -> print("%s", seaIdInfo.toString()));
        }
    }

    private void printSeaepMsgCacheNum(MulticastService multicastService){
        SeaepService seaepService = SeaepServiceImply.getInstance();
        Map<Integer, SeaepMsgCtx> seaepMsgCtxMap = seaepService.getSeaepMsgCache();
        if (MapUtils.isNotEmpty(seaepMsgCtxMap)) {
            print("seaepMsgCtxMap size:%d", seaepMsgCtxMap.size());
        }
        else{
            print("seaepMsgCtxMap==empty");
        }
    }
}
