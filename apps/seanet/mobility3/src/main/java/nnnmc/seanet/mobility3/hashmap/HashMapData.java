package nnnmc.seanet.mobility3.hashmap;

public class HashMapData {
    byte[] srceid;//本节点下的UE端EID
    byte[] dsteid;//对端By的EID
    byte[] dstna;//对端By当前IP
    long creation_time;//该节点创建的时间
    int has_expire_time;//该节点是否超时标志，1：超时，0：未超时

    public HashMapData(byte[] srceid,byte[] dsteid,byte[] dstna){
        if(srceid==null||dsteid==null||dstna==null)
            return;
        this.srceid = new byte[srceid.length];
        System.arraycopy(srceid,0,this.srceid,0,srceid.length);
        this.dsteid = new byte[dsteid.length];
        System.arraycopy(dsteid,0,this.dsteid,0,dsteid.length);
        this.dstna = new byte[dstna.length];
        System.arraycopy(dstna,0,this.dstna,0,dstna.length);
        creation_time = System.currentTimeMillis();
        has_expire_time = 0;
    }
    public byte[] getDstEid()
    {
        return dsteid;
    }
    
    public byte[] getDstNa()
    {
        return dstna;
    }

}
