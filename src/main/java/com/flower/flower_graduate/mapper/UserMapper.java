package com.flower.flower_graduate.mapper;

import com.flower.flower_graduate.entity.User;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Options;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

@Mapper
public interface UserMapper {

    @Select("SELECT * FROM `user` WHERE username = #{username} AND password = #{password} ORDER BY id DESC LIMIT 1")
    User login(@Param("username") String username, @Param("password") String password);

    @Select("SELECT * FROM `user` WHERE username = #{username} ORDER BY id DESC LIMIT 1")
    User findByUsername(String username);

    @Insert("INSERT INTO `user` (username, password, role) VALUES (#{username}, #{password}, #{role})")
    @Options(useGeneratedKeys = true, keyProperty = "id")
    int insert(User user);
}