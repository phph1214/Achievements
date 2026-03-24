package com.itranswarp.learnjava;

import java.io.IOException;
import java.net.ServerSocket;
import java.net.Socket;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Learn Java from https://www.liaoxuefeng.com/
 * 
 * @author liaoxuefeng
 */
public class Server {
	public static void main(String[] args) throws IOException {
		// 服务器监听端口
		int port = 8080;
		// 静态文件目录：请求 /index.html 等时，从这里读取
		Path webRoot = Paths.get("webroot");
		// 路由表：把“请求方法 + 路径”映射到处理函数
		Router router = new Router();
		// 注册 GET / 处理逻辑
		router.get("/", (req, res) -> res.html(200, "<html><body><h1>It works.</h1><p>Try <a href=\"/hello\">/hello</a> or <a href=\"/index.html\">/index.html</a>.</p></body></html>"));
		// 注册 GET /hello 处理逻辑（演示 query string: ?name=Song）
		router.get("/hello", (req, res) -> {
			// 从 ?name=... 里取值；没有就用默认值 world
			String name = req.query().getOrDefault("name", "world");
			// 返回纯文本响应
			res.text(200, "Hello, " + name + "!");
		});
		// 把静态文件处理器挂载到“兜底链”中：
		// 当路由表没有命中时，就尝试从 webRoot 读取静态资源
		router.mount(new StaticFileHandler(webRoot));

		// 使用线程池：每个连接一个任务，避免阻塞主线程
		// pool size = 4 或者 2 * CPU 核心数（取更大者）
		ExecutorService pool = Executors.newFixedThreadPool(Math.max(4, Runtime.getRuntime().availableProcessors() * 2));
		try (ServerSocket ss = new ServerSocket(port)) { // 监听指定端口
			System.out.println("server is running at http://127.0.0.1:" + port + "/");
			for (;;) {
				// 阻塞等待客户端建立 TCP 连接
				Socket sock = ss.accept();
				// 把连接交给线程池处理（解析请求、路由、写回响应）
				pool.submit(new ConnectionTask(sock, router));
			}
		} finally {
			// 理论上 main 永远不会走到这里（因为 for(;;)），
			// 但写上 shutdown 有助于优雅退出
			pool.shutdown();
		}
	}
}

class ConnectionTask implements Runnable {
	// 当前连接的 socket（输入输出流都来自它）
	private final Socket sock;
	// 路由器：负责根据 HttpRequest 选择要执行的 HttpHandler
	private final Router router;

	public ConnectionTask(Socket sock, Router router) {
		this.sock = sock;
		this.router = router;
	}

	@Override
	public void run() {
		try {
			// 限制读取超时时间：防止客户端不发完请求导致线程一直卡住
			this.sock.setSoTimeout(10_000);
			// 从输入流读取并解析一个 HTTP 请求
			HttpRequest req = HttpRequest.readFrom(sock.getInputStream());
			// 用 socket 的输出流写回响应
			HttpResponse res = new HttpResponse(sock.getOutputStream());
			if (req != null) {
				// 把请求交给路由器：可能命中路由，也可能由静态文件处理器兜底
				router.handle(req, res);
			}
		} catch (Exception e) {
			// 这个示例为了简化：忽略异常（真实项目应至少记录日志）
			// 可能原因包括：客户端中途断开、解析失败等
		} finally {
			try {
				// 连接处理完就关闭（响应头里也设置了 Connection: close）
				sock.close();
			} catch (IOException e) {
				// ignore
			}
		}
	}
}
