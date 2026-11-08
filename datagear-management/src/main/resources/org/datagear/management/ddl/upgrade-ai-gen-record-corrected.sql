-- 为已有数据库补充「用户是否修正过生成SQL」标记列
-- 仅需在新版本首次启动前执行一次；新库由 datagear.sql 直接创建，无需执行本脚本。
ALTER TABLE DATAGEAR_AI_GEN_RECORD ADD COLUMN AIGR_CORRECTED VARCHAR(20);
