package com.example.wms.stocktake;

import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.example.wms.common.BadRequestException;
import com.example.wms.common.ConflictException;
import com.example.wms.common.IdHolder;
import com.example.wms.common.NotFoundException;
import com.example.wms.common.PageQuery;
import com.example.wms.common.PageResult;
import com.example.wms.inventory.Adjustment;
import com.example.wms.inventory.InventoryService;

/**
 * 棚卸業務。
 * <ol>
 * <li>開始：対象エリアの在庫を帳簿数として記録する。対象ロケーションは入出庫停止になる</li>
 * <li>実数入力：数えた数を入力する（途中保存できる）</li>
 * <li>確定：在庫を実数に合わせ、差異を在庫履歴（棚卸調整）に残す。入出庫停止を解除</li>
 * </ol>
 */
@Service
public class StocktakeService {

	private final StocktakeMapper mapper;
	private final InventoryService inventoryService;

	public StocktakeService(StocktakeMapper mapper, InventoryService inventoryService) {
		this.mapper = mapper;
		this.inventoryService = inventoryService;
	}

	@Transactional(readOnly = true)
	public PageResult<StocktakeModels.Summary> search(StocktakeStatus status, PageQuery page) {
		return new PageResult<>(mapper.search(status, page), mapper.count(status));
	}

	@Transactional(readOnly = true)
	public StocktakeModels.Detail get(long id) {
		StocktakeModels.Header header = mapper.findHeader(id)
				.orElseThrow(() -> new NotFoundException("棚卸が見つかりません"));
		return new StocktakeModels.Detail(header, mapper.findLines(id));
	}

	@Transactional
	public StocktakeModels.Detail create(StocktakeDtos.CreateRequest req, String username) {
		String zone = req.zone() == null || req.zone().isBlank() ? null : req.zone().strip();
		mapper.lockForCreate();
		if (zone != null && !mapper.zoneExists(zone)) {
			throw new BadRequestException("エリア " + zone + " はありません");
		}
		List<String> overlapping = mapper.findOverlapping(zone);
		if (!overlapping.isEmpty()) {
			throw new ConflictException("対象エリアで棚卸中のものがあります：" + String.join("、", overlapping));
		}
		IdHolder id = new IdHolder();
		mapper.insertHeader(mapper.nextNo(), req, zone, username, id);
		if (mapper.insertLinesFromInventory(id.getId(), zone) == 0) {
			throw new BadRequestException("対象エリアに在庫がありません");
		}
		return get(id.getId());
	}

	@Transactional
	public StocktakeModels.Detail saveCounts(long id, StocktakeDtos.CountsRequest req, String username) {
		requireInProgress(id);
		for (StocktakeDtos.Count c : req.lines()) {
			if (mapper.updateCount(id, c.lineId(), c.countedQty(), username) == 0) {
				throw new BadRequestException("この棚卸の明細ではありません（明細 ID：" + c.lineId() + "）");
			}
		}
		return get(id);
	}

	@Transactional
	public StocktakeModels.Detail complete(long id, String username) {
		requireInProgress(id);
		StocktakeModels.Detail detail = get(id);
		long notCounted = detail.lines().stream().filter(l -> l.countedQty() == null).count();
		if (notCounted > 0) {
			throw new BadRequestException("実数が未入力の明細が " + notCounted + " 件あります");
		}
		List<Adjustment> adjustments = detail.lines().stream()
				.map(l -> new Adjustment(l.itemId(), l.locationId(), l.itemCode(), l.locationCode(), l.countedQty()))
				.toList();
		inventoryService.adjust(adjustments, detail.header().stocktakeNo(), username);
		mapper.updateStatus(id, StocktakeStatus.COMPLETED, username);
		return get(id);
	}

	@Transactional
	public StocktakeModels.Detail cancel(long id, String username) {
		requireInProgress(id);
		mapper.updateStatus(id, StocktakeStatus.CANCELLED, username);
		return get(id);
	}

	private void requireInProgress(long id) {
		StocktakeStatus status = mapper.lockStatus(id).orElseThrow(() -> new NotFoundException("棚卸が見つかりません"));
		if (status != StocktakeStatus.IN_PROGRESS) {
			throw new ConflictException("この棚卸は既に確定または取消されています");
		}
	}
}
