-- Seed initial catalog, users, and sample borrow activity for demo and verification
-- Demo credentials:
--   admin     / Admin@123     (ADMIN)
--   librarian / Librarian@123 (LIBRARIAN)
--   student1  / User@123      (USER)
--   student2  / User@123      (USER)

INSERT INTO users (id, username, password, full_name, email, role) VALUES
    (1, 'admin', '$2a$10$34ig9hSGg7x3S87UQ6FA3esldqaufLPSoY8bqR7ZgXBt54BOSZh/e', 'Quản Trị Viên Hệ Thống', 'admin@library.local', 'ADMIN'),
    (2, 'librarian', '$2a$10$pxnUcl2muqK9bca6PXMrP.ROagiJccKjriLiHmwJXhc2T2oGCwR12', 'Nguyễn Minh Thư', 'librarian@library.local', 'LIBRARIAN'),
    (3, 'student1', '$2a$10$TXmlE2O6sh9PdW97xcezxu/qb/NKzzMWwSjRWqNgrqwUuWO65o2dq', 'Trần Văn An', 'an.tv@student.edu.vn', 'USER'),
    (4, 'student2', '$2a$10$TXmlE2O6sh9PdW97xcezxu/qb/NKzzMWwSjRWqNgrqwUuWO65o2dq', 'Lê Thị Bình', 'binh.lt@student.edu.vn', 'USER')
ON CONFLICT DO NOTHING;

INSERT INTO authors (id, name, biography) VALUES
    (1, 'Robert C. Martin', 'Tác giả của Clean Code, Clean Architecture và nhiều sách kinh điển về kỹ thuật phần mềm.'),
    (2, 'Martin Kleppmann', 'Nhà nghiên cứu hệ thống phân tán tại Đại học Cambridge, tác giả Designing Data-Intensive Applications.'),
    (3, 'Joshua Bloch', 'Kiến trúc sư Java Collection Framework, tác giả Effective Java.'),
    (4, 'Nguyễn Nhật Ánh', 'Nhà văn Việt Nam nổi tiếng với các tác phẩm văn học tuổi trẻ và đời sống.'),
    (5, 'Andrew Hunt & David Thomas', 'Đồng tác giả cuốn The Pragmatic Programmer.')
ON CONFLICT DO NOTHING;

INSERT INTO categories (id, name, description) VALUES
    (1, 'Kỹ thuật phần mềm', 'Kiến trúc hệ thống, Clean Code, Design Patterns và quy trình phát triển phần mềm.'),
    (2, 'Hệ thống phân tán & Dữ liệu', 'Cơ sở dữ liệu, hệ phân tán, caching, message queue và kiến trúc dữ liệu lớn.'),
    (3, 'Ngôn ngữ lập trình', 'Tài liệu chuyên sâu về Java, JVM, TypeScript, Go và các ngôn ngữ hiện đại.'),
    (4, 'Văn học Việt Nam', 'Tiểu thuyết, truyện ngắn và tác phẩm văn học Việt Nam đương đại.'),
    (5, 'Khoa học máy tính', 'Thuật toán, cấu trúc dữ liệu, hệ điều hành và mạng máy tính.')
ON CONFLICT DO NOTHING;

INSERT INTO books (id, title, description, publisher, publish_year, quantity, available_quantity, author_id, category_id) VALUES
    (1, 'Clean Code', 'Cẩm nang viết mã sạch, dễ đọc, dễ bảo trì và kiểm thử dành cho lập trình viên chuyên nghiệp.', 'Prentice Hall', 2008, 6, 5, 1, 1),
    (2, 'Clean Architecture', 'Nguyên lý thiết kế kiến trúc phần mềm bền vững, tách biệt business rules khỏi framework.', 'Pearson', 2017, 4, 4, 1, 1),
    (3, 'Designing Data-Intensive Applications', 'Phân tích chuyên sâu về độ tin cậy, khả năng mở rộng và bảo trì của hệ thống dữ liệu hiện đại.', 'O''Reilly Media', 2017, 5, 4, 2, 2),
    (4, 'Effective Java (3rd Edition)', 'Tổng hợp 90 best practices thiết yếu khi lập trình Java hiện đại.', 'Addison-Wesley', 2018, 5, 5, 3, 3),
    (5, 'The Pragmatic Programmer', 'Tư duy thực dụng và phương pháp làm việc hiệu quả cho kỹ sư phần mềm.', 'Addison-Wesley', 2019, 3, 3, 5, 1),
    (6, 'Mắt Biếc', 'Tác phẩm văn học nổi tiếng về tuổi thơ và tình cảm trong sáng của Nguyễn Nhật Ánh.', 'NXB Trẻ', 2019, 8, 7, 4, 4),
    (7, 'Tôi Thấy Hoa Vàng Trên Cỏ Xanh', 'Những ký ức tuổi thơ dung dị tại vùng quê Việt Nam.', 'NXB Trẻ', 2018, 4, 0, 4, 4),
    (8, 'Java Concurrency in Practice', 'Kỹ thuật lập trình đa luồng, đồng bộ hóa và tránh deadlock trên JVM.', 'Addison-Wesley', 2006, 2, 2, 3, 3)
ON CONFLICT DO NOTHING;

INSERT INTO borrow_records (id, user_id, book_id, borrow_date, due_date, return_date, status) VALUES
    (1, 3, 1, CURRENT_DATE - INTERVAL '5 days', CURRENT_DATE + INTERVAL '9 days', NULL, 'BORROWED'),
    (2, 3, 3, CURRENT_DATE - INTERVAL '20 days', CURRENT_DATE - INTERVAL '6 days', NULL, 'OVERDUE'),
    (3, 4, 6, CURRENT_DATE - INTERVAL '12 days', CURRENT_DATE - INTERVAL '1 day', CURRENT_DATE - INTERVAL '2 days', 'RETURNED')
ON CONFLICT DO NOTHING;

INSERT INTO notifications (id, user_id, title, message, is_read) VALUES
    (1, 3, 'Chào mừng đến với Thư viện', 'Tài khoản độc giả của bạn đã được kích hoạt. Bạn có thể gửi yêu cầu mượn tối đa 5 cuốn sách cùng lúc.', FALSE),
    (2, 3, 'Nhắc nhở sách quá hạn', 'Cuốn "Designing Data-Intensive Applications" đã quá hạn trả. Vui lòng trả sách hoặc liên hệ thủ thư.', FALSE)
ON CONFLICT DO NOTHING;

SELECT setval(pg_get_serial_sequence('users', 'id'), COALESCE((SELECT MAX(id) FROM users), 1));
SELECT setval(pg_get_serial_sequence('authors', 'id'), COALESCE((SELECT MAX(id) FROM authors), 1));
SELECT setval(pg_get_serial_sequence('categories', 'id'), COALESCE((SELECT MAX(id) FROM categories), 1));
SELECT setval(pg_get_serial_sequence('books', 'id'), COALESCE((SELECT MAX(id) FROM books), 1));
SELECT setval(pg_get_serial_sequence('borrow_records', 'id'), COALESCE((SELECT MAX(id) FROM borrow_records), 1));
SELECT setval(pg_get_serial_sequence('notifications', 'id'), COALESCE((SELECT MAX(id) FROM notifications), 1));
