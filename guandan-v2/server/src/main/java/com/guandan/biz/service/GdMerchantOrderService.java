package com.guandan.biz.service;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.guandan.biz.entity.GdMerchantOrder;
import com.guandan.biz.mapper.GdMerchantOrderMapper;
import org.springframework.stereotype.Service;

@Service
public class GdMerchantOrderService extends ServiceImpl<GdMerchantOrderMapper, GdMerchantOrder> {}
