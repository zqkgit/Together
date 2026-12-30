// 开发环境兜底迁移：按当前 Sequelize 模型对齐表结构（补缺失表/列）
// 用于全新 docker compose 初始化时，迁移与模型定义存在漂移的场景
module.exports = {
  async up() {
    if (process.env.NODE_ENV === "production") return;
    const { sequelize } = require("../models");
    await sequelize.sync({ alter: true });
  },

  async down() {
    // 结构对齐为幂等补齐，不做回滚
  }
};
