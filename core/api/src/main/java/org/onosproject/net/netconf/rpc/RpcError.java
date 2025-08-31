package org.onosproject.net.netconf.rpc;

/**
 * definition by <a href="https://www.bookstack.cn/read/rfc6241-zh/section-4-rpc-error.md">error-rpc</a>
 *
 * @author luliangwei
 * @since SeaCentralCtl 2.4.0.1
 */
public class RpcError {

	private ErrorType errorType;

	private ErrorTag errorTag;

	private ErrorSeverity errorSeverity;

	private String errorPath;
	private String errorMessage;

	private String errorInfo;

	public ErrorType getErrorType() {
		return errorType;
	}

	public void setErrorType(ErrorType errorType) {
		this.errorType = errorType;
	}

	public ErrorTag getErrorTag() {
		return errorTag;
	}

	public void setErrorTag(ErrorTag errorTag) {
		this.errorTag = errorTag;
	}

	public ErrorSeverity getErrorSeverity() {
		return errorSeverity;
	}

	public void setErrorSeverity(ErrorSeverity errorSeverity) {
		this.errorSeverity = errorSeverity;
	}

	public String getErrorPath() {
		return errorPath;
	}

	public void setErrorPath(String errorPath) {
		this.errorPath = errorPath;
	}

	public String getErrorMessage() {
		return errorMessage;
	}

	public void setErrorMessage(String errorMessage) {
		this.errorMessage = errorMessage;
	}

	public String getErrorInfo() {
		return errorInfo;
	}

	public void setErrorInfo(String errorInfo) {
		this.errorInfo = errorInfo;
	}
}
