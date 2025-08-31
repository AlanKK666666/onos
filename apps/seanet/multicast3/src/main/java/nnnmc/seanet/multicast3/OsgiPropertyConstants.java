package nnnmc.seanet.multicast3;

import org.onosproject.floodlightpof.protocol.table.OFTableType;

/**
 * Name/Value constants for properties.
 */

public final class OsgiPropertyConstants {

    private OsgiPropertyConstants() {
    	
    }

	//Global SEAEP
    public static final String seaepGlobalNA = "seaepGlobalNA";
    public static final String SEAEP_GLOBAL_NA_DEFAULT_VALUE = "2400dd01103702420032000000000039";
    
    public static final String seaepGlobalPort = "seaepGlobalPort";
    public static final int SEAEP_GLOBAL_PORT_DEFAULT_VALUE = 10090;

	//Level 1 SEAEP
	public static final String seaepLevel1NA = "seaepLevel1NA";
    public static final String SEAEP_LEVEL1_NA_DEFAULT_VALUE = "2400dd01103700170192016800170191";//2400:dd01:1037:17:192:168:17:191
    
    public static final String seaepLevel1Port = "seaepLevel1Port";
    public static final int SEAEP_LEVEL1_PORT_DEFAULT_VALUE = 10061;

	//Level 2 SEAEP
    public static final String seaepLevel2NA = "seaepLevel2NA";
    public static final String SEAEP_LEVEL2_NA_DEFAULT_VALUE = "2400:dd01:1037:3:192:167:3:9";
    
    public static final String seaepLevel2Port = "seaepLevel2Port";
    public static final int SEAEP_LEVEL2_PORT_DEFAULT_VALUE = 10062;

	//Level 3 SEAEP
    public static final String seaepLevel3NA = "seaepLevel3NA";
    public static final String SEAEP_LEVEL3_NA_DEFAULT_VALUE = "2400:dd01:1037:3:192:167:3:9";
    
    public static final String seaepLevel3Port = "seaepLevel3Port";
    public static final int SEAEP_LEVEL3_PORT_DEFAULT_VALUE = 10063;

	//start checkdue timer
    public static final String startCheckDueTimer = "startCheckDueTimer";
    public static final boolean START_CHECKDUETIMER_DEFAULT_VALUE = true;
    
    public static final String checkDueInterval = "checkDueInterval";
    public static final long CHECK_DUEINTERVAL_DEFAULT_VALUE = 5*60;//s

	//check joinheartbeat in checkdue timer
    public static final String checkJoinHeartBeat = "checkJoinHeartBeat";
    public static final boolean CHECK_JOINHEARTBEAT_DEFAULT_VALUE = true;
    
    public static final String joinDueTime = "joinDueTime";
    public static final long JOIN_DUE_DEFAULT_VALUE = 5*60*1000;//210*1000;//ms

    //check peerjoinheartbeat in checkdue timer
    public static final String checkPeerJoinHeartBeat = "checkPeerJoinHeartBeat";
    public static final boolean CHECK_PEERJOINHEARTBEAT_DEFAULT_VALUE = true;

    public static final String peerjoinDueTime = "peerjoinDueTime";
    public static final long PEER_JOIN_DUE_DEFAULT_VALUE = 5*60*1000;

	//check sourceheartbeat in checkdue timer
    public static final String checkSourceHeartBeat = "checkSourceHeartBeat";
    public static final boolean CHECK_SOURCEHEARTBEAT_DEFAULT_VALUE = true;
    
    public static final String sourceDueTime = "sourceDueTime";
    public static final long SOURCE_DUE_DEFAULT_VALUE = 5*60*1000;//210*1000;//ms

	//check graft in checkdue timer
    public static final String checkGraft = "checkGraft";
    public static final boolean CHECK_GRAFT_DEFAULT_VALUE = true;
    
    public static final String graftDueTime = "graftDueTime";
    public static final long GRAFT_DUE_DEFAULT_VALUE = 5*60*1000;//210*1000;//ms

    //check peergraft in checkdue timer
    public static final String checkPeerGraft = "checkPeerGraft";
    public static final boolean CHECK_PEERGRAFT_DEFAULT_VALUE = true;

    public static final String peergraftDueTime = "peergraftDueTime";
    public static final long PEERGRAFT_DUE_DEFAULT_VALUE = 5*60*1000;

	//check graftack in checkdue timer
    public static final String checkGraftAck = "checkGraftAck";
    public static final boolean CHECK_GRAFTACK_DEFAULT_VALUE = false;
    
    public static final String graftAckDueTime = "graftAckDueTime";
    public static final long GRAFTACK_DUE_DEFAULT_VALUE = 5*60*1000;//210*1000;//ms
	
	//start print entries timer
    public static final String startPrintTimer = "startPrintTimer";
    public static final boolean START_PRINTIMER_DEFAULT_VALUE = false;
    
    public static final String printInterval = "printInterval";
    public static final long PRINT_INTERVAL_DEFAULT_VALUE = 120;//0;//5*60*1000;//ms
}
