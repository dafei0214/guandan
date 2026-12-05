package com.guandan.biz.controller;

import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.guandan.biz.entity.GdImMsg;
import com.guandan.biz.service.GdImMsgService;
import com.guandan.biz.service.NameHelper;
import com.guandan.common.annotation.Log;
import com.guandan.common.annotation.Perm;
import com.guandan.common.core.R;
import com.guandan.framework.crud.BaseCrudController;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/** PC 后台：聊天消息合规审计与一键屏蔽 */
@RestController
@RequestMapping("/api/admin/gd/imMsg")
@RequiredArgsConstructor
public class ImMsgController extends BaseCrudController<GdImMsgService, GdImMsg> {
    @Override public String permPrefix() { return "gd:imMsg"; }
    @Override public String moduleName() { return "聊天合规审计"; }
    private final NameHelper nameHelper;

    @Override
    protected void fill(List<GdImMsg> list) {
        if (list == null || list.isEmpty()) return;
        List<GdImMsg> userMsgs = list.stream().filter(x -> x.getSenderId() != null && x.getSenderId() > 0).toList();
        if (!userMsgs.isEmpty()) nameHelper.members(userMsgs, GdImMsg::getSenderId, GdImMsg::setSenderName);
        list.forEach(x -> { if (x.getSenderId() == null || x.getSenderId() == 0L) x.setSenderName("系统"); });
    }

    @PostMapping("/{id}/block")
    @Perm("gd:imMsg:edit")
    @Log(title = "聊天审计·屏蔽违规消息", type = Log.BizType.UPDATE)
    public R<Void> blockMsg(@PathVariable Long id) {
        service.update(new LambdaUpdateWrapper<GdImMsg>().eq(GdImMsg::getId, id)
                .set(GdImMsg::getStatus, 2).set(GdImMsg::getContent, "[该消息因违反社区规范已被系统屏蔽]"));
        return R.okMsg("已屏蔽该消息");
    }
}
