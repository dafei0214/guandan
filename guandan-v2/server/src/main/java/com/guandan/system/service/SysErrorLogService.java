package com.guandan.system.service;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.guandan.system.entity.SysErrorLog;
import com.guandan.system.mapper.SysErrorLogMapper;
import org.springframework.stereotype.Service;

@Service
public class SysErrorLogService extends ServiceImpl<SysErrorLogMapper, SysErrorLog> {}
