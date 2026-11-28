-- ============================================================================
-- CMP381 - THUC HANH LAP TRINH MANG MAY TINH (HUTECH)
-- BAI 1: LAP TRINH KET NOI CO SO DU LIEU
-- Script khoi tao CSDL cho MySQL (WampServer / XAMPP / Laragon / MySQL Workbench)
-- ============================================================================

CREATE DATABASE IF NOT EXISTS quanlytaikhoan
    CHARACTER SET utf8mb4
    COLLATE utf8mb4_unicode_ci;

USE quanlytaikhoan;

-- Bang luu thong tin nguoi su dung theo giao trinh va Slide Bai 1:
--   username : Ho ten / Ten dang nhap (Khoa chinh)
--   password : Mat khau
--   path     : Duong dan thu muc
--   per      : Quyen truy xuat (0 = Doc/Read, 1 = Viet/Write, 2 = Ca hai/Full)
CREATE TABLE IF NOT EXISTS taikhoan (
    username VARCHAR(50)  NOT NULL,
    password VARCHAR(100) NOT NULL,
    path     VARCHAR(255) NOT NULL,
    per      INT          NOT NULL DEFAULT 0,
    PRIMARY KEY (username),
    CONSTRAINT chk_taikhoan_per CHECK (per IN (0, 1, 2))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- Du lieu mau de kiem tra dang nhap va phan quyen (Doc, Viet, Ca hai)
INSERT IGNORE INTO taikhoan (username, password, path, per) VALUES
    ('admin',      '123456', 'C:\\Temp\\admin',      2),
    ('user_read',  '123456', 'C:\\Temp\\user_read',  0),
    ('user_write', '123456', 'C:\\Temp\\user_write', 1);

SELECT * FROM taikhoan;
