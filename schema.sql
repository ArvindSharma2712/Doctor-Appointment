
CREATE TABLE IF NOT EXISTS users (
    id INT AUTO_INCREMENT PRIMARY KEY,
    name VARCHAR(100) NOT NULL,
    email VARCHAR(100) UNIQUE NOT NULL,
    password VARCHAR(255) NOT NULL
);

CREATE TABLE IF NOT EXISTS admins (
    id INT AUTO_INCREMENT PRIMARY KEY,
    username VARCHAR(100) UNIQUE NOT NULL,
    password VARCHAR(255) NOT NULL
);

CREATE TABLE IF NOT EXISTS doctors (
    id VARCHAR(50) PRIMARY KEY,
    name VARCHAR(100) NOT NULL,
    email VARCHAR(100) UNIQUE NOT NULL,
    password VARCHAR(255) NOT NULL,
    speciality VARCHAR(100) NOT NULL,
    degree VARCHAR(100),
    experience VARCHAR(50),
    about TEXT,
    fees INT,
    address_line1 VARCHAR(255),
    address_line2 VARCHAR(255),
    image LONGTEXT
);

CREATE TABLE IF NOT EXISTS appointments (
    id INT AUTO_INCREMENT PRIMARY KEY,
    user_id INT NOT NULL,
    doctor_id VARCHAR(50) NOT NULL,
    appointment_date DATE NOT NULL,
    appointment_time VARCHAR(20) NOT NULL,
    status ENUM('Pending', 'Completed', 'Cancelled') DEFAULT 'Pending',
    FOREIGN KEY (user_id) REFERENCES users(id),
    FOREIGN KEY (doctor_id) REFERENCES doctors(id)
);

-- Default Admin
INSERT IGNORE INTO admins (username, password) VALUES ('admin', 'admin123');

-- Insert Doctors based on assets.js
INSERT IGNORE INTO doctors (id, name, email, password, speciality, degree, experience, about, fees, address_line1, address_line2, image) VALUES 
('doc1', 'Dr. Richard James', 'doc1@prescripto.com', 'password123', 'General physician', 'MBBS', '4 Years', 'Dr. Davis has a strong commitment to delivering comprehensive medical care, focusing on preventive medicine, early diagnosis, and effective treatment strategies.', 50, '17th Cross, Richmond', 'Circle, Ring Road, London', 'doc1.png'),
('doc2', 'Dr. Emily Larson', 'doc2@prescripto.com', 'password123', 'Gynecologist', 'MBBS', '3 Years', 'Dr. Davis has a strong commitment to delivering comprehensive medical care, focusing on preventive medicine, early diagnosis, and effective treatment strategies.', 60, '27th Cross, Richmond', 'Circle, Ring Road, London', 'doc2.png'),
('doc3', 'Dr. Sarah Patel', 'doc3@prescripto.com', 'password123', 'Dermatologist', 'MBBS', '1 Years', 'Dr. Davis has a strong commitment to delivering comprehensive medical care, focusing on preventive medicine, early diagnosis, and effective treatment strategies.', 30, '37th Cross, Richmond', 'Circle, Ring Road, London', 'doc3.png'),
('doc4', 'Dr. Christopher Lee', 'doc4@prescripto.com', 'password123', 'Pediatricians', 'MBBS', '2 Years', 'Dr. Davis has a strong commitment to delivering comprehensive medical care, focusing on preventive medicine, early diagnosis, and effective treatment strategies.', 40, '47th Cross, Richmond', 'Circle, Ring Road, London', 'doc4.png'),
('doc5', 'Dr. Jennifer Garcia', 'doc5@prescripto.com', 'password123', 'Neurologist', 'MBBS', '4 Years', 'Dr. Davis has a strong commitment to delivering comprehensive medical care, focusing on preventive medicine, early diagnosis, and effective treatment strategies.', 50, '57th Cross, Richmond', 'Circle, Ring Road, London', 'doc5.png'),
('doc6', 'Dr. Andrew Williams', 'doc6@prescripto.com', 'password123', 'Neurologist', 'MBBS', '4 Years', 'Dr. Davis has a strong commitment to delivering comprehensive medical care, focusing on preventive medicine, early diagnosis, and effective treatment strategies.', 50, '57th Cross, Richmond', 'Circle, Ring Road, London', 'doc6.png'),
('doc7', 'Dr. Christopher Davis', 'doc7@prescripto.com', 'password123', 'General physician', 'MBBS', '4 Years', 'Dr. Davis has a strong commitment to delivering comprehensive medical care, focusing on preventive medicine, early diagnosis, and effective treatment strategies.', 50, '17th Cross, Richmond', 'Circle, Ring Road, London', 'doc7.png'),
('doc8', 'Dr. Timothy White', 'doc8@prescripto.com', 'password123', 'Gynecologist', 'MBBS', '3 Years', 'Dr. Davis has a strong commitment to delivering comprehensive medical care, focusing on preventive medicine, early diagnosis, and effective treatment strategies.', 60, '27th Cross, Richmond', 'Circle, Ring Road, London', 'doc8.png'),
('doc9', 'Dr. Ava Mitchell', 'doc9@prescripto.com', 'password123', 'Dermatologist', 'MBBS', '1 Years', 'Dr. Davis has a strong commitment to delivering comprehensive medical care, focusing on preventive medicine, early diagnosis, and effective treatment strategies.', 30, '37th Cross, Richmond', 'Circle, Ring Road, London', 'doc9.png'),
('doc10', 'Dr. Jeffrey King', 'doc10@prescripto.com', 'password123', 'Pediatricians', 'MBBS', '2 Years', 'Dr. Davis has a strong commitment to delivering comprehensive medical care, focusing on preventive medicine, early diagnosis, and effective treatment strategies.', 40, '47th Cross, Richmond', 'Circle, Ring Road, London', 'doc10.png'),
('doc11', 'Dr. Zoe Kelly', 'doc11@prescripto.com', 'password123', 'Neurologist', 'MBBS', '4 Years', 'Dr. Davis has a strong commitment to delivering comprehensive medical care, focusing on preventive medicine, early diagnosis, and effective treatment strategies.', 50, '57th Cross, Richmond', 'Circle, Ring Road, London', 'doc11.png'),
('doc12', 'Dr. Patrick Harris', 'doc12@prescripto.com', 'password123', 'Neurologist', 'MBBS', '4 Years', 'Dr. Davis has a strong commitment to delivering comprehensive medical care, focusing on preventive medicine, early diagnosis, and effective treatment strategies.', 50, '57th Cross, Richmond', 'Circle, Ring Road, London', 'doc12.png'),
('doc13', 'Dr. Chloe Evans', 'doc13@prescripto.com', 'password123', 'General physician', 'MBBS', '4 Years', 'Dr. Davis has a strong commitment to delivering comprehensive medical care, focusing on preventive medicine, early diagnosis, and effective treatment strategies.', 50, '17th Cross, Richmond', 'Circle, Ring Road, London', 'doc13.png'),
('doc14', 'Dr. Ryan Martinez', 'doc14@prescripto.com', 'password123', 'Gynecologist', 'MBBS', '3 Years', 'Dr. Davis has a strong commitment to delivering comprehensive medical care, focusing on preventive medicine, early diagnosis, and effective treatment strategies.', 60, '27th Cross, Richmond', 'Circle, Ring Road, London', 'doc14.png'),
('doc15', 'Dr. Amelia Hill', 'doc15@prescripto.com', 'password123', 'Dermatologist', 'MBBS', '1 Years', 'Dr. Davis has a strong commitment to delivering comprehensive medical care, focusing on preventive medicine, early diagnosis, and effective treatment strategies.', 30, '37th Cross, Richmond', 'Circle, Ring Road, London', 'doc15.png');
