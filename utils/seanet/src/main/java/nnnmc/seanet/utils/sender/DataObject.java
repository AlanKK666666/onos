package nnnmc.seanet.utils.sender;

import nnnmc.seanet.utils.json.JsonUtil;


/**
 *  <pre>
 *	zabbix发送数据对象，包含发送对端主机IP，端口号，接受的item key ，发送的数据等
 * <pre/>
 *
 * @author luliangwei
 * @date   20203/12/2
 * @since  SeaCentralCtl 1.4.0
 **/
public class DataObject {
	long clock;
	String host;
	String key;
	String value;

	/**
	 * 无参构造
	 */
	public DataObject() {
	}

	/**
	 * 有参构造
	 *
	 * @param clock		发送时间
	 * @param host		对端主机
	 * @param key		zabbix服务端接受的ITEM key
	 * @param value		需要发送的消息
	 */
	public DataObject(long clock, String host, String key, String value) {
		this.clock = clock;
		this.host = host;
		this.key = key;
		this.value = value;
	}

	static public Builder builder() {
		return new Builder();
	}

	/**
	 * 数据对象构造器
	 */
	public static class Builder {
		Long clock;
		String host;
		String key;
		String value;

		Builder() {

		}

		public Builder clock(long clock) {
			this.clock = clock;
			return this;
		}

		public Builder host(String host) {
			this.host = host;
			return this;
		}

		public Builder key(String key) {
			this.key = key;
			return this;
		}

		public Builder value(String value) {
			this.value = value;
			return this;
		}

		public DataObject build() {
			if (clock == null) {
				clock = System.currentTimeMillis() / 1000;
			}
			return new DataObject(clock, host, key, value);
		}
	}

	public long getClock() {
		return clock;
	}

	public void setClock(long clock) {
		this.clock = clock;
	}

	public String getHost() {
		return host;
	}

	public void setHost(String host) {
		this.host = host;
	}

	public String getKey() {
		return key;
	}

	public void setKey(String key) {
		this.key = key;
	}

	public String getValue() {
		return value;
	}

	public void setValue(String value) {
		this.value = value;
	}

	@Override
	public String toString(){
		return JsonUtil.writeValueAsString(this);
	}

}
