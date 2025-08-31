package nnnmc.seanet.controller.iproute.bean;

import org.onlab.packet.MacAddress;
import org.onlab.packet.VlanId;
import org.onosproject.net.PortNumber;
import org.onosproject.net.intf.Interface;

import java.util.Objects;

import static com.google.common.base.Preconditions.checkArgument;

/**
 * @author puhaiyang
 * @since 2024/8/13 14:38
 * InterfaceId
 */
public class InterfaceId {
    private final MacAddress mac;
    private final VlanId vlanId;
    private final PortNumber port;
    private static final int MAC_LENGTH = 17;
    private static final int MIN_ID_LENGTH = 19;

    public InterfaceId(MacAddress mac, VlanId vlanId, PortNumber port) {
        this.mac = mac;
        this.vlanId = vlanId;
        this.port = port;
    }

    public static InterfaceId interfaceId(Interface intf) {
        return new InterfaceId(intf.mac(), intf.vlan(), intf.connectPoint().port());
    }

    public static InterfaceId interfaceId(String string) {
        checkArgument(string.length() >= MIN_ID_LENGTH,
                "InterfaceId ID must be at least %s characters", MIN_ID_LENGTH);
        MacAddress mac = MacAddress.valueOf(string.substring(0, MAC_LENGTH));
        String tmp = string.substring(MAC_LENGTH + 1);
        int index = tmp.indexOf("/");
        VlanId vlanId = VlanId.vlanId(tmp.substring(0, index));
        PortNumber portNumber = PortNumber.portNumber(Long.parseLong(tmp.substring(index + 1)));
        return new InterfaceId(mac, vlanId, portNumber);
    }

    @Override
    public String toString() {
        return mac + "/" + vlanId + "/" + port;
    }

    public MacAddress mac() {
        return mac;
    }

    public VlanId vlan() {
        return vlanId;
    }

    public PortNumber port() {
        return port;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        InterfaceId that = (InterfaceId) o;
        return Objects.equals(mac, that.mac) && Objects.equals(vlanId, that.vlanId) && Objects.equals(port, that.port);
    }

    @Override
    public int hashCode() {
        return Objects.hash(mac, vlanId, port);
    }
}
