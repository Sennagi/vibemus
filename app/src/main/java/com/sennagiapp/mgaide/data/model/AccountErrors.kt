package com.sennagiapp.mgaide.data.model

/**
 * 「账号或密码为空」的错误标记（2026-12-12）。
 *
 * 用户口径：空字段提交时不再在表单下面显示「请填写账号与密码」，改成把对应输入框
 * 亮红框。所以这条错误要能被登录表单认出来并**跳过文字渲染** ——
 * 真正的红框由表单自己按字段判空驱动，不依赖错误文案。
 *
 * 放 `data.model` 而不是 UI 层：产出方是 `viewmodel/account/MusicAccountSession`，
 * 业务层不许反向依赖 `ui`（`tools/check_architecture.py` 规则 2）。用不可见字符
 * 当哨兵值，正常错误文案不可能撞上。
 */
const val BlankFieldsError = "\u0000blank-fields"
