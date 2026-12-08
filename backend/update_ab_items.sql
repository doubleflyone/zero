-- 将 A/B 类巡检项的输入类型从 'select' 更新为 'ab'
-- 适用于已初始化过模板数据的数据库，无需清表重建

-- 1. 更新巡检项模板表
UPDATE inspection_items
SET input_type = 'ab'
WHERE name IN ('调制器组在线', '图像DPS、DPL', '测控在线', '测控(是否报警)');

-- 2. 更新已有日报记录中的输入类型（当天及历史记录）
UPDATE daily_records
SET input_type = 'ab'
WHERE item_name IN ('调制器组在线', '图像DPS、DPL', '测控在线', '测控(是否报警)');

-- 验证：查看更新结果
SELECT satellite, name, input_type FROM inspection_items WHERE input_type = 'ab' ORDER BY satellite, name;
SELECT satellite, item_name, input_type FROM daily_records WHERE input_type = 'ab' ORDER BY satellite, item_name LIMIT 20;
