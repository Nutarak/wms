package com.example.wms.dashboard;

import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

/** ダッシュボード API。 */
@RestController
public class DashboardController {

	private static final int LOW_STOCK_LIMIT = 10;
	private static final int MOVEMENT_DAYS = 7;

	private final DashboardMapper mapper;

	public DashboardController(DashboardMapper mapper) {
		this.mapper = mapper;
	}

	/** 同じ時点のデータで集計するため、1 つの読み取り専用トランザクションで取得する */
	@GetMapping("/api/dashboard")
	@Transactional(readOnly = true)
	public DashboardModels.Summary summary() {
		DashboardModels.Counts c = mapper.counts();
		return new DashboardModels.Summary(
				c.today(),
				c.inboundDueToday(), c.inboundOverdue(), c.inboundReceivedToday(),
				c.outboundDueToday(), c.outboundOverdue(), c.outboundUnallocated(), c.outboundAllocated(),
				c.outboundShippedToday(),
				mapper.activeStocktakes(),
				c.lowStockCount(),
				mapper.lowStock(LOW_STOCK_LIMIT),
				mapper.movements(MOVEMENT_DAYS));
	}
}
