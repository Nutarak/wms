package com.example.wms.inbound;

import java.time.LocalDate;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.example.wms.common.BadRequestException;
import com.example.wms.common.ConflictException;
import com.example.wms.common.IdHolder;
import com.example.wms.common.NotFoundException;
import com.example.wms.common.PageQuery;
import com.example.wms.common.PageResult;
import com.example.wms.inbound.InboundDtos.CreateRequest;
import com.example.wms.inbound.InboundDtos.ReceiveLine;
import com.example.wms.inbound.InboundDtos.ReceiveRequest;
import com.example.wms.inventory.InventoryService;

/**
 * 入荷業務。
 * <ol>
 * <li>入荷予定登録：仕入先・予定日・商品と数量を登録（状態 PLANNED）</li>
 * <li>入荷実績登録：実際に届いた数量と入庫ロケーションを入力して確定（COMPLETED）。在庫が増える</li>
 * </ol>
 */
@Service
public class InboundService {

	private final InboundMapper mapper;
	private final InventoryService inventoryService;

	public InboundService(InboundMapper mapper, InventoryService inventoryService) {
		this.mapper = mapper;
		this.inventoryService = inventoryService;
	}

	@Transactional(readOnly = true)
	public PageResult<InboundModels.Summary> search(String keyword, InboundStatus status, LocalDate dateFrom,
			LocalDate dateTo, PageQuery page) {
		String kw = keyword == null || keyword.isBlank() ? null : keyword.strip();
		return new PageResult<>(mapper.search(kw, status, dateFrom, dateTo, page),
				mapper.count(kw, status, dateFrom, dateTo));
	}

	@Transactional(readOnly = true)
	public InboundModels.Detail get(long id) {
		InboundModels.Header header = mapper.findHeader(id)
				.orElseThrow(() -> new NotFoundException("入荷予定が見つかりません"));
		return new InboundModels.Detail(header, mapper.findLines(id));
	}

	@Transactional
	public InboundModels.Detail create(CreateRequest req, String username) {
		if (!mapper.isActiveSupplier(req.supplierId())) {
			throw new BadRequestException("仕入先が正しくありません（無効または出荷先）");
		}
		Set<Long> itemIds = new HashSet<>();
		for (var line : req.lines()) {
			if (!itemIds.add(line.itemId())) {
				throw new BadRequestException("同じ商品が複数の明細にあります。1 行にまとめてください");
			}
		}
		if (mapper.countActiveItems(itemIds) != itemIds.size()) {
			throw new BadRequestException("無効または存在しない商品が含まれています");
		}

		IdHolder id = new IdHolder();
		mapper.insertHeader(mapper.nextOrderNo(), req, username, id);
		int lineNo = 1;
		for (var line : req.lines()) {
			mapper.insertLine(id.getId(), lineNo++, line.itemId(), line.plannedQty());
		}
		return get(id.getId());
	}

	@Transactional
	public InboundModels.Detail receive(long id, ReceiveRequest req, String username) {
		InboundModels.Detail order = get(id);
		if (order.header().status() != InboundStatus.PLANNED) {
			throw new ConflictException("この入荷予定は既に確定または取消されています");
		}

		// 入力された明細が、入荷予定の明細とちょうど一致すること
		Map<Long, ReceiveLine> input = req.lines().stream()
				.collect(Collectors.toMap(ReceiveLine::lineId, Function.identity(), (a, b) -> a));
		Set<Long> orderLineIds = order.lines().stream().map(InboundModels.Line::id).collect(Collectors.toSet());
		if (input.size() != req.lines().size() || !input.keySet().equals(orderLineIds)) {
			throw new BadRequestException("すべての明細の入荷数量を入力してください");
		}

		Set<Long> locationIds = new HashSet<>();
		for (ReceiveLine line : req.lines()) {
			if (line.receivedQty() > 0) {
				if (line.locationId() == null) {
					throw new BadRequestException("入荷数量が 1 以上の明細はロケーションを指定してください");
				}
				locationIds.add(line.locationId());
			}
		}
		if (!locationIds.isEmpty() && mapper.countActiveLocations(locationIds) != locationIds.size()) {
			throw new BadRequestException("無効または存在しないロケーションが含まれています");
		}

		// 状態を先に更新する。同時に 2 人が確定しても、更新できるのは 1 人だけ（二重入庫の防止）
		if (mapper.markCompleted(id, username) == 0) {
			throw new ConflictException("他のユーザーが先に確定しました。画面を再読み込みしてください");
		}

		for (InboundModels.Line line : order.lines()) {
			ReceiveLine in = input.get(line.id());
			Long locationId = in.receivedQty() > 0 ? in.locationId() : null;
			mapper.updateLineReceived(line.id(), in.receivedQty(), locationId);
			if (in.receivedQty() > 0) {
				inventoryService.receive(line.itemId(), locationId, in.receivedQty(),
						order.header().orderNo(), username);
			}
		}
		return get(id);
	}

	@Transactional
	public InboundModels.Detail cancel(long id) {
		if (mapper.markCancelled(id) == 0) {
			get(id); // 存在しなければ 404
			throw new ConflictException("入荷予定の状態のものだけ取消できます");
		}
		return get(id);
	}
}
