package com.example.wms.warehouse;

import java.util.List;

import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 3D 倉庫ビュー API。画面は数秒ごとにこの API を呼び（ポーリング）、
 * 前回受け取った latestTxId を sinceId に渡して、その後の入庫・出庫・棚卸調整をアニメーションで再生する。
 */
@RestController
public class WarehouseController {

	private static final int MAX_EVENTS = 50;
	private static final int DOCK_ORDERS = 6;

	private final WarehouseMapper mapper;

	public WarehouseController(WarehouseMapper mapper) {
		this.mapper = mapper;
	}

	/**
	 * REPEATABLE READ：トランザクション内のすべての SELECT が同じ時点のデータを見る。
	 * 在庫数と「最新の履歴 ID」がずれると、アニメーションの取りこぼしや二重再生が起きるため。
	 *
	 * @param sinceId この ID より新しい在庫履歴を events で返す。省略時は events を返さない
	 * @param recent  直近 N 件の在庫履歴を events で返す（「直近の操作を再生」用）
	 */
	@GetMapping("/api/warehouse/scene")
	@Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
	public WarehouseModels.Scene scene(
			@RequestParam(required = false) Long sinceId,
			@RequestParam(required = false) Integer recent) {
		long latest = mapper.latestTxId();
		List<WarehouseModels.Event> events = List.of();
		if (recent != null) {
			events = mapper.eventsSince(0, Math.clamp(recent, 1, MAX_EVENTS));
		} else if (sinceId != null && sinceId < latest) {
			events = mapper.eventsSince(sinceId, MAX_EVENTS);
		}
		WarehouseModels.DockCounts counts = mapper.dockCounts();
		return new WarehouseModels.Scene(
				latest,
				mapper.locations(),
				mapper.stock(),
				mapper.activeStocktakes(),
				mapper.inboundWaiting(DOCK_ORDERS),
				counts.inboundWaitingCount(),
				mapper.outboundWaiting(DOCK_ORDERS),
				counts.outboundWaitingCount(),
				events);
	}
}
