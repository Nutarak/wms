package com.example.wms.outbound;

import java.time.LocalDate;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.example.wms.common.BadRequestException;
import com.example.wms.common.ConflictException;
import com.example.wms.common.IdHolder;
import com.example.wms.common.NotFoundException;
import com.example.wms.common.PageQuery;
import com.example.wms.common.PageResult;
import com.example.wms.inventory.Allocation;
import com.example.wms.inventory.InventoryService;

/**
 * 出荷業務。
 * <ol>
 * <li>出荷指示登録：出荷先・予定日・商品と数量（ORDERED）</li>
 * <li>引当：在庫を確保し、どの棚から出すかを決める（ALLOCATED）。他の出荷指示はこの在庫を使えない</li>
 * <li>出荷確定：ピッキングした在庫を減らす（SHIPPED）</li>
 * </ol>
 */
@Service
public class OutboundService {

	private final OutboundMapper mapper;
	private final InventoryService inventoryService;

	public OutboundService(OutboundMapper mapper, InventoryService inventoryService) {
		this.mapper = mapper;
		this.inventoryService = inventoryService;
	}

	@Transactional(readOnly = true)
	public PageResult<OutboundModels.Summary> search(String keyword, OutboundStatus status, LocalDate dateFrom,
			LocalDate dateTo, PageQuery page) {
		String kw = keyword == null || keyword.isBlank() ? null : keyword.strip();
		return new PageResult<>(mapper.search(kw, status, dateFrom, dateTo, page),
				mapper.count(kw, status, dateFrom, dateTo));
	}

	@Transactional(readOnly = true)
	public OutboundModels.Detail get(long id) {
		OutboundModels.Header header = mapper.findHeader(id)
				.orElseThrow(() -> new NotFoundException("出荷指示が見つかりません"));
		return new OutboundModels.Detail(header, mapper.findLines(id), mapper.findPicks(id));
	}

	@Transactional
	public OutboundModels.Detail create(OutboundDtos.CreateRequest req, String username) {
		if (!mapper.isActiveCustomer(req.customerId())) {
			throw new BadRequestException("出荷先が正しくありません（無効または仕入先）");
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
			mapper.insertLine(id.getId(), lineNo++, line.itemId(), line.orderedQty());
		}
		return get(id.getId());
	}

	/** 引当。在庫が足りない商品が 1 つでもあれば何も引当せず 409 */
	@Transactional
	public OutboundModels.Detail allocate(long id, String username) {
		requireStatus(id, OutboundStatus.ORDERED, "出荷指示の状態のものだけ引当できます");
		List<Allocation.Request> requests = mapper.findLines(id).stream()
				.map(l -> new Allocation.Request(l.id(), l.itemId(), l.itemCode(), l.orderedQty()))
				.toList();
		inventoryService.allocate(requests).forEach(mapper::insertAllocation);
		mapper.updateStatus(id, OutboundStatus.ALLOCATED, username);
		return get(id);
	}

	/** 出荷確定。引当した在庫を減らす */
	@Transactional
	public OutboundModels.Detail ship(long id, String username) {
		requireStatus(id, OutboundStatus.ALLOCATED, "引当済みのものだけ出荷確定できます");
		OutboundModels.Header header = get(id).header();
		inventoryService.ship(mapper.findAllocations(id), header.orderNo(), username);
		mapper.updateStatus(id, OutboundStatus.SHIPPED, username);
		return get(id);
	}

	/** 取消。引当済みなら引当を解除する */
	@Transactional
	public OutboundModels.Detail cancel(long id, String username) {
		OutboundStatus current = mapper.lockStatus(id)
				.orElseThrow(() -> new NotFoundException("出荷指示が見つかりません"));
		if (current == OutboundStatus.SHIPPED || current == OutboundStatus.CANCELLED) {
			throw new ConflictException("出荷済み・取消済みのものは取消できません");
		}
		if (current == OutboundStatus.ALLOCATED) {
			inventoryService.release(mapper.findAllocations(id));
			mapper.deleteAllocations(id);
		}
		mapper.updateStatus(id, OutboundStatus.CANCELLED, username);
		return get(id);
	}

	/** ヘッダー行をロックして状態を確認する。他の人が先に操作していたら 409 */
	private void requireStatus(long id, OutboundStatus expected, String message) {
		OutboundStatus current = mapper.lockStatus(id)
				.orElseThrow(() -> new NotFoundException("出荷指示が見つかりません"));
		if (current != expected) {
			throw new ConflictException(message + "（現在の状態：" + current + "）");
		}
	}
}
