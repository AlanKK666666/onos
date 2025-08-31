package nnnmc.seanet.multicast4;

import org.onosproject.net.DeviceId;
import java.io.ByteArrayOutputStream;
import java.nio.ByteBuffer;
import java.util.Arrays;
import java.util.Map;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import nnnmc.seanet.multicast4.MulticastFlowRulePOF;
import nnnmc.seanet.multicast4.MulticastFlowRuleP4;
import nnnmc.seanet.multicast4.MulticastFlowRule;
import nnnmc.seanet.multicast4.Constants;
import nnnmc.seanet.multicast4.Util;
import nnnmc.seanet.multicast4.HexUtil;
import nnnmc.seanet.multicast4.MST;
import nnnmc.seanet.multicast4.MFT;
import nnnmc.seanet.controller.util.CheckDevice;

import org.onosproject.core.ApplicationId;
import org.onosproject.net.flow.FlowRule;
import org.onosproject.net.flow.FlowRuleService;
import org.onosproject.net.packet.PacketService;
import org.onosproject.net.group.GroupService;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class DeviceInfo {
    private final Logger log = LoggerFactory.getLogger(getClass());
    //deviceid
    public DeviceId deviceid;
    private MulticastFlowRule flowrule;
    private int isdnbn;
    private final Set<String> deviceipList = new HashSet<String>();
    public Map<String, Short> nxtipList = new ConcurrentHashMap<String, Short>();//key:nxtip,value:index
    private short nxtipIndex = 1;
    private FlowRuleService flowRuleService;
    private GroupService groupService;
    private ApplicationId appId;
    private int firstTableId = 0;
    private int fibTableId = 0;

    public DeviceInfo(DeviceId deviceId,FlowRuleService in_flowRuleService,PacketService packetService,GroupService in_groupService,ApplicationId appId,int in_isdnbn){
        deviceid = deviceId;
        deviceipList.clear();
        nxtipList.clear();

        if (CheckDevice.checkPof(deviceid)) {
            flowrule = new MulticastFlowRulePOF(deviceid,in_flowRuleService,packetService,appId);

        }
        else if (CheckDevice.checkP4(deviceid)){
            flowrule = new MulticastFlowRuleP4(deviceid,in_flowRuleService,packetService,in_groupService,appId);


        }
        isdnbn = in_isdnbn;
        flowRuleService = in_flowRuleService;
        groupService = in_groupService;
        initializeEntries();

    }

    public void initializeEntries(){
        if(flowrule==null)
            return;
        //log.info(" {},flowrule:{} ",deviceid,flowrule);
        flowrule.initializeEntries(deviceid,true,isdnbn,deviceipList);
        //test();
    }

    public void deleteEntries(String deviceIp){
        if(flowrule==null)
            return;
        //log.info(" {},flowrule:{} ",deviceid,flowrule);
        flowrule.removeEntries(deviceid,deviceIp);
        //test();
    }

    public boolean isMulticastTable(int tableId){
        if(flowrule==null)
            return false;
        return flowrule.isMulticastTable(deviceid, tableId);
    }

    public int getFirstTableId(){
        if(flowrule==null)
            return 0;
        return flowrule.getFirstTableId();
    }

    public int getFIBTableId(){
        return flowrule.getFIBTableId();
    }

    public void removeOldFlowRules(){
        flowrule.removeOldFlowRules(deviceid);
    }

    public int getFlowRuleNum(){
        return flowrule.getFlowRuleNum(deviceid);
    }

    //rpmst,mft:only for bndn
    // rpmst:this device is rp
    public void addSeacastDataEntry(DeviceId deviceId, String mcastEid, MFT mftinfo, String deviceipstr, MST rpmst,Set<MFT> mftlist){
        flowrule.addSeacastDataEntry(this, mcastEid,mftinfo, deviceipstr, rpmst, mftlist);
    }

    public void removeSeacastDataEntry(DeviceId deviceId, MFT mftinfo, String deviceipstr,MST rpmst) {
        flowrule.removeSeacastDataEntry( deviceId, mftinfo, deviceipstr, rpmst);
    }

    public void packetOut(DeviceId deviceId, int tableId, ByteBuffer packet) {
        flowrule.packetOut(deviceId, tableId, packet);
    }

    public void addDeviceIp(String deviceIp){
        int deviceipsize = deviceipList.size();
        deviceipList.add(deviceIp);
        if (deviceipsize==0) {
            initializeEntries();
        }
    }

    public void removeDeviceIp(String deviceIp){
        deviceipList.remove(deviceIp);
        int deviceipsize = deviceipList.size();
        //log.info(" deviceid:{},deviceipsize:{} ",deviceid,deviceipsize);
        if (deviceipsize!=0) {
            initializeEntries();
        }else
            deleteEntries(deviceIp);
    }


    public String getDeviceIp(){
        if(deviceipList.size()==0)
            return null;
        return deviceipList.iterator().next();
    }

    //in_op:1 add,2 remove
    public synchronized int addOrRemoveNxtIP(int in_op,String in_nxtip) {
        switch(in_op){
            case 1:{//add
                if(nxtipList.containsKey(in_nxtip))
                    return 0;
                nxtipList.put(in_nxtip,nxtipIndex);
                flowrule.addNxtIP(this,nxtipIndex,in_nxtip);
                log.info("nxtipIndex:{},in_nxtip:{}",nxtipIndex,in_nxtip);
                nxtipIndex++;

                break;
            }
            case 2:{//remove
                //nxtipList.remove(in_nxtip);

                break;
            }
            default:{
                break;
            }
        }
        return nxtipList.size();
    }

    private static String intToEidHex(int value)
    {
        StringBuilder stringBuilder = new StringBuilder("");
        String strHex = String.format("%040x",value);
        stringBuilder.append(strHex);

        return stringBuilder.toString();
    }

    private static String intToString(int value)
    {
        StringBuilder stringBuilder = new StringBuilder("");
        String strHex = String.format("%02d",value);
        stringBuilder.append(strHex);

        return stringBuilder.toString();
    }


    public void test(){
        if(getDeviceIp()==null)
            return;

        String[] nxtiplist = new String[64];

        int nxtipnum = 1;
/*
        for(int i=0;i<nxtipnum;i++){
            String nxtipprefix = "2400dd011037024001680000000000";
            nxtiplist[i]=nxtipprefix.concat(intToString(i+8));
            //log.info("nxtiplist[{}]:{}",i,nxtiplist[i]);
            addOrRemoveNxtIP(1, nxtiplist[i]);
        }*/
        nxtiplist[0]="2400dd01101b00010180000000000008";
        addOrRemoveNxtIP(1, nxtiplist[0]);

        //addOrRemoveNxtIP(1, "2400dd01103702400168000000000171");
        //addOrRemoveNxtIP(1, "2400dd01103702400168000000000172");
        //addOrRemoveNxtIP(1, "2400dd01103702400168000000000068");


        {
            int staticseacastdataeidbegin = 1;
            int staticseacastdataeidnum = 1;
            int staticseacastnxtipnum = 1;
            //all eid
            int eidint = staticseacastdataeidbegin;
            String eidstr = intToEidHex(eidint);
            for(int eidno=0;eidno<staticseacastdataeidnum;eidno++,eidint++){
                if(eidno==100){
                    try {

                        Thread.sleep(10000);

                    } catch (InterruptedException e) {

                        e.printStackTrace();

                    }
                }
                eidstr = intToEidHex(eidint);
                //log.info("eidint:{},eidstr:{}",eidint,eidstr);
                MFT newmft = new MFT(deviceid, eidstr, getDeviceIp(), nxtiplist[0], System.currentTimeMillis());
                addSeacastDataEntry(deviceid, eidstr, newmft, getDeviceIp(),null,null);
                for(int j=1;j<staticseacastnxtipnum;j++){
                    newmft.addOrRemoveNxtIP(1, nxtiplist[j], System.currentTimeMillis());
                    addSeacastDataEntry(deviceid, eidstr, newmft, getDeviceIp(),null,null);
                }
            }
        }

        /*

        MFT newmft = new MFT(deviceid, "0000000000000000000000000000000000000002", getDeviceIp(deviceid), "2400dd01103702400168000000000171", System.currentTimeMillis());
        addSeacastDataEntry(deviceid, "0000000000000000000000000000000000000002", newmft, getDeviceIp(deviceid),null,null);
         */

        //MFT newmft = new MFT(deviceid, "0000000000000000000000000000000000000001", getDeviceIp(deviceid), "2400dd01103702400168000000000171", System.currentTimeMillis());
        //addSeacastDataEntry(deviceid, "0000000000000000000000000000000000000001", newmft, getDeviceIp(deviceid),null,null);
        //newmft.addOrRemoveNxtIP(1, "2400dd01103702400168000000000172", System.currentTimeMillis());
        //addSeacastDataEntry(deviceid, "0000000000000000000000000000000000000001", newmft, getDeviceIp(deviceid),null,null);
        //newmft.addOrRemoveNxtIP(1, "2400dd01103702400168000000000068", System.currentTimeMillis());
        //addSeacastDataEntry(deviceid, "0000000000000000000000000000000000000001", newmft, getDeviceIp(deviceid),null,null);


    }
}