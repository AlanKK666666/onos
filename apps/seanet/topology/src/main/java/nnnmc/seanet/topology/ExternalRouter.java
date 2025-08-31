package nnnmc.seanet.topology;

import java.net.URI;
import java.net.URISyntaxException;
import java.util.HashSet;
import java.util.Set;

import org.onlab.packet.IpAddress;
import org.onosproject.net.ConnectPoint;
import org.onosproject.net.DeviceId;
import org.onosproject.net.PortNumber;

public class ExternalRouter {
	private String routerId;
	private Set<IpAddress> ipAddressSet = new HashSet<IpAddress>();
	private boolean reachable = false;
	
	public ExternalRouter(String routerId) {
		this.routerId = routerId;
	}
	
	public static URI uri(String ip) {
        try {
            return new URI(Const.DEVICE_SCHEME, ip, null);
        } catch (URISyntaxException e) {
            return null;
        }
	}
	
	public URI getUri() {
		return uri(routerId);
	}
	
	public ConnectPoint getConnectPoint() {
		return new ConnectPoint(DeviceId.deviceId(getUri()), PortNumber.P0);
	}

	public boolean checkContainsIpAddress(IpAddress ipAddress) {
		return ipAddressSet.contains(ipAddress);
	}
	
	public DeviceId getDeviceId() {
		return DeviceId.deviceId(getUri());
	}
	
	public boolean addIpAddress(IpAddress ipAddress) {
		return ipAddressSet.add(ipAddress);
	}
	
	public boolean delIpAddress(IpAddress ipAddress) {
		return ipAddressSet.remove(ipAddress);
	}
	
	public int getIpAddressSetSize() {
		return ipAddressSet.size();
	}
	
	public String getRouterId() {
		return routerId;
	}
	
	public boolean isReachable() {
		return reachable;
	}

	public void setReachable(boolean reachable) {
		this.reachable = reachable;
	}

	@Override
	public int hashCode() {
		final int prime = 31;
		int result = 1;
		result = prime * result + ((routerId == null) ? 0 : routerId.hashCode());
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
		ExternalRouter other = (ExternalRouter) obj;
		if (routerId == null) {
			if (other.routerId != null)
				return false;
		} else if (!routerId.equals(other.routerId))
			return false;
		return true;
	}

	@Override
	public String toString() {
		return "ExternalRouter [routerId=" + routerId + ", ipAddressSet=" + ipAddressSet + ", reachable=" + reachable
				+ "]";
	}
}
