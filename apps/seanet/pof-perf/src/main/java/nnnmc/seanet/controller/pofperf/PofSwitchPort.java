package nnnmc.seanet.controller.pofperf;


public class PofSwitchPort extends NetObject {
	private NetObject obj=null;
	private PofSwitch s=null;
	public PofSwitchPort(PofSwitch s,int id){
		super.setId(id);
		this.s=s;
	}

	public NetObject getObj() {
		return obj;
	}

	public void setObj(NetObject obj) {		
		this.obj = obj;
		if(obj instanceof PofSwitchPort){
			PofSwitchPort port=(PofSwitchPort)obj;
			if(port.getObj()!=null && !port.getObj().equals(this)) {
				port.setObj(this);	
			}
			
		}
	}

	//send to switch
	public void sendPacketUp(byte[] pkt){
		s.packetReceived(this, pkt);
	}
	
	//send from switch
	public void sendPacketDown(byte[] pkt){
		if(obj==null){
			return;
		}
		
		if(obj instanceof Host){
			Host host=(Host)obj;
			host.packetReceived(pkt);
		}else if(obj instanceof PofSwitchPort){
			PofSwitchPort port=(PofSwitchPort)obj;
			port.s.packetReceived(port, pkt);
		}
	}

	public synchronized void connect(Host host){
		this.obj=host;
		host.connect(this);		
	}
	
	public synchronized void disconnect(){
		if(obj==null){
			return;
		}
		
		if(obj instanceof Host){
			Host host=(Host)obj;
			host.disconnect();
			this.obj=null;
		}else if(obj instanceof PofSwitchPort){
			PofSwitchPort port=(PofSwitchPort)obj;
			port.obj=null;
			this.obj=null;
		}
	}
	
	
	
}
