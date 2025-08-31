package nnnmc.p4.controller.p4multicast;

public interface SEAEPMessage {
    int TYPE_LEN = 1;
    int REQUESTID_LEN = 4;
    int PADDING_LEN = 1;
    int EID_LEN = 20;
	int CID_LEN = 32;
    int ID_LEN = 4;
    int NA_LEN = 16;
    int TTL_LEN = 1;
    int NUM_LEN = 1;
    int INT_LEN = 4;
    int BYTE_LEN = 1;    
    int TLV_LEN = 2;
    int REMOTE_LEN = 1;
    int LEVEL_LEN = 1;
    int IS_GLOBAL_VISABLE_LEN = 1;
    int DELAY_LEN = 1;
    int STATUS_LEN = 1;
    int QUERYTYPE_LEN = 1;
    int FLAG_LEN = 1;
    int TIMESTAMP_LEN = 4;
    int LEVEL_DELAY_LEN = 2;
    int ID_NA_LEN = 20;
    int EID_NA_NUM_LEN = 2;
    int LEVEL_ID_NA_LEN = 21;
    int ID_NA_LEVEL_LEN = 21;
    int ID_NA_LEVEL_REAL_LEN = 22;
    int ID_NA_REAL_LEN = 21;
    int MAPPING_LEN = 43;
    int UDP_LEN = 512;
    int TCP_LEN = 5400;
    int CARRIER_LEN = 20;
    int LOCATION_LEN = 40;
    int FORMAT_LEN = 1;

    int GEO_LOCATION_LEN = 40;
    int DESC_LEN = 40;
    // client
    byte RNL_REQ = 29;                     
    byte RNL_RESP = 30;                     

    
    byte MEASURE_UN = 3;                   // 03
    byte MEASURE_UN_RESP = 4;              // 04

    byte REGISTER = 111;                   // 6f
    byte REGISTER_RESP = 112;              // 70
    byte RESOLVE = 113;                    // 71
    byte RESOLVE_RESP = 114;               // 72
    byte DEREGISTER = 115;                 // 73
    byte DEREGISTER_RESP = 116;            // 74
    byte BATCH_REGISTER = 117;             // 75
    byte BATCH_REGISTER_RESP = 118;        // 76
    byte BATCH_DEREGISTER = 119;           // 77
    byte BATCH_DEREGISTER_RESP = 120;      // 78
    byte TRANSFER_REQ = 121;               // 79
    byte TRANSFER_RESP = 122;              // 7a

    // need to merge to common register, resolve and deregister
    byte REGISTER_TLV = 111;               // 6f
    byte REGISTER_RESP_TLV = 112;          // 70
    byte RESOLVE_TLV = 113;                // 71
    byte RESOLVE_RESP_TLV = 114;           // 72
    byte DEREGISTER_TLV = 115;             // 73
    byte DEREGISTER_RESP_TLV = 116;        // 74


    // node
    byte MEASURE_NN = 40;                  // 28
    byte MEASURE_NN_RESP = 41;             // 29
    byte ROOT_REPLACE = 42;                // 2a
    byte ROOT_REPLACE_RESP = 43;           // 2b
    byte CHILD_REQ = 44;                   // 2c
    byte CHILD_RESP = 45;                  // 2d
    byte VIRTUAL_SIBLING_REQ = 46;         // 2e
    byte VIRTUAL_SIBLING_RESP = 47;        // 2f
    byte ADOPT_NOTIFY = 48;                // 30
    byte ADOPT_NOTIFY_RESP = 49;           // 31
    byte ADOPT_QUIT_NOTIFY = 50;           // 32
    byte ADOPT_QUIT_NOTIFY_RESP = 51;      // 33
    byte JOIN_NOTIFY = 52;                 // 34
    byte JOIN_NOTIFY_RESP = 53;            // 35
    byte HEARTBEAT = 54;                   // 36
    byte HEARTBEAT_RESP = 55;              // 37
    byte DELAY_NEIGHBOR_REQ = 56;          // 38
    byte DELAY_NEIGHBOR_RESP = 57;         // 39
    byte QUIT_NOTIFY = 58;                 // 3a
    byte QUIT_NOTIFY_RESP = 59;            // 3b


    // device
    byte DEREGISTER_NA=117;
    byte RESOLVE_EID_NA=119;
    byte RESOLVE_RESP_EID_NA=120;

    // global resolution
    byte GLOBAL_REGISTER_TLV = 11;              
    byte GLOBAL_REGISTER_RESP_TLV = 12;          
    byte GLOBAL_DEREGISTER_TLV = 15;               
    byte GLOBAL_DEREGISTER_RESP_TLV = 16; 
    byte GLOBAL_RESOLVE_TLV = 13;               
    byte GLOBAL_RESOLVE_RESP_TLV = 14;

	//PAD
	byte PAD_EIDCIDNA = 1;//in deregister,根据EID+CID+NA注销
	byte PAD_NA = 1;//in deregister,根据NA注销

	//querytype
	byte QUERYTYPE_IP_BY_EID = 0;
	byte QUERYTYPE_CID_BY_EID = 1;
	byte QUERYTYPE_IP_BY_CID = 2;
	byte QUERYTYPE_IP_BY_EIDCID = 3;
	byte QUERYTYPE_TAG_BY_EIDCIDIP = 4;
	byte QUERYTYPE_EID_BY_CID = 5;
}
