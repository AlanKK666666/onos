package nnnmc.seanet.multicast.bean;

import nnnmc.seanet.multicast.constant.MulticastConstant;
import org.apache.commons.lang3.StringUtils;
import org.onlab.packet.IPv6;
import org.onlab.packet.Ip6Address;
import org.onosproject.net.PortNumber;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Objects;
import java.util.Optional;

public class MulticastNode {
    private static final Logger log = LoggerFactory.getLogger(MulticastNode.class);

    private MulticastConstant.TargetType targetType;

    /**
     * ip或端口. ip则保存ip字符串(如1111:2222::3333)，port则保存int值的字符串
     */
    private String value = "";

    private Ip6Address ip6Address = Ip6Address.ZERO;
    private int port;

    private MulticastNode() {
    }

    public static MulticastNode getMulticastNode(PortNumber port, IPv6 ip) {
        if (Objects.isNull(port)) {
            port = PortNumber.ANY;
        }
        if (Objects.isNull(ip)) {
            ip = new IPv6();
        }
        MulticastNode node;
        if (AppConfig.isShm(port.toLong())) {
            node = MulticastNode.valueOf((int) port.toLong());
        } else {
            node = MulticastNode.valueOf(Ip6Address.valueOf(ip.getSourceAddress()));
        }
        return node;
    }

    public static MulticastNode valueOf(Ip6Address ip6Address) {
        MulticastNode node = new MulticastNode();
        node.targetType = MulticastConstant.TargetType.IP;

        ip6Address = Objects.isNull(ip6Address) ? Ip6Address.ZERO : ip6Address;
        node.ip6Address = ip6Address;
        node.value = ip6Address.toString();
        return node;
    }

    public static MulticastNode valueOf(int portNumber) {
        MulticastNode node = new MulticastNode();
        node.targetType = MulticastConstant.TargetType.PORT;
        node.value = String.valueOf(portNumber);
        node.port = portNumber;
        return node;
    }

    public static MulticastNode valueOf(MulticastConstant.TargetType targetType, String value) {
        if (Objects.isNull(targetType) || StringUtils.isBlank(value)) {
            return MulticastNode.valueOf(Ip6Address.ZERO);
        }
        value = value.trim();
        MulticastNode node = new MulticastNode();
        node.targetType = targetType;
        node.value = value;
        if (Objects.equals(targetType, MulticastConstant.TargetType.IP)) {
            node.ip6Address = Ip6Address.valueOf(value);
        }
        if (Objects.equals(targetType, MulticastConstant.TargetType.PORT)) {
            node.port = Integer.parseInt(value);
        }
        return node;
    }

    public static Optional<MulticastNode> valueOf(String typeName, String value) {
        if (StringUtils.isBlank(typeName) || StringUtils.isBlank(value)) {
            return Optional.empty();
        }
        try {
            MulticastConstant.TargetType type = MulticastConstant.TargetType.valueOf(typeName.trim());
            return Optional.of(MulticastNode.valueOf(type, value));
        } catch (Exception e) {
            return Optional.empty();
        }
    }

    public boolean isPort() {
        return Objects.equals(MulticastConstant.TargetType.PORT, targetType);
    }

    public boolean isIP() {
        return Objects.equals(MulticastConstant.TargetType.IP, targetType);
    }

    public MulticastConstant.TargetType getTargetType() {
        return targetType;
    }

    public void setTargetType(MulticastConstant.TargetType targetType) {
        this.targetType = targetType;
    }

    /**
     * 获取ip或port的字符串值。
     *
     * @return 字符串值。<br><br/>ip则为ip字符串(如1111:2222::3333) <br><br/>port则保存int值的字符串
     */
    public String getValue() {
        return value;
    }

    public int getPortValue() {
        if (!MulticastConstant.TargetType.PORT.equals(this.getTargetType())) {
            log.error("node type error:{}, current value: {}", this.getTargetType(), this.getValue());
            return 0;
        }
        return this.port;
    }

    public Ip6Address getIpValue() {
        if (!MulticastConstant.TargetType.IP.equals(this.getTargetType())) {
            log.error("node type error:{}, current value: {}", this.getTargetType(), this.getValue());
            return Ip6Address.ZERO;
        }
        return this.ip6Address;
    }

    public void setValue(String value) {
        this.value = value;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (o == null || getClass() != o.getClass()) {
            return false;
        }
        MulticastNode that = (MulticastNode) o;
        return targetType == that.targetType && Objects.equals(value, that.value);
    }

    @Override
    public int hashCode() {
        return Objects.hash(targetType, value);
    }

    @Override
    public String toString() {
        return "[" + targetType +
                ", " + value +
                ']';
    }
}
