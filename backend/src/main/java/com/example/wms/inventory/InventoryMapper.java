package com.example.wms.inventory;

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

	/**
	 * 在庫を増やす（行がなければ作る）。1 文の SQL で行うので同時に実行されても数がずれない。
	 * @return 更新後の数量
	 */
	int addQuantity(@Param("itemId") long itemId, @Param("locationId") long locationId, @Param("qty") int qty);

	void insertTransaction(@Param("itemId") long itemId, @Param("locationId") long locationId,
			@Param("txType") TxType txType, @Param("change") int change, @Param("after") int after,
			@Param("refNo") String refNo, @Param("createdBy") String createdBy);

	List<InventoryTransaction> searchTransactions(@Param("keyword") String keyword, @Param("txType") TxType txType,
			@Param("page") PageQuery page);

	long countTransactions(@Param("keyword") String keyword, @Param("txType") TxType txType);
}
