package com.example.wms.stocktake;

import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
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

/** 棚卸 API。開始・確定・取消は管理者、実数入力は全ユーザー。 */
@RestController
@RequestMapping("/api/stocktakes")
public class StocktakeController {

	private final StocktakeService service;

	public StocktakeController(StocktakeService service) {
		this.service = service;
	}

	@GetMapping
	public PageResult<StocktakeModels.Summary> search(
			@RequestParam(required = false) StocktakeStatus status,
			@RequestParam(defaultValue = "0") int page,
			@RequestParam(defaultValue = "20") int size) {
		return service.search(status, new PageQuery(page, size));
	}

	@GetMapping("/{id}")
	public StocktakeModels.Detail get(@PathVariable long id) {
		return service.get(id);
	}

	@PostMapping
	@ResponseStatus(HttpStatus.CREATED)
	@PreAuthorize("hasRole('ADMIN')")
	public StocktakeModels.Detail create(@Valid @RequestBody StocktakeDtos.CreateRequest req,
			@AuthenticationPrincipal Jwt jwt) {
		return service.create(req, jwt.getSubject());
	}

	@PutMapping("/{id}/counts")
	public StocktakeModels.Detail saveCounts(@PathVariable long id, @Valid @RequestBody StocktakeDtos.CountsRequest req,
			@AuthenticationPrincipal Jwt jwt) {
		return service.saveCounts(id, req, jwt.getSubject());
	}

	@PostMapping("/{id}/complete")
	@PreAuthorize("hasRole('ADMIN')")
	public StocktakeModels.Detail complete(@PathVariable long id, @AuthenticationPrincipal Jwt jwt) {
		return service.complete(id, jwt.getSubject());
	}

	@PostMapping("/{id}/cancel")
	@PreAuthorize("hasRole('ADMIN')")
	public StocktakeModels.Detail cancel(@PathVariable long id, @AuthenticationPrincipal Jwt jwt) {
		return service.cancel(id, jwt.getSubject());
	}
}
