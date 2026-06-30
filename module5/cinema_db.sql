
CREATE DATABASE cinema_db ;
USE cinema_db;

-- 1. CỤM RẠP
CREATE TABLE cinemas (
                         id INT AUTO_INCREMENT PRIMARY KEY,
                         name VARCHAR(100) NOT NULL,
                         address VARCHAR(255) NOT NULL,
                         hotline VARCHAR(20),
                         description TEXT,
                         is_active BOOLEAN DEFAULT TRUE
);

-- 2. PHÒNG CHIẾU
CREATE TABLE rooms (
                       id INT AUTO_INCREMENT PRIMARY KEY,
                       cinema_id INT NOT NULL,
                       name VARCHAR(50) NOT NULL,
                       capacity INT NOT NULL,
                       is_active BOOLEAN DEFAULT TRUE,
                       FOREIGN KEY (cinema_id) REFERENCES cinemas(id)
);

-- 3. ROLES (ADMIN, STAFF, MEMBER)
CREATE TABLE roles (
                       id INT AUTO_INCREMENT PRIMARY KEY,
                       name VARCHAR(50) NOT NULL UNIQUE
);

-- 4. STAFF (Nhân viên)
CREATE TABLE staffs (
                        id INT AUTO_INCREMENT PRIMARY KEY,
                        username VARCHAR(50) NOT NULL UNIQUE,
                        password VARCHAR(255) NOT NULL,
                        full_name VARCHAR(100) NOT NULL,
                        email VARCHAR(100) NOT NULL UNIQUE,
                        phone VARCHAR(15),
                        role_id INT NOT NULL,
                        is_active BOOLEAN DEFAULT TRUE,
                        created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
                        FOREIGN KEY (role_id) REFERENCES roles(id)
);

-- 5. USERS (Khách hàng)
CREATE TABLE users (
                       id INT AUTO_INCREMENT PRIMARY KEY,
                       membership_code VARCHAR(20) UNIQUE,
                       username VARCHAR(50) UNIQUE,
                       password VARCHAR(255),
                       full_name VARCHAR(100) NOT NULL,
                       gender ENUM('MALE', 'FEMALE', 'OTHER'),
                       email VARCHAR(100) NOT NULL UNIQUE,
                       phone VARCHAR(15),
                       address VARCHAR(255),
                       dob DATE,
                       avatar_url VARCHAR(500),
                       loyalty_points INT DEFAULT 0,
                       is_active BOOLEAN DEFAULT TRUE,
                       role_id INT,
                       auth_provider VARCHAR(20) DEFAULT 'LOCAL',
                       provider_id VARCHAR(100),
                       created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
                       FOREIGN KEY (role_id) REFERENCES roles(id)
);

-- 6. LOẠI NGÀY
CREATE TABLE day_types (
                           id INT AUTO_INCREMENT PRIMARY KEY,
                           name VARCHAR(50) NOT NULL,
                           surcharge_price DECIMAL(10, 2) DEFAULT 0,
                           description VARCHAR(255)
);

-- 7. ĐỊNH DẠNG PHIM
CREATE TABLE movie_formats (
                               id INT AUTO_INCREMENT PRIMARY KEY,
                               name VARCHAR(50) NOT NULL,
                               surcharge_price DECIMAL(10, 2) DEFAULT 0,
                               description VARCHAR(255)
);

-- 8. PHIM
CREATE TABLE genres (
                        id INT AUTO_INCREMENT PRIMARY KEY,
                        name VARCHAR(50) NOT NULL
);

CREATE TABLE movies (
                        id INT AUTO_INCREMENT PRIMARY KEY,
                        title VARCHAR(255) NOT NULL,
                        description TEXT,
                        director VARCHAR(100),
                        actor VARCHAR(255),
                        brand VARCHAR(100),
                        duration_minutes INT NOT NULL,
                        -- Thời gian chiếu theo ngày
                        start_date DATE,
                        end_date DATE,
                        -- Ngày phát hành (có thể trùng với start_date trong nhiều trường hợp)
                        release_date DATE,
                        poster_url VARCHAR(500),
                        trailer_url VARCHAR(500),
                        language VARCHAR(50),
                        status ENUM('COMING_SOON', 'NOW_SHOWING', 'STOPPED') DEFAULT 'COMING_SOON',
                        created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
                        updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP
);

CREATE TABLE movie_genres (
                              movie_id INT,
                              genre_id INT,
                              PRIMARY KEY (movie_id, genre_id),
                              FOREIGN KEY (movie_id) REFERENCES movies(id),
                              FOREIGN KEY (genre_id) REFERENCES genres(id)
);

-- Bảng này rất quan trọng để Showtimes tham chiếu tới
CREATE TABLE movie_available_formats (
                                         movie_id INT,
                                         format_id INT,
                                         PRIMARY KEY (movie_id, format_id), -- Khóa chính phức hợp
                                         FOREIGN KEY (movie_id) REFERENCES movies(id),
                                         FOREIGN KEY (format_id) REFERENCES movie_formats(id)
);

-- 9. GHẾ & LOẠI GHẾ
CREATE TABLE seat_types (
                            id INT AUTO_INCREMENT PRIMARY KEY,
                            name VARCHAR(50) NOT NULL,
                            surcharge_price DECIMAL(10, 2) DEFAULT 0
);

CREATE TABLE seats (
                       id INT AUTO_INCREMENT PRIMARY KEY,
                       room_id INT NOT NULL,
                       seat_type_id INT NOT NULL,
                       row_name CHAR(2) NOT NULL,
                       seat_number INT NOT NULL,
                       is_active BOOLEAN DEFAULT TRUE,
                       FOREIGN KEY (room_id) REFERENCES rooms(id),
                       FOREIGN KEY (seat_type_id) REFERENCES seat_types(id),
                       UNIQUE (room_id, row_name, seat_number)
);

-- 10. LỊCH CHIẾU (Updated: Refer to movie_available_formats)
CREATE TABLE showtimes (
                           id INT AUTO_INCREMENT PRIMARY KEY,

                           movie_id INT NOT NULL,
                           format_id INT NOT NULL,

                           room_id INT NOT NULL,
                           day_type_id INT NOT NULL,
                           start_time DATETIME NOT NULL,
                           end_time DATETIME NOT NULL,
                           base_price DECIMAL(10, 2) NOT NULL,
                           copied_day_surcharge DECIMAL(10, 2) DEFAULT 0,
                           copied_format_surcharge DECIMAL(10, 2) DEFAULT 0,
                           is_active BOOLEAN DEFAULT TRUE,

                           FOREIGN KEY (room_id) REFERENCES rooms(id),
                           FOREIGN KEY (day_type_id) REFERENCES day_types(id),

    -- [CHANGE REQ 1 & 2]: Thay vì Foreign Key riêng lẻ, ta dùng FK trỏ vào cặp khóa chính của bảng movie_available_formats
    -- Điều này đảm bảo: Chỉ tạo được suất chiếu nếu phim đó CÓ HỖ TRỢ định dạng này.
                           FOREIGN KEY (movie_id, format_id) REFERENCES movie_available_formats(movie_id, format_id)
);

-- 11. BẢNG CHIẾN DỊCH (Updated: Added total_quantity, image_url)
CREATE TABLE promotion_campaigns (
                                     id INT AUTO_INCREMENT PRIMARY KEY,
                                     name VARCHAR(100) NOT NULL,
                                     description VARCHAR(255),
                                     discount_percentage INT,
                                     discount_amount DECIMAL(10, 2),
                                     start_date DATETIME NOT NULL,
                                     end_date DATETIME NOT NULL,
                                     total_quantity INT DEFAULT 0,
                                     image_url VARCHAR(500),
                                     is_active BOOLEAN DEFAULT TRUE
);

-- 12. BẢNG KHO MÃ
CREATE TABLE promotion_codes (
                                 id INT AUTO_INCREMENT PRIMARY KEY,
                                 campaign_id INT NOT NULL,
                                 code_value VARCHAR(50) NOT NULL UNIQUE,
                                 status ENUM('AVAILABLE', 'CLAIMED', 'USED', 'LOCKED') DEFAULT 'AVAILABLE',
                                 used_by_user_id INT,
                                 used_at DATETIME,

                                 FOREIGN KEY (campaign_id) REFERENCES promotion_campaigns(id),
                                 FOREIGN KEY (used_by_user_id) REFERENCES users(id)
);

-- 13. ĐẶT VÉ (BOOKING)
CREATE TABLE bookings (
                          id INT AUTO_INCREMENT PRIMARY KEY,
                          user_id INT,
                          staff_id INT,
                          customer_name VARCHAR(100),
                          customer_email VARCHAR(100),
                          customer_phone VARCHAR(15),
                          booking_date DATETIME DEFAULT CURRENT_TIMESTAMP,
                          total_price DECIMAL(10, 2) NOT NULL,
                          status ENUM('PENDING', 'CONFIRMED', 'CANCELLED') DEFAULT 'PENDING',
                          payment_method ENUM('CASH', 'SEPAY', 'VNPAY', 'POINT') DEFAULT 'SEPAY',
                          FOREIGN KEY (user_id) REFERENCES users(id),
                          FOREIGN KEY (staff_id) REFERENCES staffs(id)
);

-- Liên kết Booking với Mã Code cụ thể đã dùng
CREATE TABLE booking_promotion_codes (
                                         booking_id INT NOT NULL,
                                         promotion_code_id INT NOT NULL,
                                         discount_amount DECIMAL(10, 2),
                                         PRIMARY KEY (booking_id, promotion_code_id),
                                         FOREIGN KEY (booking_id) REFERENCES bookings(id),
                                         FOREIGN KEY (promotion_code_id) REFERENCES promotion_codes(id)
);

-- 13.5. VIEW MÃ KHUYẾN MÃI CỦA USER (View để query mã đã claim)
CREATE VIEW user_claimed_promotion_codes AS
SELECT
    pc.id,
    pc.campaign_id,
    pc.code_value,
    pc.status,
    pc.used_by_user_id,
    pc.used_at AS claimed_at,
    pc.used_at,
    u.username,
    u.full_name,
    u.email,
    pc_campaign.name AS campaign_name,
    pc_campaign.discount_percentage,
    pc_campaign.discount_amount,
    pc_campaign.start_date,
    pc_campaign.end_date,
    CASE
        WHEN pc.status = 'USED' THEN 'Đã sử dụng'
        WHEN pc.status = 'CLAIMED' THEN 'Chưa sử dụng'
        ELSE 'Không xác định'
    END AS status_text
FROM promotion_codes pc
INNER JOIN users u ON pc.used_by_user_id = u.id
INNER JOIN promotion_campaigns pc_campaign ON pc.campaign_id = pc_campaign.id
WHERE pc.used_by_user_id IS NOT NULL;

-- 14. VÉ CHI TIẾT
CREATE TABLE tickets (
                         id INT AUTO_INCREMENT PRIMARY KEY,
                         booking_id INT NOT NULL,
                         showtime_id INT NOT NULL,
                         seat_id INT NOT NULL,
                         price DECIMAL(10, 2) NOT NULL,
                         is_scanned BOOLEAN DEFAULT FALSE,
                         FOREIGN KEY (booking_id) REFERENCES bookings(id),
                         FOREIGN KEY (showtime_id) REFERENCES showtimes(id),
                         FOREIGN KEY (seat_id) REFERENCES seats(id),
                         UNIQUE(showtime_id, seat_id)
);

-- 15. THANH TOÁN
CREATE TABLE payments (
                          id INT AUTO_INCREMENT PRIMARY KEY,
                          booking_id INT NOT NULL,
                          transaction_code VARCHAR(100),
                          amount DECIMAL(10, 2) NOT NULL,
                          points_used INT DEFAULT 0,
                          payment_time DATETIME,
                          status ENUM('PENDING', 'SUCCESS', 'FAILED') DEFAULT 'PENDING',
                          payment_url TEXT,
                          FOREIGN KEY (booking_id) REFERENCES bookings(id)
);

-- 16. LỊCH SỬ ĐIỂM
CREATE TABLE point_history (
                               id INT AUTO_INCREMENT PRIMARY KEY,
                               user_id INT NOT NULL,
                               booking_id INT,
                               points_amount INT NOT NULL,
                               type ENUM('EARN', 'REDEEM') NOT NULL,
                               description VARCHAR(255),
                               created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
                               FOREIGN KEY (user_id) REFERENCES users(id),
                               FOREIGN KEY (booking_id) REFERENCES bookings(id)
);

USE cinema_db;

-- 1. INSERT CỤM RẠP (CINEMAS)
INSERT INTO cinemas (name, address, hotline, description) VALUES
                                                              ('CGV Vincom Bà Triệu', '191 Bà Triệu, Hai Bà Trưng, Hà Nội', '19006017', 'Rạp chiếu phim hiện đại nhất Hà Nội'),
                                                              ('CGV Aeon Long Biên', '27 Cổ Linh, Long Biên, Hà Nội', '19006017', 'Không gian rộng rãi, phù hợp gia đình'),
                                                              ('Lotte Cinema Keangnam', 'Tòa nhà Keangnam, Phạm Hùng, Hà Nội', '024383780', 'Rạp chiếu phim Hàn Quốc'),
                                                              ('Galaxy Nguyễn Du', '116 Nguyễn Du, Quận 1, TP.HCM', '19002224', 'Rạp chiếu phim lâu đời tại Sài Gòn'),
                                                              ('BHD Star Bitexco', 'Tòa nhà Bitexco, Quận 1, TP.HCM', '19002099', 'View đẹp, trung tâm thành phố'),
                                                              ('Beta Cinemas Thanh Xuân', 'Hầm B1, Tòa nhà Golden West, Hà Nội', '093463268', 'Giá vé sinh viên'),
                                                              ('Cinestar Quốc Thanh', '271 Nguyễn Trãi, Quận 1, TP.HCM', '028730088', 'Rạp giá rẻ cho học sinh'),
                                                              ('National Cinema Center', '87 Láng Hạ, Ba Đình, Hà Nội', '024351417', 'Trung tâm chiếu phim Quốc gia'),
                                                              ('CGV Giga Mall', '240 Phạm Văn Đồng, Thủ Đức', '19006017', 'Rạp mới, công nghệ IMAX'),
                                                              ('Lotte Cinema Gò Vấp', '242 Nguyễn Văn Lượng, Gò Vấp', '028362021', 'Cụm rạp lớn tại Gò Vấp');

-- 2. INSERT PHÒNG CHIẾU (ROOMS)
INSERT INTO rooms (cinema_id, name, capacity) VALUES
                                                  (1, 'Phòng 01', 100), (1, 'Phòng 02', 120),
                                                  (1, 'Phòng IMAX', 200), (2, 'Phòng 01', 80),
                                                  (2, 'Phòng Gold Class', 30), (3, 'Phòng 05', 150),
                                                  (4, 'Phòng 01', 100), (5, 'Phòng 02', 90),
                                                  (8, 'Phòng Chiếu 1', 400), (9, 'Phòng IMAX Laser', 250);

-- 3. INSERT ROLES (Chỉ có 3 Role: ADMIN, STAFF, MEMBER)
INSERT INTO roles (name) VALUES
                             ('ROLE_ADMIN'),
                             ('ROLE_STAFF'),
                             ('ROLE_USER');

-- 4. INSERT STAFFS (Password để '123456' cho dễ test)
INSERT INTO staffs (username, password, full_name, email, phone, role_id) VALUES
                                                                              ('admin01', '123456', 'Nguyễn Quản Trị', 'admin@cinema.com', '0901111111', 1), -- Admin
                                                                              ('manager_cgv', '123456', 'Trần Quản Lý', 'manager@cgv.vn', '0902222222', 1), -- Admin chi nhánh
                                                                              ('staff_ticket_1', '123456', 'Lê Bán Vé', 'staff1@cinema.com', '0903333333', 2), -- Staff
                                                                              ('staff_ticket_2', '123456', 'Phạm Soát Vé', 'staff2@cinema.com', '0904444444', 2), -- Staff
                                                                              ('staff_hn', '123456', 'Hoàng Nhân Viên', 'hoang@cinema.com', '0905555555', 2),
                                                                              ('staff_hcm', '123456', 'Võ Văn Staff', 'vo@cinema.com', '0906666666', 2),
                                                                              ('admin02', '123456', 'Admin Dự Phòng', 'admin2@cinema.com', '0907777777', 1),
                                                                              ('manager_lotte', '123456', 'Lý Quản Lý', 'manager@lotte.vn', '0908888888', 1),
                                                                              ('staff_parttime', '123456', 'Đỗ Part Time', 'parttime@cinema.com', '0909999999', 2),
                                                                              ('staff_new', '123456', 'Ngô Mới', 'new@cinema.com', '0910000000', 2);

-- 5. INSERT USERS (Password để '123456')
INSERT INTO users (membership_code, username, password, full_name, email, phone, role_id, loyalty_points) VALUES
                                                                                                              ('TV00001', 'user1', '123456', 'Nguyễn Văn Khách', 'khach1@gmail.com', '0981111111', 3, 1000),
                                                                                                              ('TV00002', 'user2', '123456', 'Trần Thị Mua', 'mua2@gmail.com', '0982222222', 3, 500),
                                                                                                              ('TV00003', 'user3', '123456', 'Lê Văn Xem', 'xem3@gmail.com', '0983333333', 3, 0),
                                                                                                              ('TV00004', 'vipuser', '123456', 'Hoàng VIP', 'vip@gmail.com', '0984444444', 3, 5000),
                                                                                                              ('TV00005', 'googleuser', NULL, 'Google Account', 'gg@gmail.com', '0985555555', 3, 200),
                                                                                                              ('TV00006', 'newbie', '123456', 'Phạm Mới', 'moi@gmail.com', '0986666666', 3, 0),
                                                                                                              ('TV00007', 'cinephile', '123456', 'Vũ Yêu Phim', 'yeuphim@gmail.com', '0987777777', 3, 1200),
                                                                                                              ('TV00008', 'student', '123456', 'Đinh Sinh Viên', 'sv@gmail.com', '0988888888', 3, 300),
                                                                                                              ('TV00009', 'richkid', '123456', 'Cao Phú Quý', 'rich@gmail.com', '0989999999', 3, 10000),
                                                                                                              ('TV00010', 'fanmarvel', '123456', 'Bùi Marvel', 'marvel@gmail.com', '0990000000', 3, 800);

-- 6. INSERT LOẠI NGÀY
INSERT INTO day_types (name, surcharge_price, description) VALUES
                                                               ('Ngày Thường', 0, 'Thứ 2 đến Thứ 5'),
                                                               ('Cuối Tuần', 10000, 'Thứ 6, 7, CN - Phụ thu 10k'),
                                                               ('Ngày Lễ', 20000, 'Lễ Tết - Phụ thu 20k'),
                                                               ('Happy Day', -10000, 'Thứ 4 vui vẻ - Giảm 10k');

-- 7. INSERT ĐỊNH DẠNG PHIM
INSERT INTO movie_formats (name, surcharge_price, description) VALUES
                                                                   ('2D Standard', 0, 'Chiếu 2D tiêu chuẩn'),
                                                                   ('3D Experience', 30000, 'Chiếu 3D sống động'),
                                                                   ('IMAX', 50000, 'Màn hình siêu lớn'),
                                                                   ('4DX', 80000, 'Ghế rung, hiệu ứng thật');

-- 8. INSERT PHIM & THỂ LOẠI
INSERT INTO genres (name) VALUES ('Hành động'), ('Tình cảm'), ('Kinh dị'), ('Hoạt hình'), ('Hài');

INSERT INTO movies (title, description, director, actor, brand, duration_minutes, release_date, status,poster_url,language,trailer_url) VALUES
                                                                                                                                            ('Đào, Phở và Piano', 'Lấy bối cảnh cuộc chiến 60 ngày đêm bảo vệ Thủ đô (đông xuân 1946-1947), bộ phim khắc họa vẻ đẹp lãng mạn, hào hoa và tinh thần quả cảm của người Hà Nội ngay giữa khói lửa chiến tranh ác liệt.', 'Phi Tiến Sơn', 'Doãn Quốc Đam', 'Việt Nam Film', 100, '2024-02-10', 'NOW_SHOWING','https://upload.wikimedia.org/wikipedia/vi/2/29/%C3%81p_ph%C3%ADch_%C4%90%C3%A0o%2C_ph%E1%BB%9F_v%C3%A0_piano.jpg','LỒNG TIẾNG','https://youtu.be/qn1t_biQigc'),
                                                                                                                                            ('Mai', 'Câu chuyện cảm động về Mai - một người phụ nữ làm nghề massage với quá khứ nhiều tổn thương. Khi tình yêu bất ngờ gõ cửa cùng chàng nhạc công trẻ hàng xóm, cô phải đấu tranh giữa khao khát hạnh phúc và những định kiến khắt khe của xã hội.', 'Trấn Thành', 'Phương Anh Đào', 'Trấn Thành Town', 131, '2024-02-10', 'NOW_SHOWING','https://image.plo.vn/w1000/Uploaded/2025/vocgmvpi/2024_01_04/mai2-2285-4683.jpg.webp','LỒNG TIẾNG','https://youtu.be/Yz96EBNwMGw'),
                                                                                                                                            ('Dune: Part Two', 'Tiếp nối hành trình huyền thoại của Paul Atreides, anh hợp lực cùng Chani và người Fremen để trả thù những kẻ đã hủy hoại gia tộc mình. Đứng trước ngã rẽ giữa tình yêu và số phận của cả vũ trụ, Paul buộc phải dấn thân vào cuộc chiến để ngăn chặn một tương lai tàn khốc mà chỉ mình anh nhìn thấy.', 'Denis Villeneuve', 'Timothée Chalamet', 'Warner Bros', 166, '2024-03-01', 'NOW_SHOWING','https://i.pinimg.com/736x/1a/12/e4/1a12e43e9f2083ffca2174bdaeaa2968.jpg','LỒNG TIẾNG,VIETSUB','https://youtu.be/Way9Dexny3w'),
                                                                                                                                            ('Kung Fu Panda 4', 'Gấu trúc Po tái xuất với sứ mệnh mới: trở thành Thủ lĩnh Tinh thần của Thung lũng Bình Yên. Cậu buộc phải hợp tác cùng nàng cáo ranh mãnh Zhen để đối đầu với Tắc Kè Bông - nữ phù thủy biến hình đang âm mưu đánh cắp sức mạnh của các đại ác nhân trong quá khứ.', 'Mike Mitchell', 'Jack Black', 'DreamWorks', 94, '2024-03-08', 'NOW_SHOWING','https://upload.wikimedia.org/wikipedia/vi/7/7f/Kung_Fu_Panda_4_poster.jpg','LỒNG TIẾNG,VIETSUB','https://youtu.be/_inKs4eeHiI'),
                                                                                                                                            ('Godzilla x Kong', 'Sau trận đại chiến long trời lở đất, Kong và Godzilla buộc phải gạt bỏ hiềm khích để cùng đối đầu với một mối đe dọa khổng lồ ẩn sâu trong Trái Đất Rỗng. Kẻ thù mới này không chỉ thách thức sự tồn tại của các Titan mà còn đe dọa sự sống còn của toàn nhân loại.', 'Adam Wingard', 'Rebecca Hall', 'Legendary', 115, '2024-03-29', 'COMING_SOON','https://m.media-amazon.com/images/M/MV5BMTY0N2MzODctY2ExYy00OWYxLTkyNDItMTVhZGIxZjliZjU5XkEyXkFqcGc@._V1_FMjpg_UX1000_.jpg','LỒNG TIẾNG,VIETSUB','https://youtu.be/pa3nW0EYYcQ'),
                                                                                                                                            ('Exhuma: Quật Mộ Trùng Ma', 'Hai pháp sư trẻ, một thầy phong thủy lão luyện và một chuyên gia khâm liệm cùng hợp lực khai quật ngôi mộ tổ tiên để cứu lấy hậu duệ của một gia đình tài phiệt. Tuy nhiên, họ không ngờ rằng việc đào xới vùng đất ''đại hung'' này đã giải phóng một thế lực tà ác khủng khiếp bị chôn vùi từ lâu.', 'Jang Jae-hyun', 'Kim Go-eun', 'Showbox', 134, '2024-03-15', 'NOW_SHOWING','https://static2.vieon.vn/vieplay-image/poster_v4/2025/05/23/z1i758tc_660x946-quatmotrungma.png','LỒNG TIẾNG,VIETSUB','https://youtu.be/66K9-l0EkE0'),
                                                                                                                                            ('Lật Mặt 7', 'Câu chuyện cảm động về bà Hai, người mẹ đơn thân 73 tuổi một tay nuôi lớn 5 người con. Khi bà gặp tai nạn và cần người chăm sóc, câu hỏi ''ai sẽ nuôi mẹ'' trở thành bài toán nan giải, phơi bày những góc khuất và nỗi niềm riêng của từng người con đã trưởng thành.', 'Lý Hải', 'Thanh Hiền', 'Lý Hải Pro', 120, '2024-04-26', 'COMING_SOON','https://www.bhdstar.vn/wp-content/uploads/2024/04/referenceSchemeHeadOfficeallowPlaceHoldertrueheight700ldapp-35.jpg','LỒNG TIẾNG,VIETSUB','https://youtu.be/QdtPQ0wV53M'),
                                                                                                                                            ('The Avengers', 'Khi Loki và đội quân ngoài hành tinh đe dọa sự an nguy của Trái Đất, Nick Fury buộc phải kích hoạt ''Sáng kiến Avengers''. Ông tập hợp những siêu anh hùng mạnh nhất hành tinh – Iron Man, Captain America, Thor, Hulk, Black Widow và Hawkeye – để tạo nên một liên minh huyền thoại bảo vệ nhân loại.', 'Joss Whedon', 'RDJ', 'Marvel', 143, '2012-05-04', 'COMING_SOON','https://rgb.vn/wp-content/uploads/2015/04/RGB_Avengers_08.jpg','LỒNG TIẾNG,VIETSUB','https://youtu.be/eOrNdBpGMv8'),
                                                                                                                                            ('Avatar 2', 'Hơn một thập kỷ sau các sự kiện của phần đầu, Jake Sully và Neytiri buộc phải rời bỏ ngôi nhà ở rừng rậm để bảo vệ gia đình trước sự truy sát của ''Người Trời''. Họ tìm đến thủy tộc Metkayina và bắt đầu cuộc hành trình khám phá những bí ẩn tuyệt đẹp nhưng đầy nguy hiểm của đại dương Pandora.', 'James Cameron', 'Sam Worthington', '20th Century', 192, '2022-12-16', 'COMING_SOON','https://m.media-amazon.com/images/I/8124Pstj51L.jpg','LỒNG TIẾNG,VIETSUB','https://youtu.be/d9MyW72ELq0'),
                                                                                                                                            ('Mắt Biếc', 'Câu chuyện tình đơn phương day dứt kéo dài suốt ba thập kỷ của Ngạn dành cho Hà Lan - cô bạn thanh mai trúc mã có đôi mắt biếc hút hồn. Từ ngôi làng Đo Đo yên bình đến chốn thị thành xô bồ, tình yêu ấy vẫn vẹn nguyên dẫu vật đổi sao dời.', 'Victor Vũ', 'Trần Nghĩa', 'Galaxy', 117, '2019-12-20', 'COMING_SOON','https://cdn-images.vtv.vn/2019/7/9/main-1562640801939438271170.jpg','LỒNG TIẾNG,VIETSUB','https://youtu.be/ITlQ0oU7tDA');

-- INSERT MAPPING PHIM - THỂ LOẠI
INSERT INTO movie_genres (movie_id, genre_id) VALUES
                                                  (1, 2), (2, 2), (3, 1), (4, 4), (4, 5), (5, 1), (6, 3);

-- INSERT MOVIE_AVAILABLE_FORMATS (QUAN TRỌNG: Định nghĩa phim có bản nào)
INSERT INTO movie_available_formats (movie_id, format_id) VALUES
                                                              (1, 1), -- Đào Phở: Chỉ có 2D
                                                              (2, 1), -- Mai: Chỉ có 2D
                                                              (3, 1), (3, 2), (3, 3), -- Dune 2: Có 2D, 3D, IMAX
                                                              (4, 1), (4, 2), -- Kungfu Panda: 2D, 3D
                                                              (5, 1), (5, 3), -- Godzilla: 2D, IMAX
                                                              (6, 1); -- Exhuma: 2D

-- 9. INSERT GHẾ & LOẠI GHẾ
INSERT INTO seat_types (name, surcharge_price) VALUES ('Standard', 0), ('VIP', 10000), ('Sweetbox', 20000);

-- Tạo ghế cho Phòng 1 (Cinema 1) - Ví dụ 10 ghế
INSERT INTO seats (room_id, seat_type_id, row_name, seat_number) VALUES
                                                                     (1, 1, 'A', 1), (1, 1, 'A', 2), (1, 1, 'A', 3), (1, 1, 'A', 4), -- Hàng A thường
                                                                     (1, 2, 'B', 1), (1, 2, 'B', 2), (1, 2, 'B', 3), (1, 2, 'B', 4), -- Hàng B VIP
                                                                     (1, 3, 'C', 1), (1, 3, 'C', 2); -- Hàng C Couple

-- 10. INSERT LỊCH CHIẾU (SHOWTIMES)
INSERT INTO showtimes (movie_id, room_id, format_id, day_type_id, start_time, end_time, base_price, copied_day_surcharge, copied_format_surcharge) VALUES
                                                                                                                                                       (1, 1, 1, 1, '2025-02-10 18:00:00', '2025-02-10 19:40:00', 50000, 0, 0), -- Đào Phở 2D
                                                                                                                                                       (1, 1, 1, 2, '2025-02-14 20:00:00', '2025-02-14 21:40:00', 60000, 10000, 0), -- Đào Phở 2D Cuối tuần
                                                                                                                                                       (2, 2, 1, 1, '2025-02-10 19:00:00', '2025-02-10 21:11:00', 70000, 0, 0), -- Mai 2D
                                                                                                                                                       (3, 3, 3, 2, '2025-02-15 19:00:00', '2025-02-15 21:46:00', 100000, 10000, 50000), -- Dune 2 IMAX Cuối tuần
                                                                                                                                                       (3, 1, 1, 1, '2025-02-11 10:00:00', '2025-02-11 12:46:00', 80000, 0, 0), -- Dune 2 2D
                                                                                                                                                       (4, 2, 1, 4, '2025-02-12 14:00:00', '2025-02-12 15:34:00', 60000, -10000, 0), -- Panda Happy Day
                                                                                                                                                       (5, 3, 3, 2, '2025-03-30 20:00:00', '2025-03-30 22:00:00', 120000, 10000, 50000), -- Godzilla IMAX
                                                                                                                                                       (6, 1, 1, 1, '2025-03-15 23:00:00', '2025-03-16 01:14:00', 70000, 0, 0), -- Exhuma Suất đêm
                                                                                                                                                       (2, 2, 1, 3, '2025-04-30 19:00:00', '2025-04-30 21:11:00', 90000, 20000, 0), -- Mai Lễ 30/4
                                                                                                                                                       (4, 1, 1, 1, '2025-02-13 09:00:00', '2025-02-13 10:34:00', 50000, 0, 0);

-- 11. INSERT CHIẾN DỊCH KHUYẾN MÃI (CAMPAIGNS)
INSERT INTO promotion_campaigns (name, description, discount_percentage, discount_amount, start_date, end_date, total_quantity, image_url) VALUES
                                                                                                                                    ('Chào mừng thành viên mới', 'Giảm 20k cho đơn đầu tiên của bạn', 0, 20000, '2024-01-01 00:00:00', '2025-12-31 23:59:59', 1000, 'https://images.unsplash.com/photo-1556742049-0cfed4f6a45d?w=800'),
                                                                                                                                    ('Tết Ấm Áp 2025', 'Giảm 10% tối đa 50k cho mọi đơn hàng', 10, 0, '2025-01-01 00:00:00', '2025-02-28 23:59:59', 500, 'https://images.unsplash.com/photo-1511795409834-ef04bbd61622?w=800'),
                                                                                                                                    ('Flash Sale 3/3', 'Giảm ngay 50k cho đơn từ 200k', 0, 50000, '2025-03-03 00:00:00', '2025-03-03 23:59:59', 100, 'https://images.unsplash.com/photo-1556740758-90de374c12ad?w=800'),
                                                                                                                                    ('Giảm giá cuối tuần', 'Giảm 15% cho tất cả suất chiếu cuối tuần', 15, 0, '2025-01-01 00:00:00', '2025-12-31 23:59:59', 800, 'https://images.unsplash.com/photo-1489599849927-2ee91cede3ba?w=800'),
                                                                                                                                    ('Sinh nhật CinemaGo', 'Giảm 25% nhân dịp sinh nhật CinemaGo', 25, 0, '2025-06-01 00:00:00', '2025-06-30 23:59:59', 300, 'https://images.unsplash.com/photo-1536440136628-849c177e76a1?w=800'),
                                                                                                                                    ('Combo gia đình', 'Giảm 30k khi mua từ 3 vé trở lên', 0, 30000, '2025-01-01 00:00:00', '2025-12-31 23:59:59', 600, 'https://images.unsplash.com/photo-1489599849927-2ee91cede3ba?w=800'),
                                                                                                                                    ('Học sinh - Sinh viên', 'Giảm 20% cho học sinh, sinh viên', 20, 0, '2025-01-01 00:00:00', '2025-12-31 23:59:59', 400, 'https://images.unsplash.com/photo-1503676260728-1c00da094a0b?w=800'),
                                                                                                                                    ('Ngày phụ nữ 8/3', 'Giảm 30% cho tất cả khách hàng nữ', 30, 0, '2025-03-08 00:00:00', '2025-03-08 23:59:59', 200, 'https://images.unsplash.com/photo-1522771739844-6a9f6d5f14af?w=800'),
                                                                                                                                    ('Black Friday', 'Giảm 50% cho tất cả vé xem phim', 50, 0, '2025-11-29 00:00:00', '2025-11-29 23:59:59', 150, 'https://images.unsplash.com/photo-1607082349566-187342175e2f?w=800'),
                                                                                                                                    ('Khuyến mãi tháng 5', 'Giảm 15k cho mọi đơn hàng trong tháng 5', 0, 15000, '2025-05-01 00:00:00', '2025-05-31 23:59:59', 700, 'https://images.unsplash.com/photo-1440404653325-ab127d49abc1?w=800');

-- 12. INSERT KHO MÃ (PROMOTION CODES) - Tạo nhiều mã cho mỗi campaign
INSERT INTO promotion_codes (campaign_id, code_value, status) VALUES
                                                                  -- Campaign 1: Chào mừng thành viên mới (20 mã)
                                                                  (1, 'WELCOME-001', 'AVAILABLE'), (1, 'WELCOME-002', 'AVAILABLE'), (1, 'WELCOME-003', 'CLAIMED'),
                                                                  (1, 'WELCOME-004', 'AVAILABLE'), (1, 'WELCOME-005', 'AVAILABLE'), (1, 'WELCOME-006', 'USED'),
                                                                  (1, 'WELCOME-007', 'AVAILABLE'), (1, 'WELCOME-008', 'CLAIMED'), (1, 'WELCOME-009', 'AVAILABLE'),
                                                                  (1, 'WELCOME-010', 'AVAILABLE'), (1, 'WELCOME-011', 'AVAILABLE'), (1, 'WELCOME-012', 'LOCKED'),
                                                                  (1, 'WELCOME-013', 'AVAILABLE'), (1, 'WELCOME-014', 'AVAILABLE'), (1, 'WELCOME-015', 'CLAIMED'),
                                                                  (1, 'WELCOME-016', 'AVAILABLE'), (1, 'WELCOME-017', 'AVAILABLE'), (1, 'WELCOME-018', 'AVAILABLE'),
                                                                  (1, 'WELCOME-019', 'AVAILABLE'), (1, 'WELCOME-020', 'AVAILABLE'),
                                                                  -- Campaign 2: Tết Ấm Áp 2025 (15 mã)
                                                                  (2, 'TET25-AA01', 'AVAILABLE'), (2, 'TET25-AA02', 'AVAILABLE'), (2, 'TET25-AA03', 'CLAIMED'),
                                                                  (2, 'TET25-AA04', 'AVAILABLE'), (2, 'TET25-AA05', 'AVAILABLE'), (2, 'TET25-AA06', 'USED'),
                                                                  (2, 'TET25-AA07', 'AVAILABLE'), (2, 'TET25-AA08', 'CLAIMED'), (2, 'TET25-AA09', 'AVAILABLE'),
                                                                  (2, 'TET25-AA10', 'AVAILABLE'), (2, 'TET25-AA11', 'AVAILABLE'), (2, 'TET25-AA12', 'AVAILABLE'),
                                                                  (2, 'TET25-AA13', 'AVAILABLE'), (2, 'TET25-AA14', 'CLAIMED'), (2, 'TET25-AA15', 'AVAILABLE'),
                                                                  -- Campaign 3: Flash Sale 3/3 (10 mã)
                                                                  (3, 'FLASH-3301', 'AVAILABLE'), (3, 'FLASH-3302', 'AVAILABLE'), (3, 'FLASH-3303', 'CLAIMED'),
                                                                  (3, 'FLASH-3304', 'AVAILABLE'), (3, 'FLASH-3305', 'USED'), (3, 'FLASH-3306', 'AVAILABLE'),
                                                                  (3, 'FLASH-3307', 'AVAILABLE'), (3, 'FLASH-3308', 'AVAILABLE'), (3, 'FLASH-3309', 'CLAIMED'),
                                                                  (3, 'FLASH-3310', 'AVAILABLE'),
                                                                  -- Campaign 4: Giảm giá cuối tuần (12 mã)
                                                                  (4, 'WEEKEND-001', 'AVAILABLE'), (4, 'WEEKEND-002', 'AVAILABLE'), (4, 'WEEKEND-003', 'CLAIMED'),
                                                                  (4, 'WEEKEND-004', 'AVAILABLE'), (4, 'WEEKEND-005', 'AVAILABLE'), (4, 'WEEKEND-006', 'AVAILABLE'),
                                                                  (4, 'WEEKEND-007', 'AVAILABLE'), (4, 'WEEKEND-008', 'CLAIMED'), (4, 'WEEKEND-009', 'AVAILABLE'),
                                                                  (4, 'WEEKEND-010', 'AVAILABLE'), (4, 'WEEKEND-011', 'AVAILABLE'), (4, 'WEEKEND-012', 'USED'),
                                                                  -- Campaign 5: Sinh nhật CinemaGo (8 mã)
                                                                  (5, 'BIRTHDAY-01', 'AVAILABLE'), (5, 'BIRTHDAY-02', 'AVAILABLE'), (5, 'BIRTHDAY-03', 'CLAIMED'),
                                                                  (5, 'BIRTHDAY-04', 'AVAILABLE'), (5, 'BIRTHDAY-05', 'AVAILABLE'), (5, 'BIRTHDAY-06', 'AVAILABLE'),
                                                                  (5, 'BIRTHDAY-07', 'CLAIMED'), (5, 'BIRTHDAY-08', 'AVAILABLE'),
                                                                  -- Campaign 6: Combo gia đình (10 mã)
                                                                  (6, 'COMBO-001', 'AVAILABLE'), (6, 'COMBO-002', 'AVAILABLE'), (6, 'COMBO-003', 'CLAIMED'),
                                                                  (6, 'COMBO-004', 'AVAILABLE'), (6, 'COMBO-005', 'AVAILABLE'), (6, 'COMBO-006', 'USED'),
                                                                  (6, 'COMBO-007', 'AVAILABLE'), (6, 'COMBO-008', 'CLAIMED'), (6, 'COMBO-009', 'AVAILABLE'),
                                                                  (6, 'COMBO-010', 'AVAILABLE'),
                                                                  -- Campaign 7: Học sinh - Sinh viên (8 mã)
                                                                  (7, 'STUDENT-01', 'AVAILABLE'), (7, 'STUDENT-02', 'AVAILABLE'), (7, 'STUDENT-03', 'CLAIMED'),
                                                                  (7, 'STUDENT-04', 'AVAILABLE'), (7, 'STUDENT-05', 'AVAILABLE'), (7, 'STUDENT-06', 'AVAILABLE'),
                                                                  (7, 'STUDENT-07', 'CLAIMED'), (7, 'STUDENT-08', 'AVAILABLE'),
                                                                  -- Campaign 8: Ngày phụ nữ 8/3 (5 mã)
                                                                  (8, 'WOMEN-0301', 'AVAILABLE'), (8, 'WOMEN-0302', 'AVAILABLE'), (8, 'WOMEN-0303', 'CLAIMED'),
                                                                  (8, 'WOMEN-0304', 'AVAILABLE'), (8, 'WOMEN-0305', 'USED'),
                                                                  -- Campaign 9: Black Friday (5 mã)
                                                                  (9, 'BF-2901', 'AVAILABLE'), (9, 'BF-2902', 'AVAILABLE'), (9, 'BF-2903', 'CLAIMED'),
                                                                  (9, 'BF-2904', 'AVAILABLE'), (9, 'BF-2905', 'AVAILABLE'),
                                                                  -- Campaign 10: Khuyến mãi tháng 5 (10 mã)
                                                                  (10, 'MAY-001', 'AVAILABLE'), (10, 'MAY-002', 'AVAILABLE'), (10, 'MAY-003', 'CLAIMED'),
                                                                  (10, 'MAY-004', 'AVAILABLE'), (10, 'MAY-005', 'AVAILABLE'), (10, 'MAY-006', 'USED'),
                                                                  (10, 'MAY-007', 'AVAILABLE'), (10, 'MAY-008', 'CLAIMED'), (10, 'MAY-009', 'AVAILABLE'),
                                                                  (10, 'MAY-010', 'AVAILABLE');

-- Cập nhật các mã đã claim với user và thời gian
UPDATE promotion_codes SET used_by_user_id=1, used_at='2025-01-15 10:30:00' WHERE code_value='WELCOME-003';
UPDATE promotion_codes SET used_by_user_id=2, used_at='2025-01-16 14:20:00' WHERE code_value='WELCOME-008';
UPDATE promotion_codes SET used_by_user_id=1, used_at='2025-01-17 09:15:00' WHERE code_value='WELCOME-015';
UPDATE promotion_codes SET used_by_user_id=3, used_at='2025-01-20 16:45:00' WHERE code_value='TET25-AA03';
UPDATE promotion_codes SET used_by_user_id=4, used_at='2025-01-21 11:30:00' WHERE code_value='TET25-AA08';
UPDATE promotion_codes SET used_by_user_id=2, used_at='2025-01-22 13:20:00' WHERE code_value='TET25-AA14';
UPDATE promotion_codes SET used_by_user_id=1, used_at='2025-03-01 10:00:00' WHERE code_value='FLASH-3303';
UPDATE promotion_codes SET used_by_user_id=5, used_at='2025-03-02 15:30:00' WHERE code_value='FLASH-3309';
UPDATE promotion_codes SET used_by_user_id=2, used_at='2025-01-18 12:00:00' WHERE code_value='WEEKEND-003';
UPDATE promotion_codes SET used_by_user_id=3, used_at='2025-01-19 14:30:00' WHERE code_value='WEEKEND-008';
UPDATE promotion_codes SET used_by_user_id=1, used_at='2025-06-05 10:00:00' WHERE code_value='BIRTHDAY-03';
UPDATE promotion_codes SET used_by_user_id=4, used_at='2025-06-06 11:00:00' WHERE code_value='BIRTHDAY-07';
UPDATE promotion_codes SET used_by_user_id=2, used_at='2025-01-25 09:00:00' WHERE code_value='COMBO-003';
UPDATE promotion_codes SET used_by_user_id=5, used_at='2025-01-26 10:30:00' WHERE code_value='COMBO-008';
UPDATE promotion_codes SET used_by_user_id=1, used_at='2025-02-01 13:00:00' WHERE code_value='STUDENT-03';
UPDATE promotion_codes SET used_by_user_id=3, used_at='2025-02-02 15:00:00' WHERE code_value='STUDENT-07';
UPDATE promotion_codes SET used_by_user_id=2, used_at='2025-03-08 10:00:00' WHERE code_value='WOMEN-0303';
UPDATE promotion_codes SET used_by_user_id=1, used_at='2025-11-25 09:00:00' WHERE code_value='BF-2903';
UPDATE promotion_codes SET used_by_user_id=4, used_at='2025-05-05 11:00:00' WHERE code_value='MAY-003';
UPDATE promotion_codes SET used_by_user_id=2, used_at='2025-05-06 14:00:00' WHERE code_value='MAY-008';

-- 13. INSERT BOOKINGS (Đơn hàng)
INSERT INTO bookings (user_id, staff_id, customer_name, customer_email, customer_phone, total_price, status, payment_method) VALUES
                                                                                                                                 (1, NULL, 'Nguyễn Văn Khách', 'khach1@gmail.com', '0981111111', 100000, 'CONFIRMED', 'SEPAY'),
                                                                                                                                 (NULL, 3, 'Khách Vãng Lai A', 'vanglai@email.com', '0999999999', 120000, 'CONFIRMED', 'CASH'),
                                                                                                                                 (2, NULL, 'Trần Thị Mua', 'mua2@gmail.com', '0982222222', 80000, 'PENDING', 'SEPAY'),
                                                                                                                                 (4, NULL, 'Hoàng VIP', 'vip@gmail.com', '0984444444', 0, 'CONFIRMED', 'POINT'),
                                                                                                                                 (1, NULL, 'Nguyễn Văn Khách', 'khach1@gmail.com', '0981111111', 200000, 'CANCELLED', 'SEPAY'),
                                                                                                                                 (7, NULL, 'Vũ Yêu Phim', 'yeuphim@gmail.com', '0987777777', 150000, 'CONFIRMED', 'VNPAY'),
                                                                                                                                 (NULL, 3, 'Khách Vãng Lai B', 'guestb@email.com', '0988888888', 60000, 'CONFIRMED', 'CASH'),
                                                                                                                                 (5, NULL, 'Google Account', 'gg@gmail.com', '0985555555', 90000, 'CONFIRMED', 'SEPAY'),
                                                                                                                                 (1, NULL, 'Nguyễn Văn Khách', 'khach1@gmail.com', '0981111111', 50000, 'CONFIRMED', 'SEPAY'),
                                                                                                                                 (2, NULL, 'Trần Thị Mua', 'mua2@gmail.com', '0982222222', 110000, 'PENDING', 'SEPAY');

-- Cập nhật trạng thái code đã sử dụng
UPDATE promotion_codes SET status='USED', used_by_user_id=1, used_at='2025-01-10 10:00:00' WHERE code_value='WELCOME-006';
UPDATE promotion_codes SET status='USED', used_by_user_id=2, used_at='2025-01-12 14:00:00' WHERE code_value='TET25-AA06';
UPDATE promotion_codes SET status='USED', used_by_user_id=3, used_at='2025-03-03 16:00:00' WHERE code_value='FLASH-3305';
UPDATE promotion_codes SET status='USED', used_by_user_id=4, used_at='2025-01-20 11:00:00' WHERE code_value='WEEKEND-012';
UPDATE promotion_codes SET status='USED', used_by_user_id=5, used_at='2025-01-25 15:00:00' WHERE code_value='COMBO-006';
UPDATE promotion_codes SET status='USED', used_by_user_id=2, used_at='2025-03-08 12:00:00' WHERE code_value='WOMEN-0305';
UPDATE promotion_codes SET status='USED', used_by_user_id=1, used_at='2025-05-10 10:00:00' WHERE code_value='MAY-006';

-- Liên kết mã đã dùng với booking
INSERT INTO booking_promotion_codes (booking_id, promotion_code_id, discount_amount) VALUES
    (1, (SELECT id FROM promotion_codes WHERE code_value='WELCOME-006'), 20000),
    (6, (SELECT id FROM promotion_codes WHERE code_value='TET25-AA06'), 5000);

-- 14. INSERT TICKETS (Chi tiết vé)
INSERT INTO tickets (booking_id, showtime_id, seat_id, price) VALUES
                                                                  (1, 1, 1, 50000), (1, 1, 2, 50000),
                                                                  (2, 2, 5, 70000), (2, 2, 6, 70000),
                                                                  (4, 4, 10, 150000),
                                                                  (6, 3, 3, 70000), (6, 3, 4, 70000),
                                                                  (7, 6, 1, 60000),
                                                                  (8, 9, 2, 90000),
                                                                  (9, 10, 1, 50000);

-- 15. INSERT PAYMENTS
INSERT INTO payments (booking_id, transaction_code, amount, points_used, status, payment_url) VALUES
                                                                                                  (1, 'PAYOS_TRANS_001', 100000, 0, 'SUCCESS', 'https://pay.os/qr/001'),
                                                                                                  (2, NULL, 120000, 0, 'SUCCESS', NULL),
                                                                                                  (3, 'PAYOS_TRANS_003', 80000, 0, 'PENDING', 'https://pay.os/qr/003'),
                                                                                                  (4, NULL, 0, 15000, 'SUCCESS', NULL),
                                                                                                  (5, 'PAYOS_TRANS_005', 200000, 0, 'FAILED', 'https://pay.os/qr/005'),
                                                                                                  (6, 'VNPAY_006', 150000, 0, 'SUCCESS', 'https://vnpay.vn/006'),
                                                                                                  (7, NULL, 60000, 0, 'SUCCESS', NULL),
                                                                                                  (8, 'PAYOS_TRANS_008', 90000, 0, 'SUCCESS', 'https://pay.os/qr/008'),
                                                                                                  (9, 'PAYOS_TRANS_009', 50000, 0, 'SUCCESS', 'https://pay.os/qr/009'),
                                                                                                  (10, 'PAYOS_TRANS_010', 110000, 0, 'PENDING', 'https://pay.os/qr/010');

-- 16. INSERT POINT HISTORY
INSERT INTO point_history (user_id, booking_id, points_amount, type, description) VALUES
                                                                                      (1, 1, 100, 'EARN', 'Tích điểm đơn hàng #1'),
                                                                                      (4, 4, -15000, 'REDEEM', 'Đổi vé đơn hàng #4'),
                                                                                      (7, 6, 150, 'EARN', 'Tích điểm đơn hàng #6'),
                                                                                      (5, 8, 90, 'EARN', 'Tích điểm đơn hàng #8'),
                                                                                      (1, 9, 50, 'EARN', 'Tích điểm đơn hàng #9');
ALTER TABLE cinema_db.staffs ADD COLUMN birth_date DATE NULL;

                                                                                      
