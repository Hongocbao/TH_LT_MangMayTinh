# CMP381 — Thực hành Lập trình Mạng Máy tính (HUTECH)
## Bài 1: Lập trình kết nối cơ sở dữ liệu

Dự án Java Swing (chuẩn Apache NetBeans + Maven) hoàn thiện đầy đủ yêu cầu **Buổi 1** theo **Slide bài giảng** (`ThS. Nguyễn Lê Văn`) và **Tài liệu hướng dẫn thực hành CMP381 (HUTECH)**.

---

## 1. Đối chiếu yêu cầu Bài 1 (Giáo trình & Slide)

| Thành phần | Yêu cầu trong Slide & Giáo trình | Cài đặt trong `Th_B1` |
|---|---|---|
| **Cơ sở dữ liệu** | CSDL `quanlytaikhoan`, bảng `taikhoan` gồm 4 cột: `username` (Họ tên), `password` (Mật khẩu), `path` (Đường dẫn thư mục), `per` (Quyền: `0` Đọc, `1` Viết, `2` Cả hai) | `sql/quanlytaikhoan_mysql.sql` & `sql/quanlytaikhoan_sqlserver.sql` |
| **Phần 1: Kết nối CSDL** | Lớp `MyConnection` và `DBAccess` (`Update`, `Query`) kết nối MySQL (hoặc SQL Server) | `MyConnection.java`, `DBAccess.java`, `config/db.properties` |
| **Phần 2: Giao diện Java Swing** | `frmMain` (Menu Hệ thống: Đăng ký, Đăng nhập, Thoát), `frmDangKyUser`, `frmDangNhap` | `frmMain.java`, `frmDangKyUser.java`, `frmDangNhap.java`, `frmCauHinhCSDL.java` |
| **Phần 3: Hiện thực chức năng** | Đăng ký user, Đăng nhập hệ thống, Quản lý danh sách người sử dụng, Kiểm tra quyền truy cập (`Đọc`, `Viết`, `Cả hai`) dựa trên CSDL | `DBAccess.java` (`registerUser`, `login`, `canRead`, `canWrite`, `hasFullAccess`, `checkAccess`), `frmMain.java` |
| **Phần 4: Kiểm tra & hoàn thiện** | Kiểm thử đăng ký, đăng nhập, phân quyền, xử lý lỗi | `src/test/java/quanlytaikhoan/DBAccessTest.java` (`mvn test`) |

---

## 2. Cấu trúc thư mục `Th_B1`

```text
Th_B1/
├── pom.xml                                     # Cấu hình Maven (mở trực tiếp trong Apache NetBeans)
├── config/
│   └── db.properties                           # Cấu hình kết nối MySQL / SQL Server
├── sql/
│   ├── quanlytaikhoan_mysql.sql                # Script tạo CSDL cho MySQL (XAMPP / Laragon / WampServer)
│   └── quanlytaikhoan_sqlserver.sql            # Script tạo CSDL cho Microsoft SQL Server (SSMS)
└── src/
    ├── main/java/quanlytaikhoan/
    │   ├── Main.java                           # Điểm khởi chạy chương trình
    │   ├── User.java                           # Model người dùng + hằng số phân quyền (0, 1, 2)
    │   ├── MyConnection.java                   # Lớp kết nối JDBC (MySQL & SQL Server)
    │   ├── DBAccess.java                       # Lớp truy xuất CSDL (Update, Query, CRUD, kiểm tra quyền)
    │   ├── frmMain.java                        # Form chính (Menu Hệ thống, Danh sách user, Kiểm tra quyền)
    │   ├── frmDangKyUser.java                  # Form Đăng ký người dùng
    │   ├── frmDangNhap.java                    # Form Đăng nhập hệ thống
    │   └── frmCauHinhCSDL.java                 # Hộp thoại cấu hình nhanh MySQL / SQL Server
    └── test/java/quanlytaikhoan/
        └── DBAccessTest.java                   # Bộ kiểm thử tự động JUnit 5 (Phần 4)
```

---

## 3. Hướng dẫn thiết lập Cơ sở dữ liệu

### Cách A: Dùng MySQL (mặc định theo giáo trình & Slide Phần 1)
1. Cài và khởi động **MySQL** (qua Laragon, XAMPP hoặc WampServer — cổng `3306`).
2. Mở phpMyAdmin / MySQL Workbench / HeidiSQL và chạy file `sql/quanlytaikhoan_mysql.sql`.
3. File `config/db.properties` đã cấu hình sẵn `db.type=mysql`, `db.host=localhost`, `db.port=3306`, `db.name=quanlytaikhoan`, `db.user=root`, `db.password=`.

### Cách B: Dùng SQL Server (máy đã cài sẵn SQL Server 2022 & SSMS)
1. Mở **SQL Server Configuration Manager** → **SQL Server Network Configuration** → **Protocols for MSSQLSERVER** → bật **TCP/IP = Enabled** (cổng `1433`) rồi Restart service `SQL Server (MSSQLSERVER)`.
2. Mở SSMS (hoặc chạy `sqlcmd`) thực thi file `sql/quanlytaikhoan_sqlserver.sql`.
3. Chạy ứng dụng → chọn menu **Hệ thống → Cấu hình CSDL...** → chuyển sang `sqlserver`, cổng `1433`, nhập user (`sa`) và mật khẩu → bấm **Kiểm tra kết nối** → **Lưu & Áp dụng**.

---

## 4. Hướng dẫn mở và chạy chương trình

### Chạy giao diện web từ NetBeans
1. Mở thư mục `Th_B1` bằng Apache NetBeans.
2. Bật MySQL trong Laragon và chạy `sql/quanlytaikhoan_mysql.sql` một lần để tạo database.
3. Nhấn **F6 (Run Project)**. NetBeans chạy `quanlytaikhoan.WebMain` và mở `http://localhost:8080` trong trình duyệt.
4. Muốn chạy lại giao diện Swing cũ, chạy lớp `quanlytaikhoan.Main`.

Web app dùng Java HTTP server tích hợp trong JDK nên không cần cài Tomcat hoặc đưa project vào thư mục web của Apache.

### Chạy giao diện Swing

### Mở bằng Apache NetBeans
1. Mở **Apache NetBeans** → `File` → `Open Project...` → chọn thư mục `Th_B1`.
2. Chạy lớp `quanlytaikhoan.Main` để mở giao diện Swing cũ.
   *(Maven sẽ tự động tải driver `mysql-connector-j` và `mssql-jdbc`, không cần add file `.jar` thủ công.)*

### Chạy bằng dòng lệnh (PowerShell)
```powershell
cd "E:\Bài Thực hành Lạp trình mạng\Th_B1"
& "C:\Program Files\Apache NetBeans\java\maven\bin\mvn.cmd" test
& "C:\Program Files\Apache NetBeans\java\maven\bin\mvn.cmd" compile exec:java
```
