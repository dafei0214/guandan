package com.guandan.biz.service;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.guandan.biz.entity.GdMember;
import com.guandan.biz.mapper.GdMemberMapper;
import org.springframework.stereotype.Service;

@Service
public class GdMemberService extends ServiceImpl<GdMemberMapper, GdMember> {}
