package com.example.wms.common;

/** 業務ルール上受け付けられない入力（400）。 */
public class BadRequestException extends RuntimeException {

	public BadRequestException(String message) {
		super(message);
	}
}
