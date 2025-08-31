package nnnmc.seanet.controller.pofperf.util;

import java.nio.ByteBuffer;

import org.onlab.packet.Ethernet;

public class TransUtil {
	public static int bytesToInt(byte[] bytes) {
		final ByteBuffer bb = ByteBuffer.wrap(bytes);
		return bb.getInt();
	}

	public static byte[] toBytes(int n) {
		byte[] b = new byte[4];
		b[3] = (byte) (n & 0xff);
		b[2] = (byte) (n >> 8 & 0xff);
		b[1] = (byte) (n >> 16 & 0xff);
		b[0] = (byte) (n >> 24 & 0xff);
		return b;
	}

	public static byte[] toByteArray(String arg) {
		if (arg != null) {
			char[] NewArray = new char[10000];
			char[] array = arg.toCharArray();
			int length = 0;
			for (int i = 0; i < array.length; i++) {
				if (array[i] != ' ') {
					NewArray[length] = array[i];
					length++;
				}
			}
			int EvenLength = (length % 2 == 0) ? length : length + 1;
			if (EvenLength != 0) {
				int[] data = new int[EvenLength];
				data[EvenLength - 1] = 0;
				for (int i = 0; i < length; i++) {
					if (NewArray[i] >= '0' && NewArray[i] <= '9') {
						data[i] = NewArray[i] - '0';
					} else if (NewArray[i] >= 'a' && NewArray[i] <= 'f') {
						data[i] = NewArray[i] - 'a' + 10;
					} else if (NewArray[i] >= 'A' && NewArray[i] <= 'F') {
						data[i] = NewArray[i] - 'A' + 10;
					}
				}
				byte[] byteArray = new byte[EvenLength / 2];
				for (int i = 0; i < EvenLength / 2; i++) {
					byteArray[i] = (byte) (data[i * 2] * 16 + data[i * 2 + 1]);
				}
				return byteArray;
			}
		}
		return new byte[] {};
	}

	public static String shortToHexString(short shortValue) {
		byte[] bytes = new byte[2];

		for (int i = 0; i < bytes.length; ++i) {
			bytes[i] = (byte) (shortValue >> i * 8 & 0xFF);
		}

		return Ethernet.bytesToHex(changeBytes(bytes));
	}

	private static byte[] changeBytes(byte[] a) {
		byte[] b = new byte[a.length];
		for (int i = 0; i < b.length; i++) {
			b[i] = a[b.length - i - 1];
		}
		return b;
	}
}
