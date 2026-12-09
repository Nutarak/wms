package com.example.wms.common;

/** INSERT で採番された ID を MyBatis から受け取るための入れ物。 */
public class IdHolder {

	private Long id;

	public Long getId() {
		return id;
	}

	public void setId(Long id) {
		this.id = id;
	}
}
