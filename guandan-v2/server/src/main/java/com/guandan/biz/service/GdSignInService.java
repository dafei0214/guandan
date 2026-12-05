package com.guandan.biz.service;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.guandan.biz.entity.GdSignIn;
import com.guandan.biz.mapper.GdSignInMapper;
import org.springframework.stereotype.Service;

@Service
public class GdSignInService extends ServiceImpl<GdSignInMapper, GdSignIn> {}
