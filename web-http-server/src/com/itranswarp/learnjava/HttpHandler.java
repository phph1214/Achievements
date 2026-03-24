package com.itranswarp.learnjava;

import java.io.IOException;

@FunctionalInterface
public interface HttpHandler {
	// 处理一次请求，并把结果写入 HttpResponse
	void handle(HttpRequest req, HttpResponse res) throws IOException;
}

