// 未注册手机号也应能发送验证码（authStore.sendCode 有 is_new_user 分支）
// 移除 auth_verification_codes.phone -> users.phone 的错误外键约束
module.exports = {
  async up(queryInterface) {
    const [rows] = await queryInterface.sequelize.query(
      `SELECT CONSTRAINT_NAME FROM INFORMATION_SCHEMA.KEY_COLUMN_USAGE
       WHERE TABLE_SCHEMA = DATABASE()
         AND TABLE_NAME = 'auth_verification_codes'
         AND COLUMN_NAME = 'phone'
         AND REFERENCED_TABLE_NAME IS NOT NULL`
    );
    for (const row of rows) {
      await queryInterface.sequelize.query(
        `ALTER TABLE \`auth_verification_codes\` DROP FOREIGN KEY \`${row.CONSTRAINT_NAME}\``
      );
    }
  },

  async down() {
    // 该外键为错误约束，不做恢复
  }
};
