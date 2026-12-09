package com.example.wms.common;

/**
 * 一覧 API のページ指定。page は 0 始まり。
 * size は 1〜100 に丸める（大量取得による負荷を防ぐ）。
 */
public record PageQuery(int page, int size) {

	public PageQuery {
		page = Math.max(page, 0);
		size = Math.clamp(size, 1, 100);
	}

	public long offset() {
		return (long) page * size;
	}
}
