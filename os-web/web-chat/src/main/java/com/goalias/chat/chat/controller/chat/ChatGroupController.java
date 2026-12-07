package com.goalias.chat.chat.controller.chat;

import com.goalias.chat.domain.ChatGroup;
import com.goalias.chat.domain.bo.ChatGroupBo;
import com.goalias.chat.service.IChatGroupService;
import com.goalias.common.core.domain.R;
import com.goalias.common.core.validate.AddGroup;
import com.goalias.common.core.validate.EditGroup;
import com.goalias.common.satoken.utils.LoginHelper;
import com.goalias.common.web.annotation.RepeatSubmit;
import com.goalias.common.web.core.BaseController;
import jakarta.validation.constraints.NotEmpty;
import lombok.RequiredArgsConstructor;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.util.Collections;
import java.util.List;

/**
 * 会话分组管理
 *
 * @author Goalias
 */
@Validated
@RequiredArgsConstructor
@RestController
@RequestMapping("/chat/group")
public class ChatGroupController extends BaseController {

    private final IChatGroupService chatGroupService;

    /**
     * 查询当前用户会话分组列表
     */
    @GetMapping("/list")
    public R<List<ChatGroup>> list() {
        if (!LoginHelper.isLogin()) {
            return R.ok(Collections.emptyList());
        }
        return R.ok(chatGroupService.queryList(LoginHelper.getUserId()));
    }

    /**
     * 新增会话分组
     */
    @RepeatSubmit
    @PostMapping
    public R<Long> add(@Validated(AddGroup.class) @RequestBody ChatGroupBo bo) {
        bo.setUserId(LoginHelper.getUserId());
        return R.ok(chatGroupService.insertByBo(bo));
    }

    /**
     * 修改会话分组
     */
    @RepeatSubmit
    @PutMapping
    public R<Void> edit(@Validated(EditGroup.class) @RequestBody ChatGroupBo bo) {
        return toAjax(chatGroupService.updateByBo(bo));
    }

    /**
     * 删除会话分组
     *
     * @param ids 主键串
     */
    @DeleteMapping("/{ids}")
    public R<Void> remove(@NotEmpty(message = "主键不能为空") @PathVariable Long[] ids) {
        return toAjax(chatGroupService.deleteWithValidByIds(List.of(ids)));
    }

}
