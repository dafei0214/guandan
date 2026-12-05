package com.guandan.biz.service;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.guandan.biz.entity.GdPaymentOrder;
import com.guandan.biz.mapper.GdPaymentOrderMapper;
import org.springframework.stereotype.Service;

@Service
public class GdPaymentOrderService extends ServiceImpl<GdPaymentOrderMapper, GdPaymentOrder> {}
