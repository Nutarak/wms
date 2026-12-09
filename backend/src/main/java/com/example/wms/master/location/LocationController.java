package com.example.wms.master.location;

import java.util.List;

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

/** ロケーションマスタ API。参照は全ユーザー、登録・更新は管理者のみ。 */
@RestController
@RequestMapping("/api/locations")
public class LocationController {

	private final LocationService service;

	public LocationController(LocationService service) {
		this.service = service;
	}

	@GetMapping
	public PageResult<Location> search(
			@RequestParam(required = false) String keyword,
			@RequestParam(required = false) String zone,
			@RequestParam(required = false) Boolean active,
			@RequestParam(defaultValue = "0") int page,
			@RequestParam(defaultValue = "20") int size) {
		return service.search(keyword, zone, active, new PageQuery(page, size));
	}

	@GetMapping("/zones")
	public List<String> zones() {
		return service.zones();
	}

	@GetMapping("/{id}")
	public Location get(@PathVariable long id) {
		return service.get(id);
	}

	@PostMapping
	@ResponseStatus(HttpStatus.CREATED)
	@PreAuthorize("hasRole('ADMIN')")
	public Location create(@Valid @RequestBody LocationDtos.CreateRequest req) {
		return service.create(req);
	}

	@PutMapping("/{id}")
	@PreAuthorize("hasRole('ADMIN')")
	public Location update(@PathVariable long id, @Valid @RequestBody LocationDtos.UpdateRequest req) {
		return service.update(id, req);
	}
}
