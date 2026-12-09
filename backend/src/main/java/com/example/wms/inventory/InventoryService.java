package com.example.wms.inventory;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import com.example.wms.common.BadRequestException;
import com.example.wms.common.ConflictException;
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

	/** 商品ごとの引当可能数（有効なロケーションの合計）。在庫がない商品は 0 */
	@Transactional(readOnly = true)
	public Map<Long, Integer> available(List<Long> itemIds) {
		Map<Long, Integer> result = new HashMap<>();
		itemIds.forEach(id -> result.put(id, 0));
		if (!itemIds.isEmpty()) {
			mapper.findAvailable(itemIds).forEach(a -> result.put(a.itemId(), a.availableQty()));
		}
		return result;
	}

	/** 入庫。呼び出し元（入荷確定など）のトランザクションの中で実行する。 */
	@Transactional(propagation = Propagation.MANDATORY)
	public int receive(long itemId, long locationId, int qty, String refNo, String username) {
		if (qty <= 0) {
			throw new IllegalArgumentException("qty must be positive");
		}
		List<String> frozen = mapper.findFrozenLocationCodes(List.of(locationId));
		if (!frozen.isEmpty()) {
			throw new BadRequestException("ロケーション " + frozen.get(0) + " は棚卸中のため入庫できません");
		}
		int after = mapper.addQuantity(itemId, locationId, qty);
		mapper.insertTransaction(itemId, locationId, TxType.INBOUND, qty, after, refNo, username);
		return after;
	}

	/**
	 * 引当。すべての明細を引当できる場合だけ引当する（一部だけの引当はしない）。
	 * <p>
	 * 対象商品の在庫行を SELECT ... FOR UPDATE でロックしてから計算するので、
	 * 同時に別の出荷指示が同じ在庫を引当しようとしても、後の方はロック解除を待ってから最新の数量で計算する。
	 * ロックは常に在庫行 ID の順に取るので、デッドロックも起きない。
	 * </p>
	 * ロケーションは棚番の順に使う。
	 *
	 * @throws ConflictException 在庫が足りない商品がある場合（不足している商品をすべてメッセージに含める）
	 */
	@Transactional(propagation = Propagation.MANDATORY)
	public List<Allocation.Result> allocate(List<Allocation.Request> requests) {
		List<Long> itemIds = requests.stream().map(Allocation.Request::itemId).distinct().toList();
		Map<Long, List<StockRow>> stockByItem = mapper.lockStock(itemIds).stream()
				.sorted(Comparator.comparing(StockRow::locationCode))
				.collect(Collectors.groupingBy(StockRow::itemId));

		List<Allocation.Result> results = new ArrayList<>();
		List<String> shortages = new ArrayList<>();
		Map<Long, Integer> usedByRow = new HashMap<>();

		for (Allocation.Request req : requests) {
			int remaining = req.qty();
			int availableTotal = 0;
			for (StockRow row : stockByItem.getOrDefault(req.itemId(), List.of())) {
				int available = row.quantity() - row.allocatedQty() - usedByRow.getOrDefault(row.id(), 0);
				availableTotal += Math.max(available, 0);
				if (remaining == 0 || available <= 0) {
					continue;
				}
				int take = Math.min(available, remaining);
				results.add(new Allocation.Result(req.lineId(), req.itemId(), row.locationId(), take));
				usedByRow.merge(row.id(), take, Integer::sum);
				remaining -= take;
			}
			if (remaining > 0) {
				shortages.add("%s（必要 %d／引当可能 %d）".formatted(req.itemCode(), req.qty(), availableTotal));
			}
		}
		if (!shortages.isEmpty()) {
			throw new ConflictException("在庫が不足しているため引当できません：" + String.join("、", shortages));
		}
		usedByRow.forEach(mapper::addAllocated);
		return results;
	}

	/** 引当の解除（出荷指示の取消時） */
	@Transactional(propagation = Propagation.MANDATORY)
	public void release(List<Allocation.Result> allocations) {
		allocations.forEach(a -> mapper.releaseAllocated(a.itemId(), a.locationId(), a.qty()));
	}

	/** 出庫：引当済みの在庫を減らし、履歴を残す */
	@Transactional(propagation = Propagation.MANDATORY)
	public void ship(List<Allocation.Result> allocations, String refNo, String username) {
		List<String> frozen = mapper.findFrozenLocationCodes(
				allocations.stream().map(Allocation.Result::locationId).distinct().toList());
		if (!frozen.isEmpty()) {
			throw new ConflictException(
					"ロケーション " + String.join("、", frozen) + " は棚卸中のため出荷できません。棚卸の確定後に出荷してください");
		}
		for (Allocation.Result a : allocations) {
			int after = mapper.shipAllocated(a.itemId(), a.locationId(), a.qty());
			mapper.insertTransaction(a.itemId(), a.locationId(), TxType.OUTBOUND, -a.qty(), after, refNo, username);
		}
	}

	/**
	 * 棚卸調整：各在庫行の数量を実数（countedQty）に合わせ、差があれば履歴（ADJUST）を残す。
	 * 実数が引当済数より少ない行があれば、何も更新せずにエラーにする。
	 */
	@Transactional(propagation = Propagation.MANDATORY)
	public void adjust(List<Adjustment> adjustments, String refNo, String username) {
		if (adjustments.isEmpty()) {
			return;
		}
		Map<String, StockRow> rows = mapper.lockRows(adjustments).stream()
				.collect(Collectors.toMap(r -> r.itemId() + ":" + r.locationId(), r -> r));

		List<String> errors = new ArrayList<>();
		for (Adjustment a : adjustments) {
			StockRow row = rows.get(a.itemId() + ":" + a.locationId());
			if (row != null && a.countedQty() < row.allocatedQty()) {
				errors.add("%s / %s（実数 %d、引当済 %d）".formatted(a.locationCode(), a.itemCode(), a.countedQty(),
						row.allocatedQty()));
			}
		}
		if (!errors.isEmpty()) {
			throw new ConflictException("実数が出荷のための引当済数より少ないため確定できません。出荷指示を取消してから確定してください："
					+ String.join("、", errors));
		}

		for (Adjustment a : adjustments) {
			StockRow row = rows.get(a.itemId() + ":" + a.locationId());
			int diff = a.countedQty() - row.quantity();
			if (diff == 0) {
				continue;
			}
			mapper.setQuantity(row.id(), a.countedQty());
			mapper.insertTransaction(a.itemId(), a.locationId(), TxType.ADJUST, diff, a.countedQty(), refNo, username);
		}
	}

	private static String blankToNull(String s) {
		return s == null || s.isBlank() ? null : s.strip();
	}
}
