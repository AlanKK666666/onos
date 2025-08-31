package nnnmc.seanet.controller.pofperf;

import java.util.Arrays;
import java.util.concurrent.atomic.AtomicInteger;

import org.onlab.packet.ARP;
import org.onlab.packet.Data;
import org.onlab.packet.Ethernet;
import org.onlab.packet.ICMP;
import org.onlab.packet.ICMP6;
import org.onlab.packet.IPacket;
import org.onlab.packet.IPv4;
import org.onlab.packet.IPv6;
import org.onlab.packet.Ip4Address;
import org.onlab.packet.Ip6Address;
import org.onlab.packet.MacAddress;
import org.onlab.packet.VlanId;
import org.onlab.packet.ndp.NeighborAdvertisement;
import org.onlab.packet.ndp.NeighborSolicitation;
import org.onlab.packet.DeserializationException;
import org.slf4j.Logger;
import static org.slf4j.LoggerFactory.getLogger;

public class Host extends NetObject {
	private final Logger log = getLogger(getClass());

	private String ip = "";
	private String ipv6 = "";
	private PofSwitchPort port = null;
	private String mac = "";
	private MacAddress macAddress = null;
	private Ip4Address ipAddress = null;
	private Ip6Address ipv6Address = null;

	private boolean replyArp = true;
	private boolean replyIcmp = true;

	public boolean isReplyArp() {
		return replyArp;
	}

	public void setReplyArp(boolean replyArp) {
		this.replyArp = replyArp;
	}

	public boolean isReplyICmp() {
		return replyIcmp;
	}

	public void setReplyIcmp(boolean replyIcmp) {
		this.replyIcmp = replyIcmp;
	}

	private static AtomicInteger idGen = new AtomicInteger(100000);

	public Host() {
		super.setId(idGen.getAndIncrement());
	}

	public Host(String ip) {
		this();
		this.ip = ip;
	}

	public Host(String ip, String mac) {
		this();
		this.ip = ip;
		this.mac = mac;
		macAddress = MacAddress.valueOf(mac);
		ipAddress = Ip4Address.valueOf(ip);
	}

	public Host(String ipv4, String ipv6, String mac) {
		this();
		this.ip = ipv4;
		this.ipv6 = ipv6;
		this.mac = mac;
		macAddress = MacAddress.valueOf(mac);
		ipAddress = Ip4Address.valueOf(ip);
		ipv6Address = Ip6Address.valueOf(ipv6);
	}
	
	public String getMac() {
		return mac;
	}

	public void setMac(String mac) {
		this.mac = mac;
	}

	public String getIp() {
		return ip;
	}

	public void setIp(String ip) {
		this.ip = ip;
	}
	
	public String getIpv6() {
		return ipv6;
	}

	public void setIpv6(String ipv6) {
		this.ipv6 = ipv6;
	}

	public synchronized void connect(PofSwitchPort port) {
		this.port = port;
		port.setObj(this);
	}

	public synchronized void disconnect() {
		this.port = null;
		port.setObj(null);
	}

	/*
	 * not vlan & not qinq:short vlanID = Ethernet.VLAN_UNTAGGED;short qinqVID =
	 * Ethernet.VLAN_UNTAGGED;
	 * 
	 * vlan:short vlanID = 3;short qinqVID = Ethernet.VLAN_UNTAGGED;
	 * 
	 * qinq:short vlanID = 3;short qinqVID = 4;
	 * 
	 */
	public void arp(String dstIp, short vlanID, short qinqVID) {
		if (port == null) {
			return;
		}

		Ip4Address targetIpAddress = Ip4Address.valueOf(dstIp);
		Ethernet arpRequestEther = new Ethernet();

		arpRequestEther = buildArpRequest(this.macAddress.toBytes(), this.ipAddress.toOctets(),
				targetIpAddress.toOctets(), vlanID, qinqVID);

		byte[] pkt = arpRequestEther.serialize();
		synchronized (this) {
			if(port == null) {
				return;
			}
			port.sendPacketUp(pkt);
		}
	}

	//vlan,qinq todo
	public synchronized void ndp(String dstIp, short vlanID) {
		if (port == null) {
			return;
		}
		Ip6Address targetIpv6Address = Ip6Address.valueOf(dstIp);
		byte[] destinationIp = IPv6.getSolicitNodeAddress(targetIpv6Address.toOctets());
		byte[] destinationMac = IPv6.getMCastMacAddress(destinationIp);
		Ethernet ndpNs = NeighborSolicitation.buildNdpSolicit(targetIpv6Address, 
				ipv6Address, Ip6Address.valueOf(destinationIp), 
				macAddress, MacAddress.valueOf(destinationMac), VlanId.vlanId(vlanID));
		byte[] pkt = ndpNs.serialize();
		port.sendPacketUp(pkt);
	}

	
	public Ethernet buildIcmp6Request(byte[] destMac, byte[] sourceMac, byte[] destinationAddress, byte[] sourceAddress, short vlanID) {
		ICMP6 icmpv6Request = new ICMP6();
		icmpv6Request.setIcmpType(ICMP6.ECHO_REQUEST);
		icmpv6Request.setIcmpCode((byte) 0);
		icmpv6Request.setPayload(new Data(new byte[56]));
		
		IPv6 ipv6Request = new IPv6();
		ipv6Request.setDestinationAddress(destinationAddress);
		ipv6Request.setSourceAddress(sourceAddress);
		ipv6Request.setHopLimit((byte) 64);
		ipv6Request.setNextHeader(IPv6.PROTOCOL_ICMP6);
		ipv6Request.setPayload(icmpv6Request);
		
		Ethernet ethRequest = new Ethernet();
		ethRequest.setEtherType(Ethernet.TYPE_IPV6);
		ethRequest.setDestinationMACAddress(destMac);
		ethRequest.setSourceMACAddress(sourceMac);
		ethRequest.setVlanID(vlanID);
		ethRequest.setPayload(ipv6Request);
		return ethRequest;
	}
	
	//qinq、vlan todo
	public synchronized void ping6(String dstIpv6, short vlanID) {
		if (port == null) {
			return;
		}
		try {
			MacAddress senderMacAddress = this.macAddress;
			Ip6Address senderIpAddress = this.ipv6Address;
			Ip6Address targetIpAddress = Ip6Address.valueOf(dstIpv6);
			Ethernet icmpv6RequestEther = buildIcmp6Request(MacAddress.BROADCAST.toBytes(), senderMacAddress.toBytes(), 
					targetIpAddress.toOctets(), senderIpAddress.toOctets(), vlanID);
			port.sendPacketUp(icmpv6RequestEther.serialize());
		} catch (Exception e) {
			log.debug(e.toString(), e);
			e.printStackTrace();
		}
		
	}
	
	public synchronized void ping(String ip, short vlanID, short qinqVID) {
		if (port == null) {
			return;
		}

		try {
			MacAddress senderMacAddress = this.macAddress;
			Ip4Address senderIpAddress = this.ipAddress;
			Ip4Address targetIpAddress = Ip4Address.valueOf(ip);

			Ethernet icmpRequestEther = new Ethernet();

			icmpRequestEther = buildIcmpRequest(senderMacAddress.toBytes(), senderIpAddress.toOctets(),
					targetIpAddress.toOctets(), vlanID, qinqVID);
			icmpRequestEther.setPad(true);
			byte[] pkt = icmpRequestEther.serialize();
			
//			System.out.println(this.getIp() + " ping, pkt=" + Ethernet.bytesToHex(pkt));
			
			port.sendPacketUp(pkt);

		} catch (Exception e) {
			log.debug(e.toString(), e);
			e.printStackTrace();
		}

	}

	public void packetReceived(byte[] pkt) {
		if (pkt == null) {
			return;
		}
		

//		System.out.println("host " + this.getIp() + ",packetReceived pkt=" + Ethernet.bytesToHex(Arrays.copyOf(pkt, 128)));
		
//		if( pkt[23] == 01) {
//			System.out.println("host " + this.getIp() + ",packetReceived pkt=" + Ethernet.bytesToHex(Arrays.copyOf(pkt, 128)));
//		}
		
		try {
			Ethernet ether = Ethernet.deserializer().deserialize(pkt, 0, pkt.length);
			
//			if(ether.getEtherType() == Ethernet.TYPE_ARP || pkt[23] == 01) {
//				System.out.println("host " + this.getIp() + ",packetReceived pkt=" + Ethernet.bytesToHex(Arrays.copyOf(pkt, 128)));				
//			}
			
			short vlanId = ether.getVlanID();

			if (vlanId == Ethernet.VLAN_UNTAGGED) {
				pktReceivedProcess(ether, Ethernet.VLAN_UNTAGGED);
			} else {
				if (ether.getQinQVID() == Ethernet.VLAN_UNTAGGED) {
					// vlan
					pktReceivedProcess(ether, Ethernet.TYPE_VLAN);
				} else {
					// qinq
					pktReceivedProcess(ether, Ethernet.TYPE_QINQ);
				}
			}
		} catch (DeserializationException dex) {
			// If we can't make an object out of the serialized data, its a defect
			throw new IllegalStateException(dex);
		}
	}

	public void replyArp(Ethernet ether) {
		if (replyArp) {
			Ethernet arpReplyEther = buildArpReply(this.ipAddress, this.macAddress, ether);

			byte[] replyPkt = arpReplyEther.serialize();
			port.sendPacketUp(replyPkt);
		}
	}

	public void replyNdp(Ethernet ether) {
		if(ipv6Address!=null){
			Ethernet ndpNa = NeighborAdvertisement.buildNdpAdv(ipv6Address, macAddress, ether);
			byte[] replyPkt = ndpNa.serialize();
			port.sendPacketUp(replyPkt);
		}

	}
	
	public void replyIcmp(Ethernet ether) {
		if (replyIcmp) {
			Ethernet icmpReplyEther = buildIcmpReply(ether);

			byte[] replyPkt = icmpReplyEther.serialize();
			port.sendPacketUp(replyPkt);
		}
	}

	public void replyIcmpv6(Ethernet ether) {
		byte[] replyPkt = ICMP6.buildIcmp6Reply(ether).serialize();
		port.sendPacketUp(replyPkt);
	}
	
	public static Ethernet buildArpRequest(byte[] senderMacAddress, byte[] senderIpAddress, byte[] targetAddress,
			short vlanID, short qinqVID) {

		if (senderMacAddress.length != MacAddress.MAC_ADDRESS_LENGTH || senderIpAddress.length != Ip4Address.BYTE_LENGTH
				|| targetAddress.length != Ip4Address.BYTE_LENGTH) {
			return null;
		}

		ARP arpRequest = new ARP();
		arpRequest.setHardwareType(ARP.HW_TYPE_ETHERNET).setProtocolType(ARP.PROTO_TYPE_IP)
				.setHardwareAddressLength((byte) Ethernet.DATALAYER_ADDRESS_LENGTH)
				.setProtocolAddressLength((byte) Ip4Address.BYTE_LENGTH).setOpCode(ARP.OP_REQUEST)
				.setSenderHardwareAddress(senderMacAddress).setTargetHardwareAddress(MacAddress.ZERO.toBytes())
				.setSenderProtocolAddress(senderIpAddress).setTargetProtocolAddress(targetAddress);

		Ethernet eth = new Ethernet();
		eth.setDestinationMACAddress(MacAddress.BROADCAST.toBytes()).setSourceMACAddress(senderMacAddress)
				.setEtherType(Ethernet.TYPE_ARP).setVlanID(vlanID).setQinQVID(qinqVID).setPayload(arpRequest);

//		System.out.println("arp:  ethRequest = " + Ethernet.bytesToHex(eth.serialize()));
		return eth;

	}

	public static Ethernet buildArpReply(Ip4Address srcIp, MacAddress srcMac, Ethernet request) {

		Ethernet eth = new Ethernet();
		eth.setDestinationMACAddress(request.getSourceMAC());
		eth.setSourceMACAddress(srcMac);
		eth.setEtherType(Ethernet.TYPE_ARP);
		eth.setVlanID(request.getVlanID());
		eth.setQinQVID(request.getQinQVID());

		ARP arp = new ARP();
		arp.setOpCode(ARP.OP_REPLY);
		arp.setProtocolType(ARP.PROTO_TYPE_IP);
		arp.setHardwareType(ARP.HW_TYPE_ETHERNET);
		arp.setProtocolAddressLength((byte) Ip4Address.BYTE_LENGTH);
		arp.setHardwareAddressLength((byte) Ethernet.DATALAYER_ADDRESS_LENGTH);
		arp.setSenderHardwareAddress(srcMac.toBytes());
		arp.setTargetHardwareAddress(request.getSourceMACAddress());
		arp.setTargetProtocolAddress(((ARP) request.getPayload()).getSenderProtocolAddress());
		arp.setSenderProtocolAddress(srcIp.toInt());

		eth.setPayload(arp);
		return eth;
	}

	public Ethernet buildIcmpRequest(byte[] senderMacAddress, byte[] senderIpAddress, byte[] targetAddress,
			short vlanID, short qinqVID) {

		if (senderMacAddress.length != MacAddress.MAC_ADDRESS_LENGTH || senderIpAddress.length != Ip4Address.BYTE_LENGTH
				|| targetAddress.length != Ip4Address.BYTE_LENGTH) {
			return null;
		}

		ICMP icmpRequest = new ICMP();

		icmpRequest.setPayload(new Data(new byte[32]));
		icmpRequest.setIcmpType(ICMP.TYPE_ECHO_REQUEST);
		icmpRequest.setIcmpCode(ICMP.CODE_ECHO_REPLY);
		icmpRequest.setChecksum((short) 0);

		Ethernet ethRequest = new Ethernet();
		IPv4 ipRequest = new IPv4();

		ipRequest.setDestinationAddress(Ip4Address.valueOf(targetAddress).toString());
		ipRequest.setSourceAddress(Ip4Address.valueOf(senderIpAddress).toString());
		ipRequest.setTtl((byte) 64);
		ipRequest.setChecksum((short) 0);
		ipRequest.setProtocol(IPv4.PROTOCOL_ICMP);
		ipRequest.setPayload(icmpRequest);

		MacAddress targetMacAddress = MacAddress.BROADCAST;
		ethRequest.setEtherType(Ethernet.TYPE_IPV4);
		ethRequest.setVlanID(vlanID);
		ethRequest.setQinQVID(qinqVID);
		ethRequest.setDestinationMACAddress(targetMacAddress.toBytes());
		ethRequest.setSourceMACAddress(senderMacAddress);
		ethRequest.setPayload(ipRequest);

//		System.out.println("icmp:  ethRequest = " + Ethernet.bytesToHex(ethRequest.serialize()));

		return ethRequest;
	}

	public static Ethernet buildIcmpReply(Ethernet ethRequest) {

		if (ethRequest.getEtherType() != Ethernet.TYPE_IPV4) {
			return null;
		}

		IPv4 ipRequest = (IPv4) ethRequest.getPayload();

		if (ipRequest.getProtocol() != IPv4.PROTOCOL_ICMP) {
			return null;
		}

		Ethernet ethReply = new Ethernet();
		IPv4 ipReply = new IPv4();

		int destAddress = ipRequest.getDestinationAddress();
		ipReply.setDestinationAddress(ipRequest.getSourceAddress());
		ipReply.setSourceAddress(destAddress);
		ipReply.setTtl((byte) 64);
		ipReply.setChecksum((short) 0);
		ipReply.setProtocol(IPv4.PROTOCOL_ICMP);

		ICMP icmpRequest = (ICMP) ipRequest.getPayload();
		ICMP icmpReply = new ICMP();

		icmpReply.setPayload(icmpRequest.getPayload());
		icmpReply.setIcmpType(ICMP.TYPE_ECHO_REPLY);
		icmpReply.setIcmpCode(ICMP.CODE_ECHO_REPLY);
		icmpReply.setChecksum((short) 0);
		ipReply.setPayload(icmpReply);

		ethReply.setEtherType(Ethernet.TYPE_IPV4);
		ethReply.setVlanID(ethRequest.getVlanID());
		ethReply.setQinQVID(ethRequest.getQinQVID());
		ethReply.setDestinationMACAddress(ethRequest.getSourceMACAddress());
		ethReply.setSourceMACAddress(ethRequest.getDestinationMACAddress());
		ethReply.setPayload(ipReply);

		return ethReply;
	}

	public void pktReceivedProcess(Ethernet ether, short type) {
		if(ether.getEtherType() == Ethernet.TYPE_IPV6) {
			processIPv6(ether);
			return;
		}
		
		if (type == Ethernet.VLAN_UNTAGGED) {
			if (ether.getEtherType() == Ethernet.TYPE_ARP) {

				ARP arp = (ARP) ether.getPayload();
				Ip4Address targetIpAddress = Ip4Address.valueOf(arp.getTargetProtocolAddress());
				Ip4Address senderIpAddress = Ip4Address.valueOf(arp.getSenderProtocolAddress());
				MacAddress targetMac = MacAddress.valueOf(arp.getTargetHardwareAddress());

				if (arp.getOpCode() == ARP.OP_REQUEST && targetIpAddress.equals(this.ipAddress)) {
					replyArp(ether);
					// System.out.print("Host.java --> HOST IP = " + this.ipAddress + " senderIpAddress = "+ senderIpAddress + " targetMac = " + targetMac + " packetReceived ARP Request" + "\n");
				} else if (arp.getOpCode() == ARP.OP_REPLY && targetIpAddress.equals(this.ipAddress)) {
					// System.out.print("Host.java --> HOST IP = " + this.ipAddress + " senderIpAddress = " + senderIpAddress + " targetMac = " + targetMac + " packetReceived ARP Reply" + "\n");
				}

			} else if (ether.getEtherType() == Ethernet.TYPE_IPV4) {

				IPv4 ipv4 = (IPv4) ether.getPayload();
				if(ipv4.getProtocol() == IPv4.PROTOCOL_ICMP) {
					ICMP icmp = (ICMP) ipv4.getPayload();
					Ip4Address targetIpAddress = Ip4Address.valueOf(ipv4.getDestinationAddress());

					if (icmp.getIcmpType() == ICMP.TYPE_ECHO_REQUEST && targetIpAddress.equals(this.ipAddress)) {
						System.out.println("HOST IPv4 = " + this.ip + " packetReceived ICMP Request"+"\n\n\n");
						replyIcmp(ether);
					} else if (icmp.getIcmpType() == ICMP.TYPE_ECHO_REPLY && targetIpAddress.equals(this.ipAddress)) {
						System.out.println("HOST IPv4 = " + this.ip + " packetReceived ICMP Reply"+"\n\n\n");
					}
				}
			}
 
		} else {
			IPacket ipPacket = ether.getPayload();

			if (ipPacket instanceof ARP) {
				ARP arp = (ARP) ether.getPayload();
				Ip4Address targetIpAddress = Ip4Address.valueOf(arp.getTargetProtocolAddress());
				Ip4Address senderIpAddress = Ip4Address.valueOf(arp.getSenderProtocolAddress());
				MacAddress targetMac = MacAddress.valueOf(arp.getTargetHardwareAddress());

				if (arp.getOpCode() == ARP.OP_REQUEST && targetIpAddress.equals(this.ipAddress)) {
					replyArp(ether);
					// if (type == Ethernet.TYPE_QINQ) {
					// 	System.out.print("QINQ Host.java --> HOST IP = " + this.ipAddress + " senderIpAddress = "
					// 			+ senderIpAddress + " targetMac = " + targetMac + " packetReceived ARP Request" + "\n");
					// } else if (type == Ethernet.TYPE_VLAN) {
					// 	System.out.print("VLAN Host.java --> HOST IP = " + this.ipAddress + " senderIpAddress = "
					// 			+ senderIpAddress + " targetMac = " + targetMac + " packetReceived ARP Request" + "\n");
					// }

				} else if (arp.getOpCode() == ARP.OP_REPLY && targetIpAddress.equals(this.ipAddress)) {
					if (type == Ethernet.TYPE_QINQ) {
						System.out.print("QINQ Host.java --> HOST IP = " + this.ipAddress + " senderIpAddress = "
								+ senderIpAddress + " targetMac = " + targetMac + " packetReceived ARP Reply" + "\n");
					} else if (type == Ethernet.TYPE_VLAN) {
						System.out.print("VLAN Host.java --> HOST IP = " + this.ipAddress + " senderIpAddress = "
								+ senderIpAddress + " targetMac = " + targetMac + " packetReceived ARP Reply" + "\n");
					}
				}
			} else if (ipPacket instanceof IPv4) {
				IPv4 ipv4 = (IPv4) ether.getPayload();
				if(ipv4.getProtocol() == IPv4.PROTOCOL_ICMP) {
					ICMP icmp = (ICMP) ipv4.getPayload();
					Ip4Address targetIpAddress = Ip4Address.valueOf(ipv4.getDestinationAddress());

					if (icmp.getIcmpType() == ICMP.TYPE_ECHO_REQUEST && targetIpAddress.equals(this.ipAddress)) {
						if (type == Ethernet.TYPE_QINQ) {
							System.out.print("QINQ Host.java --> HOST IP = " + this.ipAddress
									+ " packetReceived ICMP Request" + " ether.getQinQVID() = "
									+ ether.getQinQVID() + "\n");
						} else if (type == Ethernet.TYPE_VLAN) {
							System.out.print("VLAN Host.java --> HOST IP = " + this.ipAddress
									+ " packetReceived ICMP Request" + " ether.getVlanID() = "
									+ ether.getVlanID() + "\n");
						}
						replyIcmp(ether);
					} else if (icmp.getIcmpType() == ICMP.TYPE_ECHO_REPLY && targetIpAddress.equals(this.ipAddress)) {
						if (type == Ethernet.TYPE_QINQ) {
							System.out.println("QINQ Host.java --> HOST IP = " + this.ipAddress + " packetReceived ICMP Reply");
						} else if (type == Ethernet.TYPE_VLAN) {
							System.out.println("VLAN Host.java --> HOST IP = " + this.ipAddress + " packetReceived ICMP Reply");
						}

					}
				}
			}
		}
	}

	
	
	@Override
	public String toString() {
		return "Host [port=" + port + ", macAddress=" + macAddress + ", ipAddress=" + ipAddress + ", ipv6Address="
				+ ipv6Address + "]";
	}

	private void processIPv6(Ethernet ether) {
		IPv6 ipv6 = (IPv6)ether.getPayload();
		if(ipv6.getNextHeader() == IPv6.PROTOCOL_ICMP6) {
			ICMP6 icmp6Packet = (ICMP6)ipv6.getPayload();
			switch(icmp6Packet.getIcmpType()) {
				case ICMP6.NEIGHBOR_SOLICITATION:
					// System.out.println("HOST IPv6 = " + this.ipv6 + " senderIpAddress = "
					// 		+ Ip6Address.valueOf(ipv6.getSourceAddress()) + " targetMac = " + ether.getDestinationMAC() + " packetReceived NDP Request"
					// 		+ ",vlanid=" + ether.getVlanID());
					replyNdp(ether);
					break;
				case ICMP6.NEIGHBOR_ADVERTISEMENT:
					// System.out.println("HOST IPv6 = " + this.ipv6 + " senderIpAddress = "
					// 		+ Ip6Address.valueOf(ipv6.getSourceAddress()) + " targetMac = " + ether.getDestinationMAC() + " packetReceived NDP Reply"
					// 		+ ",vlanid=" + ether.getVlanID());
					break;
				case ICMP6.ECHO_REQUEST:
					// System.out.println("HOST IPv6 = " + this.ipv6 + " senderIpAddress = "
					// 		+ Ip6Address.valueOf(ipv6.getSourceAddress()) + " targetMac = " + ether.getDestinationMAC() + " packetReceived ICMPv6 Request"
					// 		+ ",vlanid=" + ether.getVlanID());
					replyIcmpv6(ether);
					break;
				case ICMP6.ECHO_REPLY:
					// System.out.println("HOST IPv6 = " + this.ipv6 + " senderIpAddress = "
					// 		+ Ip6Address.valueOf(ipv6.getSourceAddress()) + " targetMac = " + ether.getDestinationMAC() + " packetReceived ICMPv6 Reply"
					// 		+ ",vlanid=" + ether.getVlanID());
					break;
				default:
					break;
				
			}
		}
	}
	
	public static void main(String args[]) {
		Host h1 = new Host("192.168.1.1", "2001:1::1", "a4:23:05:22:33:44");
		Host h2 = new Host("192.168.1.2", "2001:1::2", "a4:23:05:22:33:45");
		PofSwitch pofSwitch = new PofSwitch() {
			@Override
			public void packetReceived(PofSwitchPort port,byte[] pkt) {
				if(port.getId() == 1) {
					sendPacket(getPort(2), pkt);
					return;
				}
				if(port.getId() == 2) {
					sendPacket(getPort(1), pkt);
					return;
				}
			}
		};
		h1.connect(pofSwitch.getPort(1));
		h2.connect(pofSwitch.getPort(2));
		h1.ndp("2001:1::2", (short)10);
	}
	
}
