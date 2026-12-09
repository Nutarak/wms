package com.example.wms.outbound;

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

/** 出荷 API。指示の登録・取消は管理者、引当・出荷確定は全ユーザー。 */
@RestController
@RequestMapping("/api/outbound-orders")
public class OutboundController {

	private final OutboundService service;

	public OutboundController(OutboundService service) {
		this.service = service;
	}

	@GetMapping
	public PageResult<OutboundModels.Summary> search(
			@RequestParam(required = false) String keyword,
			@RequestParam(required = false) OutboundStatus status,
			@RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate dateFrom,
			@RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate dateTo,
			@RequestParam(defaultValue = "0") int page,
			@RequestParam(defaultValue = "20") int size) {
		return service.search(keyword, status, dateFrom, dateTo, new PageQuery(page, size));
	}

	@GetMapping("/{id}")
	public OutboundModels.Detail get(@PathVariable long id) {
		return service.get(id);
	}

	@PostMapping
	@ResponseStatus(HttpStatus.CREATED)
	@PreAuthorize("hasRole('ADMIN')")
	public OutboundModels.Detail create(@Valid @RequestBody OutboundDtos.CreateRequest req,
			@AuthenticationPrincipal Jwt jwt) {
		return service.create(req, jwt.getSubject());
	}

	@PostMapping("/{id}/allocate")
	public OutboundModels.Detail allocate(@PathVariable long id, @AuthenticationPrincipal Jwt jwt) {
		return service.allocate(id, jwt.getSubject());
	}

	@PostMapping("/{id}/ship")
	public OutboundModels.Detail ship(@PathVariable long id, @AuthenticationPrincipal Jwt jwt) {
		return service.ship(id, jwt.getSubject());
	}

	@PostMapping("/{id}/cancel")
	@PreAuthorize("hasRole('ADMIN')")
	public OutboundModels.Detail cancel(@PathVariable long id, @AuthenticationPrincipal Jwt jwt) {
		return service.cancel(id, jwt.getSubject());
	}
}
