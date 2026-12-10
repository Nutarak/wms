package com.example.wms.warehouse;

import java.util.List;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

/** SQL は resources/mapper/WarehouseMapper.xml。 */
@Mapper
public interface WarehouseMapper {

	long latestTxId();

	List<WarehouseModels.Location> locations();

	List<WarehouseModels.Stock> stock();

	List<WarehouseModels.ActiveStocktake> activeStocktakes();

	List<WarehouseModels.DockOrder> inboundWaiting(@Param("limit") int limit);

	List<WarehouseModels.DockOrder> outboundWaiting(@Param("limit") int limit);

	WarehouseModels.DockCounts dockCounts();

	/** sinceId より新しい履歴のうち最新 limit 件（古い順） */
	List<WarehouseModels.Event> eventsSince(@Param("sinceId") long sinceId, @Param("limit") int limit);
}
