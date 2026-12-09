package com.example.wms.outbound;

import java.time.LocalDate;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import com.example.wms.common.IdHolder;
import com.example.wms.common.PageQuery;
import com.example.wms.inventory.Allocation;

/** SQL は resources/mapper/OutboundMapper.xml。 */
@Mapper
public interface OutboundMapper {

	List<OutboundModels.Summary> search(@Param("keyword") String keyword, @Param("status") OutboundStatus status,
			@Param("dateFrom") LocalDate dateFrom, @Param("dateTo") LocalDate dateTo, @Param("page") PageQuery page);

	long count(@Param("keyword") String keyword, @Param("status") OutboundStatus status,
			@Param("dateFrom") LocalDate dateFrom, @Param("dateTo") LocalDate dateTo);

	Optional<OutboundModels.Header> findHeader(long id);

	/** 状態を変える前にヘッダー行をロックし、現在の状態を返す（同じ指示への同時操作を順番に処理する） */
	Optional<OutboundStatus> lockStatus(long id);

	List<OutboundModels.Line> findLines(long orderId);

	List<OutboundModels.Pick> findPicks(long orderId);

	List<Allocation.Result> findAllocations(long orderId);

	String nextOrderNo();

	boolean isActiveCustomer(long partnerId);

	long countActiveItems(@Param("ids") Collection<Long> ids);

	void insertHeader(@Param("orderNo") String orderNo, @Param("req") OutboundDtos.CreateRequest req,
			@Param("createdBy") String createdBy, @Param("out") IdHolder out);

	void insertLine(@Param("orderId") long orderId, @Param("lineNo") int lineNo,
			@Param("itemId") long itemId, @Param("orderedQty") int orderedQty);

	void insertAllocation(@Param("a") Allocation.Result allocation);

	void deleteAllocations(long orderId);

	void updateStatus(@Param("id") long id, @Param("status") OutboundStatus status,
			@Param("username") String username);
}
