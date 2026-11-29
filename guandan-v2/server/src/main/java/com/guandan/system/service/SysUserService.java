package com.guandan.system.service;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.guandan.system.entity.SysUser;
import com.guandan.system.mapper.SysUserMapper;
import org.springframework.stereotype.Service;

@Service
public class SysUserService extends ServiceImpl<SysUserMapper, SysUser> {}
