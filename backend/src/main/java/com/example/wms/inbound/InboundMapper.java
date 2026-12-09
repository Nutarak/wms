package com.example.wms.inbound;

import java.time.LocalDate;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import com.example.wms.common.IdHolder;
import com.example.wms.common.PageQuery;

/** SQL は resources/mapper/InboundMapper.xml。 */
@Mapper
public interface InboundMapper {

	List<InboundModels.Summary> search(@Param("keyword") String keyword, @Param("status") InboundStatus status,
			@Param("dateFrom") LocalDate dateFrom, @Param("dateTo") LocalDate dateTo, @Param("page") PageQuery page);

	long count(@Param("keyword") String keyword, @Param("status") InboundStatus status,
			@Param("dateFrom") LocalDate dateFrom, @Param("dateTo") LocalDate dateTo);

	Optional<InboundModels.Header> findHeader(long id);

	List<InboundModels.Line> findLines(long orderId);

	/** 入荷番号を採番する（例：IN-20261209-00001） */
	String nextOrderNo();

	boolean isActiveSupplier(long partnerId);

	long countActiveItems(@Param("ids") Collection<Long> ids);

	long countActiveLocations(@Param("ids") Collection<Long> ids);

	void insertHeader(@Param("orderNo") String orderNo, @Param("req") InboundDtos.CreateRequest req,
			@Param("createdBy") String createdBy, @Param("out") IdHolder out);

	void insertLine(@Param("orderId") long orderId, @Param("lineNo") int lineNo,
			@Param("itemId") long itemId, @Param("plannedQty") int plannedQty);

	/** PLANNED のときだけ COMPLETED にする。@return 更新件数（0 なら既に確定・取消済み） */
	int markCompleted(@Param("id") long id, @Param("username") String username);

	/** PLANNED のときだけ CANCELLED にする。@return 更新件数 */
	int markCancelled(long id);

	void updateLineReceived(@Param("lineId") long lineId, @Param("receivedQty") int receivedQty,
			@Param("locationId") Long locationId);
}
