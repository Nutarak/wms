package com.example.wms.common;

import java.util.List;

/** 一覧 API の結果（1 ページ分のデータと全件数）。 */
public record PageResult<T>(List<T> content, long total) {
}
