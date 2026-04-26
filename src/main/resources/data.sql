INSERT INTO `user` (username, password, role) VALUES
    ('admin', '123456', 'merchant'),
    ('test', '123456', 'client')
ON DUPLICATE KEY UPDATE
    password = VALUES(password),
    role = VALUES(role);

INSERT IGNORE INTO product (id, name, price, stock, category, image_url, description) VALUES
    (1, '红玫瑰花束', 199.00, 30, '鲜花', 'https://picsum.photos/200/120?1', '浪漫经典款'),
    (2, '向日葵花束', 159.00, 8, '鲜花', 'https://picsum.photos/200/120?2', '生日祝福推荐'),
    (3, '满天星礼盒', 99.00, 20, '礼盒', 'https://picsum.photos/200/120?3', '简约精致'),
    (4, '永生花玻璃罩', 299.00, 5, '永生花', 'https://picsum.photos/200/120?4', '长久纪念款'),
    (5, '康乃馨花篮', 129.00, 12, '鲜花', 'https://picsum.photos/200/120?5', '感恩主题'),
    (6, '郁金香组合', 219.00, 18, '鲜花', 'https://picsum.photos/200/120?6', '节日热门'),
    (7, '蓝色妖姬花束', 269.00, 9, '鲜花', 'https://picsum.photos/200/120?7', '高端定制'),
    (8, '粉玫瑰礼盒', 179.00, 16, '礼盒', 'https://picsum.photos/200/120?8', '温柔告白款'),
    (9, '百合清香花束', 149.00, 22, '鲜花', 'https://picsum.photos/200/120?9', '探望祝福'),
    (10, '雏菊花瓶套装', 89.00, 26, '家居花艺', 'https://picsum.photos/200/120?10', '小清新风格'),
    (11, '绿植多肉组合', 79.00, 35, '绿植', 'https://picsum.photos/200/120?11', '办公桌摆件'),
    (12, '香槟玫瑰花束', 239.00, 11, '鲜花', 'https://picsum.photos/200/120?12', '周年纪念'),
    (13, '绣球花礼盒', 169.00, 14, '礼盒', 'https://picsum.photos/200/120?13', '节日送礼'),
    (14, '白玫瑰伴手花', 129.00, 19, '鲜花', 'https://picsum.photos/200/120?14', '简约风'),
    (15, '太阳花桌摆', 59.00, 40, '家居花艺', 'https://picsum.photos/200/120?15', '日常装饰'),
    (16, '风信子盆栽', 99.00, 13, '绿植', 'https://picsum.photos/200/120?16', '春季限定');
