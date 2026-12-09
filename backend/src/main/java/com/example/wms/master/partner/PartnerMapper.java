package com.example.wms.master.partner;

import java.util.List;
import java.util.Optional;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import com.example.wms.common.IdHolder;
import com.example.wms.common.PageQuery;

/** SQL は resources/mapper/PartnerMapper.xml。 */
@Mapper
public interface PartnerMapper {

	List<Partner> search(@Param("keyword") String keyword, @Param("partnerType") PartnerType partnerType,
			@Param("active") Boolean active, @Param("page") PageQuery page);

	long count(@Param("keyword") String keyword, @Param("partnerType") PartnerType partnerType,
			@Param("active") Boolean active);

	Optional<Partner> findById(long id);

	boolean existsByCode(String code);

	void insert(@Param("req") PartnerDtos.CreateRequest req, @Param("out") IdHolder out);

	int update(@Param("id") long id, @Param("req") PartnerDtos.UpdateRequest req);
}
