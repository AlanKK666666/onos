package nnnmc.seanet.multicast.packet;

import nnnmc.seanet.multicast.constant.CustomInfoType;
import nnnmc.seanet.multicast.constant.MulticastCtlMsgType;
import org.apache.commons.collections.CollectionUtils;
import org.apache.commons.collections.MapUtils;
import org.onlab.packet.BasePacket;
import org.onlab.packet.Deserializer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.nio.ByteBuffer;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;

import static org.onlab.packet.PacketUtils.checkInput;

public class ScmpIdHeader extends BasePacket implements Cloneable {
    private static final Logger log = LoggerFactory.getLogger(ScmpIdHeader.class);

    private ScmpHeader scmpHeader;
    private MulticastCtlMsgType mucmpType;
    private Map<CustomInfoType, Set<CustomInfo>> customInfos = new ConcurrentHashMap<>();

    private ScmpIdHeader(MulticastCtlMsgType msgType) {
        if (Objects.isNull(msgType)) {
            msgType = MulticastCtlMsgType.UNDEFINED;
        }
        this.scmpHeader = new ScmpHeader(ScmpHeader.SCMP_TYPE, msgType.getMsgFlag());
        this.mucmpType = msgType;
    }

    private ScmpIdHeader() {
        this.scmpHeader = new ScmpHeader(ScmpHeader.SCMP_TYPE);
    }

    public static ScmpIdHeader buildScmpHeader(MulticastCtlMsgType msgType) {
        return new ScmpIdHeader(msgType);
    }

    public ScmpHeader getScmpHeader() {
        return scmpHeader;
    }

    public MulticastCtlMsgType getMucmpType() {
        return mucmpType;
    }

    public ScmpIdHeader setMucmpType(MulticastCtlMsgType mucmpType) {
        this.mucmpType = Objects.isNull(mucmpType) ? MulticastCtlMsgType.UNDEFINED : mucmpType;
        this.scmpHeader.setCode(this.mucmpType.getMsgFlag());
        return this;
    }

    public Collection<CustomInfo> getCustomInfos() {
        if (MapUtils.isEmpty(customInfos)) {
            return Collections.emptyList();
        }
        List<CustomInfo> result = new ArrayList<>();
        for (Set<CustomInfo> infoSet : this.customInfos.values()) {
            if (CollectionUtils.isEmpty(infoSet)) {
                continue;
            }
            result.addAll(infoSet);
        }
        return result;
    }

    public Collection<CustomInfo> getCustomInfos(CustomInfoType customInfoType) {
        return Objects.isNull(customInfos) ? Collections.emptySet() : this.customInfos.getOrDefault(customInfoType, Collections.emptySet());
    }

    private Set<CustomInfo> getCustomInfosOrInit(CustomInfoType customInfoType) {
        return this.customInfos.computeIfAbsent(customInfoType, key -> ConcurrentHashMap.newKeySet());
    }

    public boolean checkCustomInfo(CustomInfoType customInfoType) {
        Set<CustomInfo> infos = customInfos.get(customInfoType);
        if (CollectionUtils.isEmpty(infos)) {
            return false;
        }
        return isCustomInfosValid(infos);
    }

    public boolean checkCustomInfo(CustomInfoType... customInfoType) {
        boolean checkEmpty = Objects.isNull(customInfoType) || customInfoType.length == 0;
        if (MapUtils.isEmpty(customInfos) && !checkEmpty) {
            return false;
        }

        // 判断是否包含要检查的类型
        boolean containsType = true;
        List<CustomInfo> checkInfos = new ArrayList<>();
        if (checkEmpty) {
            checkInfos = customInfos.values().stream()
                    .flatMap(Collection::stream)
                    .collect(Collectors.toList());
        } else {
            for (CustomInfoType type : customInfoType) {
                Set<CustomInfo> infos = customInfos.get(type);
                if (CollectionUtils.isEmpty(infos)) {
                    containsType = false;
                    break;
                }
                checkInfos.addAll(infos);
            }
        }
        if (!containsType) {
            return false;
        }

        return isCustomInfosValid(checkInfos);
    }

    private static boolean isCustomInfosValid(Collection<CustomInfo> checkInfos) {
        if (checkInfos.size() == 1) {
            return getOne(checkInfos).map(info -> info.getType().valueValid(info.getValue()))
                    .orElse(false);
        }

        return checkInfos.stream()
                .allMatch(customInfo -> Objects.nonNull(customInfo)
                        && customInfo.getType().valueValid(customInfo.getValue()));
    }

    private boolean containsCustomInfo(Set<CustomInfoType> customInfoTypes, CustomInfoType customInfoType) {
        if (CollectionUtils.isEmpty(customInfoTypes)) {
            return false;
        }
        return customInfoTypes.contains(customInfoType);
    }

    public Optional<CustomInfo> getCustomInfo(CustomInfoType customInfoType) {
        if (Objects.isNull(customInfoType)) {
            return Optional.empty();
        }
        Collection<CustomInfo> infos = getCustomInfos(customInfoType);
        return getOne(infos);
    }

    private static Optional<CustomInfo> getOne(Collection<CustomInfo> infos) {
        if (CollectionUtils.isEmpty(infos)) {
            return Optional.empty();
        }
        return Optional.ofNullable(infos.iterator().next());
    }

    public ScmpIdHeader setCustomInfos(Set<CustomInfo> customInfos) {
        if (Objects.nonNull(customInfos)) {
            this.customInfos.clear();
            for (CustomInfo customInfo : customInfos) {
                getCustomInfosOrInit(customInfo.getType())
                        .add(customInfo);
            }
        }
        return this;
    }

    public ScmpIdHeader addCustomInfo(CustomInfo customInfo) {
        if (Objects.isNull(customInfo)) {
            return this;
        }
        getCustomInfosOrInit(customInfo.getType())
                .add(customInfo);
        return this;
    }

    public ScmpIdHeader removeCustomInfo(CustomInfo customInfo) {
        if (Objects.isNull(customInfo) || MapUtils.isEmpty(this.customInfos)) {
            return this;
        }
        Set<CustomInfo> infos = this.customInfos.get(customInfo.getType());
        if (Objects.nonNull(infos)) {
            infos.remove(customInfo);
        }
        return this;
    }

    public ScmpIdHeader removeCustomInfo(CustomInfoType customInfoType) {
        if (Objects.isNull(customInfoType) || MapUtils.isEmpty(this.customInfos)) {
            return this;
        }
        this.customInfos.remove(customInfoType);
        return this;
    }

    public ScmpIdHeader clearCustomInfo(CustomInfoType... excludeType) {
        if (MapUtils.isEmpty(this.customInfos)) {
            return this;
        }
        if (Objects.isNull(excludeType) || excludeType.length == 0) {
            this.customInfos.clear();
        } else {
            List<CustomInfo> remains = new ArrayList<>();
            for (CustomInfoType type : excludeType) {
                Collection<CustomInfo> excludes = getCustomInfos(type);
                remains.addAll(excludes);
            }
            this.customInfos.clear();
            for (CustomInfo info : remains) {
                addCustomInfo(info);
            }
        }
        return this;
    }

    /**
     * 深拷贝
     *
     * @return 拷贝的对象
     */
    @Override
    public ScmpIdHeader clone() {
        ScmpIdHeader scmp = buildScmpHeader(this.mucmpType);
        scmp.customInfos = CustomInfo.clone(this.customInfos);
        return scmp;
    }

    @Override
    public byte[] serialize() {
        if (Objects.isNull(this.scmpHeader)) {
            this.scmpHeader = new ScmpHeader(ScmpHeader.SCMP_TYPE, MulticastCtlMsgType.UNDEFINED.getMsgFlag());
        }
        this.scmpHeader.setType(ScmpHeader.SCMP_TYPE);
        // TODO 填充checksum
        byte[] scmpHeader = this.scmpHeader.serialize();
        byte[] customInfo = CustomInfo.serializeCustomInfos(getCustomInfos());

        final byte[] data = new byte[ScmpHeader.SCMP_HEADER_LEN + customInfo.length];

        System.arraycopy(scmpHeader, 0, data, 0, ScmpHeader.SCMP_HEADER_LEN);
        if (customInfo.length > 0) {
            System.arraycopy(customInfo, 0, data, ScmpHeader.SCMP_HEADER_LEN, customInfo.length);
        }
        return data;
    }

    public static Deserializer<ScmpIdHeader> deserializer() {
        return (data, offset, length) -> {
            checkInput(data, offset, length, ScmpHeader.SCMP_HEADER_LEN);

            ScmpIdHeader scmpId = new ScmpIdHeader();
            ByteBuffer bb = ByteBuffer.wrap(data, offset, length);

            scmpId.scmpHeader.deserialize(bb);

            int remainingLength = bb.limit() - bb.position();

            if (remainingLength <= 0) {
                scmpId.customInfos = new ConcurrentHashMap<>();
            } else {
                if (scmpId.scmpHeader.getType() != ScmpHeader.SCMP_TYPE) {
                    log.warn("scmp Header param invalid, scmpType:{}", scmpId.scmpHeader.getType());
                }
                scmpId.customInfos = CustomInfo.deserializeBatch(data, bb.position(), remainingLength);
            }
            scmpId.mucmpType = parseMulticastMsgType(scmpId.scmpHeader.getCode(), scmpId.customInfos);
            return scmpId;
        };
    }

    public static MulticastCtlMsgType parseMulticastMsgType(byte mucmpType, Map<CustomInfoType, Set<CustomInfo>> customInfos) {
        List<MulticastCtlMsgType> msgTypes = MulticastCtlMsgType.getMsgType(mucmpType);
        if (CollectionUtils.isEmpty(msgTypes)) {
            return MulticastCtlMsgType.UNDEFINED;
        }
        if (msgTypes.size() == 1) {
            return msgTypes.get(0);
        }

        if (MapUtils.isEmpty(customInfos)) {
            return MulticastCtlMsgType.getMsgType(mucmpType, null, null);
        }
        MulticastCtlMsgType result = null;
        Set<CustomInfoType> customInfoTypes = MulticastCtlMsgType.getCustomInfoTypes(mucmpType);
        for (CustomInfoType customInfoType : customInfoTypes) {
            byte[] value = getOne(customInfos.get(customInfoType))
                    .map(CustomInfo::getValue)
                    .orElse(null);
            Short flagValue = (Objects.isNull(value) || value.length == 0) ? null : (short) value[0];

            result = MulticastCtlMsgType.getMsgType(mucmpType, customInfoType, flagValue);
            if (Objects.nonNull(result) && !Objects.equals(result, MulticastCtlMsgType.UNDEFINED)) {
                break;
            }
        }

        if (result == null || result.equals(MulticastCtlMsgType.UNDEFINED)) {
            result = MulticastCtlMsgType.getMsgType(mucmpType, null, null);
        }
        return result;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (o == null || getClass() != o.getClass()) {
            return false;
        }
        if (!super.equals(o)) {
            return false;
        }
        ScmpIdHeader that = (ScmpIdHeader) o;
        return Objects.equals(scmpHeader, that.scmpHeader)
                && mucmpType == that.mucmpType
                && Objects.equals(customInfos, that.customInfos);
    }

    @Override
    public int hashCode() {
        return Objects.hash(scmpHeader, mucmpType, customInfos);
    }
}
