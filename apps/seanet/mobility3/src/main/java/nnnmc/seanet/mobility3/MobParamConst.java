package nnnmc.seanet.mobility3;
import org.onosproject.floodlightpof.protocol.table.OFTableType;


public interface MobParamConst {

	String MOBILITY_VERSION = "3.00";

	int mob_app_flag = 1;  /* 用于指示是否设置 PofFlowRuleBuilder().fromApp(appId)*/

	int max_deviceId_num = 100;	/* 此移动app最多可以管理的交换机数量 */
     
 /*-----------------------------------------------------*/  
	
	boolean Employ_NO_AE = true;	/* true表示不使用信令单元/完全由app实现信令处理	  ； false表示使用信令单元     */

	boolean Employ_M1_ACK = true;	/*是否启用M1-ACK和表项删除机制   */

    int aePort = 0xFFFF;

 	short SIZE_OF_MaxCNx = 5;	//最大5
	
    short SIZE_OF_MobTableFlowMetadata = 200;	//should be at least 200字节，对应CN个数为5  

/*-----------------------------------------------------*/  

	short SIZE_OF_NA_Bytes = 16;
    short SIZE_OF_ID_Bytes = 20;

    int SIZE_OF_tableSize = 1024*64;
	
	String MobTableName = "MobilityTable";		//"Ipv6Mob";
	String AppServTableName = "Ipv6Application";
	
    OFTableType MobTableType = OFTableType.OF_TM_TABLE;	//OFTableType.OF_TM_TABLE; 或者 OFTableType.OF_MM_TABLE
    int MobTableID_for_Ipv6 = 2;
    int MobTableID_for_Vlan = 12;
    int MobTableID_for_Qinq = 22;

    int MobTableID_for_Ipv6_Next = 4;
    int MobTableID_for_Vlan_Next = 14;
    int MobTableID_for_Qinq_Next = 24;

	OFTableType AppServTableType = OFTableType.OF_MM_TABLE;
    int AppServTableID_for_Ipv6 = 8;
    int AppServTableID_for_Vlan = 18;
    int AppServTableID_for_Qinq = 28;

	int fibTableId_for_Ipv6 = 6;  
    int fibTableId_for_Vlan = 16;  
    int fibTableId_for_Qinq = 26; 

	int PktoutTableID_FIB = fibTableId_for_Ipv6;
	int PktoutTableID_MobIdp = MobTableID_for_Ipv6;


/*-----------------------------------------------------*/ 
	String MobAppServTableName = "MobilityAppTable2";	//for 2021-05_test native-controller

	boolean NATIVE_CONTROLLER_TEST = false;	/*是否部署在本地onos控制器上，如是，则需要额外创建table10/20/30以分流pktin到本地控制器*/

	OFTableType AppServTable2Type = OFTableType.OF_MM_TABLE;
	int AppServTable2ID_for_Ipv6 = AppServTableID_for_Ipv6+2;	//10
	int AppServTable2ID_for_Vlan = AppServTableID_for_Vlan+2;	//20
	int AppServTable2ID_for_Qinq = AppServTableID_for_Qinq+2;	//30

/*-----------------------------------------------------*/  


/*-----------------------------------------------------*/  

	byte Mob_SEANET_HEAD_TYPE = (byte)0x99;		/* SEANET-head */
	byte Mob_SEANET_SEADP_TYPE = (byte)0x01;	/* SEANET-seadp */
	byte Mob_SEANET_IDP_TYPE = (byte)0x03;		/* SEANET-idp */
	byte Mob_IDMSG_TYPE_M1 = (byte)0x01;		/* M1-notify-msg */
	byte Mob_IDMSG_TYPE_reqCN = (byte)0x0f;		/* CN-request-msg */
    String FLAG_SEANET_HEAD = "99";         		/* SEANET-head */
    String FLAG_SEANET_IDP_TYPE = "03";       		/* IDP-head */
	String FLAG_SEANET_MOB_M1 = "01";       		/* M1-msg */
	String FLAG_SEANET_MOB_CnReq = "0f";       		/* CN-request-msg */
	
	byte M2_MSG_TYPE_M2 = (byte)(0x41);
	byte M2_MSG_TYPE_M2ACK = (byte)(0x42);

/*-----------------------------------------------------*/  
	
	short SrcPort_MoveEventMsg = 10000;		//0X2710   	"2710"
 	short DstPort_MoveEventMsg = 9000;		//0X2328	"2328"
	short SrcPort_M2 = 2020;				//0X07e4	"07e4"
 	short DstPort_M2 = 2020;				//0X07e4	"07e4"
	short SrcPort_ResAck_C1 = 10061;		//0X274d
	short SrcPort_ResAck_C2 = 10062;		//0x274e
	short SrcPort_ResAck_C3 = 10063;		//0x274f
	//short SrcPort_ResAck_Glb = 10090;		//0x276a
 	short DstPort_ResAck_forMob = 30719;	//0x77FF

	String appServTable_SrcPort_MoveEventMsg = "2710";	//10000
	String appServTable_DstPort_MoveEventMsg = "2328";	//9000
	String appServTable_SrcPort_M2 = "07e4";			//2020
	String appServTable_DstPort_M2 = "07e4";			//2020
	String appServTable_SrcPort_ResAck_C1 = "274d";		//10061
	String appServTable_SrcPort_ResAck_C2 = "274e";		//10062
	String appServTable_SrcPort_ResAck_C3 = "274f";		//10063
	String appServTable_DstPort_ResAck_forMob = "77FF";	//30719

	String appServTable_Port_Mask1 = "FFFF";
	String appServTable_Port_Mask0 = "0000";

}


