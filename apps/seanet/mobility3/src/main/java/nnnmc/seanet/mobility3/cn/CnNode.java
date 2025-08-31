package nnnmc.seanet.mobility3.cn;

public class CnNode {
    byte[] eid;
    byte[] na;
    public CnNode(byte[] eid,byte[] na){
        this.eid = new byte[eid.length];
        System.arraycopy(eid,0,this.eid,0,eid.length);
        this.na = new byte[na.length];
        System.arraycopy(na,0,this.na,0,na.length);
    }

    public byte[] getEid()
    {
        return eid;
    }
    
    public byte[] getNa()
    {
        return na;
    }
}
