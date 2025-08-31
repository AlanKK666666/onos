package nnnmc.seanet.controller.api;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;



/**
 * common response object for http api
 */
public class CommonResponse {
	private final Logger log = LoggerFactory.getLogger(getClass());
	
    private String code;
    private String msg;
    private Object data;

    public enum ResponseEnum {
        /**
         * common success.
         */
        SUCCESS("0", "success."),

        /**
         * common failed.
         */
        FAILED("1", "failed.");

        private final String code;
        private final String msg;

        ResponseEnum(String code, String msg) {
            this.code = code;
            this.msg = msg;
        }
    }

    public String getCode() {
        return code;
    }

    public void setCode(String code) {
        this.code = code;
    }

    public String getMsg() {
        return msg;
    }

    public void setMsg(String msg) {
        this.msg = msg;
    }

    public Object getData() {
        return data;
    }

    public void setData(Object data) {
        this.data = data;
    }

    public static CommonResponse success() {
        return new CommonResponse(ResponseEnum.SUCCESS);
    }

    public static CommonResponse success(Object data) {
        CommonResponse resp = success();
        resp.setData(data);
        return resp;
    }

    public static CommonResponse failed(String reason) {
        CommonResponse resp = new CommonResponse(ResponseEnum.FAILED);
        resp.setMsg(resp.getMsg() + reason);
        return resp;
    }

    public CommonResponse() {
        super();
    }

    public CommonResponse(ResponseEnum responseEnum) {
        super();
      this.code = responseEnum.code;
      this.msg = responseEnum.msg;
    }

//    public CommonResponse(String code, String msg) {
//        super();
//        log.info("cons {}   {}", code, msg);
//        this.code = code;
//        this.msg = msg;
//    }

    public CommonResponse(String code, String msg, Object data) {
        super();
        this.code = code;
        this.msg = msg;
        this.data = data;
    }

    public String toJson() {
        ObjectMapper objectMapper = new ObjectMapper();
        ObjectNode result;
        try {
            objectMapper.setSerializationInclusion(JsonInclude.Include.NON_NULL);
            return objectMapper.writeValueAsString(this);
        } catch (JsonProcessingException e) {
            result = objectMapper.createObjectNode();
        }
        result.put("code", code);
        result.put("msg", msg);
        if (this.data != null) {
            result.put("data", this.data.toString());
        } else {
            result.putNull("data");
        }
        log.info(result.toString());
        return result.toString();
    }
}
