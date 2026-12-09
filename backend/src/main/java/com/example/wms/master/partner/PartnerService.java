package com.example.wms.master.partner;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.example.wms.common.ConflictException;
import com.example.wms.common.IdHolder;
import com.example.wms.common.NotFoundException;
import com.example.wms.common.PageQuery;
import com.example.wms.common.PageResult;

@Service
public class PartnerService {

	private final PartnerMapper mapper;

	public PartnerService(PartnerMapper mapper) {
		this.mapper = mapper;
	}

	@Transactional(readOnly = true)
	public PageResult<Partner> search(String keyword, PartnerType partnerType, Boolean active, PageQuery page) {
		String kw = keyword == null || keyword.isBlank() ? null : keyword.strip();
		return new PageResult<>(mapper.search(kw, partnerType, active, page), mapper.count(kw, partnerType, active));
	}

	@Transactional(readOnly = true)
	public Partner get(long id) {
		return mapper.findById(id).orElseThrow(() -> new NotFoundException("取引先が見つかりません"));
	}

	@Transactional
	public Partner create(PartnerDtos.CreateRequest req) {
		if (mapper.existsByCode(req.code())) {
			throw new ConflictException("取引先コード " + req.code() + " は既に登録されています");
		}
		IdHolder id = new IdHolder();
		mapper.insert(req, id);
		return get(id.getId());
	}

	@Transactional
	public Partner update(long id, PartnerDtos.UpdateRequest req) {
		if (mapper.update(id, req) == 0) {
			get(id);
			throw new ConflictException("他のユーザーが先に更新しました。画面を再読み込みしてください");
		}
		return get(id);
	}
}
