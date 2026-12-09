package com.example.wms.master.location;

import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.example.wms.common.ConflictException;
import com.example.wms.common.IdHolder;
import com.example.wms.common.NotFoundException;
import com.example.wms.common.PageQuery;
import com.example.wms.common.PageResult;

@Service
public class LocationService {

	private final LocationMapper mapper;

	public LocationService(LocationMapper mapper) {
		this.mapper = mapper;
	}

	@Transactional(readOnly = true)
	public PageResult<Location> search(String keyword, String zone, Boolean active, PageQuery page) {
		String kw = blankToNull(keyword);
		String z = blankToNull(zone);
		return new PageResult<>(mapper.search(kw, z, active, page), mapper.count(kw, z, active));
	}

	@Transactional(readOnly = true)
	public List<String> zones() {
		return mapper.findZones();
	}

	@Transactional(readOnly = true)
	public Location get(long id) {
		return mapper.findById(id).orElseThrow(() -> new NotFoundException("ロケーションが見つかりません"));
	}

	@Transactional
	public Location create(LocationDtos.CreateRequest req) {
		if (mapper.existsByCode(req.code())) {
			throw new ConflictException("棚番 " + req.code() + " は既に登録されています");
		}
		IdHolder id = new IdHolder();
		mapper.insert(req, id);
		return get(id.getId());
	}

	@Transactional
	public Location update(long id, LocationDtos.UpdateRequest req) {
		if (mapper.update(id, req) == 0) {
			get(id);
			throw new ConflictException("他のユーザーが先に更新しました。画面を再読み込みしてください");
		}
		return get(id);
	}

	private static String blankToNull(String s) {
		return s == null || s.isBlank() ? null : s.strip();
	}
}
