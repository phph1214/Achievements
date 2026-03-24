package com.itranswarp.learnjava;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Collections;
import java.util.Locale;

public final class StaticFileHandler implements FallbackHandler {
	// 静态文件根目录：webRoot
	private final Path webRoot;

	public StaticFileHandler(Path webRoot) {
		// 规范化路径，避免出现奇怪的 ".." 或者重复的分隔符
		this.webRoot = webRoot.toAbsolutePath().normalize();
	}

	@Override
	public boolean tryHandle(HttpRequest req, HttpResponse res) throws IOException {
		// 本示例只支持 GET/HEAD 访问静态资源
		if (!"GET".equals(req.method()) && !"HEAD".equals(req.method())) {
			return false;
		}
		String path = req.path();
		// / -> /index.html（常见约定）
		if ("/".equals(path)) {
			path = "/index.html";
		}
		// 简单的安全校验：拒绝包含 ".." 的路径，防止目录穿越
		if (path.contains("..")) {
			res.text(403, "Forbidden");
			return true;
		}
		// 把 URL 路径映射到磁盘路径：
		// 例如 "/static/a.png" -> webRoot + "static/a.png"
		Path p = webRoot.resolve(path.substring(1)).normalize();
		// 再次确认：解析后的路径必须仍然落在 webRoot 内
		if (!p.startsWith(webRoot)) {
			res.text(403, "Forbidden");
			return true;
		}
		// 如果文件不存在或是目录，就交给下一个兜底（返回 false）
		if (!Files.exists(p) || Files.isDirectory(p)) {
			return false;
		}
		// 读取文件内容（本示例为了简单一次性读入内存）
		byte[] bytes = Files.readAllBytes(p);
		// 根据文件扩展名猜测 Content-Type
		String ct = contentType(p);
		if ("HEAD".equals(req.method())) {
			// HEAD：不返回 body，但要返回和 GET 一致的 Content-Length
			res.send(200, ct, new byte[0], Collections.singletonMap("Content-Length", Integer.toString(bytes.length)));
		} else {
			// GET：直接返回 body
			res.bytes(200, ct, bytes);
		}
		return true;
	}

	// 根据文件名扩展名粗略判断 Content-Type
	private static String contentType(Path p) {
		String name = p.getFileName().toString().toLowerCase(Locale.ROOT);
		if (name.endsWith(".html") || name.endsWith(".htm")) {
			return "text/html; charset=utf-8";
		}
		if (name.endsWith(".css")) {
			return "text/css; charset=utf-8";
		}
		if (name.endsWith(".js")) {
			return "application/javascript; charset=utf-8";
		}
		if (name.endsWith(".json")) {
			return "application/json; charset=utf-8";
		}
		if (name.endsWith(".txt")) {
			return "text/plain; charset=utf-8";
		}
		if (name.endsWith(".png")) {
			return "image/png";
		}
		if (name.endsWith(".jpg") || name.endsWith(".jpeg")) {
			return "image/jpeg";
		}
		if (name.endsWith(".gif")) {
			return "image/gif";
		}
		if (name.endsWith(".svg")) {
			return "image/svg+xml";
		}
		return "application/octet-stream";
	}
}

