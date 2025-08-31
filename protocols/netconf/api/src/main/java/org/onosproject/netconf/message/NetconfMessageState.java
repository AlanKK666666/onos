package org.onosproject.netconf.message;

/**
 * 用于计算netconf消息是否到达结束位置，支持netconf base 1.0 和 base 1.1中的消息结束标记
 *
 * @author luliangwei
 */
public enum NetconfMessageState {

	NO_MATCHING_PATTERN {
		@Override
		public NetconfMessageState evaluateChar(char c) {
			if (c == ']') {
				return FIRST_BRACKET;
			} else if (c == '\n') {
				return FIRST_LF;
			} else {
				return this;
			}
		}
	},
	FIRST_BRACKET {
		@Override
		public NetconfMessageState evaluateChar(char c) {
			if (c == ']') {
				return SECOND_BRACKET;
			} else {
				return NO_MATCHING_PATTERN;
			}
		}
	},
	SECOND_BRACKET {
		@Override
		public NetconfMessageState evaluateChar(char c) {
			if (c == '>') {
				return FIRST_BIGGER;
			} else {
				return NO_MATCHING_PATTERN;
			}
		}
	},
	FIRST_BIGGER {
		@Override
		public NetconfMessageState evaluateChar(char c) {
			if (c == ']') {
				return THIRD_BRACKET;
			} else {
				return NO_MATCHING_PATTERN;
			}
		}
	},
	THIRD_BRACKET {
		@Override
		public NetconfMessageState evaluateChar(char c) {
			if (c == ']') {
				return ENDING_BIGGER;
			} else {
				return NO_MATCHING_PATTERN;
			}
		}
	},
	ENDING_BIGGER {
		@Override
		public NetconfMessageState evaluateChar(char c) {
			if (c == '>') {
				return END_PATTERN;
			} else {
				return NO_MATCHING_PATTERN;
			}
		}
	},
	FIRST_LF {
		@Override
		public NetconfMessageState evaluateChar(char c) {
			if (c == '#') {
				return FIRST_HASH;
			} else if (c == ']') {
				return FIRST_BRACKET;
			} else if (c == '\n') {
				return this;
			} else {
				return NO_MATCHING_PATTERN;
			}
		}
	},
	FIRST_HASH {
		@Override
		public NetconfMessageState evaluateChar(char c) {
			if (c == '#') {
				return SECOND_HASH;
			} else {
				return NO_MATCHING_PATTERN;
			}
		}
	},
	SECOND_HASH {
		@Override
		public NetconfMessageState evaluateChar(char c) {
			if (c == '\n') {
				return END_CHUNKED_PATTERN;
			} else {
				return NO_MATCHING_PATTERN;
			}
		}
	},
	/**
	 * netconf base1.1 xml end
	 */
	END_CHUNKED_PATTERN {
		@Override
		public NetconfMessageState evaluateChar(char c) {
			return NO_MATCHING_PATTERN;
		}
	},

	/**
	 * netconf base 1.0 xml end
	 */
	END_PATTERN {
		@Override
		public NetconfMessageState evaluateChar(char c) {
			return NO_MATCHING_PATTERN;
		}
	};

	/**
	 * 计算netconf消息的字符，用以判断是否读取到xml的结束标记
	 * @param c		netconf消息字符
	 * @return	匹配的状态
	 */
	public abstract NetconfMessageState evaluateChar(char c);
}
