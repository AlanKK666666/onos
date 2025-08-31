package nnnmc.seanet.multicast.utils;

import nnnmc.seanet.multicast.bean.MulticastDownStream;
import nnnmc.seanet.multicast.bean.MulticastNode;
import nnnmc.seanet.multicast.bean.MulticastSeaIdInfo;
import nnnmc.seanet.multicast.bean.SeaId;
import nnnmc.seanet.multicast.constant.MulticastConstant;
import nnnmc.seanet.multicast.constant.MulticastState;
import nnnmc.seanet.multicast.constant.MulticastTable;
import org.apache.commons.collections.CollectionUtils;
import org.apache.commons.collections.MapUtils;
import org.apache.commons.lang.StringUtils;
import org.bson.Document;
import org.onlab.packet.Ip6Address;
import org.onosproject.net.Device;
import org.onosproject.net.DeviceId;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

public class BeanUtil {
    private static final Logger log = LoggerFactory.getLogger(BeanUtil.class);

    private BeanUtil() {
    }

    public static Optional<MulticastSeaIdInfo> mapToSeaIdInfo(Map<String, Object> dbMap) {
        if (MapUtils.isEmpty(dbMap)) {
            return Optional.empty();
        }
        String deviceIdStr = getValue(MulticastTable.SeaIdInfoField.DEVICE_ID, dbMap, String.class);
        String seaIdStr = getValue(MulticastTable.SeaIdInfoField.SEA_ID, dbMap, String.class);
        if (Objects.isNull(deviceIdStr) || Objects.isNull(seaIdStr)) {
            log.warn("deviceId or seaId is null in this map");
            return Optional.empty();
        }
        String multicastState = getValue(MulticastTable.SeaIdInfoField.MULTICAST_STATE, dbMap, String.class);
        String sourcePeIp = getValue(MulticastTable.SeaIdInfoField.SOURCE_PE_IP, dbMap, String.class);
        String url = getValue(MulticastTable.SeaIdInfoField.URL, dbMap, String.class);
        String isp = getValue(MulticastTable.SeaIdInfoField.ISP, dbMap, String.class);
        Integer primary = getValue(MulticastTable.SeaIdInfoField.PRIMARY, dbMap, Integer.class);
        Integer treeLevel = getValue(MulticastTable.SeaIdInfoField.TREE_LEVEL, dbMap, Integer.class);
        String upStreamType = getValue(MulticastTable.SeaIdInfoField.UP_STREAM_TYPE, dbMap, String.class);
        String upStreamValue = getValue(MulticastTable.SeaIdInfoField.UP_STREAM_VALUE, dbMap, String.class);

        List downStreamList = getValue(MulticastTable.SeaIdInfoField.DOWN_STREAM_INFOS, dbMap, List.class);

        MulticastSeaIdInfo seaIdInfo = null;
        try {
            DeviceId deviceId = DeviceId.deviceId(deviceIdStr);
            SeaId seaId = SeaId.valueOf(seaIdStr);

            seaIdInfo = new MulticastSeaIdInfo(deviceId, seaId);

            if (StringUtils.isNotBlank(multicastState)) {
                seaIdInfo.setMulticastState(MulticastState.valueOf(multicastState.trim()));
            }
            if (StringUtils.isNotBlank(sourcePeIp)) {
                seaIdInfo.setSourcePeIp(Ip6Address.valueOf(sourcePeIp.trim()));
            }
            if (StringUtils.isNotBlank(url)) {
                seaIdInfo.setUrl(CommonUtil.toByteArray(url.trim()));
            }
            if (StringUtils.isNotBlank(isp)) {
                seaIdInfo.setIsp(Device.ISPType.valueOf(isp.trim()));
            }
            if (Objects.nonNull(primary)) {
                MulticastConstant.StreamType streamType = MulticastConstant.StreamType.valueOf(primary)
                        .orElseGet(() -> {
                            log.error("error StreamType:{}", primary);
                            return MulticastConstant.StreamType.PRIMARY;
                });
                seaIdInfo.setPrimary(streamType);
            }
            if (Objects.nonNull(treeLevel)) {
                seaIdInfo.setTreeLevel(treeLevel);
            }
            if (Objects.nonNull(upStreamType) && Objects.nonNull(upStreamValue)) {
                Optional<MulticastNode> upNode = MulticastNode.valueOf(upStreamType, upStreamValue);
                if (upNode.isEmpty()) {
                    log.error("cannot convert to upStreamNode:{} {}", upStreamType, upStreamValue);
                } else {
                    seaIdInfo.setUpStreamNode(upNode.get());
                }
            }

        } catch (Exception e) {
            log.error("convert seaIdInfo error:{}", e.getMessage());
        }

        Set<MulticastDownStream> downStreams = getDownStreams(downStreamList);
        if (Objects.nonNull(seaIdInfo)) {
            seaIdInfo.addDownStream(downStreams);
        }
        return Optional.ofNullable(seaIdInfo);
    }

    public static List<Map<String, Object>> downStreamToMap(Collection<MulticastDownStream> downStreams) {
        List<Map<String, Object>> result = new ArrayList<>();
        if (CollectionUtils.isEmpty(downStreams)) {
            return result;
        }
        for (MulticastDownStream downStream : downStreams) {
            result.add(BeanUtil.downStreamToMap(downStream));
        }
        return result;
    }

    public static Map<String, Object> downStreamToMap(MulticastDownStream downStream) {
        HashMap<String, Object> result = new HashMap<>();
        if (Objects.isNull(downStream) || Objects.isNull(downStream.getDownStreamNode())) {
            log.warn("downStream invalid");
            return result;
        }
        MulticastNode downStreamNode = downStream.getDownStreamNode();
        result.put(MulticastTable.SeaIdInfoField.LOCAL_IP,
                Objects.isNull(downStream.getLocalIp()) ? "" : downStream.getLocalIp().toString());
        result.put(MulticastTable.SeaIdInfoField.DOWN_STREAM_TYPE,
                Objects.isNull(downStreamNode) ? "" : downStreamNode.getTargetType().toString());
        result.put(MulticastTable.SeaIdInfoField.DOWN_STREAM_VALUE,
                Objects.isNull(downStreamNode) ? "" : downStreamNode.getValue());
        result.put(MulticastTable.SeaIdInfoField.DOWN_STREAM_STATE, Objects.isNull(downStream.getDownStreamState())
                ? MulticastState.DownStreamState.IDLE.toString() : downStream.getDownStreamState().toString());
        result.put(MulticastTable.SeaIdInfoField.DOWN_STREAM_DIRECT_TYPE, Objects.isNull(downStream.getType())
                ? MulticastDownStream.Type.DIRECT.toString() : downStream.getType().toString());
        return result;
    }

    public static Map<String, Object> downStreamToMap(MulticastNode downStreamNode) {
        HashMap<String, Object> result = new HashMap<>();
        if (Objects.isNull(downStreamNode)) {
            log.warn("downStream invalid");
            return result;
        }
        result.put(MulticastTable.SeaIdInfoField.DOWN_STREAM_TYPE, downStreamNode.getTargetType().toString());
        result.put(MulticastTable.SeaIdInfoField.DOWN_STREAM_VALUE, downStreamNode.getValue());

        return result;
    }

    public static Map<String, Object> downStreamValueToMap(MulticastNode downStreamNode) {
        HashMap<String, Object> result = new HashMap<>();
        if (Objects.isNull(downStreamNode)) {
            log.warn("downStream invalid");
            return result;
        }
        result.put(MulticastTable.SeaIdInfoField.DOWN_STREAM_VALUE, downStreamNode.getValue());

        return result;
    }

    public static Map<String, Object> upStreamToMap(MulticastNode upStream) {
        HashMap<String, Object> result = new HashMap<>();
        if (Objects.isNull(upStream)) {
            log.warn("downStream invalid");
            return result;
        }
        result.put(MulticastTable.SeaIdInfoField.UP_STREAM_TYPE, upStream.getTargetType().toString());
        result.put(MulticastTable.SeaIdInfoField.UP_STREAM_VALUE, upStream.getValue());

        return result;
    }

    private static Set<MulticastDownStream> getDownStreams(List downStreamList) {
        HashSet<MulticastDownStream> result = new HashSet<>();
        if (CollectionUtils.isEmpty(downStreamList)) {
            return result;
        }
        for (Object downStreamMap : downStreamList) {
            Document document = convertObject(downStreamMap, Document.class);
            if (MapUtils.isEmpty(document)) {
                continue;
            }
            Optional<MulticastDownStream> downStreamOpt = getDownStream(document);
            downStreamOpt.ifPresent(result::add);
        }
        return result;
    }

    private static Optional<MulticastDownStream> getDownStream(Map<String, Object> document) {
        String localIpStr = getValue(MulticastTable.SeaIdInfoField.LOCAL_IP, document, String.class);
        String downStreamTypeStr = getValue(MulticastTable.SeaIdInfoField.DOWN_STREAM_TYPE, document, String.class);
        String downStreamValueStr = getValue(MulticastTable.SeaIdInfoField.DOWN_STREAM_VALUE, document, String.class);
        String downStreamStateStr = getValue(MulticastTable.SeaIdInfoField.DOWN_STREAM_STATE, document, String.class);
        String downStreamDirectTypeStr = getValue(MulticastTable.SeaIdInfoField.DOWN_STREAM_DIRECT_TYPE, document, String.class);

        if (StringUtils.isBlank(downStreamTypeStr) || StringUtils.isBlank(downStreamValueStr)
                || StringUtils.isBlank(downStreamStateStr)) {
            log.error("downStreamType or downStreamValue empty");
            return Optional.empty();
        }
        try {
            MulticastState.DownStreamState downStreamState = MulticastState.DownStreamState.valueOf(downStreamStateStr.trim());
            MulticastDownStream.Type type = MulticastDownStream.Type.DIRECT;
            if (StringUtils.isNotBlank(downStreamDirectTypeStr)) {
                type = MulticastDownStream.Type.valueOf(downStreamDirectTypeStr.trim());
            }

            Ip6Address localIp = Ip6Address.ZERO;

            if (StringUtils.isNotBlank(localIpStr)) {
                localIp = Ip6Address.valueOf(localIpStr);
            }
            Optional<MulticastNode> downStreamNode = MulticastNode.valueOf(downStreamTypeStr, downStreamValueStr);
            Ip6Address finalLocalIp = localIp;
            MulticastDownStream.Type finalType = type;
            return downStreamNode.map(node -> {
                MulticastDownStream downStream = MulticastDownStream.valueOf(node, downStreamState);
                downStream.setLocalIp(finalLocalIp);
                downStream.setType(finalType);
                return downStream;
            });
        } catch (Exception e) {
            log.error("convert downStream error:{}", e.getMessage());
            return Optional.empty();
        }
    }

    public static <T>  T getValue(String key, Map<String, Object> map, Class<T> targetType) {
        if (MapUtils.isEmpty(map) || Objects.isNull(key)) {
            log.warn("map empty");
            return null;
        }
        Object value = map.get(key);
        if (Objects.isNull(value)) {
            log.info("map dont have this key:{}", key);
            return null;
        }
        return convertObject(value, targetType);
    }

    public static <T> T convertObject(Object obj, Class<T> targetType) {
        if (targetType.isInstance(obj)) {
            return targetType.cast(obj);
        }
        log.info("type not match from {} to {}", obj.getClass().getSimpleName(), targetType.getSimpleName());
        return null;
    }
}
