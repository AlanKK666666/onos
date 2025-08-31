--Wireshark安装目录下 init.lua 文件末尾加上
--dofile(DATA_DIR.."pof.lua")
--pof.lua也放Wireshark安装目录下

local pof_proto = Proto("POF", "POF Protocol", "POF Protocol")
local pof_port = 6643
local name_max_length = 64


local type_labels = {
  [0] = "POF_HELLO",
  [1] = "POF_ERROR",
  [2] = "POF_ECHO_REQUEST",
  [3] = "POF_ECHO_REPLY",
  [4] = "POF_EXPERIMENTER",
  [5] = "POF_FEATURES_REQUEST",
  [6] = "POF_FEATURES_REPLY",
  [7] = "POF_GET_CONFIG_REQUEST",
  [8] = "POF_GET_CONFIG_REPLY",
  [9] = "POF_SET_CONFIG",
  [10] = "POF_PACKET_IN",
  [11] = "POF_FLOW_REMOVED",
  [12] = "POF_PORT_STATUS",
  [13] = "POF_RESOURCE_REPORT",
  [14] = "POF_PACKET_OUT",
  [15] = "POF_FLOW_MOD",
  [16] = "POF_GROUP_MOD",
  [17] = "POF_PORT_MOD",
  [18] = "POF_TABLE_MOD",
  [19] = "POF_MULTIPART_REQUEST",
  [20] = "POF_MULTIPART_REPLY",
  [21] = "POF_BARRIER_REQUEST",
  [22] = "POF_BARRIER_REPLY",
  [23] = "POF_QUEUE_GET_CONFIG_REQUEST",
  [24] = "POF_QUEUE_GET_CONFIG_REPLY",
  [25] = "POF_ROLE_REQUEST",
  [26] = "POF_ROLE_REPLY",
  [27] = "POF_GET_ASYNC_REQUEST",
  [28] = "POF_GET_ASYNC_REPLY",
  [29] = "POF_SET_ASYNC",
  [30] = "POF_METER_MOD",
  [31] = "POF_COUNTER_MOD",
  [32] = "POF_COUNTER_REQUEST",
  [33] = "POF_COUNTER_REPLY",
  --[34] = "POF_QUERYALL_REQUEST",
  --[35] = "POF_QUERYALL_FIN",
  [36] = "POF_ADDED",
  [37] = "POF_FAILED",
  [38] = "POF_PORT_IP_UPDATE",
  [101] = "POF_SLOT_CONFIG",
  [102] = "POF_SLOT_STATUS",
  [104] = "POF_INSTRUCTION_BLOCK_MOD",
  [110] = "POF_ASM_MOD",
  [201] = "POF_FE_FEATURES_REQUEST",
  [202] = "POF_FE_PORT_REQUEST"
}


local instr_type_labels = {
  [0] = "NULL",
  [1] = "GOTO_TABLE",
  [2] = "WRITE_METADATA",
  [7] = "WRITE_METADATA_FROM_PACKET",
  [8] = "GOTO_DIRECT_TABLE",
  [9] = "CONDITIONAL_JMP",
  [10] = "CALCULATE_FIELD",
  [11] = "MOVE_PACKET_OFFSET",
  [12] = "SET_PACKET_OFFSET",
  [13] = "COMPARE",
  [14] = "BRANCH",
  [15] = "JMP",
  [16] = "OUTPUT",
  [17] = "SET_FIELD",
  [18] = "SET_FIELD_FROM_METADATA",
  [19] = "MODIFY_FIELD",
  [20] = "ADD_FIELD",
  [21] = "DELETE_FIELD",
  [22] = "CALCULATE_CHECKSUM",
  [23] = "GROUP",
  [24] = "DROP",
  [25] = "PACKET_IN",
  [26] = "COUNTER",
  [0xFFFF] = "EXPERIMENTER"
}

local table_mod_command = {
  [0] = "ADD",
  [1] = "MODIFY",
  [2] = "DELETE",
  [3] = "QUERY",
  [4] = "DELETE_RESULT"
}

local ins_command = {
  [0] = "ADD",
  [1] = "MODIFY",
  [2] = "DELETE",
  [3] = "QUERY",
  [4] = "DELETE_RESULT"
}

local instr_value_type = {
  [0] = "IMMEDIATE_VALUE",
  [1] = "PACKET_OR_METADATA"
}

local instr_direction_type = {
  [0] = "MOVE_FORWARD",
  [1] = "MOVE_BACKWARD"
}

local metadata_type_labels = {
  [1] = "INPORT",
  [2] = "OFFSET",
  [3] = "PACKET",
  [4] = "PACKET_METADATA",
  [5] = "GLOBAL_METADATA1",
  [6] = "GLOBAL_METADATA2",
  [7] = "GLOBAL_METADATA3",
  [8] = "PORT_STATUS",
  [9] = "FLOW_METADATA",
  [10] = "OUTPORT"
}

local flow_mod_command = {
  [0] = "ADD",
  [1] = "MODIFY",
  [2] = "MODIFY_STRICT",
  [3] = "DELETE",
  [4] = "DELETE_STRICT",
  [5] = "QUERY",
  [6] = "QUERY_RESULT"
}

local field_id = {
  [1] = "INPORT",
  [2] = "PACKET",
  [3] = "PACKET_METADATA",
  [4] = "GLOBAL_METADATA1",
  [5] = "GLOBAL_METADATA2",
  [6] = "GLOBAL_METADATA3",
  [7] = "PORT_STATUS",
  [8] = "FLOW_METADATA",
  [9] = "OFFSET",
  [10] = "OUTPORT"
}

local capabilities_labels = {
  [1] = "FLOW_STATS",
  [2] = "TABLE_STATS",
  [4] = "PORT_STATS",
  [8] = "GROUP_STATS",
  [32] = "IP_REASM",
  [64] = "QUEUE_STATS",
  [256] = "PORT_BLOCKED"
}

local flow_remove_reason_labels = {
  [0] = "IDLE_TIMEOUT",
  [1] = "HARD_TIMEOUT",
  [2] = "DELETE",
  [3] = "GROUP_DELETE",
  [5] = "METER_DELETE",
  [5] = "EVICTION",
  [6] = "NO_REASON"
}

local config_flags_labels = {
  [0] = "FRAG_NORMAL",
  [1] = "FRAG_DROP",
  [2] = "FRAG_REASM",
  [3] = "FRAG_MASK"
}

local packet_in_reason_labels = {
  [0] = "NO_MATCH",
  [1] = "ACTION",
  [2] = "INVALID_TTL"
}

local port_reason_labels = {
  [0] = "ADD",
  [1] = "DELETE",
  [2] = "MODIFY"
}

local port_config_labels = {
  [0] = "PORT_UP",
  [1] = "PORT_DOWN",
  [4] = "NO_RECV",
  [32] = "NO_FWD",
  [64] = "NO_PACKET_IN"
}

local port_state_labels = {
  [1] = "LINK_DOWN",
  [2] = "BLOCKED",
  [4] = "LIVE"
}

local port_features_labels = {
  [1] = "10MB_HD",
  [2] = "10MB_FD",
  [4] = "100MB_HD",
  [8] = "100MB_FD",
  [16] = "1GB_HD",
  [32] = "1GB_FD",
  [64] = "10GB_FD",
  [128] = "40GB_FD",
  [256] = "100GB_FD",
  [512] = "1TB_FD",
  [1024] = "OTHER",
  [2048] = "COPPER",
  [4096] = "FIBER",
  [8192] = "AUTONEG",
  [16384] = "PAUSE",
  [32768] = "PAUSE_ASYM"
}

local resource_type_labels = {
  [0] = "FLOW_TABLE"
}

local table_type_labels = {
  [0] = "MM_TABLE",
  [1] = "LPM_TABLE",
  [2] = "EM_TABLE",
  [3] = "LINEAR_TABLE",
  [4] = "TM_TABLE"
}

local controller_role_labels = {
  [0] = "ROLE_NOCHANGE",
  [1] = "ROLE_EQUAL",
  [2] = "ROLE_MASTER",
  [3] = "ROLE_SLAVE"
}

local of_multipart_type = {
  [0] = "DESC",
  [1] = "FLOW_STATS",
  [3] = "TABLE_STATS",
  [4] = "PORT_STATS",
  [5] = "QUEUE_STATS",
  [20] = "BLOCK_STATS",
}

local of_error_type= {
  [0] = "FLOW_MOD",
  [1] = "TABLE_MOD",
  [2] = "INSTRUCTION_BLOCK"
}

local pof_flow_mod_failed_code = {
  [0] = "UNKNOWN",
  [1] = "TABLE_FULL",
  [2] = "BAD_TABLE_ID",
  [3] = "BAD_INS_BLOCK",
  [4] = "MATCH_ERROR",
  [5] = "FLOWMETADATA_ERROR"
}

local pof_table_mod_failed_code = {
  [0] = "UNKNOWN",
  [1] = "BAD_TABLE_ID",
  [2] = "INSTRUCTION_BLOCK_NOT_FOUND"
}

local pof_block_mod_failed_code = {
  [0] = "UNKNOWN",
  [1] = "INSTRUCTION_BLOCK_NOT_FOUND"
}

local pof_stats_return_flag_labels = {
  [0] = "Details",
  [1] = "Summary"
}

local versionField = ProtoField.uint8("Version", "Version", base.DEC)
local typeField = ProtoField.uint8("Type", "Type", base.DEC)
local lengthField = ProtoField.uint16("Length", "Length", base.DEC)
local xidField = ProtoField.uint32("Xid", "Xid", base.HEX)
local bodyField = ProtoField.string("Body", "Body")

local bufferIdField = ProtoField.uint32("BufferId", "BufferId", base.HEX)
local tableIdField = ProtoField.uint8("TableId", "TableId", base.DEC)
local deviceIdField = ProtoField.uint32("DeviceId", "DeviceId", base.HEX)
local inPortField = ProtoField.uint16("InPort", "InPort", base.DEC)
local packetLenField = ProtoField.uint16("PacketLen", "PacketLen", base.DEC)
local entryIdField = ProtoField.uint32("EntryId", "EntryId", base.DEC)
local blockCookieField = ProtoField.uint64("BlockCookie", "BlockCookie", base.DEC)
local entryCookieField = ProtoField.uint64("EntryCookie", "EntryCookie", base.DEC)
local packetInReasonField = ProtoField.uint8("Reason", "Reason", base.DEC, packet_in_reason_labels)

local insCommandField = ProtoField.uint8("ModCommand", "ModCommand", base.DEC, ins_command)
local instrNumField = ProtoField.uint16("InstrNum", "InstrNum", base.DEC)
local skipInstrNumField = ProtoField.uint16("SkipInstrNum", "SkipInstrNum", base.DEC)
local instrTypeField = ProtoField.uint16("InstrType", "InstrType", base.DEC, instr_type_labels)
local instrLenField = ProtoField.uint16("InstrLen", "InstrLen", base.DEC)
local defaultBlockCookie = ProtoField.uint64("DefaultBlockCookie", "DefaultBlockCookie", base.DEC)
--instruction_block
local valueTypeField = ProtoField.uint64("ValueType", "ValueType", base.DEC, instr_value_type)
local metaDataOffsetField = ProtoField.uint16("MetaDataOffset", "MetaDataOffset", base.DEC)
local pktOffsetField = ProtoField.uint16("PacketOffset", "PacketOffset", base.DEC)
local metadataTypeField = ProtoField.uint8("Type", "Type", base.DEC, metadata_type_labels)
local instrDirectionField = ProtoField.uint8("Direction", "Direction", base.DEC, instr_direction_type)


--POF_ROLE_REPLY
local controllerRoleField = ProtoField.uint32("Role", "Role", base.DEC, controller_role_labels)
local generationIdField = ProtoField.uint64("GenerationId", "GenerationId", base.DEC)
--port status
local ofpEthAlen = 6
local portReasonField = ProtoField.uint8("Reason", "Reason", base.DEC, port_reason_labels)
local hardwareAddressField = ProtoField.bytes("Address", "Address", base.SPACE)
local nameField = ProtoField.string("Name", "Name")
local portConfigField = ProtoField.uint32("Config", "Config", base.DEC, port_config_labels)
local portStateField = ProtoField.uint32("State", "State", base.DEC, port_state_labels)
local currentFeatField = ProtoField.uint32("CurrentFeatures", "CurrentFeatures", base.DEC, port_features_labels)
local advertisedFeatField = ProtoField.uint32("AdvertisedFeatures", "AdvertisedFeatures", base.DEC, port_features_labels)
local supportedFeatField = ProtoField.uint32("SupportedFeatures", "SupportedFeatures", base.DEC, port_features_labels)
local peerFeatField = ProtoField.uint32("PeerFeatures", "PeerFeatures", base.DEC, port_features_labels)
local currentSpeedField = ProtoField.uint32("CurrentSpeed", "CurrentSpeed", base.DEC)
local maxSpeedField = ProtoField.uint32("MaxSpeed", "MaxSpeed", base.DEC)
local oFEnableField = ProtoField.bool("OpenflowEnable", "OpenflowEnable", base.NONE)

--POF_RESOURCE_REPORT
local maxTableType = 5
local resourceTypeField = ProtoField.uint8("ResourceType", "ResourceType", base.DEC, resource_type_labels)
local counterNumField = ProtoField.uint32("CounterNum", "CounterNum", base.DEC)
local meterNumField = ProtoField.uint32("MeterNum", "MeterNum", base.DEC)
local groupNumField = ProtoField.uint32("GroupNum", "GroupNum", base.DEC)
local pofTableTypeField = ProtoField.uint8("Type", "Type", base.DEC, table_type_labels)
local tableNumField = ProtoField.uint8("TableNum", "TableNum", base.DEC)
local keyLengthField = ProtoField.uint16("KeyLength", "KeyLength", base.DEC)
local totalSizeField = ProtoField.uint16("TotalSize", "TotalSize", base.DEC)

--table mod message
local modCommandField = ProtoField.uint8("ModCommand", "ModCommand", base.DEC, table_mod_command)
local fieldIdField = ProtoField.uint16("FieldId", "FieldId", base.DEC, field_id)
local offsetField = ProtoField.uint16("Offset", "Offset", base.DEC)
--flow mod message
local flowModCommandField = ProtoField.uint8("ModCommand", "ModCommand", base.DEC, flow_mod_command)
local valueField = ProtoField.bytes("Value", "Value", base.SPACE)
local maskField = ProtoField.bytes("Mask", "Mask", base.SPACE)
local matchNumField = ProtoField.uint8("MatchNum", "MatchNum", base.DEC)
local sendFlowRemField = ProtoField.bool("flags.send_flow_rem", "SEND_FLOW_REM", base.DEC, nil, 0x01)
local checkOverlapField = ProtoField.bool("flags.check_overlap", "SEND_FLOW_REM", base.DEC, nil, 0x02)
local resetCountsField = ProtoField.bool("flags.reset_counts", "PACKET_COUNTS", base.DEC, nil, 0x04)
local packetCountsField = ProtoField.bool("flags.no_packet_counts", "NO_PACKET_COUNTS", base.DEC, nil, 0x08)
local bytesCountsField = ProtoField.bool("flags.no_bytes_counts", "NO_BYTES_COUNTS", base.DEC, nil, 0x10)
local metaDataLenField = ProtoField.uint16("MetaDataLength", "MetaDataLength", base.DEC)
-- flow remove message
local flowRemoveReasonField = ProtoField.uint8("Reason", "Reason", base.DEC, flow_remove_reason_labels)
local priorityField = ProtoField.uint16("Priority", "Priority", base.DEC)
local idleTimeout = ProtoField.uint16("IdleTimeout", "IdleTimeout", base.DEC)
local hardTimeout = ProtoField.uint16("HardTimeout", "HardTimeout", base.DEC)

--set config message
local configFlagsField = ProtoField.uint16("Flags", "Flags", base.DEC, config_flags_labels)
local missSendLengthField = ProtoField.uint16("MissSendLength", "MissSendLength", base.DEC)
--feature message
local portNumField = ProtoField.uint16("PortNum", "PortNum", base.DEC)
local capabilityField = ProtoField.uint32("Capabilities", "Capabilities", base.DEC, capabilities_labels)--, 0xffffffff, "CapabilitiesValue"
local vendorIdField = ProtoField.string("VendorId", "VendorId")
local deviceForwardEngineField = ProtoField.string("DeviceForwardEngine", "DeviceForwardEngine")
local deviceLookupEngineField = ProtoField.string("DeviceLookupEngine", "DeviceLookupEngine")
--multipart message
local multipartTypeField = ProtoField.uint16("MultipartType", "MultipartType", base.DEC, of_multipart_type)
local multipartFlagsField = ProtoField.uint16("Flags", "Flags", base.DEC)
local portNoField = ProtoField.uint32("PortNo", "PortNo", base.DEC)
local queueIdField = ProtoField.uint32("QueueId", "QueueId", base.DEC)
local txBytesField = ProtoField.uint64("TransmitBytes", "TransmitBytes", base.DEC)
local txPacketsField = ProtoField.uint64("TransmitPackets", "TransmitPackets", base.DEC)
local txErrorsField = ProtoField.uint64("TransmitErrors", "TransmitErrors", base.DEC)
local txDroppedField = ProtoField.uint64("TransmitDropped", "TransmitDropped", base.DEC)
local rxBytesField = ProtoField.uint64("ReceivedBytes", "ReceivedBytes", base.DEC)
local rxPacketsField = ProtoField.uint64("ReceivedPackets", "ReceivedPackets", base.DEC)
local rxErrorsField = ProtoField.uint64("ReceivedErrors", "ReceivedErrors", base.DEC)
local rxDroppedField = ProtoField.uint64("ReceivedDropped", "ReceivedDropped", base.DEC)
local durationSecField = ProtoField.uint32("DurationSec", "DurationSec", base.DEC)
local durationNanoSecField = ProtoField.uint32("DurationNanoSec", "DurationNanoSec", base.DEC)
local occupiedDepthField = ProtoField.uint32("OccupiedDepth", "OccupiedDepth", base.DEC)
local maxDepthField = ProtoField.uint32("MaxDepth", "MaxDepth", base.DEC)
local counterField = ProtoField.uint64("Counter", "Counter", base.DEC)
--pof_added POF_FAILED
local flowTypeField = ProtoField.uint16("FlowType", "FlowType", base.DEC, of_error_type)
local flowModFailedCodeField = ProtoField.uint16("FailedCode.flow_mod", "FailedCode", base.DEC, pof_flow_mod_failed_code)
local tableModFailedCodeField = ProtoField.uint16("FailedCode.table_mod", "FailedCode", base.DEC, pof_table_mod_failed_code)
local insBlockFailedCodeField = ProtoField.uint16("FailedCode.instruction_block", "FailedCode", base.DEC, pof_block_mod_failed_code)
local returnFlagField = ProtoField.uint8("ReturnFlag", "Flag", base.DEC, pof_stats_return_flag_labels)
--port_ip_update
local slotIdField = ProtoField.uint16("SlotId", "SlotId", base.DEC)
local portIdField = ProtoField.uint16("PortId", "PortId", base.DEC)
local ipField = ProtoField.ipv6("IPv6", "IPv6 ADDRESS")

pof_proto.fields = { versionField, typeField, lengthField, xidField, bodyField, tableIdField, deviceIdField, bufferIdField,
                     inPortField, packetLenField, entryIdField, blockCookieField, entryCookieField, packetInReasonField,
                     insCommandField, skipInstrNumField, instrNumField, instrTypeField, instrLenField, defaultBlockCookie,
                     multipartTypeField, multipartFlagsField, portNoField, queueIdField, txBytesField, txPacketsField,
                     txErrorsField, durationSecField, durationNanoSecField, occupiedDepthField, maxDepthField,
                     modCommandField, fieldIdField, offsetField, flowModCommandField, valueField, maskField, matchNumField,
                     portNumField, tableNumField, capabilityField, vendorIdField, deviceForwardEngineField, deviceLookupEngineField, flowRemoveReasonField, priorityField,
                     configFlagsField, missSendLengthField, portReasonField, hardwareAddressField, nameField,
                     portConfigField, portStateField, currentFeatField, advertisedFeatField, supportedFeatField,
                     peerFeatField, currentSpeedField, maxSpeedField, oFEnableField, resourceTypeField, counterNumField,
                     meterNumField, groupNumField, pofTableTypeField, keyLengthField, totalSizeField,
                     controllerRoleField, generationIdField, sendFlowRemField, checkOverlapField, resetCountsField,
                     packetCountsField, bytesCountsField, metaDataLenField,
                     flowTypeField, flowModFailedCodeField, tableModFailedCodeField, insBlockFailedCodeField, returnFlagField,
                     idleTimeout, hardTimeout, valueTypeField, metaDataOffsetField, pktOffsetField, metadataTypeField,
                     instrDirectionField, counterField, txDroppedField, rxBytesField, rxPacketsField, rxErrorsField, rxDroppedField, slotIdField, portIdField, ipField}

local eth_dis = Dissector.get("eth_withoutfcs")

function pof_proto.dissector(buffer, pinfo, tree)

  local len = buffer:len()
  local offset = pinfo.desegment_offset or 0

  while true do
    local baseTree = tree

    ::startParse::
    if len - offset == 0  then
      pinfo.desegment_len = 0
      pinfo.desegment_offset = offset
      return
    end

    if len - offset < 8 then
      pinfo.desegment_len = DESEGMENT_ONE_MORE_SEGMENT
      pinfo.desegment_offset = offset
      return
    end

    local pduLength = buffer(offset+2, 2):uint()

    if len - offset < pduLength then
      pinfo.desegment_len = pduLength - len + offset
      pinfo.desegment_offset = offset
      return
    end

    -- 处理分段数据
    if pinfo.desegment_offset and type(pinfo.desegment_offset) == "number" and pinfo.desegment_offset ~= 0 then
      offset = pinfo.desegment_offset
      pinfo.desegment_offset = 0
    end

    -- 处理 TCP 分段
    if pinfo.desegment_len and pinfo.desegment_len ~= 0 then
      local pduRemaining = pinfo.desegment_len - (offset - pinfo.desegment_offset)
      if pduRemaining > len - offset then
        -- Not enough data to construct a complete PDU, wait for more
        pinfo.desegment_len = pinfo.desegment_len - (len - offset)
        return
      else
        -- Complete PDU can be constructed, adjust the offset
        offset = offset + pduRemaining
        pinfo.desegment_len = 0
      end
    end

    local type = buffer(offset+1, 1):uint()
    local typeString = type_labels[type]

    local pofProtoTree = baseTree:add(pof_proto , buffer(offset, pduLength), typeString)

    pofProtoTree :add(versionField, buffer(offset, 1))
    offset = offset + 1

    pofProtoTree :add(typeField , buffer(offset, 1))
    offset = offset + 1

    pofProtoTree :add(lengthField , buffer(offset, 2))
    offset = offset + 2

    pofProtoTree :add(xidField , buffer(offset, 4))
    offset = offset + 4

    local handled=0

    --POF_FEATURES_REPLY
    if type == 6 then
      pofProtoTree :add(deviceIdField , buffer(offset, 4))
      pofProtoTree :add(portNumField, buffer(offset + 6, 2))
      pofProtoTree :add(tableNumField , buffer(offset + 8, 2))
      pofProtoTree :add(capabilityField , buffer(offset + 12, 4))
      pofProtoTree :add(vendorIdField, buffer(offset + 16, name_max_length))
      pofProtoTree :add(deviceForwardEngineField, buffer(offset + 16 + name_max_length, name_max_length))
      pofProtoTree :add(deviceLookupEngineField, buffer(offset + 16 + name_max_length * 2, name_max_length))
      handled = 1
    end

    --POF_GET_CONFIG_REPLY、POF_SET_CONFIG
    if (type == 8 or type == 9) then
      pofProtoTree :add(deviceIdField, buffer(offset, 4))
      pofProtoTree :add(configFlagsField, buffer(offset + 4, 2))
      pofProtoTree :add(missSendLengthField, buffer(offset + 6, 2))
      pduLength = pduLength - 8
      offset = offset + 8
    end

    --POF_PACKET_IN
    if type == 10 then
      pofProtoTree :add(bufferIdField, buffer(offset, 4))
      pofProtoTree :add(lengthField, buffer(offset + 4, 2))
      pofProtoTree :add(packetInReasonField, buffer(offset + 6, 1))
      pofProtoTree :add(tableIdField, buffer(offset+7, 1))
      pofProtoTree :add(entryCookieField , buffer(offset+8, 8))
      pofProtoTree :add(deviceIdField , buffer(offset+16, 4))
      pofProtoTree :add(inPortField , buffer(offset+22, 2))

      local metadataLen = buffer(offset+24, 2):uint()
      local pkt_in_buf = buffer(offset+26+metadataLen,pduLength-8-26-metadataLen):tvb()
      eth_dis:call(pkt_in_buf, pinfo, pofProtoTree)
      handled=1
    end

    --POF_FLOW_REMOVED
    if type == 11 then
      pofProtoTree :add(entryCookieField , buffer(offset, 8))
      pofProtoTree :add(tableIdField , buffer(offset + 8, 1))
      pofProtoTree :add(flowRemoveReasonField, buffer(offset + 9, 1))
      pofProtoTree :add(priorityField , buffer(offset + 10, 2))
      pofProtoTree :add(idleTimeout , buffer(offset + 12, 2))
      pofProtoTree :add(hardTimeout , buffer(offset + 14, 2))
      pofProtoTree :add(metaDataLenField , buffer(offset + 16, 2))

      pofProtoTree :add(matchNumField , buffer(offset + 20, 1))
      local matchNum = buffer(offset + 20, 1):uint()
      local matchOffset = offset + 24
      parseMatchX(matchOffset,matchNum, buffer, pofProtoTree)
      handled = 1
    end

    --POF_PORT_STATUS
    if type == 12 then
      pofProtoTree :add(portReasonField , buffer(offset, 1))
      offset = offset + 8
      pduLength = pduLength - 8
      local portDescTree = pofProtoTree:add(pof_proto, buffer(offset, pduLength - 8), "PortDesc")
      portDescTree:add(inPortField, buffer(offset + 2, 2))
      portDescTree:add(deviceIdField, buffer(offset + 4, 4))
      portDescTree:add(hardwareAddressField, buffer(offset + 8, ofpEthAlen))
      portDescTree:add(nameField, buffer(offset + 8 + ofpEthAlen + 2, name_max_length))
      portDescTree:add(portConfigField, buffer(offset + 80, 4))
      portDescTree:add(portStateField, buffer(offset + 84, 4))
      portDescTree:add(currentFeatField, buffer(offset + 88, 4))
      portDescTree:add(advertisedFeatField, buffer(offset + 92, 4))
      portDescTree:add(supportedFeatField, buffer(offset + 96, 4))
      portDescTree:add(peerFeatField, buffer(offset + 100, 4))
      portDescTree:add(currentSpeedField, buffer(offset + 104, 4))
      portDescTree:add(maxSpeedField, buffer(offset + 108, 4))
      portDescTree:add(oFEnableField, buffer(offset + 112, 1))
      offset = offset + 113
      pduLength = pduLength - 113
    end

    --POF_RESOURCE_REPORT
    if type == 13 then
      pofProtoTree :add(resourceTypeField , buffer(offset, 1))
      pofProtoTree :add(counterNumField , buffer(offset + 4, 4))
      pofProtoTree :add(meterNumField , buffer(offset + 8, 4))
      pofProtoTree :add(groupNumField , buffer(offset + 12, 4))
      offset = offset + 16
      pduLength = pduLength - 16
      for i=0,maxTableType-1,1 do
        local resourceDescTree = pofProtoTree:add(pof_proto, buffer(offset, pduLength - 8), string.format("ResourceDesc[%d]", i))
        resourceDescTree :add(deviceIdField, buffer(offset, 4))
        resourceDescTree :add(pofTableTypeField, buffer(offset + 4, 1))
        resourceDescTree :add(tableNumField, buffer(offset + 5, 1))
        resourceDescTree :add(keyLengthField, buffer(offset + 6, 2))
        resourceDescTree :add(totalSizeField, buffer(offset + 8, 4))
        offset = offset + 16
        pduLength = pduLength - 16
      end
    end

    --POF_PACKET_OUT
    if type == 14 then
      pofProtoTree :add(bufferIdField, buffer(offset, 4))
      pofProtoTree :add(packetLenField , buffer(offset+4, 2))
      pofProtoTree :add(instrNumField , buffer(offset+6, 1))
      local instrNum = buffer(offset+6, 1):uint()
      offset, pduLength = parseInstrBlock(offset + 8, pduLength - 8, instrNum, buffer, pofProtoTree)
      local pkt_out_buf = buffer(offset,pduLength - 8):tvb()
      eth_dis:call(pkt_out_buf, pinfo, pofProtoTree)
      handled=1
    end

    --POF_FLOW_MOD
    if type == 15 then
      pofProtoTree :add(entryCookieField , buffer(offset, 8))
      pofProtoTree :add(maskField , buffer(offset + 8, 8))
      pofProtoTree :add(blockCookieField , buffer(offset+24, 8))
      pofProtoTree :add(tableIdField , buffer(offset+32, 1))
      pofProtoTree :add(flowModCommandField, buffer(offset + 33, 1))
      pofProtoTree :add(idleTimeout , buffer(offset + 36, 2))
      pofProtoTree :add(hardTimeout , buffer(offset + 38, 2))
      pofProtoTree :add(priorityField , buffer(offset + 44, 2))
      pofProtoTree :add(matchNumField , buffer(offset + 46, 1))
      -- flowModFlags
      pofProtoTree :add(sendFlowRemField , buffer(offset + 48, 2))
      pofProtoTree :add(checkOverlapField , buffer(offset + 48, 2))
      pofProtoTree :add(resetCountsField , buffer(offset + 48, 2))
      pofProtoTree :add(packetCountsField , buffer(offset + 48, 2))
      pofProtoTree :add(bytesCountsField , buffer(offset + 48, 2))

      pofProtoTree :add(metaDataLenField , buffer(offset + 50, 2))

      local matchNum = buffer(offset + 46, 1):uint()
      local matchOffset = offset + 56

      parseMatchX(matchOffset, matchNum, buffer, pofProtoTree)
      handled = 1
    end

    --POF_INSTRUCTION_BLOCK_MOD
    if type == 104 then
      pofProtoTree :add(blockCookieField , buffer(offset, 8))
      pofProtoTree :add(maskField , buffer(offset + 8, 8))
      pofProtoTree :add(tableIdField , buffer(offset + 16, 1))
      pofProtoTree :add(insCommandField , buffer(offset + 17, 1))
      pofProtoTree :add(instrNumField , buffer(offset+20, 2))
      local instrNum = buffer(offset+20, 2):uint()
      offset, pduLength = parseInstrBlock(offset + 24, pduLength - 24, instrNum, buffer, pofProtoTree)
    end

    --POF_ASM_MOD
    if type == 110 then
      pofProtoTree :add(blockCookieField , buffer(offset, 8))
      pofProtoTree :add(maskField , buffer(offset + 8, 8))
      pofProtoTree :add(tableIdField , buffer(offset + 18, 1))
      pofProtoTree :add(insCommandField , buffer(offset + 19, 1))
      offset = offset + 24
      pduLength = pduLength - 24
    end

    --POF_TABLE_MOD
    if type == 18 then
      pofProtoTree :add(entryCookieField, buffer(offset, 8))
      pofProtoTree :add(maskField, buffer(offset + 8, 8))
      pofProtoTree :add(modCommandField, buffer(offset + 16, 1))
      pofProtoTree :add(tableIdField , buffer(offset + 17, 1))
      pofProtoTree :add(pofTableTypeField , buffer(offset + 18, 1))
      pofProtoTree :add(matchNumField , buffer(offset + 19, 1))
      pofProtoTree :add(keyLengthField , buffer(offset + 24, 2))
      pofProtoTree :add(metaDataLenField , buffer(offset + 26, 2))

      -- flowModFlags
      pofProtoTree :add(resetCountsField , buffer(offset + 30, 2))
      pofProtoTree :add(packetCountsField , buffer(offset + 30, 2))
      pofProtoTree :add(bytesCountsField , buffer(offset + 30, 2))

      pofProtoTree :add(defaultBlockCookie , buffer(offset + 32, 8))
      pofProtoTree :add(nameField , buffer(offset + 40, name_max_length))

      local matchNum = buffer(offset + 19, 1):uint()
      local matchOffset = offset + 104
      parseMatch(matchOffset, matchNum, buffer, pofProtoTree)
      handled = 1
    end

    --POF_MULTIPART_REQUEST
    if type == 19 then
      pofProtoTree:add(multipartTypeField, buffer(offset, 2))
      pofProtoTree:add(multipartFlagsField, buffer(offset + 2, 2))
      local multipartType = buffer(offset, 2):uint()
      local multipartReqOffset = offset + 8
      local remainBodyLen = pduLength - multipartReqOffset
      local i = 0
      while remainBodyLen > 0 do
        local reqDataLen = 0
        if multipartType == 5 then
          reqDataLen = 8
          local queueReqTree = pofProtoTree:add(pof_proto, buffer(multipartReqOffset, reqDataLen), string.format("QueueRequest[%d]", i))
          queueReqTree:add(portNoField, buffer(multipartReqOffset, 4))
          queueReqTree:add(queueIdField, buffer(multipartReqOffset + 4, 4))

        elseif multipartType == 1 then
          reqDataLen = 24
          local flowStatsReqTree = pofProtoTree:add(pof_proto, buffer(multipartReqOffset, reqDataLen), string.format("FlowStatsRequest[%d]", i))
          flowStatsReqTree:add(tableIdField, buffer(multipartReqOffset, 1))
          flowStatsReqTree:add(returnFlagField, buffer(multipartReqOffset + 1, 1))
          flowStatsReqTree:add(entryCookieField, buffer(multipartReqOffset + 8, 8))
          flowStatsReqTree:add(maskField, buffer(multipartReqOffset + 16, 8))

        elseif multipartType == 3 then
          reqDataLen = 8
          local tableStatsReqTree = pofProtoTree:add(pof_proto, buffer(multipartReqOffset, reqDataLen), string.format("TableStatsRequest[%d]", i))
          tableStatsReqTree:add(tableIdField, buffer(multipartReqOffset, 1))
          tableStatsReqTree:add(returnFlagField, buffer(multipartReqOffset + 1, 1))

        elseif multipartType == 4 then
          reqDataLen = 8
          local flowStatsReqTree = pofProtoTree:add(pof_proto, buffer(multipartReqOffset, reqDataLen), string.format("PortStatsRequest[%d]", i))
          flowStatsReqTree:add(portNoField, buffer(multipartReqOffset, 4))


        elseif multipartType == 20 then
          reqDataLen = 24
          local blockStatsReqTree = pofProtoTree:add(pof_proto, buffer(multipartReqOffset, reqDataLen), string.format("FlowStatsRequest[%d]", i))
          blockStatsReqTree:add(blockCookieField, buffer(multipartReqOffset, 8))
          blockStatsReqTree:add(maskField, buffer(multipartReqOffset + 8, 8))
          blockStatsReqTree:add(returnFlagField, buffer(multipartReqOffset + 17, 1))

        end
        remainBodyLen = remainBodyLen - reqDataLen
        multipartReqOffset = multipartReqOffset + reqDataLen
        i = i + 1
        if remainBodyLen < reqDataLen then
          break
        end
      end
      handled = 1
    end

    --POF_MULTIPART_REPLY
    if type == 20 then
      pofProtoTree:add(multipartTypeField, buffer(offset, 2))
      pofProtoTree:add(multipartFlagsField, buffer(offset + 2, 2))
      --queue stats
      local multipartType = buffer(offset, 2):uint()
      local multipartReplyOffset = offset + 8
      local remainBodyLen = pduLength - multipartReplyOffset
      local i = 0
      while remainBodyLen > 0 do
        local statsLen = buffer(multipartReplyOffset, 2):uint()
        if remainBodyLen < statsLen then
          break
        end
        -- QUEUE_STATS
        if multipartType == 5 then
          local queueStatsMinLen = 48
          local queueStatsTree = pofProtoTree:add(pof_proto, buffer(multipartReplyOffset, statsLen), string.format("QueueStats[%d]", i))

          queueStatsTree:add(lengthField, buffer(multipartReplyOffset, 2))
          queueStatsTree:add(portNoField, buffer(multipartReplyOffset + 8, 4))
          queueStatsTree:add(queueIdField, buffer(multipartReplyOffset + 12, 4))
          queueStatsTree:add(txBytesField, buffer(multipartReplyOffset + 16, 8))
          queueStatsTree:add(txPacketsField, buffer(multipartReplyOffset + 24, 8))
          queueStatsTree:add(txErrorsField, buffer(multipartReplyOffset + 32, 8))
          queueStatsTree:add(durationSecField, buffer(multipartReplyOffset + 40, 4))
          queueStatsTree:add(durationNanoSecField, buffer(multipartReplyOffset + 44, 4))
          --queue prop of stats
          local remainPropLen = statsLen - queueStatsMinLen
          local j = 0
          local queuePropOffset = multipartReplyOffset + queueStatsMinLen
          while remainPropLen > 0 do
            local queuePropType = buffer(multipartReplyOffset + queueStatsMinLen, 2):uint()
            local queuePropLen = buffer(multipartReplyOffset + queueStatsMinLen + 2, 2):uint()
            if remainBodyLen < queuePropLen then
              break
            end
            local queuePropsTree = queueStatsTree:add(pof_proto, buffer(multipartReplyOffset + queueStatsMinLen, queuePropLen), string.format("QueueProp[%d]", j))
            if queuePropType == 0xffff then
              queuePropsTree:add(occupiedDepthField, buffer(queuePropOffset + 12, 4))
              queuePropsTree:add(maxDepthField, buffer(queuePropOffset + 16, 4))
            end
            remainPropLen = remainPropLen - queuePropLen
            queuePropOffset = queuePropOffset + queuePropLen
            j = j + 1
          end

          -- FLOW_STATS
        elseif multipartType == 1 then
          local flowStatsTree = pofProtoTree:add(pof_proto, buffer(multipartReplyOffset, statsLen), string.format("FlowStats[%d]", i))
          flowStatsTree:add(lengthField, buffer(multipartReplyOffset, 2))
          flowStatsTree:add(priorityField, buffer(multipartReplyOffset + 2, 2))
          flowStatsTree:add(returnFlagField, buffer(multipartReplyOffset + 4, 1))
          flowStatsTree:add(tableIdField, buffer(multipartReplyOffset + 5, 1))
          flowStatsTree:add(metaDataLenField, buffer(multipartReplyOffset + 6, 2))
          flowStatsTree:add(idleTimeout, buffer(multipartReplyOffset + 8, 2))
          flowStatsTree:add(hardTimeout, buffer(multipartReplyOffset + 10, 2))
          -- flowModFlags
          flowStatsTree :add(sendFlowRemField , buffer(multipartReplyOffset + 12, 2))
          flowStatsTree :add(checkOverlapField , buffer(multipartReplyOffset + 12, 2))
          flowStatsTree :add(resetCountsField , buffer(multipartReplyOffset + 12, 2))
          flowStatsTree :add(packetCountsField , buffer(multipartReplyOffset + 12, 2))
          flowStatsTree :add(bytesCountsField , buffer(multipartReplyOffset + 12, 2))

          flowStatsTree :add(matchNumField , buffer(multipartReplyOffset + 14, 1))
          flowStatsTree :add(entryCookieField , buffer(multipartReplyOffset + 16, 8))
          flowStatsTree :add(blockCookieField , buffer(multipartReplyOffset + 24, 8))
          flowStatsTree :add(counterField , buffer(multipartReplyOffset + 32, 8))

          local matchNum = buffer(multipartReplyOffset + 14, 1):uint()
          local matchOffset = multipartReplyOffset + 40

          parseMatchX(matchOffset, matchNum, buffer, flowStatsTree)

          -- TABLE_STATS
        elseif multipartType == 3 then
          local tableStatsTree = pofProtoTree:add(pof_proto, buffer(multipartReplyOffset, statsLen), string.format("TableStats[%d]", i))

          tableStatsTree:add(lengthField, buffer(multipartReplyOffset, 2))
          tableStatsTree:add(tableIdField, buffer(multipartReplyOffset + 2, 1))
          tableStatsTree:add(pofTableTypeField, buffer(multipartReplyOffset + 3, 1))
          tableStatsTree:add(returnFlagField, buffer(multipartReplyOffset + 4, 1))
          tableStatsTree:add(matchNumField, buffer(multipartReplyOffset + 5, 1))
          tableStatsTree:add(keyLengthField, buffer(multipartReplyOffset + 6, 2))
          tableStatsTree:add(totalSizeField, buffer(multipartReplyOffset + 8, 4))
          tableStatsTree:add(entryCookieField, buffer(multipartReplyOffset + 16, 8))
          tableStatsTree:add(blockCookieField, buffer(multipartReplyOffset + 24, 8))
          tableStatsTree:add(counterField, buffer(multipartReplyOffset + 32, 8))
          tableStatsTree:add(nameField, buffer(multipartReplyOffset + 40, name_max_length))

          local matchNum = buffer(multipartReplyOffset + 5, 1):uint()
          local matchOffset = multipartReplyOffset + 40 + name_max_length
          parseMatch(matchOffset, matchNum, buffer, tableStatsTree)

        -- PORT_STATS
        elseif multipartType == 4 then
          local portStatsTree = pofProtoTree:add(pof_proto, buffer(multipartReplyOffset, statsLen), string.format("PortStats[%d]", i))

          portStatsTree:add(lengthField, buffer(multipartReplyOffset, 2))
          portStatsTree:add(portNoField, buffer(multipartReplyOffset + 4, 4))
          portStatsTree:add(durationSecField, buffer(multipartReplyOffset + 8, 4))
          portStatsTree:add(durationNanoSecField, buffer(multipartReplyOffset + 12, 4))
          portStatsTree:add(rxPacketsField, buffer(multipartReplyOffset + 16, 8))
          portStatsTree:add(txPacketsField, buffer(multipartReplyOffset + 24, 8))
          portStatsTree:add(rxBytesField, buffer(multipartReplyOffset + 32, 8))
          portStatsTree:add(txBytesField, buffer(multipartReplyOffset + 40, 8))
          portStatsTree:add(rxDroppedField, buffer(multipartReplyOffset + 48, 8))
          portStatsTree:add(txDroppedField, buffer(multipartReplyOffset + 56, 8))
          portStatsTree:add(rxErrorsField, buffer(multipartReplyOffset + 64, 8))
          portStatsTree:add(txErrorsField, buffer(multipartReplyOffset + 72, 8))

        -- INSTRUCTION_BLOCK_STATS
        elseif multipartType == 20 then
          local blockStatsTree = pofProtoTree:add(pof_proto, buffer(multipartReplyOffset, statsLen), string.format("InstrBlockStats[%d]", i))

          blockStatsTree:add(lengthField, buffer(multipartReplyOffset, 2))
          blockStatsTree:add(tableIdField, buffer(multipartReplyOffset + 2, 1))
          blockStatsTree:add(returnFlagField, buffer(multipartReplyOffset + 3, 1))
          blockStatsTree:add(instrNumField, buffer(multipartReplyOffset + 4, 2))
          blockStatsTree:add(blockCookieField, buffer(multipartReplyOffset + 8, 8))

          local instrNum = buffer(multipartReplyOffset + 4, 2):uint()
          offset, pduLength = parseInstrBlock(multipartReplyOffset + 16, pduLength - 16, instrNum, buffer, blockStatsTree)

        end
        remainBodyLen = remainBodyLen - statsLen
        multipartReplyOffset = multipartReplyOffset + statsLen
        i = i + 1
      end
      handled = 1
    end

    -- POF_ROLE_REQUEST、POF_ROLE_REPLY
    if type == 25 or type == 26 then
      pofProtoTree:add(controllerRoleField, buffer(offset, 4))
      pofProtoTree:add(generationIdField, buffer(offset + 8, 8))
      handled = 1
    end

    --PORT_IP_UPDATE
    if type == 38 then
      pofProtoTree:add(slotIdField, buffer(offset, 2))
      pofProtoTree:add(portIdField , buffer(offset+2, 2))
      pofProtoTree:add(ipField , buffer(offset+8, 16))
      handled=1
    end

    -- POF_ADDED
    if type == 36 then
      pofProtoTree:add(flowTypeField, buffer(offset, 2))
      handled = 1
    end

    -- POF_FAILED
    if type == 37 then
      pofProtoTree:add(flowTypeField, buffer(offset, 2))
      local flowType = buffer(offset, 2):uint()
      if flowType == 0 then
          pofProtoTree:add(flowModFailedCodeField, buffer(offset + 2, 2))

      elseif flowType == 1 then
      pofProtoTree:add(tableModFailedCodeField, buffer(offset + 2, 2))

      elseif flowType == 2 then
          pofProtoTree:add(insBlockFailedCodeField, buffer(offset + 2, 2))

      end
      handled = 1
    end


    if handled == 0 then
      pofProtoTree :add(bodyField , buffer(offset, pduLength-8))
    end

    --local proto = pinfo.curr_proto
    pinfo.cols.protocol:set("POF")
    if baseTree == tree then
      pinfo.cols.info:set(typeString)
    end

    offset = offset + pduLength - 8
  end
end

function inArray(val, table)
  for _, v in ipairs(table) do
    if v == val then
      return true
    end
  end
  return false
end

function parseMatch(matchOffset, matchNum, buffer, pofProtoTree)
  local matchLen = 8
  for i = 0, matchNum - 1, 1 do
    local matchTree = pofProtoTree:add(pof_proto, buffer(matchOffset, matchLen),string.format("Match[%d]",i))
    matchTree:add(fieldIdField, buffer(matchOffset, 2))
    matchTree:add(offsetField, buffer(matchOffset + 2, 2))
    matchTree:add(lengthField, buffer(matchOffset + 4, 2))
    matchOffset = matchOffset + matchLen
  end
end

function parseMatchX(matchOffset, matchNum, buffer, pofProtoTree)
  --local matchOffset = offset + 56
  for i = 0, matchNum - 1, 1 do
    local valueLen = math.ceil(buffer(matchOffset + 4, 2):uint() / 8)
    local matchTree = pofProtoTree:add(pof_proto, buffer(matchOffset, (8 + valueLen * 2)),string.format("Match[%d]",i))
    matchTree:add(fieldIdField, buffer(matchOffset, 2))
    matchTree:add(offsetField, buffer(matchOffset + 2, 2))
    matchTree:add(lengthField, buffer(matchOffset + 4, 2))

    matchTree:add(valueField, buffer(matchOffset + 8, valueLen))
    matchTree:add(maskField, buffer(matchOffset + 8 + valueLen, valueLen))

    matchOffset = matchOffset + 8 + valueLen * 2
  end
end

function parseInstrBlock(instrOffset, pduLength, instrNum, buffer, pofProtoTree)
  for i=0,instrNum-1,1 do
    local instrLen = buffer(instrOffset +2, 2):uint()

    local instrTree = pofProtoTree:add(pof_proto,buffer(instrOffset, instrLen),string.format("instruction[%d]",i))
    instrTree :add(instrTypeField , buffer(instrOffset, 2))
    instrTree :add(instrLenField , buffer(instrOffset + 2, 2))
    parseInstr(buffer(instrOffset, 2):uint(), instrTree, buffer(instrOffset + 8, instrLen - 8), 0)

    instrOffset = instrOffset + instrLen
    pduLength = pduLength - instrLen
  end
  return instrOffset, pduLength
end

function parseInstr(instrType, instrTree, buffer, offset)
  -- goto table
  if instrType == 1 then
    instrTree :add(valueTypeField, buffer(offset, 1))
    --instrTree :add(matchNumField, buffer(offset + 1, 1))
    --instrTree :add(offsetField, buffer(offset + 2, 2))
    instrTree :add(tableIdField, buffer(offset + 8, 2))
  end
  -- WRITE_METADATA
  if instrType == 2 then
    parseMatch(offset, 1, buffer, instrTree)
    instrTree :add(valueTypeField, buffer(offset + 8, 1))
  end
  -- WRITE_METADATA_FROM_PACKET
  if instrType == 3 then
    instrTree :add(metaDataOffsetField, buffer(offset, 2))
    instrTree :add(pktOffsetField, buffer(offset + 2, 2))
    instrTree :add(lengthField, buffer(offset + 4, 2))
    instrTree :add(metadataTypeField, buffer(offset + 6, 1))
  end
  --GOTO_DIRECT_TABLE
  if instrType == 8 then
    instrTree :add(tableIdField, buffer(offset, 1))
    instrTree :add(valueTypeField, buffer(offset + 1, 1))
    instrTree :add(pktOffsetField, buffer(offset + 2, 2))
  end
  -- MOVE_PACKET_OFFSET
  if instrType == 11 then
    instrTree :add(instrDirectionField, buffer(offset, 1))
    instrTree :add(valueTypeField, buffer(offset + 1, 1))
    instrTree :add(offsetField, buffer(offset + 8, 4))

  end
  -- set packet offset
  if instrType == 12 then
    instrTree :add(valueTypeField, buffer(offset, 1))
    instrTree :add(offsetField, buffer(offset + 8, 2))
  end
  -- branch
  if instrType == 14 then
    instrTree :add(skipInstrNumField, buffer(offset, 4))
    parseMatch(offset + 8, 1, buffer, instrTree)
    instrTree:add(valueField, buffer(offset + 16, 1))
  end
  --OUTPUT
  if instrType == 16 then
    instrTree :add(portNoField, buffer(offset + 8, 4))

  end
  -- set field
  if instrType == 17 then
    parseMatch(offset, 1, buffer, instrTree)
    local remainLen =  math.min(buffer(offset + 4, 2):uint(), buffer:len() - 16)
    instrTree:add(valueField, buffer(offset + 16, remainLen))
  end
end

local tcp_table = DissectorTable.get("tcp.port")
tcp_table :add(pof_port , pof_proto )