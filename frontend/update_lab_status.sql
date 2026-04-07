-- 更新所有实验室的status字段，将null设置为1（开放中）
UPDATE lab SET status = 1 WHERE status IS NULL;

-- 查看更新结果
SELECT id, name, status FROM lab;
