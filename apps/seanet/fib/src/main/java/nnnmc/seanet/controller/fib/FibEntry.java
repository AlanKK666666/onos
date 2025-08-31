package nnnmc.seanet.controller.fib;

import org.onosproject.net.DeviceId;

/**
 * Represents fib entry
 */
public class FibEntry implements Comparable<FibEntry> {
	
	private int tableId=-1;
	private int entryId=-1;
	private DeviceId deviceId;
	private String selector;
	private String treatment ;

	public FibEntry(int tableId, int entryId, DeviceId deviceId, String selector, String treatment) {
		super();
		this.tableId = tableId;
		this.entryId = entryId;
		this.deviceId = deviceId;
		this.selector = selector;
		this.treatment = treatment;
	}



	public int getTableId() {
		return tableId;
	}



	public void setTableId(int tableId) {
		this.tableId = tableId;
	}



	public DeviceId getDeviceId() {
		return deviceId;
	}



	public void setDeviceId(DeviceId deviceId) {
		this.deviceId = deviceId;
	}



	public int getEntryId() {
		return entryId;
	}



	public void setEntryId(int entryId) {
		this.entryId = entryId;
	}



	public String getSelector() {
		return selector;
	}



	public void setSelector(String selector) {
		this.selector = selector;
	}



	public String getTreatment() {
		return treatment;
	}



	public void setTreatment(String treatment) {
		this.treatment = treatment;
	}







	@Override
	public String toString() {
		StringBuilder builder = new StringBuilder();
		builder.append("FibEntry [tableId=");
		builder.append(tableId);
		builder.append(", entryId=");
		builder.append(entryId);
		builder.append(", deviceId=");
		builder.append(deviceId);
		builder.append(", selector=");
		builder.append(selector);
		builder.append(", treatment=");
		builder.append(treatment);
		builder.append("]");
		return builder.toString();
	}



	@Override
	public int hashCode() {
		final int prime = 31;
		int result = 1;
		result = prime * result + ((deviceId == null) ? 0 : deviceId.hashCode());
		result = prime * result + entryId;
		result = prime * result + ((selector == null) ? 0 : selector.hashCode());
		result = prime * result + tableId;
		result = prime * result + ((treatment == null) ? 0 : treatment.hashCode());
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
		FibEntry other = (FibEntry) obj;
		if (deviceId == null) {
			if (other.deviceId != null)
				return false;
		} else if (!deviceId.equals(other.deviceId))
			return false;
		if (entryId != other.entryId)
			return false;
		if (selector == null) {
			if (other.selector != null)
				return false;
		} else if (!selector.equals(other.selector))
			return false;
		if (tableId != other.tableId)
			return false;
		if (treatment == null) {
			if (other.treatment != null)
				return false;
		} else if (!treatment.equals(other.treatment))
			return false;
		return true;
	}



	@Override
	public int compareTo(FibEntry o) {
		if(o==null){
			return 1;
		}
		return this.hashCode()-o.hashCode();
	}

}
