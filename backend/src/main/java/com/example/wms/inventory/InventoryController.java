package com.example.wms.inventory;

import java.util.List;
import java.util.Map;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.example.wms.common.PageQuery;
import com.example.wms.common.PageResult;

/** 在庫照会 API。 */
@RestController
@RequestMapping("/api/inventory")
public class InventoryController {

	private final InventoryService service;

	public InventoryController(InventoryService service) {
		this.service = service;
	}

	@GetMapping
	public PageResult<InventoryRow> search(
			@RequestParam(required = false) String keyword,
			@RequestParam(required = false) String zone,
			@RequestParam(defaultValue = "0") int page,
			@RequestParam(defaultValue = "20") int size) {
		return service.search(keyword, zone, new PageQuery(page, size));
	}

	/** 商品ごとの引当可能数（出荷指示の登録画面で表示）。例：/api/inventory/available?itemIds=1,2 */
	@GetMapping("/available")
	public Map<Long, Integer> available(@RequestParam List<Long> itemIds) {
		return service.available(itemIds.stream().distinct().limit(100).toList());
	}

	@GetMapping("/transactions")
	public PageResult<InventoryTransaction> transactions(
			@RequestParam(required = false) String keyword,
			@RequestParam(required = false) TxType txType,
			@RequestParam(defaultValue = "0") int page,
			@RequestParam(defaultValue = "20") int size) {
		return service.history(keyword, txType, new PageQuery(page, size));
	}
}
