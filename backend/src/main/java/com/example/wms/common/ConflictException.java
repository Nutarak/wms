package com.example.wms.common;

/** 重複や同時更新など、現在のデータと矛盾する操作（409）。 */
public class ConflictException extends RuntimeException {

	public ConflictException(String message) {
		super(message);
	}
}
