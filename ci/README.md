# GitHub Actions 工作流

这两个文件是标准 GitHub Actions 工作流，**最终应该放在 `.github/workflows/` 下**才能生效。

## 为什么不在 `.github/workflows/`

本仓库是通过 GitHub App 的 API 写入的，而该 App **没有 `.github/workflows/` 的写权限**：
Contents API（`PUT /contents/...`）与 Git Data API（`POST /git/trees`）都会被 GitHub 以
`403 Resource not accessible by integration` 拒绝——两条路都试过了。

## 启用方式（二选一）

**A. 网页拖拽（最快，约 30 秒）**

1. 打开仓库 → 新建 `.github/workflows/` 目录
2. 把 `build.yml`、`release.yml` 原样上传进去

**B. 给 GitHub App 补上 `workflows` 权限**

在 MCode 的连接设置里给 GitHub App 勾选 `workflows` 权限，之后由助手把这两个文件
推到 `.github/workflows/`，无需手工操作。

## 两个工作流

| 文件 | 触发 | 作用 |
| --- | --- | --- |
| `build.yml` | push / PR / 手动 | JDK 25 + Gradle 9.8.2 构建，jar 作为 artifact 上传 |
| `release.yml` | 打 `v*` tag / 手动 | 构建并发布 GitHub Release，自动附上 jar |

两个工作流都会先跑 `python3 tools/make_textures.py` 生成贴图（仓库不保存二进制贴图）。
