---
layout: home
title: 技术文档
hero:
  name: JoeableFramework
  text: 技术文档
  tagline: 选择需要的 Starter，运行 ECWMS，再沿着一个真实功能完成前后端开发。
  actions:
    - theme: brand
      text: 快速开始
      link: /framework/getting-started/
    - theme: alt
      text: 开发第一个管理功能
      link: /framework/getting-started/feature
features:
  - title: 接入后端框架
    details: 从标准响应和分页开始，按需引入数据库访问、认证、缓存和文件存储。
    link: /framework/getting-started/starter
    linkText: 选择依赖
  - title: 开发管理页面
    details: 启动前端工作区，使用布局、表格、字典和图标构建页面。
    link: /framework/frontend/architecture/
    linkText: 准备开发环境
  - title: 设计访问权限
    details: 用用户、组织、角色和身份解释菜单、按钮与数据范围的关系。
    link: /admin/architecture/access
    linkText: 理解授权流程
  - title: 部署 ECWMS
    details: 组装前端和 Website，准备数据库与 Redis，核对登录和接口响应。
    link: /ecwms/deployment/
    linkText: 构建与运行
---

## 按问题查阅

| 我想了解 | 阅读入口 |
| --- | --- |
| 一次用户查询经过哪些模块 | [整体架构](./framework/architecture/index.md) · [Admin 数据模型](./admin/architecture/data-model.md) |
| 接口返回了 HTTP 200，业务是否成功 | [标准响应](./framework/backend/core/index.md#标准响应) · [业务状态码](./framework/backend/core/result-codes.md) |
| 如何只修改一个字段 | [数据写入与并发控制](./framework/backend/mybatis-plus/write.md) |
| 如何在本机运行整套应用 | [Docker 部署与运维](./ecwms/deployment/docker.md) · [开发联调](./ecwms/development/index.md) |
| 如何预览和维护本站 | [文档工程维护](./framework/getting-started/documentation.md) |
