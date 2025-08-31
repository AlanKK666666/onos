package nnnmc.seanet.topology;

import org.onlab.packet.IpAddress;

public class LinkObject {
	private IpAddress srcRouter;
	private IpAddress dstRouter;
	private IpAddress srcIp;
	private IpAddress dstIp;
	private int srcPortId;
	private int dstPortId;
	private String srcSystemId;
	private String dstSystemId;
	
	public LinkObject(IpAddress srcRouter, IpAddress dstRouter, IpAddress srcIp, IpAddress dstIp) {
		this.srcRouter = srcRouter;
		this.dstRouter = dstRouter;
		this.srcIp = srcIp;
		this.dstIp = dstIp;
	}
	
	public LinkObject(IpAddress srcRouter, IpAddress dstRouter, int srcPortId, int dstPortId) {
		this.srcRouter = srcRouter;
		this.dstRouter = dstRouter;
		this.srcPortId = srcPortId;
		this.dstPortId = dstPortId;
	}
	
	public LinkObject(String srcSystemId, String dstSystemId, int srcPortId, int dstPortId) {
		this.srcPortId = srcPortId;
		this.dstPortId = dstPortId;
		this.srcSystemId = srcSystemId;
		this.dstSystemId = dstSystemId;
	}

	public LinkObject() {
	}

	public IpAddress getSrcRouter() {
		return srcRouter;
	}

	public void setSrcRouter(IpAddress srcRouter) {
		this.srcRouter = srcRouter;
	}

	public IpAddress getDstRouter() {
		return dstRouter;
	}

	public void setDstRouter(IpAddress dstRouter) {
		this.dstRouter = dstRouter;
	}

	public IpAddress getSrcIp() {
		return srcIp;
	}

	public void setSrcIp(IpAddress srcIp) {
		this.srcIp = srcIp;
	}

	public IpAddress getDstIp() {
		return dstIp;
	}

	public void setDstIp(IpAddress dstIp) {
		this.dstIp = dstIp;
	}
	
	public int getSrcPortId() {
		return srcPortId;
	}

	public void setSrcPortId(int srcPortId) {
		this.srcPortId = srcPortId;
	}

	public int getDstPortId() {
		return dstPortId;
	}

	public void setDstPortId(int dstPortId) {
		this.dstPortId = dstPortId;
	}

	public String getSrcSystemId() {
		return srcSystemId;
	}

	public void setSrcSystemId(String srcSystemId) {
		this.srcSystemId = srcSystemId;
	}

	public String getDstSystemId() {
		return dstSystemId;
	}

	public void setDstSystemId(String dstSystemId) {
		this.dstSystemId = dstSystemId;
	}

	@Override
	public String toString() {
		return "LinkObject [srcRouter=" + srcRouter + ", dstRouter=" + dstRouter + ", srcIp=" + srcIp + ", dstIp="
				+ dstIp + ", srcPortId=" + srcPortId + ", dstPortId=" + dstPortId + ", srcSystemId=" + srcSystemId
				+ ", dstSystemId=" + dstSystemId + "]";
	}

	@Override
	public int hashCode() {
		final int prime = 31;
		int result = 1;
		result = prime * result + ((dstIp == null) ? 0 : dstIp.hashCode());
		result = prime * result + dstPortId;
		result = prime * result + ((dstRouter == null) ? 0 : dstRouter.hashCode());
		result = prime * result + ((dstSystemId == null) ? 0 : dstSystemId.hashCode());
		result = prime * result + ((srcIp == null) ? 0 : srcIp.hashCode());
		result = prime * result + srcPortId;
		result = prime * result + ((srcRouter == null) ? 0 : srcRouter.hashCode());
		result = prime * result + ((srcSystemId == null) ? 0 : srcSystemId.hashCode());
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
		LinkObject other = (LinkObject) obj;
		if (dstIp == null) {
			if (other.dstIp != null)
				return false;
		} else if (!dstIp.equals(other.dstIp))
			return false;
		if (dstPortId != other.dstPortId)
			return false;
		if (dstRouter == null) {
			if (other.dstRouter != null)
				return false;
		} else if (!dstRouter.equals(other.dstRouter))
			return false;
		if (dstSystemId == null) {
			if (other.dstSystemId != null)
				return false;
		} else if (!dstSystemId.equals(other.dstSystemId))
			return false;
		if (srcIp == null) {
			if (other.srcIp != null)
				return false;
		} else if (!srcIp.equals(other.srcIp))
			return false;
		if (srcPortId != other.srcPortId)
			return false;
		if (srcRouter == null) {
			if (other.srcRouter != null)
				return false;
		} else if (!srcRouter.equals(other.srcRouter))
			return false;
		if (srcSystemId == null) {
			if (other.srcSystemId != null)
				return false;
		} else if (!srcSystemId.equals(other.srcSystemId))
			return false;
		return true;
	}
	
	public static boolean checkIfSameSrcAndDstSystemId(LinkObject linkObject1, LinkObject linkObject2) {
		if(linkObject1.getSrcSystemId() != null &&
				linkObject1.getDstSystemId() != null &&
				linkObject2.getSrcSystemId() != null &&
				linkObject2.getDstSystemId() != null) {
			if(linkObject1.getSrcSystemId().equals(linkObject2.getSrcSystemId()) &&
					linkObject1.getDstSystemId().equals(linkObject2.getDstSystemId())) {
				return true;
			}
			if(linkObject1.getSrcSystemId().equals(linkObject2.getDstSystemId()) &&
					linkObject1.getDstSystemId().equals(linkObject2.getSrcSystemId())) {
				return true;
			}
		}
		return false;
	}
}
