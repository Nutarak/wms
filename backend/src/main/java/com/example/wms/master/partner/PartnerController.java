package com.example.wms.master.partner;

import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.example.wms.common.PageQuery;
import com.example.wms.common.PageResult;

import jakarta.validation.Valid;

/** 取引先マスタ API。参照は全ユーザー、登録・更新は管理者のみ。 */
@RestController
@RequestMapping("/api/partners")
public class PartnerController {

	private final PartnerService service;

	public PartnerController(PartnerService service) {
		this.service = service;
	}

	@GetMapping
	public PageResult<Partner> search(
			@RequestParam(required = false) String keyword,
			@RequestParam(required = false) PartnerType partnerType,
			@RequestParam(required = false) Boolean active,
			@RequestParam(defaultValue = "0") int page,
			@RequestParam(defaultValue = "20") int size) {
		return service.search(keyword, partnerType, active, new PageQuery(page, size));
	}

	@GetMapping("/{id}")
	public Partner get(@PathVariable long id) {
		return service.get(id);
	}

	@PostMapping
	@ResponseStatus(HttpStatus.CREATED)
	@PreAuthorize("hasRole('ADMIN')")
	public Partner create(@Valid @RequestBody PartnerDtos.CreateRequest req) {
		return service.create(req);
	}

	@PutMapping("/{id}")
	@PreAuthorize("hasRole('ADMIN')")
	public Partner update(@PathVariable long id, @Valid @RequestBody PartnerDtos.UpdateRequest req) {
		return service.update(id, req);
	}
}
