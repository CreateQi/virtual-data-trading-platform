/*
 Navicat Premium Dump SQL

 Source Server         : 192.168.1.41
 Source Server Type    : MySQL
 Source Server Version : 80027 (8.0.27)
 Source Host           : 192.168.1.41:20015
 Source Schema         : vmq

 Target Server Type    : MySQL
 Target Server Version : 80027 (8.0.27)
 File Encoding         : 65001

 Date: 26/12/2026 19:08:11
*/

SET NAMES utf8mb4;
SET FOREIGN_KEY_CHECKS = 0;

-- ----------------------------
-- Table structure for pay_order
-- ----------------------------
DROP TABLE IF EXISTS `pay_order`;
CREATE TABLE `pay_order`  (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `close_date` bigint NOT NULL,
  `create_date` bigint NOT NULL,
  `is_auto` int NOT NULL,
  `notify_url` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL,
  `order_id` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL,
  `param` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL,
  `pay_date` bigint NOT NULL,
  `pay_id` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL,
  `pay_url` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL,
  `price` double NOT NULL,
  `really_price` double NOT NULL,
  `return_url` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL,
  `state` int NOT NULL,
  `type` int NOT NULL,
  PRIMARY KEY (`id`) USING BTREE,
  INDEX `idx_pay_id`(`pay_id` ASC) USING BTREE,
  INDEX `idx_order_id`(`order_id` ASC) USING BTREE
) ENGINE = InnoDB AUTO_INCREMENT = 6 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci ROW_FORMAT = Dynamic;

-- ----------------------------
-- Records of pay_order
-- ----------------------------
INSERT INTO `pay_order` VALUES (1, 1795401039425, 1795400725543, 1, 'http://127.0.0.1:8080/api/pay/vmq/notify', '202611231025253434', '', 0, '959d7a38c2f94bc49fba3bdb5d160433', 'wxp://f2f0M3Gt7LUtgOCiqkeAYFpLRW5VcKmHi4HXf2GDKIRM8lY', 4, 4, NULL, 1, 1);
INSERT INTO `pay_order` VALUES (2, 1795768189188, 1795767871297, 1, 'http://127.0.0.1:8080/api/pay/vmq/notify', '202611271624313404', '', 0, 'cd2a7ca27897487097251f632bb911dc', 'wxp://f2f0M3Gt7LUtgOCiqkeAYFpLRW5VcKmHi4HXf2GDKIRM8lY', 5, 5, NULL, -1, 1);
INSERT INTO `pay_order` VALUES (3, 1795768879191, 1795768576208, 1, 'http://127.0.0.1:8080/api/pay/vmq/notify', '202611271636167460', '', 0, '39f48fa328404eb5b4480dc96efbddb2', 'wxp://f2f0M3Gt7LUtgOCiqkeAYFpLRW5VcKmHi4HXf2GDKIRM8lY', 5, 5, NULL, -1, 1);
INSERT INTO `pay_order` VALUES (4, 1795769419190, 1795769116499, 1, 'http://127.0.0.1:8080/api/pay/vmq/notify', '202611271645162888', '', 0, '6fe89a10ced24adc9443265eed02cc9d', 'wxp://f2f0M3Gt7LUtgOCiqkeAYFpLRW5VcKmHi4HXf2GDKIRM8lY', 5, 5, NULL, -1, 1);
INSERT INTO `pay_order` VALUES (5, 1798281606944, 1798281294996, 1, 'http://127.0.0.1:8080/api/pay/vmq/notify', '202612261834543890', '', 0, '7c3381b6d14a4c3d83c893e601db5e3a', 'wxp://f2f0M3Gt7LUtgOCiqkeAYFpLRW5VcKmHi4HXf2GDKIRM8lY', 5, 5, NULL, -1, 1);

-- ----------------------------
-- Table structure for pay_qrcode
-- ----------------------------
DROP TABLE IF EXISTS `pay_qrcode`;
CREATE TABLE `pay_qrcode`  (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `pay_url` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL,
  `price` double NOT NULL,
  `type` int NOT NULL,
  PRIMARY KEY (`id`) USING BTREE
) ENGINE = InnoDB AUTO_INCREMENT = 4 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci ROW_FORMAT = Dynamic;

-- ----------------------------
-- Records of pay_qrcode
-- ----------------------------
INSERT INTO `pay_qrcode` VALUES (1, 'wxp://f2f14BrO2Gr0EVFy78Iq3Ha7sksI4fruOHFXeRfPK7_vvCOZWgS_Qxz_QtQPFsKcGPdR', 3, 1);
INSERT INTO `pay_qrcode` VALUES (2, 'wxp://f2f1rWZIpueDEl9V0MSEWA6-ImUj3Sohd4elEX3okAPExICRyOLm334N0qQ3LfE9FKCo', 2, 1);

-- ----------------------------
-- Table structure for setting
-- ----------------------------
DROP TABLE IF EXISTS `setting`;
CREATE TABLE `setting`  (
  `vkey` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL,
  `vvalue` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL,
  PRIMARY KEY (`vkey`) USING BTREE
) ENGINE = InnoDB CHARACTER SET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci ROW_FORMAT = Dynamic;

-- ----------------------------
-- Records of setting
-- ----------------------------
INSERT INTO `setting` VALUES ('close', '5');
INSERT INTO `setting` VALUES ('jkstate', '-1');
INSERT INTO `setting` VALUES ('key', 'c7ef600632b1155654c2daff45a2da99');
INSERT INTO `setting` VALUES ('lastheart', '0');
INSERT INTO `setting` VALUES ('lastpay', '0');
INSERT INTO `setting` VALUES ('notifyUrl', 'http://127.0.0.1:8080/api/pay/vmq/notify');
INSERT INTO `setting` VALUES ('pass', 'admin');
INSERT INTO `setting` VALUES ('payQf', '1');
INSERT INTO `setting` VALUES ('returnUrl', 'http://localhost:5500/member');
INSERT INTO `setting` VALUES ('user', 'admin');
INSERT INTO `setting` VALUES ('wxpay', 'wxp://f2f0M3Gt7LUtgOCiqkeAYFpLRW5VcKmHi4HXf2GDKIRM8lY');
INSERT INTO `setting` VALUES ('zfbpay', 'https://qr.alipay.com/fkx1936915qrbix9m2fja26');

-- ----------------------------
-- Table structure for tmp_price
-- ----------------------------
DROP TABLE IF EXISTS `tmp_price`;
CREATE TABLE `tmp_price`  (
  `price` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL,
  PRIMARY KEY (`price`) USING BTREE
) ENGINE = InnoDB CHARACTER SET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci ROW_FORMAT = Dynamic;

-- ----------------------------
-- Records of tmp_price
-- ----------------------------

SET FOREIGN_KEY_CHECKS = 1;
