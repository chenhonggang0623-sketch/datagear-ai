-- 由 test/data/legacy/generate-legacy.mjs 生成，请勿手工修改
-- 数据来源：dg_demo，结构与数据一致，仅表名与字段名改为遗留缩写风格

CREATE DATABASE IF NOT EXISTS `dg_legacy` DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci;
USE `dg_legacy`;

DROP TABLE IF EXISTS `T_CUST_MAIN`;
CREATE TABLE `T_CUST_MAIN` (
	`ID`               int NOT NULL AUTO_INCREMENT COMMENT '主键',
	`CUST_NM`          varchar(50) NOT NULL COMMENT '客户名称',
	`RGN_CD`           varchar(50) NOT NULL COMMENT '所属区域',
	`CUST_LVL`         varchar(10) COMMENT '客户等级',
	`CITY_NM`          varchar(50) NOT NULL COMMENT '城市',
	`TEL_NO`           varchar(20) COMMENT '手机号',
	`CRT_DT`           date NOT NULL COMMENT '注册日期',
	PRIMARY KEY (`ID`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='客户主表';

INSERT INTO `T_CUST_MAIN` (`ID`, `CUST_NM`, `RGN_CD`, `CUST_LVL`, `CITY_NM`, `TEL_NO`, `CRT_DT`) SELECT `ID`, `NAME`, `REGION`, `LEVEL`, `CITY`, `PHONE`, `CREATED_AT` FROM `dg_demo`.`customers`;

DROP TABLE IF EXISTS `T_INV_STK`;
CREATE TABLE `T_INV_STK` (
	`ID`               int NOT NULL AUTO_INCREMENT COMMENT '主键',
	`STORE_ID`         int NOT NULL COMMENT '门店ID',
	`PROD_ID`          int NOT NULL COMMENT '商品ID',
	`STK_QTY`          int NOT NULL COMMENT '库存数量',
	`UPD_TM`           datetime NOT NULL COMMENT '更新时间',
	PRIMARY KEY (`ID`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='库存表';

INSERT INTO `T_INV_STK` (`ID`, `STORE_ID`, `PROD_ID`, `STK_QTY`, `UPD_TM`) SELECT `ID`, `STORE_ID`, `PRODUCT_ID`, `STOCK_QTY`, `UPDATED_AT` FROM `dg_demo`.`inventory`;

DROP TABLE IF EXISTS `T_ORD_DTL`;
CREATE TABLE `T_ORD_DTL` (
	`ID`               int NOT NULL AUTO_INCREMENT COMMENT '主键',
	`ORD_ID`           int NOT NULL COMMENT '订单ID',
	`PROD_ID`          int NOT NULL COMMENT '商品ID',
	`PROD_NM`          varchar(100) NOT NULL COMMENT '商品名称',
	`QTY`              int NOT NULL COMMENT '数量',
	`UNIT_PRC`         decimal(10,2) NOT NULL COMMENT '成交单价',
	`LINE_AMT`         decimal(12,2) NOT NULL COMMENT '明细金额',
	PRIMARY KEY (`ID`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='订单明细表';

INSERT INTO `T_ORD_DTL` (`ID`, `ORD_ID`, `PROD_ID`, `PROD_NM`, `QTY`, `UNIT_PRC`, `LINE_AMT`) SELECT `ID`, `ORDER_ID`, `PRODUCT_ID`, `PRODUCT_NAME`, `QUANTITY`, `PRICE`, `AMOUNT` FROM `dg_demo`.`order_items`;

DROP TABLE IF EXISTS `T_ORD_MAIN`;
CREATE TABLE `T_ORD_MAIN` (
	`ID`               int NOT NULL AUTO_INCREMENT COMMENT '主键',
	`ORD_NO`           varchar(50) NOT NULL COMMENT '订单编号',
	`CUST_ID`          int NOT NULL COMMENT '客户ID',
	`STORE_ID`         int NOT NULL COMMENT '门店ID',
	`ORD_AMT`          decimal(12,2) NOT NULL COMMENT '订单金额',
	`DISC_AMT`         decimal(5,2) NOT NULL COMMENT '折扣比例',
	`STS_CD`           varchar(20) NOT NULL COMMENT '订单状态',
	`CHNL_CD`          varchar(20) NOT NULL COMMENT '下单渠道',
	`ORD_DT`           date NOT NULL COMMENT '下单日期',
	PRIMARY KEY (`ID`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='订单主表';

INSERT INTO `T_ORD_MAIN` (`ID`, `ORD_NO`, `CUST_ID`, `STORE_ID`, `ORD_AMT`, `DISC_AMT`, `STS_CD`, `CHNL_CD`, `ORD_DT`) SELECT `ID`, `ORDER_NO`, `CUSTOMER_ID`, `STORE_ID`, `AMOUNT`, `DISCOUNT`, `STATUS`, `CHANNEL`, `ORDER_DATE` FROM `dg_demo`.`orders`;

DROP TABLE IF EXISTS `T_PAY_REC`;
CREATE TABLE `T_PAY_REC` (
	`ID`               int NOT NULL AUTO_INCREMENT COMMENT '主键',
	`ORD_ID`           int NOT NULL COMMENT '订单ID',
	`PAY_WAY`          varchar(20) NOT NULL COMMENT '支付方式',
	`PAY_AMT`          decimal(12,2) NOT NULL COMMENT '支付金额',
	`PAY_TM`           datetime NOT NULL COMMENT '支付时间',
	`STS_CD`           varchar(20) NOT NULL COMMENT '支付状态',
	PRIMARY KEY (`ID`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='支付记录表';

INSERT INTO `T_PAY_REC` (`ID`, `ORD_ID`, `PAY_WAY`, `PAY_AMT`, `PAY_TM`, `STS_CD`) SELECT `ID`, `ORDER_ID`, `PAY_METHOD`, `PAID_AMOUNT`, `PAID_AT`, `STATUS` FROM `dg_demo`.`payments`;

DROP TABLE IF EXISTS `T_PROD_INFO`;
CREATE TABLE `T_PROD_INFO` (
	`ID`               int NOT NULL AUTO_INCREMENT COMMENT '主键',
	`PROD_NM`          varchar(100) NOT NULL COMMENT '商品名称',
	`CAT_CD`           varchar(50) NOT NULL COMMENT '商品分类',
	`UNIT_PRC`         decimal(10,2) NOT NULL COMMENT '单价',
	`SUPP_ID`          int NOT NULL COMMENT '供应商ID',
	`ON_SALE_FLG`      smallint NOT NULL COMMENT '是否在售，1是0否',
	`CRT_DT`           date NOT NULL COMMENT '上架日期',
	PRIMARY KEY (`ID`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='商品信息表';

INSERT INTO `T_PROD_INFO` (`ID`, `PROD_NM`, `CAT_CD`, `UNIT_PRC`, `SUPP_ID`, `ON_SALE_FLG`, `CRT_DT`) SELECT `ID`, `PRODUCT_NAME`, `CATEGORY`, `UNIT_PRICE`, `SUPPLIER_ID`, `ON_SALE`, `CREATED_AT` FROM `dg_demo`.`products`;

DROP TABLE IF EXISTS `T_RET_REC`;
CREATE TABLE `T_RET_REC` (
	`ID`               int NOT NULL AUTO_INCREMENT COMMENT '主键',
	`ORD_ID`           int NOT NULL COMMENT '订单ID',
	`RET_DT`           date NOT NULL COMMENT '退货日期',
	`RET_RSN`          varchar(100) NOT NULL COMMENT '退货原因',
	`REFUND_AMT`       decimal(12,2) NOT NULL COMMENT '退款金额',
	`STS_CD`           varchar(20) NOT NULL COMMENT '退货状态',
	PRIMARY KEY (`ID`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='退货记录表';

INSERT INTO `T_RET_REC` (`ID`, `ORD_ID`, `RET_DT`, `RET_RSN`, `REFUND_AMT`, `STS_CD`) SELECT `ID`, `ORDER_ID`, `RETURN_DATE`, `REASON`, `REFUND_AMOUNT`, `STATUS` FROM `dg_demo`.`returns`;

DROP TABLE IF EXISTS `T_SHIP_REC`;
CREATE TABLE `T_SHIP_REC` (
	`ID`               int NOT NULL AUTO_INCREMENT COMMENT '主键',
	`ORD_ID`           int NOT NULL COMMENT '订单ID',
	`SHIP_DT`          date NOT NULL COMMENT '发货日期',
	`DLV_DT`           date COMMENT '签收日期',
	`CARR_CD`          varchar(50) NOT NULL COMMENT '承运商',
	`STS_CD`           varchar(20) NOT NULL COMMENT '物流状态',
	PRIMARY KEY (`ID`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='发货记录表';

INSERT INTO `T_SHIP_REC` (`ID`, `ORD_ID`, `SHIP_DT`, `DLV_DT`, `CARR_CD`, `STS_CD`) SELECT `ID`, `ORDER_ID`, `SHIP_DATE`, `DELIVER_DATE`, `CARRIER`, `STATUS` FROM `dg_demo`.`shipments`;

DROP TABLE IF EXISTS `T_STORE_INFO`;
CREATE TABLE `T_STORE_INFO` (
	`ID`               int NOT NULL AUTO_INCREMENT COMMENT '主键',
	`STORE_NM`         varchar(100) NOT NULL COMMENT '门店名称',
	`CITY_NM`          varchar(50) NOT NULL COMMENT '城市',
	`RGN_CD`           varchar(50) NOT NULL COMMENT '所属区域',
	`OPN_DT`           date NOT NULL COMMENT '开业日期',
	`STS_CD`           varchar(20) NOT NULL COMMENT '门店状态',
	PRIMARY KEY (`ID`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='门店信息表';

INSERT INTO `T_STORE_INFO` (`ID`, `STORE_NM`, `CITY_NM`, `RGN_CD`, `OPN_DT`, `STS_CD`) SELECT `ID`, `STORE_NAME`, `CITY`, `REGION`, `OPEN_DATE`, `STATUS` FROM `dg_demo`.`stores`;

DROP TABLE IF EXISTS `T_SUPP_INFO`;
CREATE TABLE `T_SUPP_INFO` (
	`ID`               int NOT NULL AUTO_INCREMENT COMMENT '主键',
	`SUPP_NM`          varchar(100) NOT NULL COMMENT '供应商名称',
	`CONTACT_TXT`      varchar(50) NOT NULL COMMENT '联系人',
	`CTRY_CD`          varchar(50) NOT NULL COMMENT '所属国家',
	`CRT_DT`           date NOT NULL COMMENT '合作开始日期',
	PRIMARY KEY (`ID`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='供应商信息表';

INSERT INTO `T_SUPP_INFO` (`ID`, `SUPP_NM`, `CONTACT_TXT`, `CTRY_CD`, `CRT_DT`) SELECT `ID`, `SUPPLIER_NAME`, `CONTACT`, `COUNTRY`, `CREATED_AT` FROM `dg_demo`.`suppliers`;
