package nnnmc.seanet.controller.api;

import java.util.Collection;
import java.util.Optional;


import org.onlab.packet.IpAddress;
import org.onosproject.net.DeviceId;


public interface RibService{
	
	Collection<RibEntry> getRouteTableList();
	Collection<RibEntry> getRouteTableList(DeviceId deviceId);

	void addListener(RibListener listener);
	void removeListener(RibListener listener);
	
	Optional<RibEntry> longestPrefixMatch(DeviceId deviceId,IpAddress ip);
	
	public void updateRibEntry(RibEntry ribEntry);
	public void deleteRibEntry(RibEntry ribEntry);
	public void update(Collection<RibEntry> entries);
}
