package org.onosproject.pof;

import org.onosproject.pof.OFMatchXSelector;
import org.onosproject.floodlightpof.protocol.OFMatchX;

import com.google.common.hash.HashCode;
import com.google.common.hash.HashFunction;
import com.google.common.hash.Hashing;

public class testhash {
	public static void main(String args[]) {
//		HashCode hashCode = null;
//    	HashFunction hashFunction = Hashing.murmur3_32();
    	
    	
    	
		OFMatchXSelector selector = new OFMatchXSelector();
		selector.addOFMatchX("1",(short)2,0,48,"adc34ef90dd0","ffffffffffff");
		System.out.println(selector.toString());
//		hashCode = hashFunction.newHasher()              
//                .putUnencodedChars(selector.toString())                                        
//                .hash();
//		System.out.println(hashCode.asInt());
		
		
		selector = new OFMatchXSelector();
		selector.addOFMatchX("1",(short)2,0,48,"8176ca51e500","ffffffffffff");
		System.out.println(selector.toString());
//		
//		hashCode = hashFunction.newHasher()              
//                .putUnencodedChars(selector.toString())                                        
//                .hash();
//		System.out.println(hashCode.asInt());
	}
}
