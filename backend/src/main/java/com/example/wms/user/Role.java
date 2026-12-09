package com.example.wms.user;

/** ユーザー権限。 */
public enum Role {
	/** 管理者：マスタ管理を含む全機能 */
	ADMIN,
	/** 倉庫作業者：入荷・出荷・在庫照会 */
	OPERATOR
}
