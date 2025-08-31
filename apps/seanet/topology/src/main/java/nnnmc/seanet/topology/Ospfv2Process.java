package nnnmc.seanet.topology;

import java.util.List;
import java.util.Map;
import java.util.Set;

import org.jboss.netty.buffer.ChannelBuffer;
import org.jboss.netty.buffer.ChannelBuffers;
import org.onlab.packet.Ip4Address;
import org.onlab.packet.IpAddress;
import org.onosproject.net.ConnectPoint;
import org.onosproject.ospf.controller.OspfLsa;
import org.onosproject.ospf.controller.OspfLsaType;
import org.onosproject.ospf.controller.OspfMessage;
import org.onosproject.ospf.protocol.lsa.LsaHeader;
import org.onosproject.ospf.protocol.lsa.subtypes.OspfLsaLink;
import org.onosproject.ospf.protocol.lsa.types.NetworkLsa;
import org.onosproject.ospf.protocol.lsa.types.RouterLsa;
import org.onosproject.ospf.protocol.ospfpacket.OspfMessageReader;
import org.onosproject.ospf.protocol.ospfpacket.types.DdPacket;
import org.onosproject.ospf.protocol.ospfpacket.types.LsAcknowledge;
import org.onosproject.ospf.protocol.ospfpacket.types.LsRequest;
import org.onosproject.ospf.protocol.ospfpacket.types.LsUpdate;
import org.onosproject.ospf.protocol.util.OspfParameters;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.google.common.collect.Maps;
import com.google.common.collect.Sets;

public class Ospfv2Process {
	private final Logger log = LoggerFactory.getLogger(getClass());
	private Map<IpAddress, Set<OspfLsa>> lsaMap = Maps.newConcurrentMap();
	
	public boolean checkIfExtOSPFv2Device(String routerId) {
		//TODO 入参配置的EntryList，检查是否有配置的router-id
		
		//查询是否匹配默认的生成规则
//		for(int index = 0; index < Const.VM_NUM; index++) {
//			String internalDeviceRouterId = Const.VM_IP_PREFIX + (index+2);
//			if(internalDeviceRouterId.equals(routerId)) {
//				return false;
//			}
//		}
		if(routerId.contains(Const.VM_IP_PREFIX)) {
			return false;
		}
		return true;
	}
	
	public void setRouterAndLinkFromOspfv2(Set<IpAddress> drDeviceSet, Set<LinkObject> drLinkSet) {
		//遍历ospfv2的LSA协议用于拓扑构建
		for(IpAddress routerId : lsaMap.keySet()) {
			drDeviceSet.add(routerId);
			Set<OspfLsa> ospfLsaSet = lsaMap.get(routerId);
			if(ospfLsaSet != null) {
				for(OspfLsa ospfLsa : ospfLsaSet) {
					switch(ospfLsa.getOspfLsaType()) {
					case ROUTER:
						RouterLsa routerLsa = (RouterLsa) ospfLsa;
						List<OspfLsaLink> ospfLsaLinkList = routerLsa.routerLink();
						for(OspfLsaLink ospfLsaLink : ospfLsaLinkList) {
							//point to point 类型
							if(ospfLsaLink.linkType() == 1) {
								IpAddress srcRouter = routerId;
								IpAddress dstRouter = IpAddress.valueOf(ospfLsaLink.linkId());
								IpAddress srcIp = IpAddress.valueOf(ospfLsaLink.linkData());
								IpAddress dstIp = getDstIpForPointToPointNet(srcRouter, dstRouter);
								if(srcRouter != null && dstRouter != null
										&& srcIp != null && dstIp != null) {
									drLinkSet.add(new LinkObject(srcRouter, dstRouter, srcIp, dstIp));
								}
							}
						}
						break;
					case NETWORK:
						//接口默认配置为广播网，目前考虑仅两台设备互联接入的场景
						NetworkLsa networkLsa = (NetworkLsa) ospfLsa;
						List<Ip4Address> attachedRouterList = networkLsa.attachedRouters();
						for(Ip4Address attachedRouter : attachedRouterList) {
							if(!attachedRouter.equals(routerId)) {
								IpAddress srcRouter = routerId;
								IpAddress dstRouter = attachedRouter;
								IpAddress srcIp = IpAddress.valueOf(networkLsa.linkStateId());
								IpAddress dstIp = getDstIpForBroadcastingNet(srcRouter, dstRouter, srcIp);
								if(srcRouter != null && dstRouter != null
										&& srcIp != null && dstIp != null) {
									drLinkSet.add(new LinkObject(srcRouter, dstRouter, srcIp, dstIp));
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
	
	private IpAddress getDstIpForBroadcastingNet(IpAddress srcRouter, IpAddress dstRouter, IpAddress srcIp) {
		Set<OspfLsa> dstRouterOspfLsaSet = lsaMap.get(dstRouter);
		if(dstRouterOspfLsaSet != null) {
			for(OspfLsa dstRouterOspfLsa : dstRouterOspfLsaSet) {
				if(dstRouterOspfLsa.getOspfLsaType().equals(OspfLsaType.ROUTER)) {
					RouterLsa routerLsa = (RouterLsa) dstRouterOspfLsa;
					List<OspfLsaLink> ospfLsaLinkList = routerLsa.routerLink();
					for(OspfLsaLink ospfLsaLink : ospfLsaLinkList) {
						if(ospfLsaLink.linkType() == 2) {
							if(ospfLsaLink.linkId().equals(srcIp.toString())) {
								return IpAddress.valueOf(ospfLsaLink.linkData());
							}
						}
					}
				}
			}
		}
		return null;
	}
	
	private IpAddress getDstIpForPointToPointNet(IpAddress srcRouter, IpAddress dstRouter) {
		Set<OspfLsa> dstRouterOspfLsaSet = lsaMap.get(dstRouter);
		if(dstRouterOspfLsaSet != null) {
			for(OspfLsa dstRouterOspfLsa : dstRouterOspfLsaSet) {
				if(dstRouterOspfLsa.getOspfLsaType().equals(OspfLsaType.ROUTER)) {
					RouterLsa routerLsa = (RouterLsa) dstRouterOspfLsa;
					List<OspfLsaLink> ospfLsaLinkList = routerLsa.routerLink();
					for(OspfLsaLink ospfLsaLink : ospfLsaLinkList) {
						if(ospfLsaLink.linkType() == 1) {
							if(ospfLsaLink.linkId().equals(srcRouter.toString())) {
								return IpAddress.valueOf(ospfLsaLink.linkData());
							}
						}
					}
				}
			}
		}
		return null;
	}
	
	public void processOspfPacket(ConnectPoint connectPoint, byte[] packetBytes) {
		try {
			ChannelBuffer ospfDataBuffer = ChannelBuffers.wrappedBuffer(packetBytes);	
			OspfMessageReader ospfMessageReader = new OspfMessageReader();
			OspfMessage ospfMessage = ospfMessageReader.readFromBuffer(ospfDataBuffer);
			log.info("device {} recieve ospf packet from port {}, type: {}", connectPoint.deviceId(), connectPoint.port(), ospfMessage.ospfMessageType());
			switch (ospfMessage.ospfMessageType().value()) {
				case OspfParameters.HELLO:
//					HelloPacket helloPacket = (HelloPacket) ospfMessage;
//					Ip4Address routerId = helloPacket.routerId();
//					List<Ip4Address> neighborAddressList = helloPacket.neighborAddress();
//					StringBuffer adresses = new StringBuffer();
//					for(Ip4Address address : neighborAddressList) {
//						adresses.append(address);
//						adresses.append(",");
//					}
//					log.info("router {} port {} has {} neighbor(s), neighbor(s) : {}", routerId, connectPoint.port(), neighborAddressList.size(), adresses.toString());
					break;
				case OspfParameters.DD:
					DdPacket ddPacket = (DdPacket) ospfMessage;
					log.info("recieve ospf DdPacket, packet = {}", ddPacket);
					break;
				case OspfParameters.LSREQUEST:
					LsRequest lsRequest = (LsRequest) ospfMessage;
					log.info("recieve ospf LsRequest, packet = {}", lsRequest);
					break;
				case OspfParameters.LSUPDATE:
					LsUpdate lsUpdate = (LsUpdate) ospfMessage;
					if(lsUpdate.noLsa() != 0) {
						List<OspfLsa> ospfLsaList = lsUpdate.getLsaList();
						for(OspfLsa ospfLsa : ospfLsaList) {
							LsaHeader lsaHeader = (LsaHeader) ospfLsa;
							Set<OspfLsa> ospfLsaSet = lsaMap.get(lsaHeader.advertisingRouter());
							if(ospfLsaSet != null) {
								ospfLsaSet.add(ospfLsa);
							} else {
								ospfLsaSet = Sets.newConcurrentHashSet();
								ospfLsaSet.add(ospfLsa);
								lsaMap.put(lsaHeader.advertisingRouter(), ospfLsaSet);
							}
						}
					}
					log.info("recieve ospf lsUpdate, packet = {}", lsUpdate);
					break;
				case OspfParameters.LSACK:
					LsAcknowledge lsAcknowledge = (LsAcknowledge) ospfMessage;
					log.info("recieve ospf lsAcknowledge, packet = {}", lsAcknowledge);
					break;
				default:
					break;
			}
		} catch (Exception e) {
			log.error("process ospf error:" + e.getMessage());
		}
	}
	
	public Map<IpAddress, Set<OspfLsa>> getLsaMap() {
		return lsaMap;
	}
}
