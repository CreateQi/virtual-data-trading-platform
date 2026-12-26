-- MySQL 8，使用已初始化的 gudeyou 测试库，在同一连接中执行整个脚本。
-- 每类一条已上架素材。“全部”由前端生成。网盘链接仅用于验证交付界面。
USE gudeyou;
SET NAMES utf8mb4;
DROP TEMPORARY TABLE IF EXISTS tmp_gudeyou_game_samples;
CREATE TEMPORARY TABLE tmp_gudeyou_game_samples (
    seq INT PRIMARY KEY,
    category VARCHAR(80) NOT NULL UNIQUE,
    game VARCHAR(100) NOT NULL,
    scene VARCHAR(120) NOT NULL
) DEFAULT CHARSET=utf8mb4;

INSERT INTO tmp_gudeyou_game_samples (seq, category, game, scene) VALUES
    (1, '动作游戏', '钢城行者', '屋顶追逐与连续闪避'),
    (2, '体育', '绿茵周末', '雨中球场的点球决胜'),
    (3, '卡通', '纸片小镇', '手绘街区的午后巡游'),
    (4, '生存', '荒岛日志', '从拾取物资到搭建营地'),
    (5, '策略', '群岛议会', '港口贸易路线规划'),
    (6, '音乐游戏', '霓虹节拍', '双轨节奏连击演示'),
    (7, '休闲益智', '方块邮局', '传送带拼图通关'),
    (8, '恐怖冒险', '雾港来信', '深夜灯塔探索'),
    (9, '文字游戏', '昨日书店', '分支对话与双结局'),
    (10, '即时战略', '赤沙前线', '双线运营与资源调度'),
    (11, '模拟经营', '山谷面包房', '从采购到开店的一天'),
    (12, '弹幕射击', '星环航线', '环形弹幕穿越'),
    (13, '赛车竞技', '海湾车手', '滨海赛道雨夜计时'),
    (14, '格斗游戏', '擂台新星', '训练场连段展示'),
    (15, '冒险解谜', '钟楼密室', '齿轮机关解法'),
    (16, '动作冒险', '云海遗迹', '遗迹攀爬与滑翔'),
    (17, '角色扮演', '月影旅团', '队伍养成与转职'),
    (18, '射击游戏', '极地靶场', '移动标靶挑战');

START TRANSACTION;
INSERT INTO gd_category (name)
SELECT category FROM tmp_gudeyou_game_samples ORDER BY seq
ON DUPLICATE KEY UPDATE id = gd_category.id;

INSERT INTO gd_material
    (title, game, category_id, description, cover, detail_images, preview,
     link, code, published, featured, views, downloads)
SELECT CONCAT('【测试】', s.scene), s.game, c.id,
       CONCAT('《', s.game, '》', s.category, '视频样例：', s.scene, '。'),
       '', '', '', CONCAT('https://pan.baidu.com/s/gudeyou-demo-', LPAD(s.seq, 2, '0')),
       LPAD(s.seq, 4, '0'), 1, MOD(s.seq - 1, 3) = 0, s.seq * 17, s.seq
FROM tmp_gudeyou_game_samples s
JOIN gd_category c ON c.name = s.category
WHERE NOT EXISTS (
    SELECT 1 FROM gd_material m
    WHERE m.link = CONCAT('https://pan.baidu.com/s/gudeyou-demo-', LPAD(s.seq, 2, '0'))
)
ORDER BY s.seq;
COMMIT;
DROP TEMPORARY TABLE tmp_gudeyou_game_samples;
