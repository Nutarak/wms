package com.example.wms.inventory;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import com.example.wms.common.PageQuery;
import com.example.wms.common.PageResult;

/** 在庫の照会と増減。在庫を変えるときは必ずここを通し、履歴も同時に残す。 */
@Service
public class InventoryService {

	private final InventoryMapper mapper;

	public InventoryService(InventoryMapper mapper) {
		this.mapper = mapper;
	}

	@Transactional(readOnly = true)
	public PageResult<InventoryRow> search(String keyword, String zone, PageQuery page) {
		String kw = blankToNull(keyword);
		String z = blankToNull(zone);
		return new PageResult<>(mapper.search(kw, z, page), mapper.count(kw, z));
	}

	@Transactional(readOnly = true)
	public PageResult<InventoryTransaction> history(String keyword, TxType txType, PageQuery page) {
		String kw = blankToNull(keyword);
		return new PageResult<>(mapper.searchTransactions(kw, txType, page), mapper.countTransactions(kw, txType));
	}

	/** 入庫。呼び出し元（入荷確定など）のトランザクションの中で実行する。 */
	@Transactional(propagation = Propagation.MANDATORY)
	public int receive(long itemId, long locationId, int qty, String refNo, String username) {
		if (qty <= 0) {
			throw new IllegalArgumentException("qty must be positive");
		}
		int after = mapper.addQuantity(itemId, locationId, qty);
		mapper.insertTransaction(itemId, locationId, TxType.INBOUND, qty, after, refNo, username);
		return after;
	}

	private static String blankToNull(String s) {
		return s == null || s.isBlank() ? null : s.strip();
	}
}
