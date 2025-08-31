package org.onosproject.pof;

public class FieldId {
	/**
	 * match field comes from inport
	 */
	public static final short INPORT = 1;
	
	/**
	 * match field comes from packet
	 */
	public static final short PACKET = 2;
	/**
	 * match field comes from PACKET_METADATA
	 */
	public static final short PACKET_METADATA = 3;
	/**
	 * match field comes from GLOBAL_METADATA1
	 */
	public static final short GLOBAL_METADATA1 = 4;
	/**
	 * match field comes from GLOBAL_METADATA2
	 */
	public static final short GLOBAL_METADATA2 = 5;
	/**
	 * match field comes from GLOBAL_METADATA3
	 */
	public static final short GLOBAL_METADATA3 = 6;
	/**
	 * match field comes from PORT_STATUS
	 */
	public static final short PORT_STATUS = 7;
	/**
	 * match field comes from FLOW_METADATA
	 */
	public static final short FLOW_METADATA = 8;
	/**
	 * match field comes from offset
	 */
	public static final short OFFSET = 9;
	
	public static final short OUTPORT = 10;
	
}
