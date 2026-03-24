package com.itranswarp.learnjava;

final class HttpStatus {
	private HttpStatus() {
	}

	// 把状态码转换为 reason phrase（原因短语）
	// 真实生产环境通常会更完整；这里为了示例只覆盖了常见值。
	static String reason(int code) {
		switch (code) {
		case 200:
			return "OK";
		case 204:
			return "No Content";
		case 301:
			return "Moved Permanently";
		case 302:
			return "Found";
		case 304:
			return "Not Modified";
		case 400:
			return "Bad Request";
		case 403:
			return "Forbidden";
		case 404:
			return "Not Found";
		case 405:
			return "Method Not Allowed";
		case 414:
			return "URI Too Long";
		case 500:
			return "Internal Server Error";
		case 501:
			return "Not Implemented";
		default:
			// 示例简化：未知状态码统一兜底为 OK（避免 null）
			return "OK";
		}
	}
}
