/*
 * Copyright 2017-present Open Networking Foundation
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package org.onosproject.pipelines.basic;

import com.google.common.collect.ImmutableList;
import com.google.common.collect.ImmutableMap;
import org.onlab.packet.DeserializationException;
import org.onlab.packet.Ethernet;
import org.onlab.util.ImmutableByteSequence;
import org.onosproject.net.ConnectPoint;
import org.onosproject.net.DeviceId;
import org.onosproject.net.Port;
import org.onosproject.net.PortNumber;

import org.onosproject.net.device.DeviceService;
import org.onosproject.net.driver.AbstractHandlerBehaviour;
import org.onosproject.net.flow.TrafficTreatment;
import org.onosproject.net.flow.criteria.Criterion;
import org.onosproject.net.flow.instructions.Instructions;
import org.onosproject.net.flow.instructions.Instruction;
import org.onosproject.net.packet.DefaultInboundPacket;
import org.onosproject.net.packet.InboundPacket;
import org.onosproject.net.packet.OutboundPacket;
import org.onosproject.net.pi.model.PiActionId;
import org.onosproject.net.pi.model.PiMatchFieldId;
import org.onosproject.net.pi.model.PiPipelineInterpreter;
import org.onosproject.net.pi.model.PiTableId;
import org.onosproject.net.pi.runtime.PiAction;
import org.onosproject.net.pi.runtime.PiActionParam;
import org.onosproject.net.pi.runtime.PiPacketMetadata;
import org.onosproject.net.pi.runtime.PiPacketOperation;

import java.nio.ByteBuffer;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static java.lang.String.format;
import static java.util.stream.Collectors.toList;
import static org.onlab.util.ImmutableByteSequence.copyFrom;
import static org.onosproject.net.PortNumber.CONTROLLER;
import static org.onosproject.net.PortNumber.FLOOD;
import static org.onosproject.net.PortNumber.TABLE;
import static org.onosproject.net.flow.instructions.Instruction.Type.OUTPUT;
import static org.onosproject.net.flow.instructions.Instructions.OutputInstruction;
import static org.onosproject.net.pi.model.PiPacketOperationType.PACKET_OUT;
import static org.onosproject.pipelines.basic.P4InfoConstants.*;
import org.onosproject.net.flow.IndexTableId;


/**
 * Interpreter implementation for basic.p4.
 */
public class BasicInterpreterImpl extends AbstractHandlerBehaviour
        implements PiPipelineInterpreter {
             
    private static final int CPU_LOOPBACK_MODE_DISABLED = 0;
    private static final int CPU_LOOPBACK_MODE_DIRECT = 1;
    private static final int CPU_LOOPBACK_MODE_INGRESS = 2;
    private static final int ETHER_TYPE_PACKET_OUT = 0xBF01;

    public static final byte[] ONE = new byte[]{1};
    public static final byte[] ZERO = new byte[]{0};

    private static final int PORT_BITWIDTH = 9;

    private static final Map<Integer, PiTableId> TABLE_MAP =
            new ImmutableMap.Builder<Integer, PiTableId>()
                    .put(0, BasicConstants.INGRESS_TABLE0_CONTROL_TABLE0)
                    .build();
    private static final Map<Criterion.Type, PiMatchFieldId> CRITERION_MAP =
            new ImmutableMap.Builder<Criterion.Type, PiMatchFieldId>()
            .put(Criterion.Type.IN_PORT, P4InfoConstants.IG_PORT)
            .put(Criterion.Type.ETH_DST, P4InfoConstants.DMAC)
        //     .put(Criterion.Type.ETH_SRC, P4InfoConstants.HDR_ETH_SRC)
        //     .put(Criterion.Type.ETH_DST_MASKED, P4InfoConstants.HDR_ETH_DST)
        //     .put(Criterion.Type.ETH_SRC_MASKED, P4InfoConstants.HDR_ETH_SRC)
            .put(Criterion.Type.ETH_TYPE, P4InfoConstants.ETH_TYPE)
        //     .put(Criterion.Type.MPLS_LABEL, P4InfoConstants.HDR_MPLS_LABEL)
            .put(Criterion.Type.VLAN_VID, P4InfoConstants.VLAN_ID)
            // TODO: re-enable support for double-vlan
            // .put(Criterion.Type.INNER_VLAN_VID, P4InfoConstants.HDR_INNER_VLAN_ID)
            .put(Criterion.Type.IPV4_DST, P4InfoConstants.IPV4_DST_ADDR)
        //     .put(Criterion.Type.IPV4_SRC, P4InfoConstants.HDR_IPV4_SRC)
            .put(Criterion.Type.IPV6_DST, P4InfoConstants.IPV6_DST_ADDR)
        //     .put(Criterion.Type.IP_PROTO, P4InfoConstants.HDR_IP_PROTO)
        //     .put(Criterion.Type.ICMPV6_TYPE, P4InfoConstants.HDR_ICMP_TYPE)
        //     .put(Criterion.Type.ICMPV6_CODE, P4InfoConstants.HDR_ICMP_CODE)
        //     .put(Criterion.Type.UDP_DST, P4InfoConstants.HDR_L4_DPORT)
        //     .put(Criterion.Type.UDP_SRC, P4InfoConstants.HDR_L4_SPORT)
        //     .put(Criterion.Type.UDP_DST_MASKED, P4InfoConstants.HDR_L4_DPORT)
        //     .put(Criterion.Type.UDP_SRC_MASKED, P4InfoConstants.HDR_L4_SPORT)
        //     .put(Criterion.Type.TCP_DST, P4InfoConstants.HDR_L4_DPORT)
        //     .put(Criterion.Type.TCP_SRC, P4InfoConstants.HDR_L4_SPORT)
        //     .put(Criterion.Type.TCP_DST_MASKED, P4InfoConstants.HDR_L4_DPORT)
        //     .put(Criterion.Type.TCP_SRC_MASKED, P4InfoConstants.HDR_L4_SPORT)
            .build();


        @Override
        public PiAction mapTreatment(TrafficTreatment treatment, PiTableId piTableId)
                throws PiInterpreterException {
                if (treatment.allInstructions().isEmpty()) {
                        // No actions means drop.
                        return PiAction.builder().withId(P4InfoConstants.INGRESS_DROP).build();
                } else if (treatment.allInstructions().size() > 1) {
                        // We understand treatments with only 1 instruction.
                        throw new PiInterpreterException("Treatment has multiple instructions");
                }

                Instruction instruction = treatment.allInstructions().get(0);
                switch (instruction.type()) {
                        case OUTPUT:
                        PortNumber port = ((OutputInstruction) instruction).port();
                        // return PiAction.builder().withId(P4InfoConstants.OUTPUT).withParameter(new PiActionParam(P4InfoConstants.PORT_NUM, port.toLong())).build();
                        return PiAction.builder().withId(P4InfoConstants.OUTPUT).build();
                        case NOACTION:
                        return PiAction.builder().withId(P4InfoConstants.NO_ACTION).build();
                        default:
                        throw new PiInterpreterException(format(
                                "Instruction type '%s' not supported", instruction.type()));
                }
        }


    private PiPacketOperation createPiPacketOperation(
            ByteBuffer data, long portNumber, int mode)
            throws PiInterpreterException {
        Collection<PiPacketMetadata> metadata = createPacketMetadata(portNumber, mode);
        return PiPacketOperation.builder()
                .withType(PACKET_OUT)
                .withData(copyFrom(data))
                .withMetadatas(metadata)
                .build();
    }

    private Collection<PiPacketMetadata> createPacketMetadata(long portNumber, int mode)
            throws PiInterpreterException {
        try {
            // int queueId = slicingService.getSystemTrafficClass().queueId().id();
            ImmutableList.Builder<PiPacketMetadata> builder = ImmutableList.builder();
            builder.add(PiPacketMetadata.builder()
                    .withId(P4InfoConstants.PAD0)
                    .withValue(copyFrom(0)
                            .fit(P4InfoConstants.PAD0_BITWIDTH))
                    .build());
            builder.add(PiPacketMetadata.builder()
                    .withId(P4InfoConstants.EGRESS_PORT)
                    .withValue(copyFrom(portNumber)
                            .fit(P4InfoConstants.EGRESS_PORT_BITWIDTH))
                    .build());
            builder.add(PiPacketMetadata.builder()
                    .withId(P4InfoConstants.PAD1)
                    .withValue(copyFrom(0)
                            .fit(P4InfoConstants.PAD1_BITWIDTH))
                    .build());
            builder.add(PiPacketMetadata.builder()
                    .withId(P4InfoConstants.QUEUE_ID)
                    .withValue(copyFrom(0)
                            .fit(P4InfoConstants.QUEUE_ID_BITWIDTH))
                    .build());
            builder.add(PiPacketMetadata.builder()
                    .withId(P4InfoConstants.PAD2)
                    .withValue(copyFrom(0)
                            .fit(P4InfoConstants.PAD2_BITWIDTH))
                    .build());
            builder.add(PiPacketMetadata.builder()
                    .withId(P4InfoConstants.CPU_LOOPBACK_MODE)
                    .withValue(copyFrom(mode)
                            .fit(P4InfoConstants.CPU_LOOPBACK_MODE_BITWIDTH))
                    .build());
            builder.add(PiPacketMetadata.builder()
                    .withId(P4InfoConstants.PAD3)
                    .withValue(copyFrom(0)
                            .fit(P4InfoConstants.PAD3_BITWIDTH))
                    .build());
            builder.add(PiPacketMetadata.builder()
                    .withId(P4InfoConstants.PAD4)
                    .withValue(copyFrom(0)
                            .fit(P4InfoConstants.PAD4_BITWIDTH))
                    .build());
            builder.add(PiPacketMetadata.builder()
                    .withId(P4InfoConstants.ETHER_TYPE)
                    .withValue(copyFrom(ETHER_TYPE_PACKET_OUT)
                            .fit(P4InfoConstants.ETHER_TYPE_BITWIDTH))
                    .build());
            return builder.build();
        } catch (ImmutableByteSequence.ByteSequenceTrimException e) {
            throw new PiInterpreterException(format(
                    "Port number '%d' too big, %s", portNumber, e.getMessage()));
        }
    }

    @Override
    public Collection<PiPacketOperation> mapOutboundPacket(OutboundPacket packet)
            throws PiInterpreterException {
        TrafficTreatment treatment = packet.treatment();

        // We support only OUTPUT instructions.
        List<Instructions.OutputInstruction> outInstructions = treatment
                .allInstructions()
                .stream()
                .filter(i -> i.type().equals(OUTPUT))
                .map(i -> (Instructions.OutputInstruction) i)
                .collect(toList());

        if (treatment.allInstructions().size() != outInstructions.size()) {
            // There are other instructions that are not of type OUTPUT.
            throw new PiInterpreterException("Treatment not supported: " + treatment);
        }

        ImmutableList.Builder<PiPacketOperation> builder = ImmutableList.builder();
        for (Instructions.OutputInstruction outInst : outInstructions) {
                // Send as-is to given port bypassing all switch tables.
                builder.add(createPiPacketOperation(packet.data(), outInst.port().toLong(), outInst.mode()));
    
        }
        return builder.build();
    }

    @Override
    public InboundPacket mapInboundPacket(PiPacketOperation packetIn, DeviceId deviceId)
            throws PiInterpreterException {
        // Assuming that the packet is ethernet, which is fine since basic.p4
        // can deparse only ethernet packets.
        Ethernet ethPkt;
        try {
            ethPkt = Ethernet.deserializer().deserialize(packetIn.data().asArray(), 0,
                                                         packetIn.data().size());
        } catch (DeserializationException dex) {
            throw new PiInterpreterException(dex.getMessage());
        }

        // Returns the ingress port packet metadata.
        Optional<PiPacketMetadata> packetMetadata = packetIn.metadatas()
                .stream().filter(m -> m.id().equals(P4InfoConstants.INGRESS_PORT))
                .findFirst();
        // Returns the table_id packet metadata.
        Optional<PiPacketMetadata> tableMetadata = packetIn.metadatas()
                .stream().filter(m -> m.id().equals(P4InfoConstants.TABLE_ID))
                .findFirst();
        // Returns the total_len packet metadata.
        // Optional<PiPacketMetadata> totalLenMetadata = packetIn.metadatas()
        //         .stream().filter(m -> m.id().equals(P4InfoConstants.TOTAL_LEN))
        //         .findFirst();
        // // Returns the cookie packet metadata.
        // Optional<PiPacketMetadata> cookieMetadata = packetIn.metadatas()
        //         .stream().filter(m -> m.id().equals(P4InfoConstants.COOKIE))
        //         .findFirst();
        
        if (packetMetadata.isPresent() && tableMetadata.isPresent()) {
                try {
                        ethPkt = Ethernet.deserializer().deserialize(packetIn.data().asArray(), 0,
                                                                     packetIn.data().size());
                    } catch (DeserializationException dex) {
                        throw new PiInterpreterException(dex.getMessage());
                    }
                //engress_port
                ImmutableByteSequence portByteSequence = packetMetadata.get().value();
                short s = portByteSequence.asReadOnlyBuffer().getShort();
                ConnectPoint receivedFrom = new ConnectPoint(deviceId, PortNumber.portNumber(s));

                //table_id
                ImmutableByteSequence tableByteSequence = tableMetadata.get().value();
                short tableId = tableByteSequence.asReadOnlyBuffer().getShort();
                
                //total_len
                // ImmutableByteSequence totalLenByteSequence = totalLenMetadata.get().value();
                // short totalLen = totalLenByteSequence.asReadOnlyBuffer().getShort();

                //cookie
                // ImmutableByteSequence cookieByteSequence = cookieMetadata.get().value();
                // long cookie = cookieByteSequence.asReadOnlyBuffer().getLong();

                ByteBuffer rawData = ByteBuffer.wrap(packetIn.data().asArray());
                // return new DefaultInboundPacket(receivedFrom, ethPkt, rawData);
                return new DefaultInboundPacket(receivedFrom, ethPkt,rawData,null,Optional.of(IndexTableId.of(tableId)),null); 

                } else {
                throw new PiInterpreterException(format(
                        "Missing metadata '%s' in packet-in received from '%s': %s",
                        P4InfoConstants.INGRESS_PORT, deviceId, packetIn));
                }
    }
    
    @Override
    public Optional<PiMatchFieldId> mapCriterionType(Criterion.Type type) {
        return Optional.ofNullable(CRITERION_MAP.get(type));
    }

    @Override
    public Optional<PiTableId> mapFlowRuleTableId(int flowRuleTableId) {
        return Optional.ofNullable(TABLE_MAP.get(flowRuleTableId));
    }
}
