package nnnmc.seanet.topology;

import java.util.List;
import java.util.Map;
import java.util.Set;

import org.jboss.netty.buffer.ChannelBuffer;
import org.jboss.netty.buffer.ChannelBuffers;
import org.onlab.packet.IpAddress;
import org.onosproject.net.ConnectPoint;
import org.onosproject.net.DeviceId;
import org.onosproject.net.PortNumber;
import org.onosproject.ospf.controller.OspfLsa;
import org.onosproject.ospf.controller.OspfMessage;
import org.onosproject.ospf.controller.OspfV3Lsa;
import org.onosproject.ospf.protocol.lsa.LsaHeader;
import org.onosproject.ospf.protocolV3.lsa.LsaHeaderV3;
import org.onosproject.ospf.protocolV3.lsa.subtypes.OspfLsaLinkV3;
import org.onosproject.ospf.protocolV3.lsa.types.RouterLsaV3;
import org.onosproject.ospf.protocolV3.ospfpacket.OspfMessageReaderV3;
import org.onosproject.ospf.protocolV3.ospfpacket.OspfPacketHeaderV3;
import org.onosproject.ospf.protocolV3.ospfpacket.types.HelloPacketV3;
import org.onosproject.ospf.protocolV3.ospfpacket.types.LsUpdateV3;
import org.onosproject.ospf.protocolV3.util.OspfParametersV3;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.google.common.collect.Maps;
import com.google.common.collect.Sets;

import nnnmc.seanet.controller.api.DynamicRoutingEvent;

public class Ospfv3Process {
	private final static int LSA_LINK_TYPE_P2P = 1;
	private final static int LSA_LINK_TYPE_TRANSIT_NET = 2;
	
	private final Logger log = LoggerFactory.getLogger(getClass());
	private Map<IpAddress, Set<OspfV3Lsa>> ospfv3LsaMap = Maps.newConcurrentMap();
	
	//routerId和pof设备的deviceId
	private Map<IpAddress, DeviceId> ospfv3RouterIdDeviceIdMap = Maps.newConcurrentMap(); 
	
	public boolean checkIfExtOSPFv3Device(String routerId) {
		//TODO 入参配置的EntryList，检查是否有配置的router-id
		
	    //查询是否匹配默认的生成规则
		for(int index = 0; index < Const.VM_NUM; index++) {
			String internalDeviceRouterId = Const.VM_IP_PREFIX + (index+2);
			if(internalDeviceRouterId.equals(routerId)) {
				return false;
			}
		}
		return true;
	}
	
	public ConnectPoint getSrcConnectPointByLinkObject(LinkObject linkObject) {
		ConnectPoint src = null;
		DeviceId deviceId = ospfv3RouterIdDeviceIdMap.get(linkObject.getSrcRouter());
		if(deviceId != null) {
			src = new ConnectPoint(deviceId, PortNumber.portNumber(linkObject.getSrcPortId()-3));
		} else {
			src = new ConnectPoint(new ExternalRouter(linkObject.getSrcRouter().toString()).getDeviceId(), PortNumber.portNumber(linkObject.getSrcPortId()));
		}
		return src;
	}
	
	public ConnectPoint getDstConnectPointByLinkObject(LinkObject linkObject) {
		ConnectPoint dst = null;
		DeviceId deviceId = ospfv3RouterIdDeviceIdMap.get(linkObject.getDstRouter());
		if(deviceId != null) {
			dst = new ConnectPoint(deviceId, PortNumber.portNumber(linkObject.getDstPortId()-3));
		} else {
			dst = new ConnectPoint(new ExternalRouter(linkObject.getDstRouter().toString()).getDeviceId(), PortNumber.portNumber(linkObject.getDstPortId()));
		}
		return dst;
	}
	
	public void setRouterAndLinkFromOspfv3(Set<IpAddress> ospfv3DeviceSet, Set<LinkObject> ospfv3LinkSet) {
		for(IpAddress routerId : ospfv3LsaMap.keySet()) {
			ospfv3DeviceSet.add(routerId);
			Set<OspfV3Lsa> ospfv3LsaSet = ospfv3LsaMap.get(routerId);
			if(ospfv3LsaSet != null) {
				for(OspfV3Lsa ospfv3Lsa : ospfv3LsaSet) {
					switch (ospfv3Lsa.getOspfV3LsaType()) {
					case ROUTER:
						RouterLsaV3 routerLsav3 = (RouterLsaV3) ospfv3Lsa;
						List<OspfLsaLinkV3> ospfLsaLinkv3List = routerLsav3.routerLink();
						for(OspfLsaLinkV3 ospfLsaLinkv3 : ospfLsaLinkv3List) {
							if(ospfLsaLinkv3.getLinkType() == LSA_LINK_TYPE_P2P
									|| ospfLsaLinkv3.getLinkType() == LSA_LINK_TYPE_TRANSIT_NET) {
								if(!routerId.equals(ospfLsaLinkv3.getNeighborRouterId())) {
									IpAddress srcRouter = routerId;
									IpAddress dstRouter = ospfLsaLinkv3.getNeighborRouterId();
									int srcPort = ospfLsaLinkv3.getInterfaceId();
									int dstPort = ospfLsaLinkv3.getNeighborInterfaceId();
									ospfv3LinkSet.add(new LinkObject(srcRouter, dstRouter, srcPort, dstPort));
								}
							}
						}
						break;
					default:
						break;
					}
				}
			}
		}
	}
	
	public void processOspfv3Packet(DynamicRoutingEvent event, ConnectPoint connectPoint, byte[] packetBytes) {
		log.info("processOspfv3Packet");
		try {
			ChannelBuffer ospfv3DataBuffer = ChannelBuffers.wrappedBuffer(packetBytes);	
			OspfMessageReaderV3 ospfMessageReaderv3 = new OspfMessageReaderV3();
			OspfMessage ospfMessage = ospfMessageReaderv3.readFromBuffer(ospfv3DataBuffer);
			log.info("processOspfv3Packet, device {} recieve ospf packet from port {}, type: {}", connectPoint.deviceId(), connectPoint.port(), ospfMessage.ospfMessageType());
			switch(ospfMessage.ospfMessageType().value()) {
				case OspfParametersV3.HELLO:
					switch(event.type()) {
						case PACKET_SENT:
							HelloPacketV3 helloPacketv3 = (HelloPacketV3) ospfMessage;
							ospfv3RouterIdDeviceIdMap.put(helloPacketv3.routerId(), connectPoint.deviceId());
							log.info("ospfv3RouterIdDeviceIdMap={}", ospfv3RouterIdDeviceIdMap);
							break;
						default:
							break;
					}
					break;
				case OspfParametersV3.DD:
					break;
				case OspfParametersV3.LSREQUEST:
					break;
				case OspfParametersV3.LSUPDATE:
					LsUpdateV3 lsUpdatev3 = (LsUpdateV3) ospfMessage;
					if(lsUpdatev3.noLsa() != 0) {
						List<OspfV3Lsa> ospfv3LsaList = lsUpdatev3.getLsaList();
						for(OspfV3Lsa ospfv3Lsa : ospfv3LsaList) {
							LsaHeaderV3 lsaHeaderv3 = (LsaHeaderV3) ospfv3Lsa;
							Set<OspfV3Lsa> ospfv3LsaSet = ospfv3LsaMap.get(lsaHeaderv3.advertisingRouter());
							if(ospfv3LsaSet != null) {
								ospfv3LsaSet.add(ospfv3Lsa);
							} else {
								ospfv3LsaSet = Sets.newConcurrentHashSet();
								ospfv3LsaSet.add(ospfv3Lsa);
								ospfv3LsaMap.put(lsaHeaderv3.advertisingRouter(), ospfv3LsaSet);
							}
						}
					}
					log.info("recieve ospf lsUpdate, packet = {}", lsUpdatev3);
					break;
				case OspfParametersV3.LSACK:
					break;
				default:
					break;
			}
			
		} catch (Exception e) {
			log.error("processOspfv3Packet, process ospf error:" + e.toString());
			log.error(e.getMessage(), e);
		}
	}
	
	public Map<IpAddress, Set<OspfV3Lsa>> getOspfv3LsaMap() {
		return ospfv3LsaMap;
	}
}
