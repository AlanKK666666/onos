-- copy idp.lua to Wireshark installation directory
-- append dofile(DATA_DIR.."idp.lua") to the tail of init.lua



local seaid_type_labels = {
	[0] = "Service",
	[1] = "Data",
	[2] = "Reserved",
	[3] = "Reserved",
	[4] = "Reserved",
	[5] = "Reserved",
	[6] = "Reserved",
	[7] = "Reserved",
	[8] = "Reserved",
	[9] = "Reserved",
	[10] = "Reserved",
	[11] = "Reserved",
	[12] = "Reserved",
	[13] = "Reserved",
	[14] = "Reserved",
	[15] = "Reserved"
}

local idp_proto_desc_table = {
	[0] = "SCMP-ID",
	[1] = "SEADP",
	[2] = "SEAUP",
	[3] = "SEASP",
	[65] = "NACK/NACK_REPLY"
}

local MuCMP_code_desc = {
	[1] = "Join",
	[2] = "Join-Ack",
	[3] = "Graft",
	[4] = "Graft-Ack",
	[5] = "Prune",
	[6] = "Prune-Ack",
	[7] = "Heart-Beat",
	[8] = "Update",
	[9] = "Update-Ack",
	[10] = "BANDWIDTH_QUERY",
	[11] = "BANDWIDTH_QUERY_ACK"
}

local scmp_id_type_table = {
	[1] = "MuCMp",
	[2] = "MpCmp"
}

local multicast_custom_info_table = {
	[0] = "source-pe",
	[1] = "cluster-flag",
	[2] = "url",
	[3] = "tree-level",
	[4] = "graft-type",
	[5] = "join-type",
	[6] = "isp",
	[7] = "heartbeat-info",
	[8] = "update-info",
	[9] = "ppp-cluster-id",
	[0xa] = "join-src-ip",
	[0xb] = "bandwidth",
	[0xc] = "seqNUm",
	[0xd] = "province",
	[0xe] = "lossRate"
}

local tlv_type_table = {
	[0] = multicast_custom_info_table
}

local idp_proto_label = "SEANet-IDP"
local idp_proto_desc = "SEANet IDP Protocol"

local idp_proto = Proto(idp_proto_label, idp_proto_desc, idp_proto_desc)

local versionField = ProtoField.uint8("Version", "Version", base.HEX)
local typeField = ProtoField.uint8("Type", "Type", base.HEX)
local pTypeField = ProtoField.uint8("PType", "PType", base.HEX, idp_proto_desc_table)
local headerLengthField = ProtoField.uint8("HeaderLength", "HeaderLength", base.DEC)
local XTransFlagsField = ProtoField.uint8("XTransFlags", "XTransFlags", base.HEX)
local resetField = ProtoField.uint8("reset", "reset", base.DEC)
local retransField = ProtoField.uint8("retrans", "retrans", base.DEC)
local numField = ProtoField.uint8("num", "num", base.DEC)
local rsipField = ProtoField.bytes("RSIP", "RSIP", base.NONE)
local rpnField = ProtoField.uint32("RPN", "RPN", base.HEX)
local codeField = ProtoField.uint8("code", "code", base.HEX)
local maskField = ProtoField.uint64("mask", "mask", base.HEX)
local packetNumField = ProtoField.uint32("packetNum", "packetNum", base.HEX)

--------------------------idpv6头相关--------------------------------
local IrAField = ProtoField.uint8("IrA", "IrA", base.DEC)
local EAField = ProtoField.uint8("EA", "EA", base.DEC)
local AuNumField = ProtoField.uint8("AuNum", "AuNum", base.DEC)
local QPField = ProtoField.uint8("QP", "QP", base.DEC)

local seaIdTypeField = ProtoField.uint8("SeaIdType", "SeaIdType", base.DEC)
local seaIdLengthField = ProtoField.uint8("SeaIdLength", "SeaIdLength", base.DEC)
local srvTypeField = ProtoField.string("srvType", "srvType")
local RoSTField = ProtoField.string("RoST", "RoST")
local destSeaIdField = ProtoField.bytes("destSeaId", "destSeaId", base.NONE)
local srcSeaIdField = ProtoField.bytes("srcSeaId", "srcSeaId", base.NONE)
local IrATCField = ProtoField.uint8("IrATC", "IrATC", base.DEC)
local IrAASField = ProtoField.uint8("IrAAS", "IrAAS", base.DEC)
local IrATypeField = ProtoField.uint8("IrAType", "IrAType", base.DEC)
local IrAParaField = ProtoField.uint16("IrAPara", "IrAPara", base.DEC)
local extendAddrField = ProtoField.bytes("extendAddr", "extendAddr", base.NONE)
local seaIdAddrField = ProtoField.bytes("seaIdAddr", "seaIdAddr", base.NONE)

-- SCMP-ID
local scmpIdTypeField = ProtoField.uint8("ScmpIdType", "ScmpIdType", base.HEX, scmp_id_type_table)
local scmpIdChecksumField = ProtoField.uint16("scmpIdChecksum", "scmpIdChecksum", base.HEX)
local muCMPCodeDescField = ProtoField.uint8("MuCMPCodeDesc", "MuCMPCodeDesc", base.HEX, MuCMP_code_desc)

local muCMPTlvTypeField = ProtoField.uint16("Type", "Type", base.HEX, tlv_type_table[0]);
local tlvLenField = ProtoField.uint16("Length", "Length", base.DEC);
local tlvValueField = ProtoField.bytes("Value", "Value", base.NONE)

idp_proto.fields = { versionField, typeField, pTypeField, headerLengthField, XTransFlagsField, resetField, retransField, numField, rsipField, rpnField, codeField, maskField, seaIdTypeField, seaIdLengthField, srvTypeField, RoSTField,
					 dstSeaidField, IrAField, EAField, AuNumField, QPField, destSeaIdField, srcSeaIdField, IrATCField, IrAASField, IrATypeField, IrAParaField, extendAddrField, seaIdAddrField, packetNumField,
					 scmpIdTypeField, scmpIdChecksumField, muCMPCodeDescField, muCMPTlvTypeField, tlvLenField, tlvValueField }

local tlvHeaderLen = 4;
local scmpIDHeaderLen = 4;

function idp_proto.dissector(buffer, pinfo, tree)

	local len = buffer:len()
	local offset = pinfo.desegment_offset or 0

	local idpProtoTree = tree:add(idp_proto, buffer(offset, len), idp_proto_label)
	local bitmap = bit.rshift(buffer(0, 1):uint(), 2)

	if (bitmap == 0x00) then
		local idpOffset
		local headLength = buffer(2, 1):uint()
		local pType = buffer(1, 1):uint()
		local idpv6Tree = idpProtoTree:add(idp_proto, buffer(offset, headLength), string.format("idpv6"))

		idpv6Tree:add(versionField, buffer(0, 1))
		idpv6Tree:add(pTypeField, buffer(1, 1))
		idpv6Tree:add(headerLengthField, buffer(2, 1))
		local IrA = bit.rshift(bit.band(buffer(3, 1):uint(), 0x80), 7)
		local EA = bit.rshift(bit.band(buffer(3, 1):uint(), 0x40), 6)
		local AuNum = bit.rshift(bit.band(buffer(3, 1):uint(), 0x38), 3)
		idpv6Tree:add(IrAField, IrA)
		idpv6Tree:add(EAField, EA)
		idpv6Tree:add(AuNumField, AuNum)

		idpv6Tree:add(seaIdTypeField, buffer(4, 1))
		local sseaIdType = bit.band(buffer(4, 1):uint(), 0x0F)
		local seaIdLength = buffer(5, 1):uint()
		idpv6Tree:add(seaIdLengthField, seaIdLength)
		idpv6Tree:add(srvTypeField, bit.rshift(bit.band(buffer(6, 1):uint(), 0xFC), 2))
		idpv6Tree:add(RoSTField, bit.rshift(bit.band(buffer(6, 1):uint(), 0x03), 2))
		idpv6Tree:add(QPField, buffer(7, 1))
		idpv6Tree:add(destSeaIdField, buffer(8, 20))
		idpOffset = 8 + 20

		if (sseaIdType ~= 0) then
			idpv6Tree:add(srcSeaIdField, buffer(idpOffset, 20))
			idpOffset = idpOffset + 20
		end

		if (IrA == 1) then
			idpv6Tree:add(IrATCField, buffer(idpOffset, 1))
			idpv6Tree:add(IrAASField, buffer(idpOffset + 1, 1))
			idpv6Tree:add(IrATypeField, bit.rshift(bit.band(buffer(idpOffset + 2, 2):uint(), 0xF000), 12))
			idpv6Tree:add(IrAParaField, bit.band(buffer(idpOffset + 2, 2):uint(), 0x0FFF))
			idpOffset = idpOffset + 4
		end
		if (EA == 1) then
			idpv6Tree:add(extendAddrField, buffer(idpOffset, 16))
			idpOffset = idpOffset + 16
		end

		for i = 0, AuNum - 1, 1 do
			local seaIdTree = idpv6Tree:add(idp_proto, buffer(idpOffset, 20), string.format("SeaId[%d]", i))
			seaIdTree:add(seaIdAddrField, buffer(idpOffset, 20))
			idpOffset = idpOffset + 20
		end

		--------------------------- SeaTL -----------------------------
		offset = offset + headLength
		-- local typeString = idp_proto_desc_table[1]
		if (len > headLength) then
			local typeString = idp_proto_desc_table[pType]
			if (pType == 0x01 or pType == 0x02 or pType == 0x03) then
				local seaTLHeaderLengh = buffer(offset + 2, 1):uint()
				local seaTLTree = idpProtoTree:add(idp_proto, buffer(offset, seaTLHeaderLengh), string.format("SeaTL"))
				seaTLTree:add(versionField, buffer(offset, 1))
				seaTLTree:add(typeField, buffer(offset + 1, 1))
				seaTLTree:add(headerLengthField, buffer(offset + 2, 1))
				local seaTLOffset
				seaTLOffset = offset + 3
				local XTransFlag = bit.rshift(bit.band(buffer(seaTLOffset, 1):uint(), 0x80), 7)
				if (XTransFlag == 1) then
					seaTLOffset = seaTLOffset + 1
					seaTLTree:add(XTransFlagsField, buffer(seaTLOffset, 1))
					local Rflag = bit.rshift(bit.band(buffer(seaTLOffset, 1):uint(), 0x80), 7)
					if (Rflag == 1) then
						seaTLOffset = seaTLOffset + 1
						local rPara = buffer(seaTLOffset, 1):uint()
						seaTLTree:add(resetField, bit.rshift(bit.band(rPara, 0x80), 7))
						seaTLTree:add(retransField, bit.rshift(bit.band(rPara, 0x40), 6))
						seaTLTree:add(numField, bit.rshift(bit.band(rPara, 0x30), 4))
						seaTLOffset = seaTLOffset + 1
						seaTLTree:add(rsipField, buffer(seaTLOffset, 16))
						seaTLOffset = seaTLOffset + 16
						seaTLTree:add(rpnField, buffer(seaTLOffset, 4))
						offset = offset + seaTLHeaderLengh - 6
						seaTLTree:add(packetNumField, buffer(offset, 4))
					end
				end
				pinfo.cols.info:set(typeString)
			elseif (pType == 0x00) then
				local totalLen = parseMuCMP(buffer(offset), idpProtoTree)
				offset = offset + totalLen
			end
		end
	else
		local pType = buffer(0, 1):uint()
		local code = buffer(1, 1):uint()
		local typeString = idp_proto_desc_table[pType]

		idpProtoTree:add(pTypeField, buffer(0, 1))
		offset = offset + 1
		idpProtoTree:add(codeField, buffer(offset, 1))
		offset = offset + 3
		idpProtoTree:add(rpnField, buffer(offset, 4))
		offset = offset + 4
		idpProtoTree:add(maskField, buffer(offset, 8))

		pinfo.cols.info:set(typeString)
		pinfo.cols.protocol:set(idp_proto_label)

		pinfo.desegment_len = 0

		local typeString = idp_proto_desc_table[pType]


	end
	pinfo.cols.protocol:set(idp_proto_label)

	pinfo.desegment_len = 0

end

function parseMuCMP(buffer, protoTree)
	local bufferLen = buffer:len()
	if bufferLen < scmpIDHeaderLen then
		return 0
	end

	local offset = 0
	local scmpIdTree = protoTree:add(idp_proto, buffer(offset, bufferLen), string.format("SCMP-ID"))

	local scmpIdType = buffer(offset, 1):uint()
	scmpIdTree:add(scmpIdTypeField, buffer(offset, 1))

	if (scmpIdType == 0x1) then
		-- MuCMp
		scmpIdTree:add(muCMPCodeDescField, buffer(offset + 1, 1))
	end
	scmpIdTree:add(scmpIdChecksumField, buffer(offset + 2, 2))

	local remainLen = bufferLen - scmpIDHeaderLen
	if remainLen <= 0 then
		return scmpIDHeaderLen
	end
	local totalTlvLen = parseAllTlv(buffer(offset + scmpIDHeaderLen), protoTree)

	return scmpIDHeaderLen + totalTlvLen
end

function parseAllTlv(buffer, protoTree)
	local bufferLen = buffer:len()
	local totalLen = 0
	local offset = 0
	while (bufferLen > tlvHeaderLen)
	do
		local tlvLen = parseTlv(0, buffer(offset, bufferLen), protoTree)
		bufferLen = bufferLen - tlvLen
		totalLen = totalLen + tlvLen
		offset = offset + tlvLen
	end
	return totalLen
end

function parseTlv(offset, buffer, protoTree)
	local bufferLen = buffer:len()
	if bufferLen < tlvHeaderLen then
		return 0
	end

	local length = buffer(offset + 2, 2):uint()
	local valueLen = math.min(bufferLen - tlvHeaderLen, length)

	local tlvTree = protoTree:add(idp_proto, buffer(offset, tlvHeaderLen + valueLen), string.format("info"))
	tlvTree:add(muCMPTlvTypeField, buffer(offset, 2))
	tlvTree:add(tlvLenField, buffer(offset + 2, 2))
	tlvTree:add(tlvValueField, buffer(offset + tlvHeaderLen, valueLen))

	return tlvHeaderLen + valueLen
end

local ipv6_next_table = DissectorTable.get("ip.proto")
ipv6_next_table:add(146, idp_proto)

