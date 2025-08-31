package nnnmc.seanet.multicast.bean;

import nnnmc.seanet.multicast.constant.CustomInfoType;
import nnnmc.seanet.multicast.constant.MulticastConstant;
import nnnmc.seanet.multicast.constant.MulticastState;
import nnnmc.seanet.multicast.constant.MulticastTable;
import nnnmc.seanet.multicast.utils.BeanUtil;
import nnnmc.seanet.multicast.utils.CommonUtil;
import org.apache.commons.collections.CollectionUtils;
import org.apache.commons.collections.MapUtils;
import org.onlab.packet.Ip6Address;
import org.onosproject.net.Device;
import org.onosproject.net.DeviceId;

import java.util.Collection;
import java.util.Date;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;

public class MulticastSeaIdInfo {
    private DeviceId deviceId;
    private SeaId seaId;
    private Ip6Address sourcePeIp;
    private byte[] url = new byte[0];
    private Device.ISPType isp = Device.ISPType.CHINA_TELECOM;
    private volatile MulticastState multicastState;
    private MulticastConstant.StreamType primary;
    private int treeLevel;
    private MulticastNode upStreamNode;
    private Date heartbeatSendTime;
    private Date createTime = new Date();
    private int seqNum = CustomInfoType.SEQ_DEFAULT_VALUE;
    private final Map<MulticastNode, MulticastDownStream> downStreamInfos = new ConcurrentHashMap<>();

    private MulticastSeaIdInfo() {
    }

    public MulticastSeaIdInfo(DeviceId deviceId, SeaId seaId) {
        this.deviceId = deviceId;
        this.seaId = seaId;
        this.multicastState = MulticastState.NULL;
        this.primary = MulticastConstant.StreamType.PRIMARY;
    }

    public DeviceId getDeviceId() {
        return deviceId;
    }

    public MulticastSeaIdInfo setDeviceId(DeviceId deviceId) {
        this.deviceId = deviceId;
        return this;
    }

    public SeaId getSeaId() {
        return seaId;
    }

    public MulticastSeaIdInfo setSeaId(SeaId seaId) {
        this.seaId = seaId;
        return this;
    }

    public byte[] getUrl() {
        return url;
    }

    public MulticastSeaIdInfo setUrl(byte[] url) {
        this.url = url;
        return this;
    }

    public Device.ISPType getIsp() {
        return isp;
    }

    public MulticastSeaIdInfo setIsp(int isp) {
        for (Device.ISPType ispValue : Device.ISPType.values()) {
            if (ispValue.ordinal() == isp) {
                this.isp = ispValue;
                break;
            }
        }
        return this;
    }

    public MulticastSeaIdInfo setIsp(Device.ISPType isp) {
        if (Objects.nonNull(isp)) {
            this.isp = isp;
        }
        return this;
    }

    public Ip6Address getSourcePeIp() {
        return sourcePeIp;
    }

    public MulticastSeaIdInfo setSourcePeIp(Ip6Address sourcePeIp) {
        this.sourcePeIp = sourcePeIp;
        return this;
    }

    public MulticastState getMulticastState() {
        return Objects.isNull(multicastState) ? MulticastState.NULL : multicastState;
    }

    public MulticastSeaIdInfo setMulticastState(MulticastState multicastState) {
        if (Objects.isNull(multicastState)) {
            multicastState = MulticastState.NULL;
        }
        if (multicastState.isSuccess()) {
            heartbeatSendTime = new Date();
        }
        this.multicastState = multicastState;
        return this;
    }

    public MulticastConstant.StreamType getPrimary() {
        return primary;
    }

    public MulticastSeaIdInfo setPrimary(MulticastConstant.StreamType primary) {
        this.primary = primary;
        return this;
    }

    public int getTreeLevel() {
        return treeLevel;
    }

    public MulticastSeaIdInfo setTreeLevel(int treeLevel) {
        this.treeLevel = treeLevel;
        return this;
    }

    public MulticastNode getUpStreamNode() {
        return upStreamNode;
    }

    public MulticastSeaIdInfo setUpStreamNode(MulticastNode upStreamNode) {
        this.upStreamNode = upStreamNode;
        return this;
    }

    public Date getHeartbeatSendTime() {
        return heartbeatSendTime;
    }

    public void setHeartbeatSendTime(Date heartbeatSendTime) {
        this.heartbeatSendTime = heartbeatSendTime;
    }

    public Date getCreateTime() {
        return createTime;
    }

    public int getSeqNum() { return seqNum; }

    public void setSeqNum(int seqNum) { this.seqNum = seqNum; }

    public Map<MulticastNode, MulticastDownStream> getDownStreamInfos() {
        return downStreamInfos;
    }

    public boolean containsDownStream(MulticastConstant.TargetType downStreamType) {
        if (MapUtils.isEmpty(downStreamInfos)) {
            return false;
        }
        return downStreamInfos.values().stream()
                .anyMatch(downStream -> Objects.equals(downStream.getDownStreamNode().getTargetType(), downStreamType));
    }

    public boolean containsDownStream(MulticastState.DownStreamState downStreamState) {
        if (MapUtils.isEmpty(downStreamInfos)) {
            return false;
        }
        return downStreamInfos.values().stream()
                .anyMatch(downStream -> Objects.equals(downStream.getDownStreamState(), downStreamState));
    }

    public boolean containsDownStream(byte msgFlag) {
        if (MapUtils.isEmpty(downStreamInfos)) {
            return false;
        }
        return downStreamInfos.values().stream()
                .anyMatch(downStream -> downStream.getDownStreamState().getMsgType().getMsgFlag() == msgFlag);
    }

    public boolean addDownStream(MulticastNode downStream) {
        return addDownStream(downStream, MulticastState.DownStreamState.IDLE);
    }

    public boolean addDownStream(MulticastNode downStream, MulticastState.DownStreamState downStreamState) {
        if (Objects.isNull(downStream) || Objects.isNull(downStreamState)) {
            return false;
        }
        MulticastDownStream oldValue = this.downStreamInfos.putIfAbsent(downStream,
                MulticastDownStream.valueOf(downStream, downStreamState));

        return Objects.isNull(oldValue);
    }

    public boolean addDownStream(MulticastDownStream downStream) {
        if (Objects.isNull(downStream) || Objects.isNull(downStream.getDownStreamNode())) {
            return false;
        }
        MulticastDownStream oldValue = this.downStreamInfos.putIfAbsent(downStream.getDownStreamNode(), downStream);

        return Objects.isNull(oldValue);
    }

    public boolean addDownStream(Collection<MulticastDownStream> downStreams) {
        if (CollectionUtils.isEmpty(downStreams)) {
            return false;
        }
        final boolean[] modify = {false};
        synchronized (this.downStreamInfos) {
            downStreams.forEach(downStream -> {
                boolean result = addDownStream(downStream);
                if (!modify[0]) {
                    modify[0] = result;
                }
            });
        }
        return modify[0];
    }

    public boolean removeDownStream(MulticastNode downStreamNode) {
        if (Objects.isNull(downStreamNode) || MapUtils.isEmpty(this.downStreamInfos)) {
            return false;
        }
        MulticastDownStream removed = this.downStreamInfos.remove(downStreamNode);
        return Objects.nonNull(removed);
    }

    public boolean updateDownStream(MulticastDownStream downStream) {
        if (Objects.isNull(downStream) || Objects.isNull(downStream.getDownStreamNode())
                || MapUtils.isEmpty(this.downStreamInfos)) {
            return false;
        }
        final boolean[] modify = {false};
        MulticastState.DownStreamState newDownStreamState = downStream.getDownStreamState();
        Ip6Address newLocalIp = downStream.getLocalIp();
        this.downStreamInfos.computeIfPresent(downStream.getDownStreamNode(), (node, downStreamValue) -> {
            if (!Objects.equals(newDownStreamState, downStreamValue.getDownStreamState())) {
                modify[0] = true;
                downStreamValue.setDownStreamState(newDownStreamState).setTimeout(new Date());
            }
            if (Objects.nonNull(newLocalIp) && !newLocalIp.isZero() && !Objects.equals(downStreamValue.getLocalIp(), newLocalIp)) {
                modify[0] = true;
                downStreamValue.setLocalIp(newLocalIp);
            }
            return downStreamValue;
        });
        return modify[0];
    }

    public boolean updateDownStreamTimeout(MulticastNode downStreamNode) {
        if (Objects.isNull(downStreamNode) || MapUtils.isEmpty(this.downStreamInfos)) {
            return false;
        }
        MulticastDownStream downStream = this.downStreamInfos.get(downStreamNode);
        if (Objects.isNull(downStream)) {
            return false;
        }
        downStream.setTimeout(new Date());
        return true;
    }

    public boolean containsDownStream(MulticastNode downStream) {
        if (Objects.isNull(downStream) || Objects.isNull(downStream.getValue())
                || MapUtils.isEmpty(this.downStreamInfos)) {
            return false;
        }
        return this.downStreamInfos.containsKey(downStream);
    }

    public MulticastDownStream getDownStream(MulticastNode downStreamNode) {
        return downStreamInfos.get(downStreamNode);
    }

    public Map<String, Object> toDBMap() {
        HashMap<String, Object> result = new HashMap<>();
        result.put(MulticastTable.SeaIdInfoField.DEVICE_ID, this.deviceId.toString());
        result.put(MulticastTable.SeaIdInfoField.SEA_ID, this.seaId.toString());
        result.put(MulticastTable.SeaIdInfoField.MULTICAST_STATE,
                Objects.isNull(multicastState) ? MulticastState.NULL : this.multicastState.toString());
        result.put(MulticastTable.SeaIdInfoField.SOURCE_PE_IP,
                Objects.isNull(sourcePeIp) ? "" : this.sourcePeIp.toString());
        result.put(MulticastTable.SeaIdInfoField.URL, CommonUtil.toHexString(this.url));
        result.put(MulticastTable.SeaIdInfoField.ISP, Objects.isNull(isp) ? "" : isp.toString());
        result.put(MulticastTable.SeaIdInfoField.PRIMARY, Objects.isNull(primary)
                ? MulticastConstant.StreamType.PRIMARY.ordinal() : primary.ordinal());
        result.put(MulticastTable.SeaIdInfoField.TREE_LEVEL, this.treeLevel);
        result.put(MulticastTable.SeaIdInfoField.UP_STREAM_TYPE,
                Objects.isNull(upStreamNode) ? "" : upStreamNode.getTargetType().toString());
        result.put(MulticastTable.SeaIdInfoField.UP_STREAM_VALUE,
                Objects.isNull(upStreamNode) ? "" : upStreamNode.getValue());

        // 下游
        result.put(MulticastTable.SeaIdInfoField.DOWN_STREAM_INFOS, BeanUtil.downStreamToMap(downStreamInfos.values()));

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
        MulticastSeaIdInfo that = (MulticastSeaIdInfo) o;
        return Objects.equals(deviceId, that.deviceId) && Objects.equals(seaId, that.seaId) && primary == that.primary;
    }

    @Override
    public int hashCode() {
        return Objects.hash(deviceId, seaId, primary);
    }

    @Override
    public String toString() {
        return "MulticastSeaIdInfo{" + "deviceId=" + deviceId +
                ", seaId=" + seaId +
                ", sourcePeIp=" + sourcePeIp +
                ", url=" + new String(url) +
                ", isp=" + isp +
                ", multicastState=" + multicastState +
                ", primary=" + primary +
                ", treeLevel=" + treeLevel +
                ", upStream=" + upStreamNode +
                ", downStreamInfos=" + downStreamInfos.values() +
                '}';
    }
}
