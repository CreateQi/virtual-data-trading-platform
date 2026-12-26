/*
 Navicat Premium Dump SQL

 Source Server         : 192.168.1.41
 Source Server Type    : MySQL
 Source Server Version : 80027 (8.0.27)
 Source Host           : 192.168.1.41:20015
 Source Schema         : gudeyou

 Target Server Type    : MySQL
 Target Server Version : 80027 (8.0.27)
 File Encoding         : 65001

 Date: 26/12/2026 18:58:27
*/

SET NAMES utf8mb4;
SET FOREIGN_KEY_CHECKS = 0;

-- ----------------------------
-- Table structure for gd_admin
-- ----------------------------
DROP TABLE IF EXISTS `gd_admin`;
CREATE TABLE `gd_admin`  (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `username` varchar(80) CHARACTER SET utf8mb4 COLLATE utf8mb4_bin NOT NULL,
  `password_hash` varchar(100) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL,
  `role` varchar(16) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL DEFAULT 'EDITOR',
  `enabled` tinyint(1) NOT NULL DEFAULT 1,
  PRIMARY KEY (`id`) USING BTREE,
  UNIQUE INDEX `username`(`username` ASC) USING BTREE
) ENGINE = InnoDB AUTO_INCREMENT = 2 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci ROW_FORMAT = Dynamic;

-- ----------------------------
-- Records of gd_admin 密码123456
-- ----------------------------
INSERT INTO `gd_admin` VALUES (1, 'gudeyouLove', '$2a$12$YdB0w1sNPPUuwfZsJoYCge8IeenBkTxf8sZCh1U6Tmp0Ucxx4iaM.', 'ADMIN', 1);

SET FOREIGN_KEY_CHECKS = 1;
