# 发布指南

在运行 `publish-maven.sh` 前，请先配置 Maven 凭据：

```bash
export mavenUserName='你的账号'
export mavenPassword='你的密码'
```

## 发布命令示例

```bash
# 发布到外网仓库
bash publish-maven.sh -k open -v 1.4.1 -c true

# 发布到内网仓库
bash publish-maven.sh -k internal -v 1.4.1 -c true
```

## 本地开发发布

```bash
./publish-maven.sh -l true
```

## 注意事项

- 请确保 `-v` 传入的版本号与发版计划一致。
- 使用 `-k open` 发布外网，使用 `-k internal` 发布内网。
- 请通过环境变量保存凭据，避免在脚本中硬编码敏感信息。
