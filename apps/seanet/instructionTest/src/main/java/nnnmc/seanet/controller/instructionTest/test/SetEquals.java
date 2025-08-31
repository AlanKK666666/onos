package nnnmc.seanet.controller.instructionTest.test;

import java.util.Arrays;
import java.util.HashSet;
import java.util.Objects;
import java.util.Set;

public class SetEquals {

	public static void main(String[] args) {
		Set<String> set1=new HashSet<String>();
		set1.add("hello");
		set1.add("world");

		Set<String> set2=new HashSet<String>();
		set2.add("hello");
		set2.add("world");
		
		System.out.println(set1.equals(set2));
		
		set1=null;
		set2=null;
		System.out.println(Objects.equals(set1, set2));

		
		
		
	}

}
