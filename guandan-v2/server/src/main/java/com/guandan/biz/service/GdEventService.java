package com.guandan.biz.service;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.guandan.biz.entity.GdEvent;
import com.guandan.biz.mapper.GdEventMapper;
import org.springframework.stereotype.Service;

@Service
public class GdEventService extends ServiceImpl<GdEventMapper, GdEvent> {}
