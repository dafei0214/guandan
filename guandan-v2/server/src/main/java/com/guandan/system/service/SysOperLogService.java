package com.guandan.system.service;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.guandan.system.entity.SysOperLog;
import com.guandan.system.mapper.SysOperLogMapper;
import org.springframework.stereotype.Service;

@Service
public class SysOperLogService extends ServiceImpl<SysOperLogMapper, SysOperLog> {}
