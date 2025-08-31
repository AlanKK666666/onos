package org.onosproject.pof.controller.impl.proxy;

import java.net.InetAddress;
import java.net.UnknownHostException;
import java.util.Arrays;
import java.util.concurrent.CopyOnWriteArrayList;

import org.onosproject.floodlightpof.protocol.OFFeaturesReply;
import org.onosproject.floodlightpof.protocol.OFPortStatus;
import org.onosproject.floodlightpof.protocol.table.OFFlowTableResource;
import org.onosproject.pof.controller.driver.PofSwitchDriver;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class PofClient {
	protected static final Logger log = LoggerFactory.getLogger(PofClient.class);
	
	// State needs to be volatile because the HandshakeTimeoutHandler
	// needs to check if the handshake is complete
	public static final int STATE_INIT = 1;
	public static final int STATE_WAIT_FEATURES_REPLY = 2;
	public static final int STATE_WAIT_CONFIG_REPLY = 3;
	public static final int STATE_WAIT_RESOURCE_REPORT = 4;
	public static final int STATE_WAIT_PORT_STATUS = 5;
	public static final int STATE_WAIT_SWITCH_DRIVER_SUB_HANDSHAKE = 6;
	public static final int STATE_ACTIVE = 7;
	

	private long signature;
	private byte ipVersion;
	private byte[] ip;
	private String ipString;
	private String channelId;
	private int port;
	private int hash;
	private long dpid;
	private PofSwitchDriver sw;
	private volatile int state = STATE_INIT;
	private long lastEchoRequest=0;
	private long lastEchoReponse=0;

	// Temporary storage for switch-features and port-description
	private OFFeaturesReply featuresReply;
	private int portNum;
	private final CopyOnWriteArrayList<OFFlowTableResource> pendingResourceReportMsg;
	// a concurrent ArrayList to temporarily store port status messages
	// before we are ready to deal with them
	private final CopyOnWriteArrayList<OFPortStatus> pendingPortStatusMsg;

	/**
	 * transaction Ids to use during handshake. Since only one thread calls into
	 * an OFChannelHandler instance, we don't need atomic. We will count down
	 */
	private int handshakeXid = (int)(Math.random()*Integer.MAX_VALUE);
	private int remoteXid = 0;

	public PofClient(long signature, byte ipVersion, byte[] ip, int port, int hash) {
		super();
		this.signature = signature;
		this.ipVersion = ipVersion;
		this.ip = ip;
		this.port = port;
		this.hash = hash;

		try {
			if (ipVersion == 4) {
				byte[] addrBytes = new byte[4];
				System.arraycopy(ip, 0, addrBytes, 0, 4);
				InetAddress addr;

				addr = InetAddress.getByAddress(addrBytes);

				ipString = addr.getHostAddress();
				channelId = ipString + ":" + port + "@" + hash;
			} else {
				InetAddress addr = InetAddress.getByAddress(ip);
				ipString = addr.getHostAddress();
				channelId = '[' + ipString + "]:" + port + "@" + hash;
			}
		} catch (UnknownHostException e) {
			log.error(e.getMessage(),e);
		}

		this.pendingResourceReportMsg = new CopyOnWriteArrayList<OFFlowTableResource>();
		this.pendingPortStatusMsg = new CopyOnWriteArrayList<OFPortStatus>();
	}
	
	public static void main(String[]args) throws Exception{
		InetAddress addr = InetAddress.getByAddress(new byte[] {
				0x12,0x12,0x12,0x12,0x12,0x12,0x12,0x12,
				0x12,0x12,0x12,0x12,0x12,0x12,0x12,0x12,
				});
		System.out.println(addr.getHostAddress());
	}

	@Override
	public String toString() {
		StringBuilder builder = new StringBuilder();		
		builder.append("dpid=");
		builder.append(dpid);
		builder.append(", channelId=");
		builder.append(channelId);
		builder.append(", state=");
		builder.append(getStateString());
		return builder.toString();
	}
	
	public String getStateString() {
		switch (state) {
		case STATE_INIT:
			return "INIT";
		case STATE_WAIT_FEATURES_REPLY:
			return "WAIT_FEATURES_REPLY";
		case STATE_WAIT_CONFIG_REPLY:
			return "WAIT_CONFIG_REPLY";
		case STATE_WAIT_RESOURCE_REPORT:
			return "WAIT_RESOURCE_REPORT";
		case STATE_WAIT_PORT_STATUS:
			return "WAIT_PORT_STATUS";
		case STATE_ACTIVE:
			return "ACTIVE";
		case STATE_WAIT_SWITCH_DRIVER_SUB_HANDSHAKE:
			return "WAIT_SWITCH_DRIVER_SUB_HANDSHAKE";
		default:
			return "UNKNOWN";
		}
	}

	public long getSignature() {
		return signature;
	}

	public void setSignature(long signature) {
		this.signature = signature;
	}

	public byte getIpVersion() {
		return ipVersion;
	}

	public void setIpVersion(byte ipVersion) {
		this.ipVersion = ipVersion;
	}

	public int nextHandshakeXid() {
		return handshakeXid++;
	}


	public byte[] getIp() {
		return ip;
	}

	public void setIp(byte[] ip) {
		this.ip = ip;
	}

	public int getPort() {
		return port;
	}

	public void setPort(int port) {
		this.port = port;
	}

	public int getHash() {
		return hash;
	}

	public void setHash(int hash) {
		this.hash = hash;
	}

	public long getDpid() {
		return dpid;
	}

	public void setDpid(long dpid) {
		this.dpid = dpid;
	}

	public PofSwitchDriver getSw() {
		return sw;
	}

	public void setSw(PofSwitchDriver sw) {
		this.sw = sw;
	}

	public int getState() {
		return state;
	}
	public void setState(int state) {
		this.state = state;
	}

	public OFFeaturesReply getFeaturesReply() {
		return featuresReply;
	}

	public void setFeaturesReply(OFFeaturesReply featuresReply) {
		this.featuresReply = featuresReply;
	}

	public int getPortNum() {
		return portNum;
	}

	public void setPortNum(int portNum) {
		this.portNum = portNum;
	}


	public CopyOnWriteArrayList<OFFlowTableResource> getPendingResourceReportMsg() {
		return pendingResourceReportMsg;
	}

	public CopyOnWriteArrayList<OFPortStatus> getPendingPortStatusMsg() {
		return pendingPortStatusMsg;
	}

	public String getIpString() {
		return ipString;
	}

	public void setIpString(String ipString) {
		this.ipString = ipString;
	}

	public String getChannelId() {
		return channelId;
	}

	public void setChannelId(String channelId) {
		this.channelId = channelId;
	}

	public long getLastEchoReponse() {
		return lastEchoReponse;
	}

	public void setLastEchoReponse(long lastEchoReponse) {
		this.lastEchoReponse = lastEchoReponse;
	}

	public void setLastEchoRequest(long lastEchoRequest) {
		this.lastEchoRequest = lastEchoRequest;
	}

	public long getLastEchoRequest() {
		return lastEchoRequest;
	}

	public int getRemoteXid() {
		return remoteXid;
	}

	public void setRemoteXid(int remoteXid) {
		this.remoteXid = remoteXid;
	}

	@Override
	public int hashCode() {
		final int prime = 31;
		int result = 1;
		result = prime * result + (int) (dpid ^ (dpid >>> 32));
		result = prime * result + hash;
		result = prime * result + Arrays.hashCode(ip);
		result = prime * result + port;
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
		PofClient other = (PofClient) obj;
		if (hash != other.hash)
			return false;
		if (dpid != other.dpid)
			return false;		
		if (!Arrays.equals(ip, other.ip))
			return false;
		if (port != other.port)
			return false;
		return true;
	}
	
	

}
