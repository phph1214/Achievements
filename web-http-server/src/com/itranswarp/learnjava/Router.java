package com.itranswarp.learnjava;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public final class Router {
	// routes[method][path] = handler
	// method 例如 "GET"，path 例如 "/hello"
	private final Map<String, Map<String, HttpHandler>> routes = new HashMap<>();
	// 当 routes 没匹配到时，会按顺序尝试这些兜底处理器
	private final List<FallbackHandler> fallbacks = new ArrayList<>();

	// 便捷方法：只注册 GET（同时注册 HEAD，减少重复代码）
	public void get(String path, HttpHandler handler) {
		register("GET", path, handler);
		register("HEAD", path, handler);
	}

	// 注册某个 method + path 的处理器
	public void register(String method, String path, HttpHandler handler) {
		method = method.toUpperCase(Locale.ROOT);
		// 外层按 method 分组，内层按 path 精确匹配
		routes.computeIfAbsent(method, _k -> new HashMap<>()).put(path, handler);
	}

	// 挂载一个兜底处理器（例如：静态文件处理器）
	public void mount(FallbackHandler fallback) {
		fallbacks.add(fallback);
	}

	// 核心入口：根据请求选择处理逻辑并写入响应
	public void handle(HttpRequest req, HttpResponse res) throws IOException {
		try {
			// 请求方法与路径都是在 HttpRequest 里解析好的
			String method = req.method().toUpperCase(Locale.ROOT);
			String path = req.path();

			// 先尝试“精确路由”（routes 表）
			Map<String, HttpHandler> byMethod = routes.get(method);
			if (byMethod == null) {
				byMethod = Collections.emptyMap();
			}
			HttpHandler h = byMethod.get(path);
			if (h != null) {
				// 命中路由：直接执行处理器并返回
				h.handle(req, res);
				return;
			}

			// 没命中路由：尝试兜底处理器（例如：/index.html 从磁盘读取）
			for (FallbackHandler fb : fallbacks) {
				// fb.tryHandle 返回 true 表示“已经写回响应了”
				if (fb.tryHandle(req, res)) {
					return;
				}
			}

			// 所有兜底都没处理：返回 404
			res.text(404, "Not Found");
		} catch (Exception e) {
			// 示例项目为了简化：任何异常都统一返回 500
			res.text(500, "Internal Server Error");
		}
	}
}

