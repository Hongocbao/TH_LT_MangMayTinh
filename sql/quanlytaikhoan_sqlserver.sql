-- ============================================================================
-- CMP381 - THUC HANH LAP TRINH MANG MAY TINH (HUTECH)
-- BAI 1: LAP TRINH KET NOI CO SO DU LIEU
-- Script khoi tao CSDL cho Microsoft SQL Server (SSMS / sqlcmd)
-- ============================================================================

IF DB_ID(N'quanlytaikhoan') IS NULL
BEGIN
    CREATE DATABASE quanlytaikhoan;
END
GO

USE quanlytaikhoan;
GO

-- Bang luu thong tin nguoi su dung theo giao trinh va Slide Bai 1:
--   username : Ho ten / Ten dang nhap (Khoa chinh)
--   password : Mat khau
--   path     : Duong dan thu muc
--   per      : Quyen truy xuat (0 = Doc/Read, 1 = Viet/Write, 2 = Ca hai/Full)
IF OBJECT_ID(N'dbo.taikhoan', N'U') IS NULL
BEGIN
    CREATE TABLE dbo.taikhoan (
        username NVARCHAR(50)  NOT NULL PRIMARY KEY,
        password NVARCHAR(100) NOT NULL,
        path     NVARCHAR(255) NOT NULL,
        per      INT           NOT NULL DEFAULT 0,
        CONSTRAINT CHK_taikhoan_per CHECK (per IN (0, 1, 2))
    );
END
GO

-- Du lieu mau de kiem tra dang nhap va phan quyen (Doc, Viet, Ca hai)
IF NOT EXISTS (SELECT 1 FROM dbo.taikhoan WHERE username = N'admin')
    INSERT INTO dbo.taikhoan (username, password, path, per)
    VALUES (N'admin', N'123456', N'C:\Temp\admin', 2);

IF NOT EXISTS (SELECT 1 FROM dbo.taikhoan WHERE username = N'user_read')
    INSERT INTO dbo.taikhoan (username, password, path, per)
    VALUES (N'user_read', N'123456', N'C:\Temp\user_read', 0);

IF NOT EXISTS (SELECT 1 FROM dbo.taikhoan WHERE username = N'user_write')
    INSERT INTO dbo.taikhoan (username, password, path, per)
    VALUES (N'user_write', N'123456', N'C:\Temp\user_write', 1);
GO

SELECT * FROM dbo.taikhoan;
GO
