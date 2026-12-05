package com.graduate.graidaicommunity.mapper;

import com.baomidou.mybatisplus.core.conditions.Wrapper;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.graduate.graidaicommunity.pojo.SysUser;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Update;

import java.io.Serializable;
import java.util.Collection;
import java.util.List;
import java.util.Map;

@Mapper
public interface SysUserMapper extends BaseMapper<SysUser> {

    /**
     * 增减信用积分，最低 0。
     * 使用 GREATEST 避免并发下的读改写丢失更新。
     */
    @Update("UPDATE sys_user SET credit_score = GREATEST(0, credit_score + #{delta}) WHERE id = #{userId}")
    int addCredit(@Param("userId") Long userId, @Param("delta") int delta);
}
