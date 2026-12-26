CREATE TABLE IF NOT EXISTS gd_user (
 id BIGINT PRIMARY KEY AUTO_INCREMENT, email VARCHAR(190) NOT NULL UNIQUE, password_hash VARCHAR(100) NOT NULL,
 registered_at DATETIME NULL, last_login_at DATETIME NULL, deleted_at DATETIME NULL,
 expires_at DATETIME NULL, reset_hash CHAR(64), reset_until DATETIME, session_version INT NOT NULL DEFAULT 0
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
SET @registered_at_sql = IF(EXISTS(SELECT 1 FROM information_schema.columns WHERE table_schema=DATABASE() AND table_name='gd_user' AND column_name='registered_at'), 'SELECT 1', 'ALTER TABLE gd_user ADD COLUMN registered_at DATETIME NULL');
PREPARE gd_registered_at FROM @registered_at_sql;
EXECUTE gd_registered_at;
DEALLOCATE PREPARE gd_registered_at;
SET @last_login_at_sql = IF(EXISTS(SELECT 1 FROM information_schema.columns WHERE table_schema=DATABASE() AND table_name='gd_user' AND column_name='last_login_at'), 'SELECT 1', 'ALTER TABLE gd_user ADD COLUMN last_login_at DATETIME NULL');
PREPARE gd_last_login_at FROM @last_login_at_sql;
EXECUTE gd_last_login_at;
DEALLOCATE PREPARE gd_last_login_at;
SET @deleted_at_sql = IF(EXISTS(SELECT 1 FROM information_schema.columns WHERE table_schema=DATABASE() AND table_name='gd_user' AND column_name='deleted_at'), 'SELECT 1', 'ALTER TABLE gd_user ADD COLUMN deleted_at DATETIME NULL');
PREPARE gd_deleted_at FROM @deleted_at_sql;
EXECUTE gd_deleted_at;
DEALLOCATE PREPARE gd_deleted_at;
CREATE TABLE IF NOT EXISTS gd_category (id BIGINT PRIMARY KEY AUTO_INCREMENT, name VARCHAR(80) NOT NULL UNIQUE, sort_order INT NOT NULL DEFAULT 0) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
SET @category_sort_sql = IF(EXISTS(SELECT 1 FROM information_schema.columns WHERE table_schema=DATABASE() AND table_name='gd_category' AND column_name='sort_order'), 'SELECT 1', 'ALTER TABLE gd_category ADD COLUMN sort_order INT NOT NULL DEFAULT 0');
PREPARE gd_category_sort FROM @category_sort_sql;
EXECUTE gd_category_sort;
DEALLOCATE PREPARE gd_category_sort;
CREATE TABLE IF NOT EXISTS gd_material (
 id BIGINT PRIMARY KEY AUTO_INCREMENT, title VARCHAR(160) NOT NULL, game VARCHAR(100) NOT NULL,
 category_id BIGINT NOT NULL, description TEXT NOT NULL, cover VARCHAR(2048) NOT NULL, preview VARCHAR(2048) NOT NULL,
 detail_images TEXT, link VARCHAR(2048) NOT NULL, code VARCHAR(64) NOT NULL, published BOOLEAN NOT NULL, featured BOOLEAN NOT NULL,
 views BIGINT NOT NULL DEFAULT 0, downloads BIGINT NOT NULL DEFAULT 0, updated TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
 INDEX(category_id), INDEX(published,updated)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
CREATE TABLE IF NOT EXISTS gd_plan (
 id BIGINT PRIMARY KEY AUTO_INCREMENT, name VARCHAR(80) NOT NULL, days INT NOT NULL, cents INT NOT NULL, enabled BOOLEAN NOT NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
CREATE TABLE IF NOT EXISTS gd_order (
 number CHAR(32) PRIMARY KEY, user_id BIGINT NOT NULL, plan_name VARCHAR(80) NOT NULL, days INT NOT NULL,
 cents INT NOT NULL, state VARCHAR(20) NOT NULL DEFAULT 'PENDING', transaction_id VARCHAR(64) UNIQUE,
 created TIMESTAMP DEFAULT CURRENT_TIMESTAMP, paid DATETIME, INDEX(user_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
CREATE TABLE IF NOT EXISTS gd_site (name VARCHAR(40) PRIMARY KEY, content TEXT NOT NULL) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
INSERT INTO gd_site(name,content) VALUES ('invalidEmails','@euploading.com') ON DUPLICATE KEY UPDATE name='invalidEmails';
CREATE TABLE IF NOT EXISTS gd_membership_event (
 id BIGINT PRIMARY KEY AUTO_INCREMENT, user_id BIGINT NOT NULL, source VARCHAR(20) NOT NULL,
 days INT NOT NULL, order_number CHAR(32) UNIQUE, expires_at DATETIME NOT NULL,
 created TIMESTAMP DEFAULT CURRENT_TIMESTAMP, INDEX(user_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
CREATE TABLE IF NOT EXISTS gd_registration_code (
 email VARCHAR(190) PRIMARY KEY, code_hash VARCHAR(100) NOT NULL,
 sent_at DATETIME NOT NULL, attempts INT NOT NULL DEFAULT 0
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS gd_image (
 id CHAR(32) PRIMARY KEY, folder CHAR(10) NOT NULL, extension VARCHAR(4) NOT NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

SET @detail_column_sql = IF(EXISTS(SELECT 1 FROM information_schema.columns WHERE table_schema=DATABASE() AND table_name='gd_material' AND column_name='detail_images'), 'SELECT 1', 'ALTER TABLE gd_material ADD COLUMN detail_images TEXT');
PREPARE gd_migrate_images FROM @detail_column_sql;
EXECUTE gd_migrate_images;
DEALLOCATE PREPARE gd_migrate_images;

CREATE TABLE IF NOT EXISTS gd_admin (
 id BIGINT PRIMARY KEY AUTO_INCREMENT,
 username VARCHAR(80) COLLATE utf8mb4_bin NOT NULL UNIQUE,
 password_hash VARCHAR(100) NOT NULL,
 role VARCHAR(16) NOT NULL DEFAULT 'EDITOR',
 enabled BOOLEAN NOT NULL DEFAULT TRUE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

SET @price_sql = IF(EXISTS(SELECT 1 FROM information_schema.columns WHERE table_schema=DATABASE() AND table_name='gd_material' AND column_name='price'), 'SELECT 1', 'ALTER TABLE gd_material ADD COLUMN price DECIMAL(10,2) NULL');
PREPARE gd_price FROM @price_sql;
EXECUTE gd_price;
DEALLOCATE PREPARE gd_price;
CREATE TABLE IF NOT EXISTS gd_wallet (
 user_id BIGINT PRIMARY KEY, balance_cents BIGINT UNSIGNED NOT NULL DEFAULT 0
) ENGINE=InnoDB;
CREATE TABLE IF NOT EXISTS gd_video_purchase (
 number CHAR(32) PRIMARY KEY, user_id BIGINT NOT NULL, material_id BIGINT NOT NULL,
 title VARCHAR(160) NOT NULL, payment_method VARCHAR(12) NOT NULL,
 email VARCHAR(190) NOT NULL, note VARCHAR(500) NOT NULL,
 UNIQUE(user_id,material_id), INDEX(material_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS gd_hidden_order (
 number CHAR(32) PRIMARY KEY
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS gd_vmq_payment (
 number CHAR(32) PRIMARY KEY, pay_id CHAR(32) NOT NULL UNIQUE, gateway_id VARCHAR(64) NOT NULL UNIQUE,
 actual_cents INT NOT NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS gd_disclaimer_read (
 reader_key VARCHAR(48) PRIMARY KEY,
 acknowledged_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
 claimed BOOLEAN NOT NULL DEFAULT FALSE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS gd_daily_visit (
 visit_date DATE NOT NULL,
 visitor_id CHAR(32) CHARACTER SET ascii NOT NULL,
 page_views BIGINT UNSIGNED NOT NULL,
 PRIMARY KEY(visit_date,visitor_id)
) ENGINE=InnoDB;
