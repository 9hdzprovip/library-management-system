-- Add cover_url support and enrich catalog with authentic NXB Bách Khoa Hà Nội textbooks & real cover photos

ALTER TABLE books
    ADD COLUMN cover_url VARCHAR(500);

UPDATE books SET cover_url = '/covers/clean-code.jpg' WHERE id = 1;
UPDATE books SET cover_url = '/covers/clean-arch.jpg' WHERE id = 2;
UPDATE books SET cover_url = '/covers/ddia.jpg' WHERE id = 3;
UPDATE books SET cover_url = '/covers/eff-java.jpg' WHERE id = 4;
UPDATE books SET cover_url = '/covers/prag-prog.jpg' WHERE id = 5;
UPDATE books SET cover_url = '/covers/jcip.jpg' WHERE id = 8;

INSERT INTO authors (id, name, biography) VALUES
    (6, 'Thạc Bình Cường', 'Giảng viên Trường Công nghệ Thông tin và Truyền thông (SoICT) — ĐHBK Hà Nội, tác giả giáo trình Cấu trúc dữ liệu và giải thuật.'),
    (7, 'Tống Đình Quỳ', 'Giảng viên Toán ứng dụng — ĐHBK Hà Nội, tác giả bộ sách Xác suất thống kê dùng tại Thư viện Tạ Quang Bửu.'),
    (8, 'Đặng Đức Dũng', 'Giảng viên Bộ môn Vật lý kỹ thuật — ĐHBK Hà Nội, tác giả bộ Bài tập Vật lý đại cương.'),
    (9, 'Nguyễn Đức Nghĩa', 'Phó Giáo sư Toán tin — ĐHBK Hà Nội, tác giả sách Số học, Tổ hợp và Lý thuyết đồ thị.'),
    (10, 'NXB Bách Khoa Hà Nội', 'Đội ngũ giảng viên & biên soạn giáo trình Trường Đại học Bách Khoa Hà Nội.')
ON CONFLICT DO NOTHING;

INSERT INTO categories (id, name, description) VALUES
    (6, 'Toán & Vật lý đại cương', 'Giáo trình Giải tích, Phương pháp tính, Xác suất thống kê và Vật lý đại cương khối kỹ thuật.'),
    (7, 'Trí tuệ nhân tạo & Kỹ thuật điện', 'AI hiện đại, Điện học, Electric Machinery và các giáo trình chuyên ngành Bách Khoa.')
ON CONFLICT DO NOTHING;

INSERT INTO books (id, isbn, title, description, publisher, publish_year, quantity, available_quantity, author_id, category_id, cover_url) VALUES
    (9, '978-6049500114', 'Cấu trúc dữ liệu và giải thuật', 'Giáo trình chính thống của SoICT - ĐHBK Hà Nội trình bày độ phức tạp thuật toán, danh sách, cây AVL, bảng băm và đồ thị.', 'NXB Bách Khoa Hà Nội', 2024, 10, 8, 6, 5, '/covers/hust-ctdl.jpg'),
    (10, '978-6049500336', 'Hướng dẫn giải bài tập Xác suất thống kê', 'Tuyển tập bài tập và lời giải chi tiết môn Xác suất thống kê (MI2020) tại Thư viện Tạ Quang Bửu.', 'NXB Bách Khoa Hà Nội', 2024, 8, 6, 7, 6, '/covers/hust-xstk.webp'),
    (11, '978-6049500442', 'Bài tập Vật lý đại cương Tập 1: Cơ học', 'Hệ thống bài tập Vật lý đại cương phần Cơ học cho sinh viên khối ngành kỹ thuật ĐHBK Hà Nội.', 'NXB Bách Khoa Hà Nội', 2024, 12, 9, 8, 6, '/covers/hust-vldc-co-hoc.webp'),
    (12, '978-6049500664', 'AI hiện đại: Từ nguyên lý cổ điển tới mô hình nền tảng', 'Tổng hợp từ nền tảng tìm kiếm heuristic, học máy tới mô hình ngôn ngữ lớn và AI tạo sinh.', 'NXB Bách Khoa Hà Nội', 2025, 6, 5, 10, 7, '/covers/hust-ai-hien-dai.png'),
    (13, '978-6049500770', 'Phương pháp tính', 'Các phương pháp số giải gần đúng phương trình, nội suy, tích phân số và phương trình vi phân.', 'NXB Bách Khoa Hà Nội', 2024, 7, 5, 10, 6, '/covers/hust-phuong-phap-tinh.jpg'),
    (14, '978-6049500886', 'Quản lý cấu hình phần mềm', 'Quy trình quản lý phiên bản, cấu hình build, kiểm soát thay đổi và phát hành phần mềm quy mô lớn.', 'NXB Bách Khoa Hà Nội', 2024, 5, 4, 6, 1, '/covers/hust-qlchpm.jpg'),
    (15, '978-6049500992', 'Số học, Tổ hợp và Lý thuyết đồ thị', 'Tài liệu Toán rời rạc chuyên sâu cho sinh viên Công nghệ Thông tin Bách Khoa Hà Nội.', 'NXB Bách Khoa Hà Nội', 2024, 9, 7, 9, 5, '/covers/hust-do-thi.jpg'),
    (16, '978-6049501012', 'Electric Machinery', 'Tài liệu chuyên ngành Kỹ thuật điện - Điện tử tại Thư viện Tạ Quang Bửu, ĐHBK Hà Nội.', 'Thư viện Tạ Quang Bửu', 2023, 4, 3, 10, 7, '/covers/hust-electric-machinery.jpg'),
    (17, '978-6049501098', 'Bài tập Vật lý đại cương Tập 3: Điện học', 'Hệ thống bài tập phần Điện trường, Từ trường và Dòng điện xoay chiều cho sinh viên Bách Khoa.', 'NXB Bách Khoa Hà Nội', 2024, 8, 6, 8, 6, '/covers/hust-vldc-dien.webp')
ON CONFLICT DO NOTHING;

SELECT setval(pg_get_serial_sequence('authors', 'id'), COALESCE((SELECT MAX(id) FROM authors), 1));
SELECT setval(pg_get_serial_sequence('categories', 'id'), COALESCE((SELECT MAX(id) FROM categories), 1));
SELECT setval(pg_get_serial_sequence('books', 'id'), COALESCE((SELECT MAX(id) FROM books), 1));
