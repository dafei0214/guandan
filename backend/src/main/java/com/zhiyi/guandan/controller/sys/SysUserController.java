package com.zhiyi.guandan.controller.sys;

import cn.hutool.crypto.digest.BCrypt;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.zhiyi.guandan.common.*;
import com.zhiyi.guandan.entity.sys.SysRole;
import com.zhiyi.guandan.entity.sys.SysUser;
import com.zhiyi.guandan.entity.sys.SysUserRole;
import com.zhiyi.guandan.mapper.SysRoleMapper;
import com.zhiyi.guandan.mapper.SysUserMapper;
import com.zhiyi.guandan.mapper.SysUserRoleMapper;
import com.zhiyi.guandan.service.ComplianceService;
import com.zhiyi.guandan.util.DanUtil;
import com.zhiyi.guandan.util.ExcelUtil;
import com.zhiyi.guandan.util.SortHelper;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/sys/users")
@RequiredArgsConstructor
public class SysUserController {
    private final SysUserMapper userMapper;
    private final SysUserRoleMapper userRoleMapper;
    private final SysRoleMapper roleMapper;
    private final ComplianceService complianceService;

    private static final Map<String, String> SORT_COLS = Map.of(
            "id", "id",
            "username", "username",
            "nickname", "nickname",
            "danLevel", "dan_level",
            "totalPoints", "total_points",
            "status", "status",
            "createTime", "create_time"
    );

    @GetMapping
    @RequirePerm("sys:user:list")
    public R<PageResult<SysUser>> list(
            @RequestParam(defaultValue = "1") int pageNum,
            @RequestParam(defaultValue = "10") int pageSize,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) Integer status,
            @RequestParam(required = false) String memberCardType,
            @RequestParam(required = false) Integer danLevel,
            @RequestParam(required = false) String sortField,
            @RequestParam(required = false) String sortOrder) {
        QueryWrapper<SysUser> qw = new QueryWrapper<>();
        if (keyword != null && !keyword.isBlank()) {
            qw.and(w -> w.like("username", keyword).or().like("nickname", keyword).or().like("phone", keyword));
        }
        if (status != null) qw.eq("status", status);
        if (memberCardType != null && !memberCardType.isBlank()) qw.eq("member_card_type", memberCardType);
        if (danLevel != null) qw.eq("dan_level", danLevel);
        SortHelper.applySort(qw, sortField, sortOrder, SORT_COLS);

        Page<SysUser> page = userMapper.selectPage(new Page<>(pageNum, pageSize), qw);
        fillRoles(page.getRecords());
        return R.ok(PageResult.of(page));
    }

    @GetMapping("/{id}")
    @RequirePerm("sys:user:list")
    public R<SysUser> detail(@PathVariable Long id) {
        SysUser user = userMapper.selectById(id);
        if (user == null) throw new BusinessException("用户不存在");
        fillRoles(List.of(user));
        return R.ok(user);
    }

    @PostMapping
    @RequirePerm("sys:user:add")
    @OperLog(module = "用户管理", type = "新增", summary = "新增系统用户/选手账号")
    public R<SysUser> create(@RequestBody SysUser user) {
        if (user.getUsername() == null || user.getUsername().isBlank()) {
            throw new BusinessException("登录账号不能为空");
        }
        complianceService.validateGreenText(user.getUsername(), user.getNickname(), user.getRemark());
        long cnt = userMapper.selectCount(new LambdaQueryWrapper<SysUser>().eq(SysUser::getUsername, user.getUsername().trim()));
        if (cnt > 0) throw new BusinessException("登录账号已存在");

        String rawPwd = (user.getPassword() == null || user.getPassword().isBlank()) ? "123456" : user.getPassword();
        user.setPassword(BCrypt.hashpw(rawPwd));
        if (user.getNickname() == null || user.getNickname().isBlank()) user.setNickname(user.getUsername());
        if (user.getDanLevel() == null) user.setDanLevel(1);
        user.setDanName(DanUtil.getDanName(user.getDanLevel()));
        if (user.getTotalPoints() == null) user.setTotalPoints(100);
        if (user.getMemberCardType() == null) user.setMemberCardType("NONE");
        if (user.getStatus() == null) user.setStatus(1);
        user.setInviteCode("GD" + UUID.randomUUID().toString().substring(0, 6).toUpperCase());
        user.setCreateTime(LocalDateTime.now());
        user.setUpdateTime(LocalDateTime.now());
        userMapper.insert(user);
        saveUserRoles(user.getId(), user.getRoleIds());
        return R.ok("新增用户成功", user);
    }

    @PutMapping("/{id}")
    @RequirePerm("sys:user:edit")
    @OperLog(module = "用户管理", type = "修改", summary = "更新用户信息与角色配置")
    public R<SysUser> update(@PathVariable Long id, @RequestBody SysUser req) {
        SysUser exist = userMapper.selectById(id);
        if (exist == null) throw new BusinessException("用户不存在");
        complianceService.validateGreenText(req.getNickname(), req.getRemark());
        exist.setNickname(req.getNickname());
        exist.setPhone(req.getPhone());
        exist.setEmail(req.getEmail());
        exist.setGender(req.getGender());
        if (req.getDanLevel() != null) {
            exist.setDanLevel(req.getDanLevel());
            exist.setDanName(DanUtil.getDanName(req.getDanLevel()));
        }
        if (req.getTotalPoints() != null) exist.setTotalPoints(req.getTotalPoints());
        if (req.getMemberCardType() != null) exist.setMemberCardType(req.getMemberCardType());
        if (req.getStatus() != null) exist.setStatus(req.getStatus());
        exist.setRemark(req.getRemark());
        exist.setUpdateTime(LocalDateTime.now());
        userMapper.updateById(exist);
        if (req.getRoleIds() != null) {
            saveUserRoles(id, req.getRoleIds());
        }
        return R.ok("更新成功", exist);
    }

    @DeleteMapping("/{id}")
    @RequirePerm("sys:user:delete")
    @OperLog(module = "用户管理", type = "删除", summary = "删除用户账号")
    public R<Void> delete(@PathVariable Long id) {
        if (Long.valueOf(1L).equals(id)) {
            throw new BusinessException("超级管理员账号不可删除");
        }
        userMapper.deleteById(id);
        userRoleMapper.delete(new LambdaQueryWrapper<SysUserRole>().eq(SysUserRole::getUserId, id));
        return R.ok("删除成功", null);
    }

    @PostMapping("/{id}/reset-password")
    @RequirePerm("sys:user:edit")
    @OperLog(module = "用户管理", type = "重置密码", summary = "管理员重置用户密码为123456")
    public R<Void> resetPassword(@PathVariable Long id) {
        SysUser user = userMapper.selectById(id);
        if (user == null) throw new BusinessException("用户不存在");
        user.setPassword(BCrypt.hashpw("123456"));
        user.setUpdateTime(LocalDateTime.now());
        userMapper.updateById(user);
        return R.ok("密码已重置为默认密码 123456", null);
    }

    @GetMapping("/template")
    @RequirePerm("sys:user:import")
    public void downloadTemplate(HttpServletResponse response) throws IOException {
        List<String> headers = List.of("登录账号(必填)", "选手昵称(必填)", "手机号", "竞技段位(1-10)", "初始积分", "会员卡(NONE/CARD_211/CARD_985)", "备注");
        List<List<Object>> sample = List.of(
                List.of("player_demo01", "陈弈飞", "13800138901", 3, 680, "CARD_211", "南京基地选手"),
                List.of("player_demo02", "顾星河", "13800138902", 5, 1320, "CARD_985", "官方赛认证选手")
        );
        ExcelUtil.writeExcel(response, "用户批量导入模板", "用户导入模板", headers, sample);
    }

    @PostMapping("/import")
    @RequirePerm("sys:user:import")
    @OperLog(module = "用户管理", type = "导入", summary = "Excel批量导入用户与选手档案")
    public R<Map<String, Object>> importExcel(@RequestParam("file") MultipartFile file) throws IOException {
        List<List<String>> rows = ExcelUtil.readExcel(file);
        SysRole playerRole = roleMapper.selectOne(new LambdaQueryWrapper<SysRole>().eq(SysRole::getRoleCode, "PLAYER"));
        int success = 0, skipped = 0;
        for (List<String> row : rows) {
            if (row.size() < 2 || row.get(0).isBlank()) continue;
            String uname = row.get(0).trim();
            if (userMapper.selectCount(new LambdaQueryWrapper<SysUser>().eq(SysUser::getUsername, uname)) > 0) {
                skipped++;
                continue;
            }
            SysUser u = new SysUser();
            u.setUsername(uname);
            u.setPassword(BCrypt.hashpw("123456"));
            u.setNickname(row.get(1).isBlank() ? uname : row.get(1).trim());
            u.setPhone(row.size() > 2 ? row.get(2) : "");
            int dan = row.size() > 3 && !row.get(3).isBlank() ? Integer.parseInt(row.get(3)) : 1;
            u.setDanLevel(dan);
            u.setDanName(DanUtil.getDanName(dan));
            u.setTotalPoints(row.size() > 4 && !row.get(4).isBlank() ? Integer.parseInt(row.get(4)) : 100);
            u.setMemberCardType(row.size() > 5 && !row.get(5).isBlank() ? row.get(5) : "NONE");
            u.setRemark(row.size() > 6 ? row.get(6) : "Excel批量导入");
            u.setStatus(1);
            u.setInviteCode("GD" + UUID.randomUUID().toString().substring(0, 6).toUpperCase());
            u.setCreateTime(LocalDateTime.now());
            u.setUpdateTime(LocalDateTime.now());
            userMapper.insert(u);
            if (playerRole != null) {
                saveUserRoles(u.getId(), List.of(playerRole.getId()));
            }
            success++;
        }
        return R.ok("导入完成：成功 " + success + " 条，重复跳过 " + skipped + " 条",
                Map.of("success", success, "skipped", skipped));
    }

    @GetMapping("/export")
    @RequirePerm("sys:user:export")
    @OperLog(module = "用户管理", type = "导出", summary = "导出系统用户与选手清单Excel")
    public void exportExcel(HttpServletResponse response,
                            @RequestParam(required = false) String keyword) throws IOException {
        QueryWrapper<SysUser> qw = new QueryWrapper<>();
        if (keyword != null && !keyword.isBlank()) {
            qw.and(w -> w.like("username", keyword).or().like("nickname", keyword));
        }
        qw.orderByDesc("create_time");
        List<SysUser> list = userMapper.selectList(qw);
        fillRoles(list);
        DateTimeFormatter fmt = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
        List<String> headers = List.of("ID", "登录账号", "选手昵称", "手机号", "角色", "段位", "竞技积分", "会员卡", "邀请码", "状态", "提交时间");
        List<List<Object>> rows = list.stream().map(u -> List.<Object>of(
                u.getId(), u.getUsername(), u.getNickname(), Objects.toString(u.getPhone(), ""),
                String.join("/", u.getRoleNames()), u.getDanName(), u.getTotalPoints(),
                u.getMemberCardType(), Objects.toString(u.getInviteCode(), ""),
                Integer.valueOf(1).equals(u.getStatus()) ? "正常" : "停用",
                u.getCreateTime() != null ? u.getCreateTime().format(fmt) : ""
        )).toList();
        ExcelUtil.writeExcel(response, "用户与选手名单", "用户名单", headers, rows);
    }

    private void fillRoles(List<SysUser> users) {
        if (users.isEmpty()) return;
        List<Long> uids = users.stream().map(SysUser::getId).toList();
        List<SysUserRole> urs = userRoleMapper.selectList(
                new LambdaQueryWrapper<SysUserRole>().in(SysUserRole::getUserId, uids));
        Map<Long, SysRole> roleMap = roleMapper.selectList(null).stream()
                .collect(Collectors.toMap(SysRole::getId, r -> r));
        Map<Long, List<SysUserRole>> grouped = urs.stream().collect(Collectors.groupingBy(SysUserRole::getUserId));
        for (SysUser u : users) {
            List<SysUserRole> list = grouped.getOrDefault(u.getId(), List.of());
            u.setRoleIds(list.stream().map(SysUserRole::getRoleId).toList());
            u.setRoleNames(list.stream().map(ur -> roleMap.containsKey(ur.getRoleId()) ? roleMap.get(ur.getRoleId()).getRoleName() : "").filter(s -> !s.isEmpty()).toList());
        }
    }

    private void saveUserRoles(Long userId, List<Long> roleIds) {
        userRoleMapper.delete(new LambdaQueryWrapper<SysUserRole>().eq(SysUserRole::getUserId, userId));
        if (roleIds == null) return;
        for (Long rid : roleIds) {
            SysUserRole ur = new SysUserRole();
            ur.setUserId(userId);
            ur.setRoleId(rid);
            userRoleMapper.insert(ur);
        }
    }
}
