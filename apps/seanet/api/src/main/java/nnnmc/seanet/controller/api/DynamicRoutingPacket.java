package nnnmc.seanet.controller.api;

import static com.google.common.base.Preconditions.checkNotNull;

import org.onosproject.net.ConnectPoint;

/**
 * Represents a dynamic routing packet.
 */
public class DynamicRoutingPacket {
	private final ConnectPoint connectPoint;
	private final byte[] packetBytes;
    
	public DynamicRoutingPacket(ConnectPoint connectPoint, byte[] packetBytes) {
    	this.connectPoint = checkNotNull(connectPoint);
    	this.packetBytes = checkNotNull(packetBytes);
    }

	public ConnectPoint getConnectPoint() {
		return connectPoint;
	}

	public byte[] getPacketBytes() {
		return packetBytes;
	}
}
