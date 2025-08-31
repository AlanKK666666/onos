// Copyright 2020-present Open Networking Foundation
// SPDX-License-Identifier: Apache-2.0

// Do not modify this file manually, use `make constants` to generate this file.

package org.onosproject.pipelines.basic;

import org.onosproject.net.pi.model.PiActionId;
import org.onosproject.net.pi.model.PiActionParamId;
import org.onosproject.net.pi.model.PiActionProfileId;
import org.onosproject.net.pi.model.PiMeterId;
import org.onosproject.net.pi.model.PiPacketMetadataId;
import org.onosproject.net.pi.model.PiCounterId;
import org.onosproject.net.pi.model.PiMatchFieldId;
import org.onosproject.net.pi.model.PiTableId;
/**
 * P4Info constants.
 */
public final class P4InfoConstants {

    // hide default constructor
    private P4InfoConstants() {
    }
    //----------------------------------------- table IDs ---------------------------------------------
    public static final PiTableId INGRESS_VLAN_CLASSIFIER =
            PiTableId.of("SwitchIngress.filtering.vlan_classifier");
    public static final PiTableId INGRESS_FWD_CLASSIFIER =
            PiTableId.of("SwitchIngress.filtering.fwd_classifier");
    public static final PiTableId INGRESS_IPV4_FWD =
            PiTableId.of("SwitchIngress.forwarding.ipv4_fwd");
    public static final PiTableId INGRESS_IPV6_FWD =
            PiTableId.of("SwitchIngress.forwarding.ipv6_fwd");
    public static final PiTableId INGRESS_UDP_UDP =
            PiTableId.of("SwitchIngress.next.udp");
    public static final PiTableId ROUTING_IPV4_HOST =
            PiTableId.of("SwitchIngress.rounting.ipv4_host");
    public static final PiTableId ROUTING_IPV4_LPM =
            PiTableId.of("SwitchIngress.rounting.ipv4_lpm");
    public static final PiTableId ROUTING_IPV6_HOST =
            PiTableId.of("SwitchIngress.rounting.ipv6_host");
    public static final PiTableId ROUTING_IPV6_LPM =
            PiTableId.of("SwitchIngress.rounting.ipv6_lpm");
    //20221025
    public static final PiTableId INGRESS_NEXT_STEALTH =
            PiTableId.of("SwitchIngress.next.stealth");
    //20221108
    public static final PiTableId INGRESS_OFIB =
            PiTableId.of("SwitchIngress.rounting.ofib");
    public static final PiTableId INGRESS_DST_SEAID =
            PiTableId.of("SwitchIngress.next.dst_seaid");
    public static final PiTableId INGRESS_IDP_FLAG =
            PiTableId.of("SwitchIngress.next.idp_flag");


    //------------------------------------- Match field IDs ---------------------------------------------
    public static final PiMatchFieldId IG_PORT = PiMatchFieldId.of("ig_port");
    public static final int IG_PORT_BITWIDTH = 9;
    public static final PiMatchFieldId VLAN_ID = PiMatchFieldId.of("vlan_id");
    public static final int VLAN_ID_BITWIDTH = 12;

    public static final PiMatchFieldId DMAC = PiMatchFieldId.of("dmac");
    public static final int DMAC_BITWIDTH = 48;
    public static final PiMatchFieldId ETH_TYPE = PiMatchFieldId.of("eth_type");
    public static final int ETH_TYPE_BITWIDTH = 16;

    public static final PiMatchFieldId IPV4_DST_ADDR = PiMatchFieldId.of("ipv4.dst_addr");
    public static final int IPV4_DST_ADDR_BITWIDTH = 32;
    public static final PiMatchFieldId IPV4_PROTOCOL = PiMatchFieldId.of("ipv4.protocol");
    public static final int IPV4_PROTOCOL_BITWIDTH = 8;

    public static final PiMatchFieldId IPV6_DST_ADDR = PiMatchFieldId.of("ipv6.dst_addr");
    public static final int IPV6_DST_ADDR_BITWIDTH = 128;
    public static final PiMatchFieldId IPV6_NEXT_HDR = PiMatchFieldId.of("ipv6.next_hdr");
    public static final int IPV6_NEXT_HDR_BITWIDTH = 128;

    public static final PiMatchFieldId UDP_DST_PORT = PiMatchFieldId.of("udp.dst_port");
    public static final int UDP_DST_PORT_BITWIDTH = 16;

    public static final PiMatchFieldId HDR_IPV4_DST_ADDR = PiMatchFieldId.of("hdr.ipv4.dst_addr");
    public static final int HDR_IPV4_DST_ADDR_BITWIDTH = 32;

    public static final PiMatchFieldId HDR_IPV6_DST_ADDR = PiMatchFieldId.of("hdr.ipv6.dst_addr");
    public static final int HDR_IPV6_DST_ADDR_BITWIDTH = 32;

    //20221025
    public static final PiMatchFieldId IDP_IRA_FLAG = PiMatchFieldId.of("idp.ira_flag");
    public static final int IDP_IRA_FLAG_BITWIDTH = 8;

    public static final PiMatchFieldId IDP_TTL = PiMatchFieldId.of("idp.ttl");
    public static final int IDP_TTL_BITWIDTH = 4;

    //20221108
    public static final PiMatchFieldId DST_EID = PiMatchFieldId.of("idp.dst_eid");
    public static final int DST_EID_BITWIDTH = 160;


    //------------------------------------------ Packet Metadata IDs ---------------------------------------------------
    public static final PiPacketMetadataId PAD0 = PiPacketMetadataId.of("pad0");
    public static final int PAD0_BITWIDTH = 7;
    public static final PiPacketMetadataId PAD1 = PiPacketMetadataId.of("pad1");
    public static final int PAD1_BITWIDTH = 3;
    public static final PiPacketMetadataId PAD2 = PiPacketMetadataId.of("pad2");
    public static final int PAD2_BITWIDTH = 7;
    public static final PiPacketMetadataId PAD3 = PiPacketMetadataId.of("pad3");
    public static final int PAD3_BITWIDTH = 16;
    public static final PiPacketMetadataId PAD4 = PiPacketMetadataId.of("pad4");
    public static final int PAD4_BITWIDTH = 48;
    public static final PiPacketMetadataId EGRESS_PORT = PiPacketMetadataId.of("egress_port");
    public static final int EGRESS_PORT_BITWIDTH = 9;
    public static final PiPacketMetadataId QUEUE_ID = PiPacketMetadataId.of("queue_id");
    public static final int QUEUE_ID_BITWIDTH = 5;
    public static final PiPacketMetadataId CPU_LOOPBACK_MODE = PiPacketMetadataId.of("packet_out_mode");
    public static final int CPU_LOOPBACK_MODE_BITWIDTH = 1;
    public static final PiPacketMetadataId ETHER_TYPE = PiPacketMetadataId.of("ether_type");
    public static final int ETHER_TYPE_BITWIDTH = 16;

    public static final PiPacketMetadataId INGRESS_PORT = PiPacketMetadataId.of("ingress_port");
    public static final int INGRESS_PORT_BITWIDTH = 9;

    public static final PiPacketMetadataId TABLE_ID = PiPacketMetadataId.of("table_id");
    public static final int TABLE_ID_BITWIDTH = 16;

    public static final PiPacketMetadataId TOTAL_LEN = PiPacketMetadataId.of("total_len");
    public static final int TOTAL_LEN_BITWIDTH = 16;

    public static final PiPacketMetadataId COOKIE = PiPacketMetadataId.of("cookie");
    public static final int COOKIE_BITWIDTH = 64;


       // -------------------------------------------- Action IDs  --------------------------------------------------
    public static final PiActionId INGRESS_DROP = PiActionId.of("ingress.drop");
    public static final PiActionId OUTPUT = PiActionId.of("ingress.output");
    public static final PiActionId NO_ACTION = PiActionId.of("NoAction");
    public static final PiActionId NOP = PiActionId.of("nop");

    public static final PiActionId FILTERING_DROP = PiActionId.of("SwitchIngress.filtering.drop");
    public static final PiActionId FILTERING_PERMIT = PiActionId.of("SwitchIngress.filtering.permit");
    public static final PiActionId FILTERING_PUNT_TO_CPU = PiActionId.of("SwitchIngress.filtering.punt_to_cpu");
    public static final PiActionId FORWARDING_PUNT_TO_CPU = PiActionId.of("SwitchIngress.forwarding.punt_to_cpu");
    public static final PiActionId FORWARDING_DROP = PiActionId.of("SwitchIngress.forwarding.drop");
    public static final PiActionId FORWARDING_PERMIT = PiActionId.of("SwitchIngress.forwarding.permit");
    public static final PiActionId FORWARDING_SKIP_L4 = PiActionId.of("SwitchIngress.forwarding.skip_l4");

    public static final PiActionId UDP_PUNT_TO_CPU = PiActionId.of("SwitchIngress.next.punt_to_cpu");
    public static final PiActionId UDP_DROP = PiActionId.of("SwitchIngress.udp.drop");
    public static final PiActionId ROUTING_IPV4_FWD = PiActionId.of("SwitchIngress.rounting.ipv4_fwd");
    public static final PiActionId ROUTING_IPV6_FWD = PiActionId.of("SwitchIngress.rounting.ipv6_fwd");

    public static final PiActionId PUSH_VLAN = PiActionId.of("SwitchIngress.rounting.push_vlan");
    public static final PiActionId SEND = PiActionId.of("SwitchIngress.rounting.send");
    public static final PiActionId ROUTING_DROP = PiActionId.of("SwitchIngress.rounting.drop");
    public static final PiActionId ROUTING_PUNT_TO_CPU = PiActionId.of("SwitchIngress.rounting.punt_to_cpu");
    public static final PiActionId NEXT_PUNT_TO_CPU = PiActionId.of("SwitchIngress.next.punt_to_cpu");
    //20221025
    public static final PiActionId NEXT_HIT_STEALTH = PiActionId.of("SwitchIngress.next.hit_stealth");
    public static final PiActionId NEXT_TO_FIB = PiActionId.of("SwitchIngress.next.to_fib");
    public static final PiActionId OFIB_FWD = PiActionId.of("SwitchIngress.rounting.ofib_fwd");

    //20221108
    public static final PiActionId HIT_DST_SEAID = PiActionId.of("SwitchIngress.next.hit_dst_seaid");

    // Action Param IDs

    public static final PiActionParamId PORT = PiActionParamId.of("port");
    public static final PiActionParamId NEW_MAC_DA = PiActionParamId.of("new_mac_da");
    public static final PiActionParamId NEW_MAC_SA = PiActionParamId.of("new_mac_sa");
    public static final PiActionParamId VID = PiActionParamId.of("vid");
    public static final PiActionParamId AC_TABLE_ID = PiActionParamId.of("table_id");

    public static final PiActionParamId DST_IPV6 = PiActionParamId.of("dst_ipv6");
    public static final PiActionParamId SRC_IPV6 = PiActionParamId.of("src_ipv6");

    public static final PiActionParamId OFIB_NEXT_HOP_IPV6_ADDR = PiActionParamId.of("next_hop_ipv6_addr");
    public static final PiActionParamId IPV6_ADDR = PiActionParamId.of("ipv6_addr");


    //-------------------------------------- pkin table_id ------------------------------------------------

    public static final short VLAN_CLASSIFIER = 0;
    public static final short HIDDEN = 1;
    public static final short FWD_CLASSIFIER = 2;
    public static final short IPV4_FWD = 4;
    public static final short IPV6_FWD = 6;
    public static final short UDP = 11;
    public static final short DST_SEAID = 15;
    public static final short IPV4_HOST = 40;
    public static final short IPV4_LPM = 41;
    public static final short IPV6_HOST = 60;
    public static final short IPV6_LPM = 61;

} 
