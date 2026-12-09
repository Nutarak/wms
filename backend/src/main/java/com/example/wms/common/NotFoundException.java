package com.example.wms.common;

/** 対象データが存在しない（404）。 */
public class NotFoundException extends RuntimeException {

	public NotFoundException(String message) {
		super(message);
	}
}
