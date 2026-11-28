# CScript 引擎语法适配与验证

适配日期：2026-11-28。依据 `F:/Projects/UE-Angelscript-Hotfix` 当前工作区中的语言规范和实现，未修改该外部工程。

语言规范的唯一来源为引擎内的 `Engine/Plugins/Angelscript/Docs/ATC/LanguageAndCodeGeneration.md`。本文件记录编辑器覆盖和验证结果。参考实现包括 `ThirdParty/source/as_parser.cpp`、`as_tokenizer.cpp`、`as_compiler.cpp`、预处理器和 `Private/Binds/` 中的实际注册。

取证时该工程 HEAD 为 `578d4289a06f10dd458831abf9dee435a93a6d10`，规范、解析器和预处理器还包含未提交修改，因此适配依据包含工作区内容。规范文件 SHA-256 为 `305a9b7028927f508332fbf711da029cd7c1fcd7c8cc4b4fc50ae4076dd80bcc`。

## 本轮覆盖

| 范围 | 编辑器适配 |
| --- | --- |
| 声明 | `static` 全局/命名空间函数、`virtual`、`override`、`final`、`= delete`、可省略参数名的声明 |
| 类型与访问 | `: public Base`、`public:`/`protected:`/`private:`、class 默认私有及 struct 默认公有、`using Super = Base`、构造函数头部基类初始化、`enum class E : uint8` |
| 运算符 | 标准成员/非成员 `operator`、转换函数及 `explicit`、调用/下标/前后置运算符、比较改写和 `<=>`；C++ 运算符优先级及位置参数中的赋值表达式 |
| 字面量 | C++ 整数进制和 `u`/`ll`/`ull` 后缀、浮点后缀、独立 `char`、`L'…'`、`TEXT('…')`、`L"…"`、`R"delim(…)delim"`、`LR"(…)"`、相邻字符串和 `sizeof` |
| UE 预处理 | 原有 UCLASS/UPROPERTY/UFUNCTION、条件编译、共用函数体的备选函数头、`DECLARE_DYNAMIC_DELEGATE` 与返回值/参数变体、动态多播委托宏 |
| 类型推导 | 运算符声明、默认参数、删除候选及显式转换标记、`std` 比较类别、begin/dereference 范围、TArray/TSet 元素、TMap 的 `TPair<K,V>` |
| 导航与高亮 | 运算符身份与源码范围、C++ 运算符绑定的实现定位、离线范围接收者推导、原始字符串中的符号保护、Rider 和 TextMate 新字面量高亮 |
| 补全与格式化 | 位置参数补全、static/访问标签建议、隐藏过时的源代码类型建议；实际内置 Clang-Format 的新语法、Unicode 和字面量内容保留验证 |

脚本中的 `opAdd`、`opCmp` 等按普通方法处理；原生绑定中的内部 `op*` 名称继续用于查找实际注册。命名参数、旧 `local`/`mixin` 修饰符和虚拟属性不再作为补全建议。`Value = 1` 在调用中按赋值表达式处理。`**` 可形成乘法加解引用，不作为幂运算。

`char` 独立于 `int8`/`uint8`。本次 Win64 引擎中宽字符存储推导为 `uint16`，字符串字面量 `sizeof` 的类型为 `uint64`；没有将源代码 `TCHAR` 或 `wchar_t` 作为新类型加入。原生数据库中的 float32/float64 元数据别名仍可解析，但补全建议使用 float/double。

## 验证方法

固定回归由 `CScriptHotfixSyntaxTest`、`CScriptNativeSourceResolverTest` 和 `language-server/test/hotfix-syntax.test.cjs` 覆盖。旧解析快照继续检查迁移代码及输入被逐字符截断时的源码保留和错误恢复；快照更新后会在关闭更新开关的完整检查中再次比对。

```powershell
$env:JAVA_HOME = 'D:\Program Files\JetBrains\JetBrains Rider\jbr'
npm run typecheck
npm run compile
.\gradlew.bat check buildPlugin verifyPluginStructure verifyPlugin '-PlocalPlatformPath=D:\Program Files\JetBrains\JetBrains Rider' '-PtestEngineSource=F:\Projects\UE-Angelscript-Hotfix\Engine\Source' '-PhotfixScriptRoot=F:\Projects\UE-Angelscript-Hotfix\XGame\Script' --offline --console=plain
```

`-PhotfixScriptRoot` 递归读取 `.as` 文件，按引擎探针的 `// @case 名称 | 预期退出码 | …` 标记，将退出码为 1 的预期失败输入单独计数。只在内存中用等长空白替换这些块，保留换行、预处理结构和其他全部源码；不修改外部脚本。没有标记的文件不作排除。

原有 `-PtestScriptRoot` 严格审计仍保留，它不排除任何输入。包含负向编译探针的原始目录不能用严格审计结果声称全部输入合法。预期失败也可能属于编译语义错误，插件无需为它们全部产生 PSI 语法错误。

## 当前结果

- 108 个实际脚本的合法输入审计：28 个预期失败探针另计，剩余源码 0 条 PSI 语法错误。初始严格审计曾有 3658 条诊断，不能将该原始数量与过滤后的数量直接视为同一口径。
- 180 项 JVM 测试及 18 项语言服务测试全部通过，0 失败、0 错误、0 跳过；包含 7 项可选 UE 源码检查、真实 Clang-Format 回归及原生后端专项检查。
- 安装包哈希和 Plugin Verifier 结果见 `docs/marketplace/submission.json` 的 `validation` 记录。
- 语料报告：`build/syntax-audit/Script.accepted.summary.txt`；早期严格审计：`build/cscript-hotfix-syntax-before-summary.txt`。
- 后续大文件格式化修复及当前验证见 [1.0.2 记录](releases/1.0.2.md)，完整检查日志为 `build/cscript-freeze-final-validation.log`。
- 语法适配阶段的完整日志：`build/cscript-hotfix-final-validation.log`（前一轮为 `build/cscript-hotfix-full-validation.log`）；TypeScript 检查和编译日志：`build/cscript-hotfix-typecheck.log`、`build/cscript-hotfix-compile.log`；安装包审计：`build/cscript-package-audit.json`。

## 验证边界

原生 PSI 对未完成输入及部分旧拼写保持容错，以便编辑和恢复；它不替代引擎的语义诊断。语言服务的重载选择按已知声明推导编辑提示，完整的 C++ 转换排序、借用生命周期、constexpr 求值、预处理配置选择和代码生成仍由该引擎负责。条件分支在编辑器中保留，不模拟整个 C++ 预处理器。

本轮验证包含模拟 UE 协议的 LSP 集成测试和只读 UE 源码导航测试，未启动真实 Rider/UE 会话，也未重新编译外部 Unreal 引擎或运行其游戏测试。引擎规范中明确未支持的 C++ 功能（例如 `= default`）没有作为合法脚本功能加入。
