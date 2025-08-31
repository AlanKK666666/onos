package nnnmc.seanet.controller.idprouting.impl;

import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArraySet;
import org.onosproject.net.DeviceId;

public class SeadpPacketInfoCache {

	private Map<DeviceId, Map<Integer, SeadpPacketInfo>> map = new ConcurrentHashMap<DeviceId, Map<Integer, SeadpPacketInfo>>();

	public SeadpPacketInfoCache() {
	}

	public synchronized void add(SeadpPacketInfo packetInfo) {
		if (packetInfo != null) {
			DeviceId deviceId = packetInfo.getDeviceId();
			Map<Integer, SeadpPacketInfo> packetInfoMap = map.get(deviceId);
			if (packetInfoMap == null) {
				packetInfoMap = new ConcurrentHashMap<Integer, SeadpPacketInfo>();
				packetInfoMap.put(packetInfo.getRequestId(), packetInfo);
				map.put(deviceId, packetInfoMap);
			} else {
				packetInfoMap.put(packetInfo.getRequestId(), packetInfo);
			}
		}
	}

	public synchronized void remove(SeadpPacketInfo packetInfo) {
		if (packetInfo != null) {
			DeviceId deviceId = packetInfo.getDeviceId();
			Map<Integer, SeadpPacketInfo> packetInfoMap = map.get(deviceId);
			if ((packetInfoMap == null) || (packetInfoMap.size() == 0)) {
				return;
			}

			if (packetInfoMap.containsKey(packetInfo.getRequestId())) {
				packetInfoMap.remove(packetInfo.getRequestId());
			}

		}
	}

	public synchronized int size(DeviceId deviceId) {

		Map<Integer, SeadpPacketInfo> packetInfoMap = map.get(deviceId);
		if ((packetInfoMap == null) || (packetInfoMap.size() == 0)) {
			return 0;
		}

		return packetInfoMap.size();
	}

	public synchronized void clear() {
		map.clear();
	}

	public synchronized boolean isEmpty() {
		return map.isEmpty();
	}

	public synchronized boolean contains(SeadpPacketInfo packetInfo) {
		if (packetInfo == null) {
			return false;
		}

		DeviceId deviceId = packetInfo.getDeviceId();
		Map<Integer, SeadpPacketInfo> packetInfoMap = map.get(deviceId);

		if ((packetInfoMap == null) || (packetInfoMap.size() == 0)) {
			return false;
		}

		return packetInfoMap.containsKey(packetInfo.getRequestId());
	}

	public synchronized boolean contrains(SeadpPacketInfoCache seadpPacketInfoCache, DeviceId deviceId) {
		if (seadpPacketInfoCache == null) {
			return false;
		}

		Map<Integer, SeadpPacketInfo> packetInfoMap = map.get(deviceId);

		if ((packetInfoMap == null) || (packetInfoMap.size() == 0)) {
			return false;
		}

		for (SeadpPacketInfo seadpPacketInfo : packetInfoMap.values()) {
			if (seadpPacketInfo.getDeviceId().equals(deviceId)) {
				if (!seadpPacketInfoCache.contains(seadpPacketInfo)) {
					return false;
				}
			}
		}
		return true;
	}

	public synchronized Set<SeadpPacketInfo> remove(DeviceId deviceId) {
		Set<SeadpPacketInfo> removeSet = new CopyOnWriteArraySet<>();

		Map<Integer, SeadpPacketInfo> packetInfoMap = map.get(deviceId);
		if ((packetInfoMap == null) || (packetInfoMap.size() == 0)) {
			return null;
		}

		for (SeadpPacketInfo seadpPacketInfo : packetInfoMap.values()) {
			removeSet.add(seadpPacketInfo);
		}
		map.remove(deviceId, packetInfoMap);

		return removeSet;
	}

	public synchronized Set<SeadpPacketInfo> getFlowRuleSet() {

		Set<DeviceId> deviceIdSet = map.keySet();
		Set<SeadpPacketInfo> packetInfoSet = new CopyOnWriteArraySet<>();

		for (DeviceId deviceId : deviceIdSet) {
			Map<Integer, SeadpPacketInfo> packetInfoMap = map.get(deviceId);
			if ((packetInfoMap != null) && (packetInfoMap.size() != 0)) {
				for (SeadpPacketInfo packetInfo : packetInfoMap.values()) {
					packetInfoSet.add(packetInfo);
				}
			}
		}

		return packetInfoSet;
	}

	public synchronized SeadpPacketInfo getSeadpPacketInfoByRequestId(DeviceId deviceId, Integer requestId) {

		Map<Integer, SeadpPacketInfo> packetInfoMap = map.get(deviceId);
		if ((packetInfoMap == null) || (packetInfoMap.size() == 0)) {
			return null;
		}

		return packetInfoMap.get(requestId);
	}

}
