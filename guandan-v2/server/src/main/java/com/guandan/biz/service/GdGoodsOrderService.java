package com.guandan.biz.service;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.guandan.biz.entity.GdGoodsOrder;
import com.guandan.biz.mapper.GdGoodsOrderMapper;
import org.springframework.stereotype.Service;

@Service
public class GdGoodsOrderService extends ServiceImpl<GdGoodsOrderMapper, GdGoodsOrder> {}
