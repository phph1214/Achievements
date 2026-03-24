package com.itranswarp.learnjava;

import java.io.IOException;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

public final class HttpResponse {
	// 输出流：把响应写回给客户端
	private final OutputStream out;
	// committed 表示响应头是否已经写出；
	// 本示例不支持“写一半再改”的情况，因此避免重复写响应
	private boolean committed = false;

	public HttpResponse(OutputStream out) {
		this.out = out;
	}

	// 返回纯文本响应（Content-Type 为 text/plain）
	public void text(int status, String body) throws IOException {
		byte[] bytes = body.getBytes(StandardCharsets.UTF_8);
		send(status, "text/plain; charset=utf-8", bytes, Collections.emptyMap());
	}

	// 返回 HTML 响应（Content-Type 为 text/html）
	public void html(int status, String body) throws IOException {
		byte[] bytes = body.getBytes(StandardCharsets.UTF_8);
		send(status, "text/html; charset=utf-8", bytes, Collections.emptyMap());
	}

	// 返回二进制响应（比如图片、任意文件）
	public void bytes(int status, String contentType, byte[] body) throws IOException {
		send(status, contentType, body, Collections.emptyMap());
	}

	// 真正发送响应：写 HTTP 状态行 + 响应头 + 空行 + body
	public void send(int status, String contentType, byte[] body, Map<String, String> extraHeaders) throws IOException {
		if (committed) {
			return;
		}
		committed = true;
		// body 为 null 时，按空响应处理
		if (body == null) {
			body = new byte[0];
		}
		Map<String, String> headers = new LinkedHashMap<>();
		// 常见标准头（示例简化了字段来源）
		headers.put("Date", DateTimeFormatter.RFC_1123_DATE_TIME.format(ZonedDateTime.now()));
		// 用一个固定 Server 名称方便识别
		headers.put("Server", "web-http-server");
		// 本示例通过 close 来让连接在响应后结束
		headers.put("Connection", "close");
		// 必须与 body.length 对应，客户端才能正确读取内容长度
		headers.put("Content-Length", Integer.toString(body.length));
		if (contentType != null && !contentType.trim().isEmpty()) {
			headers.put("Content-Type", contentType);
		}
		// 允许处理器额外添加头部（例如静态文件 HEAD 时补 Content-Length）
		if (extraHeaders != null) {
			headers.putAll(extraHeaders);
		}

		// HTTP 状态行：HTTP/1.1 <status> <reason>
		String reason = HttpStatus.reason(status);
		out.write(("HTTP/1.1 " + status + " " + reason + "\r\n").getBytes(StandardCharsets.US_ASCII));
		// 写响应头：Key: Value\r\n
		for (Map.Entry<String, String> e : headers.entrySet()) {
			out.write((e.getKey() + ": " + e.getValue() + "\r\n").getBytes(StandardCharsets.US_ASCII));
		}
		// 空行：分隔头部与 body
		out.write(("\r\n").getBytes(StandardCharsets.US_ASCII));
		// 写 body
		out.write(body);
		out.flush();
	}
}
