package com.itranswarp.learnjava;

import java.io.BufferedInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.util.Collections;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

public final class HttpRequest {
	// HTTP 方法：例如 GET/HEAD
	private final String method;
	// 原始 target：例如 "/hello?name=Song"
	private final String rawTarget;
	// 规范化后的路径：例如 "/hello"
	private final String path;
	// HTTP 版本：例如 "HTTP/1.1"
	private final String httpVersion;
	// headers 的键统一转为小写，方便 header() 查询
	private final Map<String, String> headers;
	// query 参数解析后的映射：例如 name -> Song
	private final Map<String, String> query;

	private HttpRequest(String method, String rawTarget, String path, String httpVersion, Map<String, String> headers,
			Map<String, String> query) {
		this.method = method;
		this.rawTarget = rawTarget;
		this.path = path;
		this.httpVersion = httpVersion;
		this.headers = headers;
		this.query = query;
	}

	public String method() {
		return method;
	}

	public String path() {
		return path;
	}

	public String rawTarget() {
		return rawTarget;
	}

	public String httpVersion() {
		return httpVersion;
	}

	public Map<String, String> headers() {
		return headers;
	}

	public Map<String, String> query() {
		return query;
	}

	public String header(String name) {
		// header name 在读取时已经做了 toLowerCase，因此这里也要保持一致
		return headers.get(name.toLowerCase(Locale.ROOT));
	}

	// 从输入流读取一条 HTTP 请求并解析：
	// 1) 请求行：<METHOD> <target> <version>
	// 2) 头部：多行 <name>: <value>
	// 3) 空行结束头部；本示例不实现请求 body 解析
	public static HttpRequest readFrom(InputStream input) throws IOException {
		BufferedInputStream in = (input instanceof BufferedInputStream) ? (BufferedInputStream) input : new BufferedInputStream(input);
		String requestLine = readLine(in);
		// 可能是客户端没发数据或连接直接关闭
		if (requestLine == null || requestLine.trim().isEmpty()) {
			return null;
		}
		// 请求行通常形如：GET /hello?name=Song HTTP/1.1
		String[] parts = requestLine.split("\\s+");
		if (parts.length != 3) {
			throw new IOException("Bad request line: " + requestLine);
		}
		String method = parts[0].toUpperCase(Locale.ROOT);
		String target = parts[1];
		String version = parts[2];
		Map<String, String> headers = new HashMap<>();
		for (;;) {
			// 逐行读取头部；遇到空行表示头部结束
			String line = readLine(in);
			if (line == null || line.isEmpty()) {
				break;
			}
			// 头部形如：Host: example.com
			int p = line.indexOf(':');
			if (p <= 0) {
				// 不是标准格式就跳过（示例简化）
				continue;
			}
			String name = line.substring(0, p).trim().toLowerCase(Locale.ROOT);
			String value = line.substring(p + 1).trim();
			headers.put(name, value);
		}

		// 解析 target 拆出 path + query
		String path = target;
		Map<String, String> query = Collections.emptyMap();
		int q = target.indexOf('?');
		if (q >= 0) {
			path = target.substring(0, q);
			query = parseQuery(target.substring(q + 1));
		}
		// 规范化路径，避免出现空路径等情况
		path = normalizePath(path);
		return new HttpRequest(method, target, path, version, Collections.unmodifiableMap(headers), Collections.unmodifiableMap(query));
	}

	// 让路径更“规整”，本示例主要做：
	// - null/空字符串 -> "/"
	// - 不是以 "/" 开头 -> 补上 "/"
	// - 连续多个 "/" -> 压成单个 "/"
	private static String normalizePath(String p) {
		if (p == null || p.isEmpty()) {
			return "/";
		}
		if (!p.startsWith("/")) {
			p = "/" + p;
		}
		// keep it simple: collapse consecutive slashes:
		while (p.contains("//")) {
			p = p.replace("//", "/");
		}
		return p;
	}

	// 解析 query string：a=1&b=hello
	private static Map<String, String> parseQuery(String qs) {
		if (qs == null || qs.isEmpty()) {
			return Collections.emptyMap();
		}
		Map<String, String> m = new HashMap<>();
		for (String pair : qs.split("&")) {
			if (pair.isEmpty()) {
				continue;
			}
			// 单独出现的 "flag"（没有 '='）会被当作 value=""
			int p = pair.indexOf('=');
			String k;
			String v;
			if (p < 0) {
				k = pair;
				v = "";
			} else {
				k = pair.substring(0, p);
				v = pair.substring(p + 1);
			}
			k = urlDecode(k);
			v = urlDecode(v);
			if (!k.isEmpty()) {
				m.put(k, v);
			}
		}
		return m;
	}

	// URL 解码（%xx、+号等），失败则直接返回原字符串
	private static String urlDecode(String s) {
		try {
			return URLDecoder.decode(s, "UTF-8");
		} catch (Exception e) {
			return s;
		}
	}

	// 按 HTTP 规范读取一行，支持 \r\n（以及 \n）
	private static String readLine(BufferedInputStream in) throws IOException {
		ByteArrayOutputStream buf = new ByteArrayOutputStream(128);
		int b;
		boolean gotCR = false;
		while ((b = in.read()) != -1) {
			// 处理 \r\n：如果读到了 \r，先记住，下一字节如果是 \n 就结束
			if (gotCR) {
				if (b == '\n') {
					break;
				}
				buf.write('\r');
				gotCR = false;
			}
			if (b == '\r') {
				gotCR = true;
				continue;
			}
			if (b == '\n') {
				break;
			}
			buf.write(b);
			if (buf.size() > 8192) {
				throw new IOException("Line too long");
			}
		}
		// 读到流末尾且没内容：返回 null 表示没有更多请求
		if (b == -1 && buf.size() == 0 && !gotCR) {
			return null;
		}
		return new String(buf.toByteArray(), StandardCharsets.UTF_8);
	}
}
