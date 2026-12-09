package com.example.wms.dashboard;

import java.util.List;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

/** SQL は resources/mapper/DashboardMapper.xml。 */
@Mapper
public interface DashboardMapper {

	DashboardModels.Counts counts();

	List<DashboardModels.ActiveStocktake> activeStocktakes();

	List<DashboardModels.LowStock> lowStock(@Param("limit") int limit);

	List<DashboardModels.DailyMovement> movements(@Param("days") int days);
}
