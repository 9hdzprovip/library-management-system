-- Expand catalog with 23 additional authentic NXB Bách Khoa Hà Nội & classic CS books with real covers

INSERT INTO authors (id, name, biography) VALUES
    (11, 'Thomas H. Cormen et al.', 'Nhóm tác giả MIT biên soạn cuốn Introduction to Algorithms (CLRS) kinh điển.'),
    (12, 'Abraham Silberschatz', 'Giáo sư Đại học Yale, tác giả giáo trình Operating System Concepts.'),
    (13, 'James F. Kurose & Keith W. Ross', 'Đồng tác giả giáo trình Computer Networking: A Top-Down Approach.'),
    (14, 'Martin Fowler', 'Chuyên gia hàng đầu về Refactoring và kiến trúc phần mềm doanh nghiệp.'),
    (15, 'Eric Freeman & Elisabeth Robson', 'Đồng tác giả bộ sách Head First Design Patterns.'),
    (16, 'Alex Petrov', 'Tác giả chuyên sâu về kiến trúc lưu trữ cơ sở dữ liệu phân tán (Database Internals).'),
    (17, 'Alex Xu', 'Tác giả bộ sách System Design Interview được cộng đồng kỹ sư backend sử dụng rộng rãi.'),
    (18, 'Gang of Four', 'Erich Gamma, Richard Helm, Ralph Johnson, John Vlissides — tác giả Design Patterns kinh điển.'),
    (19, 'Aditya Bhargava', 'Tác giả cuốn Grokking Algorithms minh họa trực quan thuật toán.'),
    (20, 'Frederick P. Brooks Jr.', 'Tác giả cuốn The Mythical Man-Month về quản lý dự án phần mềm.'),
    (21, 'John L. Hennessy & David A. Patterson', 'Hai nhà khoa học đạt giải Turing, tác giả Computer Architecture: A Quantitative Approach.')
ON CONFLICT DO NOTHING;

INSERT INTO categories (id, name, description) VALUES
    (8, 'Cơ khí, Vật liệu & Hóa học', 'Cơ học kỹ thuật, ăn mòn kim loại, kỹ thuật công trình hóa học và thiết kế công nghiệp.'),
    (9, 'Quản trị & Kỹ năng đại học', 'Quản trị học, ôn thi đánh giá tư duy và kỹ năng làm việc kỹ sư.')
ON CONFLICT DO NOTHING;

INSERT INTO books (id, isbn, title, description, publisher, publish_year, quantity, available_quantity, author_id, category_id, cover_url) VALUES
    -- NXB Bách Khoa Hà Nội textbooks
    (18, '978-6049501111', 'Bài giảng Vật lý đại cương Tập 2: Nhiệt học', 'Lý thuyết và ví dụ phần Nhiệt học, Nguyên lý nhiệt động lực học cho sinh viên Bách Khoa.', 'NXB Bách Khoa Hà Nội', 2024, 10, 8, 8, 6, '/covers/hust-vldc-nhiet.webp'),
    (19, '978-6049501128', 'Bài tập Vật lý đại cương Tập 4: Từ học', 'Bài tập chuyên sâu phần Từ trường, Cảm ứng điện từ và Sóng điện từ.', 'NXB Bách Khoa Hà Nội', 2024, 9, 7, 8, 6, '/covers/hust-vldc-tu-hoc.webp'),
    (20, '978-6049501135', 'Bài tập Vật lý đại cương Tập 5: Lưỡng tính sóng - hạt', 'Chuyên đề giao thoa, nhiễu xạ, phân cực ánh sáng và quang lượng tử.', 'NXB Bách Khoa Hà Nội', 2024, 7, 6, 8, 6, '/covers/hust-vldc-song-hat.webp'),
    (21, '978-6049501142', 'Bài tập Vật lý đại cương Tập 6: Cơ học lượng tử', 'Cơ học lượng tử, vật lý nguyên tử, hạt nhân và vật lý cận hiện đại.', 'NXB Bách Khoa Hà Nội', 2024, 6, 5, 8, 6, '/covers/hust-vldc-luong-tu.webp'),
    (22, '978-6049501159', 'Điều khiển học lặp', 'Giáo trình chuyên ngành Điều khiển tự động & Kỹ thuật Robot tại ĐHBK Hà Nội.', 'NXB Bách Khoa Hà Nội', 2024, 5, 4, 10, 7, '/covers/hust-dieu-khien.jpg'),
    (23, '978-6049501166', 'Engineering Mechanics: Statics and Kinematics', 'Giáo trình tiếng Anh môn Cơ học kỹ thuật (Tĩnh học & Động học) chương trình tiên tiến HUST.', 'NXB Bách Khoa Hà Nội', 2024, 6, 4, 10, 8, '/covers/hust-eng-mechanics.jpg'),
    (24, '978-6049501173', 'Ăn mòn và bảo vệ kim loại', 'Nguyên lý điện hóa ăn mòn và các biện pháp bảo vệ vật liệu kim loại trong công nghiệp.', 'NXB Bách Khoa Hà Nội', 2024, 5, 5, 10, 8, '/covers/hust-an-mon-kl.jpg'),
    (25, '978-6049501180', 'Quản trị học', 'Giáo trình cơ bản về hoạch định, tổ chức, lãnh đạo và kiểm soát dành cho sinh viên Kinh tế - Quản lý.', 'NXB Bách Khoa Hà Nội', 2024, 8, 6, 10, 9, '/covers/hust-quan-tri-hoc.webp'),
    (26, '978-6049501197', 'Kỷ nguyên của những nhà sáng tạo vibe code', 'Góc nhìn mới về lập trình cộng tác cùng AI và phát triển sản phẩm phần mềm hiện đại.', 'NXB Bách Khoa Hà Nội', 2025, 6, 5, 10, 1, '/covers/hust-vibe-code.jpg'),
    (27, '978-6049501203', 'Cẩm nang thi Đánh giá tư duy 2025', 'Cấu trúc đề, chiến thuật và bài luyện tập kỳ thi Đánh giá tư duy (TSA) ĐHBK Hà Nội.', 'NXB Bách Khoa Hà Nội', 2025, 12, 10, 10, 9, '/covers/hust-dgtd-2025.jpg'),
    (28, '978-6049501210', 'Kỹ thuật công trình trong công nghệ hóa học', 'Thiết kế, tính toán và vận hành thiết bị, công trình ngành Công nghệ Hóa học.', 'NXB Bách Khoa Hà Nội', 2024, 4, 3, 10, 8, '/covers/hust-kt-hoa-hoc.jpg'),
    (29, '978-6049501227', 'Giáo trình Thiết kế mỹ thuật công nghiệp', 'Nguyên lý tạo dáng, thẩm mỹ sản phẩm và công thái học trong thiết kế công nghiệp.', 'NXB Bách Khoa Hà Nội', 2024, 5, 4, 10, 8, '/covers/hust-thiet-ke-cn.webp'),
    -- Classic CS & Software Engineering books
    (30, '978-0262033848', 'Introduction to Algorithms (CLRS)', 'Sách giáo khoa thuật toán kinh điển bao phủ quy hoạch động, đồ thị, cây cân bằng và NP-đầy đủ.', 'MIT Press', 2009, 6, 5, 11, 5, '/covers/clrs.jpg'),
    (31, '978-1118063330', 'Operating System Concepts', 'Nguyên lý hệ điều hành: tiến trình, luồng, đồng bộ hóa, deadlock, quản lý bộ nhớ và file system.', 'Wiley', 2012, 5, 4, 12, 5, '/covers/os-concepts.jpg'),
    (32, '978-0133594140', 'Computer Networking: A Top-Down Approach', 'Kiến trúc mạng máy tính theo hướng tiếp cận từ tầng ứng dụng HTTP/DNS xuống TCP/UDP và IP.', 'Pearson', 2016, 6, 4, 13, 2, '/covers/computer-net.jpg'),
    (33, '978-0134757599', 'Refactoring: Improving the Design of Existing Code', 'Kỹ thuật tái cấu trúc mã nguồn an toàn, nhận diện code smells và áp dụng bài kiểm thử tự động.', 'Addison-Wesley', 2018, 4, 3, 14, 1, '/covers/refactoring.jpg'),
    (34, '978-0596007126', 'Head First Design Patterns', 'Cách học trực quan các mẫu thiết kế hướng đối tượng (Strategy, Observer, Factory, Decorator).', 'O''Reilly Media', 2004, 5, 4, 15, 1, '/covers/head-first-dp.jpg'),
    (35, '978-1492040347', 'Database Internals', 'Khám phá sâu B-Tree, LSM-Tree, write-ahead log và giao thức đồng thuận trong DB phân tán.', 'O''Reilly Media', 2019, 4, 3, 16, 2, '/covers/db-internals.jpg'),
    (36, '978-1736049112', 'System Design Interview — An Insider''s Guide', 'Hướng dẫn thiết kế hệ thống quy mô lớn: rate limiter, cache, consistent hashing và message queue.', 'ByteByteGo', 2020, 7, 5, 17, 2, '/covers/sys-design-int.jpg'),
    (37, '978-0201633610', 'Design Patterns: Elements of Reusable OO Software', 'Tác phẩm kinh điển đặt nền móng cho 23 mẫu thiết kế phần mềm hướng đối tượng.', 'Addison-Wesley', 1994, 4, 4, 18, 1, '/covers/gof-dp.jpg'),
    (38, '978-1617292231', 'Grokking Algorithms', 'Nhập môn thuật toán minh họa dễ hiểu dành cho sinh viên CNTT năm nhất và phỏng vấn kỹ thuật.', 'Manning', 2016, 6, 5, 19, 5, '/covers/grokking-algo.jpg'),
    (39, '978-0201835953', 'The Mythical Man-Month', 'Những bài học vượt thời gian về quản trị kỹ nghệ phần mềm và phối hợp đội nhóm.', 'Addison-Wesley', 1995, 3, 3, 20, 1, '/covers/mythical-mm.jpg'),
    (40, '978-0128122754', 'Computer Architecture: A Quantitative Approach', 'Kiến trúc máy tính hiện đại: pipeline, bộ nhớ đệm, xử lý song song và kiến trúc RISC-V.', 'Morgan Kaufmann', 2017, 4, 3, 21, 5, '/covers/comp-arch.jpg')
ON CONFLICT DO NOTHING;

SELECT setval(pg_get_serial_sequence('authors', 'id'), COALESCE((SELECT MAX(id) FROM authors), 1));
SELECT setval(pg_get_serial_sequence('categories', 'id'), COALESCE((SELECT MAX(id) FROM categories), 1));
SELECT setval(pg_get_serial_sequence('books', 'id'), COALESCE((SELECT MAX(id) FROM books), 1));
