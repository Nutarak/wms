package com.example.wms.inventory;

import java.util.Collection;
import java.util.List;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import com.example.wms.common.PageQuery;

/** SQL は resources/mapper/InventoryMapper.xml。 */
@Mapper
public interface InventoryMapper {

	List<InventoryRow> search(@Param("keyword") String keyword, @Param("zone") String zone,
			@Param("page") PageQuery page);

	long count(@Param("keyword") String keyword, @Param("zone") String zone);

	List<Allocation.Available> findAvailable(@Param("itemIds") Collection<Long> itemIds);

	/**
	 * 在庫を増やす（行がなければ作る）。1 文の SQL で行うので同時に実行されても数がずれない。
	 * @return 更新後の数量
	 */
	int addQuantity(@Param("itemId") long itemId, @Param("locationId") long locationId, @Param("qty") int qty);

	/** 引当のために、対象商品の在庫行を行ロック（SELECT ... FOR UPDATE）して取得する */
	List<StockRow> lockStock(@Param("itemIds") Collection<Long> itemIds);

	void addAllocated(@Param("inventoryId") long inventoryId, @Param("qty") int qty);

	void releaseAllocated(@Param("itemId") long itemId, @Param("locationId") long locationId, @Param("qty") int qty);

	/**
	 * 出庫：在庫数と引当済数を同じだけ減らす。
	 * @return 更新後の数量
	 */
	int shipAllocated(@Param("itemId") long itemId, @Param("locationId") long locationId, @Param("qty") int qty);

	/** 指定したロケーションのうち、棚卸中（入出庫停止中）のものの棚番 */
	List<String> findFrozenLocationCodes(@Param("locationIds") Collection<Long> locationIds);

	/** 棚卸調整のために、商品 × ロケーションの在庫行をロックして取得する */
	List<StockRow> lockRows(@Param("targets") Collection<Adjustment> targets);

	void setQuantity(@Param("inventoryId") long inventoryId, @Param("quantity") int quantity);

	void insertTransaction(@Param("itemId") long itemId, @Param("locationId") long locationId,
			@Param("txType") TxType txType, @Param("change") int change, @Param("after") int after,
			@Param("refNo") String refNo, @Param("createdBy") String createdBy);

	List<InventoryTransaction> searchTransactions(@Param("keyword") String keyword, @Param("txType") TxType txType,
			@Param("page") PageQuery page);

	long countTransactions(@Param("keyword") String keyword, @Param("txType") TxType txType);
}
