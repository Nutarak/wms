package com.example.wms.stocktake;

import java.util.List;
import java.util.Optional;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import com.example.wms.common.IdHolder;
import com.example.wms.common.PageQuery;

/** SQL は resources/mapper/StocktakeMapper.xml。 */
@Mapper
public interface StocktakeMapper {

	List<StocktakeModels.Summary> search(@Param("status") StocktakeStatus status, @Param("page") PageQuery page);

	long count(@Param("status") StocktakeStatus status);

	Optional<StocktakeModels.Header> findHeader(long id);

	Optional<StocktakeStatus> lockStatus(long id);

	List<StocktakeModels.Line> findLines(long stocktakeId);

	/** 棚卸の開始を 1 件ずつ順番に処理する（対象エリアの重複チェックのため） */
	void lockForCreate();

	/** 対象エリアが重なる棚卸中のもの（zone が null なら全エリアと重なる） */
	List<String> findOverlapping(@Param("zone") String zone);

	boolean zoneExists(String zone);

	String nextNo();

	void insertHeader(@Param("no") String no, @Param("req") StocktakeDtos.CreateRequest req,
			@Param("zone") String zone, @Param("createdBy") String createdBy, @Param("out") IdHolder out);

	/** 対象エリアの在庫を帳簿数として明細にコピーする。@return 作成した明細数 */
	int insertLinesFromInventory(@Param("stocktakeId") long stocktakeId, @Param("zone") String zone);

	/** @return 更新件数（明細がこの棚卸のものでなければ 0） */
	int updateCount(@Param("stocktakeId") long stocktakeId, @Param("lineId") long lineId,
			@Param("countedQty") Integer countedQty, @Param("username") String username);

	void updateStatus(@Param("id") long id, @Param("status") StocktakeStatus status,
			@Param("username") String username);
}
