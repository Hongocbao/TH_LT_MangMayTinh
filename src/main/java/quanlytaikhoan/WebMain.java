package quanlytaikhoan;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import java.awt.Desktop;
import java.io.IOException;
import java.net.InetSocketAddress;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Executors;

/** Web entry point for the CMP381 account management project. */
public final class WebMain {

    private static final int PORT = Integer.getInteger("server.port", 8080);
    private static final Map<String, User> SESSIONS = new ConcurrentHashMap<>();

    private WebMain() {
    }

    public static void main(String[] args) throws IOException {
        HttpServer server = HttpServer.create(new InetSocketAddress("127.0.0.1", PORT), 0);
        server.createContext("/", WebMain::handle);
        server.setExecutor(Executors.newCachedThreadPool());
        server.start();
        String url = "http://localhost:" + PORT;
        System.out.println("Web app is running at " + url);
        if (Desktop.isDesktopSupported() && Desktop.getDesktop().isSupported(Desktop.Action.BROWSE)) {
            try {
                Desktop.getDesktop().browse(java.net.URI.create(url));
            } catch (Exception ex) {
                System.out.println("Open this address in your browser: " + url);
            }
        }
    }

    private static void handle(HttpExchange exchange) throws IOException {
        try {
            String method = exchange.getRequestMethod();
            String path = exchange.getRequestURI().getPath();
            Map<String, String> form = "POST".equalsIgnoreCase(method)
                    ? parseForm(exchange) : Map.of();
            User current = currentUser(exchange);

            if ("POST".equalsIgnoreCase(method) && "/login".equals(path)) {
                handleLogin(exchange, form);
                return;
            }
            if ("POST".equalsIgnoreCase(method) && "/register".equals(path)) {
                handleRegister(exchange, form);
                return;
            }
            if ("POST".equalsIgnoreCase(method) && "/logout".equals(path)) {
                logout(exchange);
                return;
            }
            if ("/register".equals(path) && "GET".equalsIgnoreCase(method)) {
                sendHtml(exchange, 200, registerPage(""));
                return;
            }
            if ("/users".equals(path)) {
                if (current == null) {
                    redirect(exchange, "/");
                } else if (!current.isFullControl()) {
                    sendHtml(exchange, 403, page("Không đủ quyền", notice("Bạn cần quyền Cả hai (Full) để xem danh sách người dùng.", true)
                            + linkButton("Quay lại", "/")));
                } else {
                    renderUsers(exchange, current);
                }
                return;
            }
            if (current == null) {
                sendHtml(exchange, 200, loginPage(""));
            } else {
                sendHtml(exchange, 200, dashboardPage(current, ""));
            }
        } catch (Exception ex) {
            sendHtml(exchange, 500, page("Có lỗi xảy ra", notice(escape(ex.getMessage()), true)
                    + linkButton("Về trang chủ", "/")));
        } finally {
            exchange.close();
        }
    }

    private static void handleLogin(HttpExchange exchange, Map<String, String> form) throws IOException {
        try (DBAccess db = new DBAccess()) {
            if (!db.isConnected()) {
                sendHtml(exchange, 503, loginPage(databaseError(db.getLastError())));
                return;
            }
            User user = db.login(form.getOrDefault("username", "").trim(), form.getOrDefault("password", ""));
            if (user == null) {
                sendHtml(exchange, 401, loginPage(escape(db.getLastError())));
                return;
            }
            String sessionId = UUID.randomUUID().toString();
            SESSIONS.put(sessionId, user);
            exchange.getResponseHeaders().add("Set-Cookie", "CMP381SESSION=" + sessionId
                    + "; Path=/; HttpOnly; SameSite=Lax");
            redirect(exchange, "/");
        }
    }

    private static void handleRegister(HttpExchange exchange, Map<String, String> form) throws IOException {
        String username = form.getOrDefault("username", "").trim();
        String password = form.getOrDefault("password", "");
        String path = form.getOrDefault("path", "").trim();
        if (username.isBlank() || password.isBlank()) {
            sendHtml(exchange, 400, registerPage("Vui lòng nhập tên đăng nhập và mật khẩu."));
            return;
        }
        if (path.isBlank()) {
            path = "C:\\Temp\\" + username;
        }
        try (DBAccess db = new DBAccess()) {
            if (!db.isConnected()) {
                sendHtml(exchange, 503, registerPage(databaseError(db.getLastError())));
                return;
            }
            User user = new User(username, password, path, User.PERMISSION_READ);
            if (!db.registerUser(user)) {
                sendHtml(exchange, 400, registerPage(escape(db.getLastError())));
                return;
            }
        }
        sendHtml(exchange, 200, loginPage("Đăng ký thành công. Tài khoản mới được cấp quyền Đọc."));
    }

    private static void renderUsers(HttpExchange exchange, User current) throws IOException {
        try (DBAccess db = new DBAccess()) {
            if (!db.isConnected()) {
                sendHtml(exchange, 503, page("Danh sách người dùng", notice(databaseError(db.getLastError()), true)));
                return;
            }
            StringBuilder rows = new StringBuilder();
            for (User user : db.getAllUsers()) {
                rows.append("<tr><td>").append(escape(user.getUsername())).append("</td><td>")
                        .append(escape(user.getPath())).append("</td><td>")
                        .append(escape(user.getPermissionLabel())).append("</td></tr>");
            }
            String content = "<p>Đăng nhập: <strong>" + escape(current.getUsername()) + "</strong></p>"
                    + "<div class=\"table-wrap\"><table><thead><tr><th>Tên đăng nhập</th><th>Đường dẫn</th><th>Quyền</th></tr></thead>"
                    + "<tbody>" + rows + "</tbody></table></div>"
                    + linkButton("Quay lại", "/") + logoutForm();
            sendHtml(exchange, 200, page("Danh sách người dùng", content));
        }
    }

    private static void logout(HttpExchange exchange) throws IOException {
        String sessionId = cookie(exchange, "CMP381SESSION");
        if (sessionId != null) {
            SESSIONS.remove(sessionId);
        }
        exchange.getResponseHeaders().add("Set-Cookie", "CMP381SESSION=; Path=/; Max-Age=0; HttpOnly; SameSite=Lax");
        redirect(exchange, "/");
    }

    private static User currentUser(HttpExchange exchange) {
        String sessionId = cookie(exchange, "CMP381SESSION");
        return sessionId == null ? null : SESSIONS.get(sessionId);
    }

    private static String loginPage(String message) {
        String content = "<section class=\"auth-grid\"><div><span class=\"eyebrow\">CMP381 · BÀI 1</span>"
                + "<h1>Quản lý tài khoản</h1><p class=\"muted\">Đăng nhập để xem thông tin và quyền truy cập của bạn.</p>"
                + (message.isBlank() ? "" : notice(message, false))
                + "<form method=\"post\" action=\"/login\"><label>Tên đăng nhập<input name=\"username\" autocomplete=\"username\" required></label>"
                + "<label>Mật khẩu<input name=\"password\" type=\"password\" autocomplete=\"current-password\" required></label>"
                + "<button type=\"submit\">Đăng nhập</button></form><p class=\"muted small\">Chưa có tài khoản? <a href=\"/register\">Đăng ký</a></p></div>"
                + "<aside class=\"side-card\"><div class=\"icon\">✦</div><h2>Phân quyền rõ ràng</h2>"
                + "<p>Đọc · Viết · Cả hai</p><p class=\"small\">Tài khoản đăng ký mới được cấp quyền Đọc.</p></aside></section>";
        return page("Đăng nhập", content);
    }

    private static String registerPage(String message) {
        String content = "<section class=\"auth-grid\"><div><span class=\"eyebrow\">TẠO TÀI KHOẢN</span><h1>Đăng ký</h1>"
                + (message.isBlank() ? "" : notice(message, true))
                + "<form method=\"post\" action=\"/register\"><label>Tên đăng nhập<input name=\"username\" maxlength=\"50\" required></label>"
                + "<label>Mật khẩu<input name=\"password\" type=\"password\" maxlength=\"100\" required></label>"
                + "<label>Đường dẫn thư mục<input name=\"path\" maxlength=\"255\" placeholder=\"Mặc định: C:\\\\Temp\\\\tên-đăng-nhập\"></label>"
                + "<button type=\"submit\">Tạo tài khoản</button></form><p class=\"muted small\"><a href=\"/\">Quay lại đăng nhập</a></p></div>"
                + "<aside class=\"side-card\"><h2>Quyền mặc định</h2><div class=\"badge\">Đọc (Read)</div><p class=\"small\">Tài khoản mới được tạo với quyền Đọc.</p></aside></section>";
        return page("Đăng ký", content);
    }

    private static String dashboardPage(User user, String message) {
        String permission = user.getPermissionLabel();
        String content = "<header class=\"topline\"><div><span class=\"eyebrow\">CMP381 · BÀI 1</span><h1>Xin chào, "
                + escape(user.getUsername()) + "</h1></div>" + logoutForm() + "</header>"
                + (message.isBlank() ? "" : notice(message, false))
                + "<section class=\"cards\"><article class=\"card accent\"><span>QUYỀN TRUY CẬP</span><strong>" + escape(permission)
                + "</strong></article><article class=\"card\"><span>THƯ MỤC</span><strong class=\"path\">" + escape(user.getPath())
                + "</strong></article></section><section class=\"panel\"><h2>Kiểm tra quyền</h2><p class=\"muted\">Quyền của bạn được lưu trong database.</p><div class=\"permission-list\">"
                + permissionCard("Đọc", user.canRead()) + permissionCard("Viết", user.canWrite())
                + permissionCard("Cả hai", user.isFullControl()) + "</div></section>"
                + (user.isFullControl() ? "<section class=\"panel\"><h2>Quản trị</h2><p class=\"muted\">Xem danh sách tài khoản đã đăng ký.</p>"
                + linkButton("Mở danh sách người dùng", "/users") + "</section>" : "");
        return page("Trang chủ", content);
    }

    private static String permissionCard(String name, boolean allowed) {
        return "<div class=\"permission\"><span>" + name + "</span><strong class=\"" + (allowed ? "yes" : "no")
                + "\">" + (allowed ? "Được phép" : "Không có quyền") + "</strong></div>";
    }

    private static String logoutForm() {
        return "<form class=\"inline\" method=\"post\" action=\"/logout\"><button class=\"secondary\" type=\"submit\">Đăng xuất</button></form>";
    }

    private static String linkButton(String label, String href) {
        return "<a class=\"button-link\" href=\"" + escape(href) + "\">" + escape(label) + "</a>";
    }

    private static String notice(String message, boolean error) {
        return "<div class=\"notice " + (error ? "error" : "") + "\">" + message + "</div>";
    }

    private static String page(String title, String content) {
        return "<!doctype html><html lang=\"vi\"><head><meta charset=\"utf-8\"><meta name=\"viewport\" content=\"width=device-width,initial-scale=1\">"
                + "<title>" + escape(title) + " · CMP381</title><style>"
                + "*{box-sizing:border-box}body{margin:0;background:#f4f6fb;color:#17233c;font:15px/1.55 Segoe UI,Arial,sans-serif}"
                + ".shell{max-width:960px;margin:48px auto;padding:0 22px}.brand{font-weight:700;letter-spacing:.04em;color:#4c5cf0;margin:0 0 18px}"
                + ".surface{background:white;border:1px solid #e5e9f2;border-radius:20px;padding:34px;box-shadow:0 18px 55px #17233c0d}"
                + ".auth-grid{display:grid;grid-template-columns:1.2fr .8fr;gap:42px;align-items:center;min-height:480px}h1{font-size:34px;line-height:1.2;margin:8px 0 10px}h2{font-size:20px;margin:0 0 12px}.eyebrow{font-size:11px;font-weight:800;letter-spacing:.13em;color:#6674f6}.muted{color:#748098}.small{font-size:13px}"
                + "form label{display:block;font-size:13px;font-weight:650;margin:18px 0;color:#35415c}input{display:block;width:100%;margin-top:7px;border:1px solid #dce2ef;border-radius:10px;padding:12px 13px;font:inherit;outline:none}input:focus{border-color:#6572f7;box-shadow:0 0 0 3px #6572f71c}"
                + "button,.button-link{display:inline-block;border:0;border-radius:10px;padding:11px 18px;background:#4e5cf2;color:white;text-decoration:none;font:600 14px inherit;cursor:pointer}button:hover,.button-link:hover{background:#3f4cdb}.secondary{background:#eef0ff;color:#4653dc}.inline{display:inline;margin:0}.side-card{background:linear-gradient(145deg,#eef0ff,#f8f8ff);padding:28px;border-radius:16px}.side-card p{color:#6c7892}.icon{font-size:28px;color:#5361f4}.notice{padding:12px 15px;margin:14px 0;border-radius:10px;background:#edf8f2;color:#216442}.notice.error{background:#fff0f0;color:#a3333b}.topline{display:flex;align-items:center;justify-content:space-between;margin-bottom:28px}.cards{display:grid;grid-template-columns:1fr 1fr;gap:16px;margin:20px 0}.card,.panel{background:#fff;border:1px solid #e5e9f2;border-radius:15px;padding:22px}.card span{display:block;color:#818ba0;font-size:11px;font-weight:800;letter-spacing:.08em}.card strong{display:block;margin-top:9px;font-size:20px}.card .path{font-size:15px;word-break:break-all}.accent{background:#f0f1ff;border-color:#e4e6ff}.panel{margin:18px 0}.permission-list{display:grid;grid-template-columns:repeat(3,1fr);gap:12px}.permission{background:#f7f8fc;border-radius:11px;padding:15px}.permission span,.permission strong{display:block}.permission strong{font-size:13px;margin-top:5px}.yes{color:#16834e}.no{color:#9aa2b2}.badge{display:inline-block;padding:6px 11px;border-radius:99px;background:#fff;color:#4653dc;font-weight:700}.table-wrap{overflow:auto}table{width:100%;border-collapse:collapse}th,td{text-align:left;padding:12px;border-bottom:1px solid #edf0f5}th{color:#758098;font-size:12px}.button-link{margin:12px 10px 0 0}.shell>.brand{margin-left:4px}@media(max-width:700px){.shell{margin:18px auto}.surface{padding:22px}.auth-grid{grid-template-columns:1fr}.side-card{display:none}.cards,.permission-list{grid-template-columns:1fr}.topline{align-items:flex-start;gap:12px;flex-direction:column}}"
                + "</style></head><body><main class=\"shell\"><div class=\"brand\">QUẢN LÝ TÀI KHOẢN</div><div class=\"surface\">" + content
                + "</div></main></body></html>";
    }

    private static Map<String, String> parseForm(HttpExchange exchange) throws IOException {
        byte[] body = exchange.getRequestBody().readNBytes(65537);
        if (body.length > 65536) {
            throw new IOException("Dữ liệu gửi lên quá lớn.");
        }
        Map<String, String> values = new HashMap<>();
        String raw = new String(body, StandardCharsets.UTF_8);
        for (String pair : raw.split("&")) {
            int separator = pair.indexOf('=');
            String key = separator < 0 ? pair : pair.substring(0, separator);
            String value = separator < 0 ? "" : pair.substring(separator + 1);
            values.put(URLDecoder.decode(key, StandardCharsets.UTF_8), URLDecoder.decode(value, StandardCharsets.UTF_8));
        }
        return values;
    }

    private static String cookie(HttpExchange exchange, String name) {
        String header = exchange.getRequestHeaders().getFirst("Cookie");
        if (header == null) {
            return null;
        }
        for (String part : header.split(";")) {
            String[] pair = part.trim().split("=", 2);
            if (pair.length == 2 && name.equals(pair[0])) {
                return pair[1];
            }
        }
        return null;
    }

    private static String databaseError(String details) {
        String text = "Không kết nối được database quanlytaikhoan. Hãy bật MySQL trong Laragon và chạy sql/quanlytaikhoan_mysql.sql.";
        return text + (details == null || details.isBlank() ? "" : " Chi tiết: " + escape(details));
    }

    private static String escape(String value) {
        if (value == null) {
            return "";
        }
        return value.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;")
                .replace("\"", "&quot;").replace("'", "&#39;");
    }

    private static void redirect(HttpExchange exchange, String location) throws IOException {
        exchange.getResponseHeaders().set("Location", location);
        exchange.sendResponseHeaders(303, -1);
    }

    private static void sendHtml(HttpExchange exchange, int status, String html) throws IOException {
        byte[] body = html.getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().set("Content-Type", "text/html; charset=UTF-8");
        exchange.getResponseHeaders().set("X-Content-Type-Options", "nosniff");
        exchange.getResponseHeaders().set("Cache-Control", "no-store");
        exchange.sendResponseHeaders(status, body.length);
        exchange.getResponseBody().write(body);
    }
}
