package com.example.wms.master.item;

import java.util.List;
import java.util.Optional;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import com.example.wms.common.IdHolder;
import com.example.wms.common.PageQuery;

/** SQL は resources/mapper/ItemMapper.xml。 */
@Mapper
public interface ItemMapper {

	List<Item> search(@Param("keyword") String keyword, @Param("active") Boolean active, @Param("page") PageQuery page);

	long count(@Param("keyword") String keyword, @Param("active") Boolean active);

	Optional<Item> findById(long id);

	boolean existsByCode(String code);

	void insert(@Param("req") ItemDtos.CreateRequest req, @Param("out") IdHolder out);

	/** @return 更新件数。version が一致しなければ 0 */
	int update(@Param("id") long id, @Param("req") ItemDtos.UpdateRequest req);
}
