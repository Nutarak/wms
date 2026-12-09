package com.example.wms.master.location;

import java.util.List;
import java.util.Optional;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import com.example.wms.common.IdHolder;
import com.example.wms.common.PageQuery;

/** SQL は resources/mapper/LocationMapper.xml。 */
@Mapper
public interface LocationMapper {

	List<Location> search(@Param("keyword") String keyword, @Param("zone") String zone,
			@Param("active") Boolean active, @Param("page") PageQuery page);

	long count(@Param("keyword") String keyword, @Param("zone") String zone, @Param("active") Boolean active);

	/** 登録済みのエリア一覧（絞り込み用） */
	List<String> findZones();

	Optional<Location> findById(long id);

	boolean existsByCode(String code);

	void insert(@Param("req") LocationDtos.CreateRequest req, @Param("out") IdHolder out);

	int update(@Param("id") long id, @Param("req") LocationDtos.UpdateRequest req);
}
