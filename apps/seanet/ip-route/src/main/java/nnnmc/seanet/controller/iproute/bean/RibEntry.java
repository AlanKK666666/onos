package nnnmc.seanet.controller.iproute.bean;

import nnnmc.seanet.common.util.CommonUtil;
import org.apache.commons.lang3.StringUtils;
import org.onlab.packet.IpAddress;
import org.onlab.packet.IpPrefix;
import org.onosproject.cluster.NodeId;
import org.onosproject.net.DeviceId;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

import static com.google.common.base.MoreObjects.toStringHelper;
import static com.google.common.base.Preconditions.checkArgument;
import static com.google.common.base.Preconditions.checkNotNull;

/**
 * <pre>
 *     Represents a device route.
 * </pre>
 *
 * @author puhaiyang
 * @date 2023/11/21 17:49
 * @since SeaCentralCtl 1.4.0
 */
public class RibEntry implements Comparable<RibEntry> {

    private static final String VERSION_MISMATCH =
            "Prefix and next hop must be in the same address family";

    private static final NodeId UNDEFINED = new NodeId("-");

    public static List<RibEntry> listOf(List<Map<String, Object>> mapList) {
        List<RibEntry> ribList = new ArrayList<>();
        mapList.forEach(mapItem -> {
            RibEntry ribEntry = RibEntry.valueOf(mapItem);
            if (ribEntry != null) {
                ribList.add(ribEntry);
            }
        });
        return ribList;
    }

    public static RibEntry valueOf(Map<String, Object> objectMap) {
        String deviceIdStr = CommonUtil.getStringValue(objectMap.get("deviceId"));
        String prefixStr = CommonUtil.getStringValue(objectMap.get("prefix"));
        String nextHopStr = CommonUtil.getStringValue(objectMap.get("nextHop"));
        if (StringUtils.isAllBlank(deviceIdStr, prefixStr, nextHopStr)) {
            return null;
        }
        DeviceId deviceId = DeviceId.deviceId(deviceIdStr);
        IpPrefix prefix = IpPrefix.valueOf(prefixStr);
        IpAddress nextHop = null;
        if (StringUtils.isNotBlank(nextHopStr)) {
            nextHop = IpAddress.valueOf(nextHopStr);
        }
        Integer sourceCode = CommonUtil.getIntegerValue(objectMap.get("sourceCode"));
        Source sourceType = Source.valueOf(sourceCode);
        return new RibEntry(deviceId, sourceType, prefix, nextHop);
    }

    /**
     * Source of the route.
     */
    public enum Source {
        /**
         * Route came from the iBGP route source.
         */
        BGP(1),

        /**
         * Route came from the FPM route source.
         */
        FPM(2),

        /**
         * Route can from the static route source.
         */
        STATIC(3),

        /**
         * Direct route
         */
        DIRECT(4),

        /**
         * Route source was not defined.
         */
        UNDEFINED(-1);

        /**
         * type
         */
        private final int sourceCode;

        Source(int sourceCode) {
            this.sourceCode = sourceCode;
        }

        public int getSourceCode() {
            return sourceCode;
        }

        public static Source valueOf(int sourceCode) {
            Source[] sources = Source.values();
            for (Source sourceItem : sources) {
                if (sourceItem.getSourceCode() == sourceCode) {
                    return sourceItem;
                }
            }
            return Source.UNDEFINED;
        }
    }

    private final DeviceId deviceId;
    private final Source source;
    private final IpPrefix prefix;
    private final IpAddress nextHop;
    private final NodeId sourceNode;

    /**
     * Creates a route.
     *
     * @param source  route source
     * @param prefix  IP prefix
     * @param nextHop next hop IP address
     */
    public RibEntry(DeviceId deviceId, Source source, IpPrefix prefix, IpAddress nextHop) {
        this(deviceId, source, prefix, nextHop, UNDEFINED);
    }

    /**
     * Creates a route.<br>
     * 此方法后续将被废弃，source为必须手动指定
     *
     * @param deviceId deviceId
     * @param prefix   IP prefix
     * @param nextHop  next hop IP address
     */
    @Deprecated
    public RibEntry(DeviceId deviceId, IpPrefix prefix, IpAddress nextHop) {
        this(deviceId, Source.STATIC, prefix, nextHop, UNDEFINED);
    }

    /**
     * Creates a route.
     *
     * @param source     route source
     * @param prefix     IP prefix
     * @param nextHop    next hop IP address
     * @param sourceNode ONOS node the route was sourced from
     */
    public RibEntry(DeviceId deviceId, Source source, IpPrefix prefix, IpAddress nextHop, NodeId sourceNode) {
        checkNotNull(prefix);
        if (nextHop != null) {
            checkNotNull(nextHop);
            checkArgument(prefix.version().equals(nextHop.version()), VERSION_MISMATCH);
        }
        this.deviceId = checkNotNull(deviceId);
        this.source = checkNotNull(source);
        this.prefix = prefix;
        this.nextHop = nextHop;
        this.sourceNode = checkNotNull(sourceNode);
    }


    public DeviceId deviceId() {
        return deviceId;
    }

    /**
     * Returns the route source.
     *
     * @return route source
     */
    public Source source() {
        return source;
    }

    /**
     * Returns the IP prefix of the route.
     *
     * @return IP prefix
     */
    public IpPrefix prefix() {
        return prefix;
    }

    /**
     * Returns the next hop IP address.
     *
     * @return next hop
     */
    public IpAddress nextHop() {
        return nextHop;
    }

    /**
     * Returns the ONOS node the route was sourced from.
     *
     * @return ONOS node ID
     */
    public NodeId sourceNode() {
        return sourceNode;
    }

    @Override
    public int compareTo(RibEntry o) {
        // Compare first the version
        if (!this.deviceId.equals(o.deviceId)) {
            return this.deviceId.uri().compareTo(o.deviceId.uri());
        }

        return this.prefix.address().compareTo(o.prefix().address());
    }

    @Override
    public int hashCode() {
        final int prime = 31;
        int result = 1;
        result = prime * result + ((deviceId == null) ? 0 : deviceId.hashCode());
        result = prime * result + ((nextHop == null) ? 0 : nextHop.hashCode());
        result = prime * result + ((prefix == null) ? 0 : prefix.hashCode());
        result = prime * result + ((source == null) ? 0 : source.hashCode());
        return result;
    }

    @Override
    public boolean equals(Object obj) {
        if (this == obj)
            return true;
        if (obj == null)
            return false;
        if (getClass() != obj.getClass())
            return false;
        RibEntry other = (RibEntry) obj;
        if (deviceId == null) {
            if (other.deviceId != null)
                return false;
        } else if (!deviceId.equals(other.deviceId))
            return false;
        if (nextHop == null) {
            if (other.nextHop != null)
                return false;
        } else if (!nextHop.equals(other.nextHop))
            return false;
        if (prefix == null) {
            if (other.prefix != null)
                return false;
        } else if (!prefix.equals(other.prefix))
            return false;
        if (source != other.source)
            return false;
        return true;
    }

    @Override
    public String toString() {
        return toStringHelper(this)
                .add("deviceId", deviceId)
                .add("prefix", prefix)
                .add("nextHop", nextHop)
                .add("source", source)
                .toString();
    }

    public Map<String, Object> toMap() {
        Map<String, Object> map = new HashMap<>(16);
        map.put("deviceId", deviceId.toString());
        map.put("prefix", prefix.toString());
        map.put("sourceCode", source.getSourceCode());
        if (nextHop != null) {
            map.put("nextHop", nextHop.toString());
        }
        return map;
    }

    public Map<String, Object> toRibIdentitiyMap() {
        Map<String, Object> map = new HashMap<>(16);
        map.put("deviceId", deviceId.toString());
        map.put("prefix", prefix.toString());
        map.put("sourceCode", source.getSourceCode());
        return map;
    }

    /**
     * isDirectRoute
     *
     * @return true/false
     */
    public boolean isDirectRoute() {
        return Objects.isNull(nextHop);
    }

    /**
     * is static route
     *
     * @return true/false
     */
    public boolean isStaticRoute() {
        return source == Source.STATIC;
    }
}
