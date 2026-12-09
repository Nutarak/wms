package com.example.wms.master.item;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.example.wms.common.ConflictException;
import com.example.wms.common.IdHolder;
import com.example.wms.common.NotFoundException;
import com.example.wms.common.PageQuery;
import com.example.wms.common.PageResult;

@Service
public class ItemService {

	private final ItemMapper mapper;

	public ItemService(ItemMapper mapper) {
		this.mapper = mapper;
	}

	@Transactional(readOnly = true)
	public PageResult<Item> search(String keyword, Boolean active, PageQuery page) {
		String kw = keyword == null || keyword.isBlank() ? null : keyword.strip();
		return new PageResult<>(mapper.search(kw, active, page), mapper.count(kw, active));
	}

	@Transactional(readOnly = true)
	public Item get(long id) {
		return mapper.findById(id).orElseThrow(() -> new NotFoundException("商品が見つかりません"));
	}

	@Transactional
	public Item create(ItemDtos.CreateRequest req) {
		if (mapper.existsByCode(req.code())) {
			throw new ConflictException("商品コード " + req.code() + " は既に登録されています");
		}
		IdHolder id = new IdHolder();
		mapper.insert(req, id);
		return get(id.getId());
	}

	@Transactional
	public Item update(long id, ItemDtos.UpdateRequest req) {
		if (mapper.update(id, req) == 0) {
			get(id); // 存在しなければ 404
			throw new ConflictException("他のユーザーが先に更新しました。画面を再読み込みしてください");
		}
		return get(id);
	}
}
