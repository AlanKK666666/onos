package nnnmc.seanet.topology;

import java.util.List;
import java.util.Map;
import java.util.Set;

import org.jboss.netty.buffer.ChannelBuffer;
import org.jboss.netty.buffer.ChannelBuffers;
import org.onlab.packet.IpAddress;
import org.onlab.packet.MacAddress;
import org.onosproject.isis.controller.IsisMessage;
import org.onosproject.isis.io.isispacket.IsisMessageReader;
import org.onosproject.isis.io.isispacket.pdu.L1L2HelloPdu;
import org.onosproject.isis.io.isispacket.pdu.LsPdu;
import org.onosproject.isis.io.isispacket.tlv.IsExtendedReachability;
import org.onosproject.isis.io.isispacket.tlv.IsReachabilityTlv;
import org.onosproject.isis.io.isispacket.tlv.IsisTlv;
import org.onosproject.isis.io.isispacket.tlv.MetricsOfReachability;
import org.onosproject.isis.io.isispacket.tlv.NeighborForExtendedIs;
import org.onosproject.isis.io.util.IsisUtil;
import org.onosproject.net.ConnectPoint;
import org.onosproject.net.PortNumber;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.google.common.collect.Maps;
import com.google.common.collect.Sets;

import nnnmc.seanet.controller.api.DynamicRoutingEvent;

public class IsisProcess {

	private final Logger log = LoggerFactory.getLogger(getClass());
	private Map<String, Set<LsPdu>> isisL1Db = Maps.newConcurrentMap();
	private Map<String, Set<LsPdu>> isisL2Db = Maps.newConcurrentMap();
	// private Map<String,Set<L1L2HelloPdu>> isisL1L2HelloDb
	// =Maps.newConcurrentMap();
	private Map<ConnectPoint, LinkObject> connectPointLinkMap = Maps.newConcurrentMap();

	public boolean checkIfExtISISDevice(String systemId) {
		// TODO 入参配置的EntryList，检查是否有配置的system-id

		// TODO 后三位匹配是否为vm范围
		if (systemId.startsWith(Const.VM_SYSTEM_ID_PREFIX)) {
			return false;
		}
		return true;
	}

	public ConnectPoint getConnectPoint(LinkObject linkObject, boolean src) {
		String systemId = null;
		int portId = 0;
		if (src) {
			systemId = linkObject.getSrcSystemId();
			portId = linkObject.getSrcPortId();
		} else {
			systemId = linkObject.getDstSystemId();
			portId = linkObject.getDstPortId();
		}
		if (!checkIfExtISISDevice(systemId)) {
			for (ConnectPoint connectPoint : connectPointLinkMap.keySet()) {
				LinkObject compareLinkObject = connectPointLinkMap.get(connectPoint);
				if (LinkObject.checkIfSameSrcAndDstSystemId(linkObject, compareLinkObject)) {
					return connectPoint;
				}
			}
		}
		return new ConnectPoint(new ExternalRouter(systemId).getDeviceId(), PortNumber.portNumber(portId));
	}

	// 替换Systemid最后位置为00 0000.0000.0002.09 -> 0000.0000.0002.00
	private String systemIdReplaceZero(String systemId) {
		String sysByte[] = systemId.split("\\.");
		String replacedSystemId = "";
		for (int i = 0; i < sysByte.length - 1; i++) {
			if (i == sysByte.length - 2) {
				replacedSystemId = replacedSystemId + sysByte[i];
			} else {
				replacedSystemId = replacedSystemId + sysByte[i] + ".";
			}
		}
		replacedSystemId = replacedSystemId + ".00";
		return replacedSystemId;
	}

	// 剔除Systemid最后一个点之后的数值 0000.0000.0002.09 -> 0000.0000.0002
	public String subSystemId(String sysid) {
		String sysByte[] = sysid.split("\\.");
		String subSystemId = "";
		for (int i = 0; i < sysByte.length - 1; i++) {
			if (i == sysByte.length - 2) {
				subSystemId = subSystemId + sysByte[i];
			} else {
				subSystemId = subSystemId + sysByte[i] + ".";
			}
		}
		return subSystemId;
	}

	public void setRouterAndLinkFromISIS(Set<String> isisDeviceSet, Set<LinkObject> isisLinkSet) {
		// 遍历isisL1Db
		for (String systemId : isisL1Db.keySet()) {
			String systemIdWithZeroEnd = systemIdReplaceZero(systemId);
			isisDeviceSet.add(systemIdWithZeroEnd);

			Set<LsPdu> lsPduSet = isisL1Db.get(systemId);
//			log.info("setRouterAndLinkFromISIS, systemId={}, systemIdWithZeroEnd={}, isisL1Db.get(systemId)={}"
//					, systemId, systemIdWithZeroEnd, lsPduSet);
			for (LsPdu lsPdu : lsPduSet) {
				for (IsisTlv isisTlv : lsPdu.getisisTlvList()) {
					if (isisTlv instanceof IsExtendedReachability) {
						IsExtendedReachability isExtendedReachability = (IsExtendedReachability) isisTlv;
						List<NeighborForExtendedIs> neighbours = isExtendedReachability.neighbours();
						for (NeighborForExtendedIs neighborForExtendedIs : neighbours) {
							String neighborSystemId = systemIdReplaceZero(neighborForExtendedIs.neighborId());
							if (!neighborSystemId.equals(systemIdWithZeroEnd)) {
								String srcSystemId = systemIdWithZeroEnd;
								String dstSystemId = neighborSystemId;
								int hashCode = srcSystemId.hashCode() + dstSystemId.hashCode();
								hashCode = Math.abs(hashCode % 10000);
								int srcPortId = hashCode;
								int dstPortId = hashCode;
								isisLinkSet.add(new LinkObject(srcSystemId, dstSystemId, srcPortId, dstPortId));
							}
						}
					} else if (isisTlv instanceof IsReachabilityTlv) {
						IsReachabilityTlv isReachabilityTlv = (IsReachabilityTlv) isisTlv;
						List<MetricsOfReachability> metricsOfReachabilityList = isReachabilityTlv
								.getMetricsOfReachabilities();
						for (MetricsOfReachability metricsOfReachability : metricsOfReachabilityList) {
							String neighborSystemId = systemIdReplaceZero(metricsOfReachability.neighborId());
							if (!neighborSystemId.equals(systemIdWithZeroEnd)) {
								String srcSystemId = systemIdWithZeroEnd;
								String dstSystemId = neighborSystemId;
								int hashCode = srcSystemId.hashCode() + dstSystemId.hashCode();
								hashCode = Math.abs(hashCode % 10000);
								int srcPortId = hashCode;
								int dstPortId = hashCode;
								isisLinkSet.add(new LinkObject(srcSystemId, dstSystemId, srcPortId, dstPortId));
							}
						}
					}
				}
			}
		}
		log.info("isisDeviceSet  " + isisDeviceSet);
		log.info("isisLinkSet  " + isisLinkSet);
	}

	public void processISISPacket(DynamicRoutingEvent event, ConnectPoint connectPoint, byte[] packetBytes) {
		try {
			ChannelBuffer isisDataBuffer = ChannelBuffers.wrappedBuffer(packetBytes);
			IsisMessageReader isisMessageReader = new IsisMessageReader();
			IsisMessage isisMessage = isisMessageReader.readFromBuffer(isisDataBuffer);
			log.info("device {} recieve isis packet from port {}, type: {}", connectPoint.deviceId(),
					connectPoint.port(), isisMessage.isisPduType());
			switch (isisMessage.isisPduType()) {
			case L1HELLOPDU:
			case L2HELLOPDU:
				L1L2HelloPdu l1l2HelloPdu = (L1L2HelloPdu) isisMessage;
				// TODO 未考虑链路变化情况
				LinkObject linkObject = connectPointLinkMap.get(connectPoint);
				String systemId = l1l2HelloPdu.sourceId() + ".00";
				if (linkObject != null) {
					if (linkObject.getSrcSystemId().equals(systemId)) {
						return;
					}
					if (linkObject.getDstSystemId() == null) {
						linkObject.setDstSystemId(systemId);
					}
				} else {
					LinkObject newLinkObject = new LinkObject();
					newLinkObject.setSrcSystemId(systemId);
					connectPointLinkMap.put(connectPoint, newLinkObject);
				}
				break;
			case P2PHELLOPDU:
//	                processP2pHelloPduMessage(isisMessage, channel);
				break;
			case L1LSPDU:
				LsPdu l1LsPdu = (LsPdu) isisMessage;
				String l1SystemId = IsisUtil.removeTailingZeros(l1LsPdu.lspId());
				Set<LsPdu> l1LsPduSet = isisL1Db.get(l1SystemId);
				if (l1LsPduSet != null) {
					l1LsPduSet.add(l1LsPdu);
				} else {
					l1LsPduSet = Sets.newConcurrentHashSet();
					l1LsPduSet.add(l1LsPdu);
					isisL1Db.put(l1SystemId, l1LsPduSet);
				}
				break;
			case L2LSPDU:
				LsPdu l2LsPdu = (LsPdu) isisMessage;
				String l2SystemId = IsisUtil.removeTailingZeros(l2LsPdu.lspId());
				Set<LsPdu> l2LsPduSet = isisL2Db.get(l2SystemId);
				if (l2LsPduSet != null) {
					l2LsPduSet.add(l2LsPdu);
				} else {
					l2LsPduSet = Sets.newConcurrentHashSet();
					l2LsPduSet.add(l2LsPdu);
					isisL2Db.put(l2SystemId, l2LsPduSet);
				}
				break;
			case L1CSNP:
			case L2CSNP:
//	                processCsnPduMessage(isisMessage, channel);
				break;
			case L1PSNP:
			case L2PSNP:
//	                processPsnPduMessage(isisMessage, channel);
				break;
			default:
				log.debug("Unknown isis packet to process...!!!");
				break;
			}
		} catch (Exception e) {
			log.error("process isis error:" + e.getMessage());
		}
	}

	public Map<String, Set<LsPdu>> getisisL1Db() {
		return isisL1Db;
	}

	public Map<String, Set<LsPdu>> getisisL2Db() {
		return isisL2Db;
	}
}
