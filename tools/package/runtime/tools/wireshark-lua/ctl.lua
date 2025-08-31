--Wireshark安装目录下 init.lua 文件末尾加上
--dofile(DATA_DIR.."ctl.lua")
--ctl.lua也放Wireshark安装目录下

local ctl_proto = Proto("CTL", "CTL Protocol", "CTL Protocol")


local versionField = ProtoField.uint8("Version", "Version", base.DEC)
local typeField = ProtoField.uint8("Type", "Type", base.DEC)
local lengthField = ProtoField.uint16("Length", "Length", base.DEC)
local xidField = ProtoField.uint32("Xid", "Xid", base.DEC)
local bodyField = ProtoField.string("Body", "Body")

local deviceIdField = ProtoField.uint32("DeviceId", "DeviceId", base.DEC)
local tableIdField = ProtoField.uint8("TableId", "TableId", base.DEC)
local entryIdField = ProtoField.uint32("EntryId", "EntryId", base.HEX)
local instrNumField = ProtoField.uint16("InstrNum", "InstrNum", base.DEC)
local blockCookieField = ProtoField.uint64("BlockCookie", "BlockCookie", base.DEC)
local instrTypeField = ProtoField.string("InstrType", "InstrType")
local instrLenField = ProtoField.uint16("InstrLen", "InstrLen", base.DEC)
local entryCookieField = ProtoField.uint64("EntryCookie", "EntryCookie", base.DEC)

local ctl_labels = {
  [0] = "CTL_LOGIN",
  [1] = "CTL_ECHO",
  [2] = "CTL_SUB",
  [3] = "CTL_UNSUB",
  [4] = "CTL_PKTIN",
  [5] = "CTL_FLOWREMOVED",
  [6] = "CTL_PACKETOUT",
  [7] = "CTL_FLOWMOD",
  [8] = "CTL_INSTRMOD",
  [11] = "CTL_MULTIPART_REQUEST",
  [12] = "CTL_MULTIPART_REPLY",
  [13] = "CTL_ADDED_OR_FAILED",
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


ctl_proto.fields = {versionField , typeField , lengthField,xidField ,bodyField ,deviceIdField, tableIdField, entryIdField, blockCookieField, instrNumField, instrTypeField, instrLenField, entryCookieField}

local eth_dis = Dissector.get("eth_withoutfcs")

function ctl_proto.dissector(buffer, pinfo, tree)

  local len = buffer:len()
  local offset = pinfo.desegment_offset or 0

  while true do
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

    local pduLength = buffer(offset+2, 2):le_uint()

    if len - offset < pduLength then
      pinfo.desegment_len = pduLength-len
      pinfo.desegment_offset = offset
      return
    end

	local type = buffer(offset+1, 1):uint()
    local typeString = ctl_labels[type]

    local ctlProtoTree = tree:add(ctl_proto , buffer(offset, pduLength), typeString)

    ctlProtoTree :add(versionField, buffer(offset, 1))

    ctlProtoTree :add(typeField , buffer(offset+1, 1))

    ctlProtoTree :add(lengthField , buffer(offset+2, 2):le_uint())

    ctlProtoTree :add(xidField , buffer(offset+4, 4):le_uint())


	if type == 4 or type == 5 then
		ctlProtoTree :add(deviceIdField , buffer(offset+8, 4):le_uint())
		ctlProtoTree :add(tableIdField , buffer(offset+15, 1):le_uint())
		ctlProtoTree :add(entryIdField , buffer(offset+16, 8))
	end


	if type == 6 then
		ctlProtoTree :add(deviceIdField , buffer(offset+8, 4):le_uint())
	end

	if type == 7 then
		ctlProtoTree :add(deviceIdField , buffer(offset+8, 4):le_uint())
		ctlProtoTree :add(tableIdField , buffer(offset+32+32+8, 1))
        ctlProtoTree :add(blockCookieField , buffer(offset+24+32+8, 8))
		ctlProtoTree :add(entryCookieField , buffer(offset+32+8, 8))
	end

	if type == 8 then
		ctlProtoTree :add(deviceIdField , buffer(offset+8, 4):le_uint())
		ctlProtoTree :add(blockCookieField , buffer(offset+32+8, 8))
        ctlProtoTree :add(instrNumField , buffer(offset+20+32+8, 2))
        local instrNum = buffer(offset+20+32+8, 2):uint()
        local instrOffset = offset+24+32+8
        for i=0,instrNum-1,1 do
          local instrLen = buffer(instrOffset+2, 2):uint()

          local instrTree = ctlProtoTree:add( ctl_proto,buffer(instrOffset, instrLen),string.format("instruction[%d]",i))
          local instrType = buffer(instrOffset, 2):uint()
          local instrTypeString = instr_type_labels[instrType]
          instrTree :add(instrTypeField , instrTypeString)
          instrTree :add(instrLenField , buffer(instrOffset+2, 2))
          instrOffset = instrOffset+instrLen
        end
	end


	ctlProtoTree :add(bodyField , buffer(offset+8, pduLength-8))



    pinfo.cols.protocol:set("CTL")
    pinfo.cols.info:set(typeString)

    offset = offset + pduLength

  end

end

local tcp_table = DissectorTable.get("tcp.port")
tcp_table :add(6644 , ctl_proto )
tcp_table :add(6645 , ctl_proto )