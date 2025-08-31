package nnnmc.seanet.utils.json;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;

import java.io.File;
import java.io.IOException;

/**
 * @author luliangwei
 * @date 2023年12月02日
 */
public class JsonUtil {

	/**
	 * JSON转会mapper
	 */
	private static final ObjectMapper MAPPER = new ObjectMapper();

	/**
	 * 将Java对象转换成Json字符串
	 *
	 * @param value Java对象
	 * @return  转换后的字符串
	 * @throws RuntimeException json转化错误时抛出该异常
	 */
	public static String writeValueAsString(Object value) {
		try {
			return MAPPER.writeValueAsString(value);
		} catch (JsonProcessingException e) {
			throw new RuntimeException(e);
		}
	}

	/**
	 * 将Json对象转会成json字节数组
	 *
	 * @param value json对象
	 * @return  字节数组
	 * @throws RuntimeException 转换错误时抛出该异常
	 */
	public static byte[] writeValueAsBytes(Object value) {
		try {
			return MAPPER.writeValueAsBytes(value);
		} catch (JsonProcessingException e) {
			throw new RuntimeException(e);
		}
	}

	/**
	 * 读取Json对象中某个key对应的VALUE值
	 *
	 * @param jsonStr   json对象字符串
	 * @param targetKey 目标值对应的key
	 * @return  目标值字符串
	 * @throws IOException json解析错误抛出该异常
	 */
	public static String readJsonValue(String jsonStr, String targetKey) throws IOException{
		JsonNode jsonNode = MAPPER.readTree(jsonStr);
		JsonNode targetNode = jsonNode.get(targetKey);
		return targetNode.asText();
	}

	/**
	 * 从文件读取配置文件
	 *
	 * @param file	文件内容
	 * @return jsonNode
	 * @throws IOException 读取json文件错误抛出该异常
	 */
	public static JsonNode readJsonFile(File file) throws IOException{
		return MAPPER.readTree(file);
	}

	/**
	 * 创建json节点
	 * @return	json节点
	 */
	public static ObjectNode createNode() {
		return MAPPER.createObjectNode();
	}

	/**
	 * 将json字符串转换成ObjectNode
	 *
	 * @param jsonStr	json字符串
	 * @return	json节点对象
	 * @throws JsonProcessingException	.
	 */
	public static ObjectNode createNode(String jsonStr) throws JsonProcessingException {
		return (ObjectNode) MAPPER.readTree(jsonStr);
	}

	/**
	 * 合并两个json节点为一个新节点
	 *
	 * @param key1          节点1对应key
	 * @param node1    		节点1
	 * @param key2          节点2对应的key
	 * @param node2     	节点2
	 * @return  合并后的新节点
	 */
	public static ObjectNode combine(String key1, ObjectNode node1, String key2, ObjectNode node2) {
		ObjectNode parent = MAPPER.createObjectNode();
		parent.set(key1, node1);
		parent.set(key2, node2);
		return parent;
	}

	/**
	 * 为jsonnode包装外层为一个json新的对象
	 *
	 * @param key		json对象的key
	 * @param jsonNode	json对象
	 * @return	新的json对象
	 */
	public static ObjectNode combineJsonNode(String key, JsonNode jsonNode) {
		ObjectNode parent = MAPPER.createObjectNode();
		parent.set(key, jsonNode);
		return parent;
	}

	/**
	 * 给节点外面包装一层
	 * @param key       key
	 * @param node    包装的节点
	 * @return      包装后的节点
	 */
	public static ObjectNode combine(String key, ObjectNode node) {
		ObjectNode parent = MAPPER.createObjectNode();
		parent.set(key, node);
		return parent;
	}
}
