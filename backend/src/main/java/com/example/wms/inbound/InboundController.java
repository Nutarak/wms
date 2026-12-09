package com.example.wms.inbound;

import java.time.LocalDate;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.example.wms.common.PageQuery;
import com.example.wms.common.PageResult;

import jakarta.validation.Valid;

/** 入荷 API。予定の登録・取消は管理者、入荷実績の登録は全ユーザー。 */
@RestController
@RequestMapping("/api/inbound-orders")
public class InboundController {

	private final InboundService service;

	public InboundController(InboundService service) {
		this.service = service;
	}

	@GetMapping
	public PageResult<InboundModels.Summary> search(
			@RequestParam(required = false) String keyword,
			@RequestParam(required = false) InboundStatus status,
			@RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate dateFrom,
			@RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate dateTo,
			@RequestParam(defaultValue = "0") int page,
			@RequestParam(defaultValue = "20") int size) {
		return service.search(keyword, status, dateFrom, dateTo, new PageQuery(page, size));
	}

	@GetMapping("/{id}")
	public InboundModels.Detail get(@PathVariable long id) {
		return service.get(id);
	}

	@PostMapping
	@ResponseStatus(HttpStatus.CREATED)
	@PreAuthorize("hasRole('ADMIN')")
	public InboundModels.Detail create(@Valid @RequestBody InboundDtos.CreateRequest req,
			@AuthenticationPrincipal Jwt jwt) {
		return service.create(req, jwt.getSubject());
	}

	/** 入荷実績の登録（検品・入庫）。確定すると在庫が増える */
	@PostMapping("/{id}/receive")
	public InboundModels.Detail receive(@PathVariable long id, @Valid @RequestBody InboundDtos.ReceiveRequest req,
			@AuthenticationPrincipal Jwt jwt) {
		return service.receive(id, req, jwt.getSubject());
	}

	@PostMapping("/{id}/cancel")
	@PreAuthorize("hasRole('ADMIN')")
	public InboundModels.Detail cancel(@PathVariable long id) {
		return service.cancel(id);
	}
}
