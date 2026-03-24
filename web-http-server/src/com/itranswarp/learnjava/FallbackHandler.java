package com.itranswarp.learnjava;

import java.io.IOException;

public interface FallbackHandler {
	/**
	 * 返回 true：表示“已经写回了响应”，路由器不再继续尝试后续兜底处理器。
	 * 返回 false：表示“我不处理这个请求”，路由器会继续尝试下一个兜底处理器。
	 */
	boolean tryHandle(HttpRequest req, HttpResponse res) throws IOException;
}

