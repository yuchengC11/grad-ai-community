// 统一密码规则：6-12 位，且必须同时包含大写字母、小写字母和数字
export const PASSWORD_PATTERN = /^(?=.*[0-9])(?=.*[a-z])(?=.*[A-Z]).{6,12}$/
export const PASSWORD_RULE_TEXT = '密码需为 6-12 位，且同时包含大写字母、小写字母和数字'

// Element Plus 表单校验规则片段，供注册/改密/找回密码复用
export const passwordValidator = {
  validator: (rule, value, callback) => {
    if (!value) {
      callback(new Error('请输入密码'))
    } else if (!PASSWORD_PATTERN.test(value)) {
      callback(new Error(PASSWORD_RULE_TEXT))
    } else {
      callback()
    }
  },
  trigger: 'blur'
}
