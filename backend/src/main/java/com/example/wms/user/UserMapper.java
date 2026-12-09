package com.example.wms.user;

import java.util.Optional;

import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

@Mapper
public interface UserMapper {

	@Select("""
			SELECT id, username, password_hash, display_name, role, enabled
			FROM users
			WHERE username = #{username}
			""")
	Optional<AppUser> findByUsername(String username);

	@Select("SELECT EXISTS (SELECT 1 FROM users WHERE username = #{username})")
	boolean existsByUsername(String username);

	@Insert("""
			INSERT INTO users (username, password_hash, display_name, role)
			VALUES (#{username}, #{passwordHash}, #{displayName}, #{role})
			""")
	void insert(@Param("username") String username,
			@Param("passwordHash") String passwordHash,
			@Param("displayName") String displayName,
			@Param("role") Role role);
}
