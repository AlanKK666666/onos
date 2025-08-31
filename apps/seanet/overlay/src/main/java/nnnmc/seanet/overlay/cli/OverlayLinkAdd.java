package nnnmc.seanet.overlay.cli;

import org.apache.karaf.shell.api.action.Argument;
import org.apache.karaf.shell.api.action.Command;
import org.apache.karaf.shell.api.action.Option;
import org.apache.karaf.shell.api.action.lifecycle.Service;
import java.util.Map;

import org.onosproject.cli.AbstractRegionShellCommand;

import static nnnmc.seanet.overlay.Constants.DEFAULT_LINK_COST;
import static nnnmc.seanet.overlay.Constants.MAX_TOPOLOGY_NUM;
import static nnnmc.seanet.overlay.Constants.CLI_FAILED_PREFIX;
import static nnnmc.seanet.overlay.Constants.CLI_SUCCESS_PREFIX;
import static nnnmc.seanet.overlay.Constants.CLI_TIMEOUT;
import nnnmc.seanet.common.util.DeviceUtil;

@Service
@Command(scope = "onos", name = "overlay-link-add",
description = "add overlay link. example: overlay-link-add topoid id1 na1 id2 na2")
public class OverlayLinkAdd extends AbstractRegionShellCommand{
	private static final String FMT = "link added between <%s, %s> and <%s, %s>";
    
	@Argument(index = 0,name = "topologyId", description = "topologyId",
            required = false)
    int topoId = 0;
	
    @Argument(index = 1, name = "arg1", description = "argument1, deviceiId1",
            required = false, multiValued = false)
    private String arg1 = null;
    
    @Argument(index = 2, name = "arg2", description = "argument2, can be deviceId2 or Ip1",
            required = false)
    private String arg2 = null;

    @Argument(index = 3, name = "arg3", description = "argument3, can be deviceId2 or ip2",
            required = false)
    private String arg3 = null;
    
    @Argument(index = 4, name = "arg4", description = "argument4, ip2",
            required = false)
    private String arg4 = null;

    @Argument(index = 5, name = "cost", description = "cost double value for this link.",
            required = false)
    private Double cost = null;



    @Override
    protected void doExecute() {
    	OverlayService overlayService = get(OverlayService.class);
        if(overlayService.isLoadingCfg()){
            print(CLI_FAILED_PREFIX+"Loading configuration.Please wait and try again later");
            return;
        }
        if(arg1==null||arg2==null){
            print(CLI_FAILED_PREFIX+"argument missing. example:\n 1、overlay-link-add topoid id1 na1 id2 na2 \n 2、overlay-link-add topoid id1 id2 \n 3、overlay-link-add topoid id1 id2 na2 \n 4、overlay-link-add topoid id1 na1 id2 ");
            return;
        }
    	if(topoId > MAX_TOPOLOGY_NUM-1 || topoId < 0 ) {
    		print(CLI_FAILED_PREFIX+"topoId exceeds limit");
    		return;
    	}
        if(! DeviceUtil.isDeviceIdValid(arg1)){
            print(CLI_FAILED_PREFIX+"invalid deviceId1");
            return;
        }
        if(DeviceUtil.isDeviceIdValid(arg2)){//overlay-link-add topoid id1 id2 or overlay-link-add topoid id1 id2 ip2
            if(arg1.equals(arg2)){
                if(arg1.equals(arg2)){
                    print(CLI_FAILED_PREFIX+"argument missing or wrong format. id1 cant equal id2.\n example:\n" + //
                            " 1、overlay-link-add topoid id1 na1 id2 na2 \n 2、overlay-link-add topoid id1 id2 \n 3、overlay-link-add topoid id1 id2 na2 \n 4、overlay-link-add topoid id1 na1 id2 ");
                    return;
                }
            }
            if(regionSuccessCheck()){
                print(overlayService.overlayLinkAdd(arg1, arg1, arg2, arg3 == null? arg2:arg3, topoId, cost == null? DEFAULT_LINK_COST : cost));
            }
        }else{
            if(arg3 == null){
                print(CLI_FAILED_PREFIX+"argument missing or wrong format. example:\n 1、overlay-link-add topoid id1 na1 id2 na2 \n 2、overlay-link-add topoid id1 id2 \n 3、overlay-link-add topoid id1 id2 na2 \n 4、overlay-link-add topoid id1 na1 id2 ");
                return;
            }
            if(! DeviceUtil.isDeviceIdValid(arg3)){
                print(CLI_FAILED_PREFIX+"argument missing or wrong format. example:\n" + //
                        " 1、overlay-link-add topoid id1 na1 id2 na2 \n 2、overlay-link-add topoid id1 id2 \n 3、overlay-link-add topoid id1 id2 na2 \n 4、overlay-link-add topoid id1 na1 id2 ");
                return;
            }
            if(regionSuccessCheck()){
                //overlay-link-add topoid id1 ip1 id2 or overlay-link-add topoid id1 ip1 id2 ip2
                print(overlayService.overlayLinkAdd(arg1, arg2, arg3, arg4 == null? arg3:arg4, topoId, cost == null? DEFAULT_LINK_COST : cost));
            }
        }
    }
    private Boolean regionSuccessCheck(){
        Map<String,String> regionResult = getCliReplies();
        Boolean regionSuccess = true;
        for(Map.Entry<String,String> item : regionResult.entrySet()){
            if(item.getValue().startsWith(CLI_FAILED_PREFIX)){
                regionSuccess = false;
                print(item.getKey()+": "+item.getValue());
            }else if(item.getValue().equals(CLI_TIMEOUT)){
                regionSuccess = false;
                print(item.getKey()+": cli remote operation time out!");
            }
        }
        return regionSuccess;
    }
}
