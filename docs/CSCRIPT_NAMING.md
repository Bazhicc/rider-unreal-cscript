# CScript 命名说明

仓库自有实现、注释、界面和说明统一使用 **CScript**。机器标识按所属平台的惯例使用 `CScript`、`cscript` 或 `CSCRIPT`。

| 范围 | 统一标识 |
| --- | --- |
| Rider 插件、设置页和调试配置 | `CScript` |
| 插件 ID | `com.bazhicc.unreal.cscript` |
| Kotlin 包及目录 | `com.bazhicc.cscript`、`com.bazhicc.cscript.formatter`，以及其 `psi` 子包 |
| Kotlin 类和同名文件 | `CScriptLanguage`、`CScriptLexer`、`CScriptParser`、`CScriptLspServerSupportProvider` 等 |
| TypeScript 脚本类型及调试器 | `CScriptModule`、`CScriptScope`、`CScriptDebugSession` 等 |
| TypeScript 解析入口 | `language-server/src/cscript_parser.ts` |
| PEG 语法及生成文件 | `language-server/pegjs/cscript.pegjs`、`cscript.js` |
| VS Code 语言 ID 和语法作用域 | `cscript`、`cscript_snippet`、`source.cscript` |
| LSP 扩展请求、通知和命令 | `cscript/...`、`cscript.*` |
| LSP 初始化配置和能力 | `unrealCScript`、`cscriptCppSymbol`、`cscriptNavigation`、`cscriptNativeReferences` |
| VS Code 设置节 | `CScript` |
| VS Code 扩展自动发现 | `bazhicc.cscript-*` |
| C# 命名空间和后端程序集 | `ReSharperPlugin.CScript`、`ReSharperPlugin.CScript.dll` |
| 后端工程及测试程序集 | `backend/CScript.Rider.csproj`、`CScript.Backend.Tests.dll` |
| 安装包 | `build/distributions/CScript-<version>.zip` |

Rider 注册、实现类、测试、解析快照、语言服务器和 VS Code 客户端同步使用上述名称。脚本文件继续使用 `.as` 扩展名；使用自定义语言服务器时，需要选择采用相同 CScript 协议的版本。

从其他插件 ID 切换到 CScript 后，应在 CScript 设置页重新配置，并使用 CScript 类型创建调试配置。VS Code 的语言覆盖、命令或调试配置也应采用上述新标识。

第三方来源链接、版权和许可证保留真实名称。UE 的实际 C++ 接口、模块和资源路径属于外部契约，例如 `FAngelscriptBinds` 和 `/Script/AngelscriptAssets`，继续按引擎提供的名称匹配。标准语法树术语 `AST` 也保持其原有含义。

历史验证文档中，已经记录哈希的安装包和历史日志路径保留当时名称，避免将历史证据错误地归属于新构建；相应文档开头已说明这一点。当前安装和构建说明使用 CScript。

## 命名迁移时的编译验证

后续引擎语法适配及当前构建验证见 [语法覆盖记录](SYNTAX_COVERAGE.md)。下列测试数量和日志属于命名及 TypeScript 依赖修复阶段。

2026-11-28，在 Windows、Rider 2026.1.5.2（`RD-261.27258.81`）环境执行：

```powershell
$env:JAVA_HOME = 'D:\Program Files\JetBrains\JetBrains Rider\jbr'
.\gradlew.bat check buildPlugin verifyPluginStructure verifyPlugin '-PlocalPlatformPath=D:\Program Files\JetBrains\JetBrains Rider' --offline --console=plain
```

- 完整构建成功，Kotlin 与 C# 后端编译通过，插件安装包与结构检查通过。
- 166 项 JVM 用例中，159 项通过、7 项可选 UE 源码用例跳过，0 失败、0 错误；9 项语言服务器测试和原生后端专项检查全部通过。
- Plugin Verifier 返回 `Compatible`，记录 73 处弃用 API 使用和 13 处实验 API 使用提示。
- VS Code 扩展的 `node esbuild.js --production` 构建通过。当时的 PEG 语法重新生成后，忽略换行符差异的内容完全一致；后续语法适配已更新该语法。
- 安装包中的 403 个 JVM 实现类无旧类名和包名；31 个注册类均存在。内嵌语言服务器和后端 DLL 与本次构建结果的哈希一致。
- 命名检查未发现仓库自有文件路径、包声明或实现中遗漏的旧名称。

两个 TypeScript 项目已统一固定为 TypeScript `5.9.3` 和 `@types/node` `22.20.7`，后者对应项目支持的 Node.js 22 基线。扩展的 Node 类型声明归入开发依赖，语言服务器显式声明相同版本，锁文件同步更新。

扩展与语言服务器的 `tsc --noEmit` 检查均通过。语言服务器的回调参数、递归返回值、前驱元素类型、原生候选符号及 Glob 选项类型也已修正。保留既有类型检查设置；每次 npm 构建先执行类型检查，CI 另外覆盖扩展端构建。可在仓库根目录运行：

```powershell
npm run typecheck
npm run compile
```

详细记录：`build/cscript-typescript-final-validation.log`、`build/cscript-typescript-check.log`、`build/cscript-typescript-compile.log`、`build/cscript-extension-typecheck.log`、`build/cscript-server-typecheck.log`、`build/cscript-naming-audit.json`、`build/cscript-package-audit.json`。构建产物为 `build/distributions/CScript-1.0.1.zip`；当前只保留一个成功插件版本，符合最近三个不同成功版本的保留规则。未进行真实 Rider/Unreal 交互验证。
