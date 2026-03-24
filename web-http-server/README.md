# web-http-server

一个极简但可用的 Java HTTP 服务器示例：

- 支持 `GET/HEAD`
- 解析请求行与 Header
- 路由：`/`、`/hello`
- 静态文件：默认目录 `webroot/`（例如 `/index.html`）

## 环境

- 建议 Java 17+（本项目用到了 `switch` 表达式）

## 编译与运行

在 `web-http-server/` 目录下执行：

```bash
rm -rf out
mkdir -p out
javac -encoding UTF-8 -d out $(find src -name "*.java")
java -cp out com.itranswarp.learnjava.Server
```

或直接：

```bash
./run.sh
```

启动后访问：

- `http://127.0.0.1:8080/`
- `http://127.0.0.1:8080/index.html`
- `http://127.0.0.1:8080/hello?name=Song`

## 用 curl 测试

```bash
curl -i http://127.0.0.1:8080/
curl -i http://127.0.0.1:8080/index.html
curl -i "http://127.0.0.1:8080/hello?name=Song"
curl -i http://127.0.0.1:8080/not-exist
```

