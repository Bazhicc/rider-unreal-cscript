# CScript for Rider

CScript is a JetBrains Rider plugin for Unreal Engine scripting projects. It bundles this repository's adapted Hazelight 1.9.4 language server, so you do not need to install VS Code or configure a separate language-server checkout.

The Rider plugin is based on [aesirinteractive/rider-unreal-angelscript](https://github.com/aesirinteractive/rider-unreal-angelscript) at `bf2841c37a3e60326b3f1dde2a4418a3bff33e2f`.

Repository-owned classes, packages, filenames, UI, comments and documentation use **CScript**. Kotlin packages use `com.bazhicc.cscript` (including `.formatter`); language IDs, LSP methods, commands and syntax scopes use `cscript`. Script files retain the `.as` extension. The bundled client and server share this protocol; external server configurations must use a matching CScript server. VS Code discovery looks for `bazhicc.cscript-*` installations.

Third-party project names and links, actual Unreal symbols and asset paths, and historical build filenames paired with recorded hashes retain their original names. They identify external interfaces or existing evidence; see [the naming guide](docs/CSCRIPT_NAMING.md), [third-party sources](THIRD_PARTY_NOTICES.md) and the historical validation records.

Download the installable ZIP from the [latest GitHub release](https://github.com/Bazhicc/rider-unreal-cscript/releases/latest). See the [1.0.5 release notes](docs/releases/1.0.5.md) for fewer formatting passes and allocations, the [1.0.4 release notes](docs/releases/1.0.4.md) for faster control-flow formatting, the [1.0.3 release notes](docs/releases/1.0.3.md) for default access-label indentation, the [1.0.2 release notes](docs/releases/1.0.2.md) for the large-file formatting freeze fix, the [1.0.1 release notes](docs/releases/1.0.1.md) for syntax adaptation, and the [1.0.0 release notes](docs/releases/1.0.0.md) for the changes since `1.9.4-rider.29`.

## Features

- CScript file support, syntax and semantic highlighting, code structure, completion, hover, navigation, references, rename, code actions, folding, and Unreal compile diagnostics.
- Syntax and language services follow the modified CScript engine: standard operators and conversions, access labels, scoped enums, base initializers, static functions, dynamic delegate macros, C++ literals, `<=>`, and typed ranges. See [dialect coverage and validation](docs/SYNTAX_COVERAGE.md).
- Native and LSP highlighting reuse Rider's C++ color settings for Unreal macros and metadata, variables, parameters, types, enum constants, namespaces, and operators. Colors follow the active theme and your **Settings | Editor | Color Scheme | C++** customizations, including before the language server is ready.
- C++ color inheritance is available before the backend registers semantic keys. Struct fields, enum types and values, raw strings, escapes, and documentation comments retain their own C++ categories; resolved overloaded operators receive semantic operator colors.
- Debugging for a running Unreal Editor or game: breakpoints, stepping, call stack, variables, and expression evaluation.
- Navigation between CScript and indexed Unreal C++ declarations and bindings, plus C++ Find Usages results for CScript references.
- Unreal-aware types, overloads, containers, inheritance, aliases, macros, and included declarations.
- CScript-aware formatting through bundled Clang-Format, including protected syntax, selected ranges, Rider brace preferences, optional EditorConfig rules, and on-type formatting.
- Open a `.uproject` directory or a `Script` directory. Project and plugin `Script` roots are detected automatically.
- UE asset edits are saved only after the editor confirms that the change was applied.

The plugin uses a Kotlin lexer, parser, PSI, and debugger, Hazelight's TypeScript language server, and a small C# ReSharper backend for native C++ usage searches. It includes the adapted VS Code extension source in [`extension/`](extension/README.md).

Some features require an Unreal Editor with CScript enabled. C++ navigation and usage search also require the UE project to be indexed, with relevant headers and binding sources in scope. Rider's LSP capabilities define the supported feature set; the VS Code API browser and data-breakpoint UI are not included.

## Build

Requirements: Node.js 22+, JDK 21+, and .NET SDK 9+ (for `net9.0`). Gradle, the Rider SDK, and npm dependencies are downloaded automatically when needed. Users run the plugin on Rider's bundled runtimes.

```powershell
$env:JAVA_HOME = 'C:\Path\To\JDK'
.\gradlew.bat buildPlugin
```

To use an installed Rider SDK instead of downloading one:

```powershell
.\gradlew.bat buildPlugin '-PlocalPlatformPath=C:\Program Files\JetBrains\JetBrains Rider'
```

The installable ZIP is written to `build/distributions/CScript-<version>.zip`. The current version is `1.0.5`. The repository retains the three most recently successful, distinct plugin versions; failed builds do not replace them.

On Linux or macOS, use `./gradlew` (or `bash gradlew` if the checkout lacks the executable bit).

## Install and configure

1. In Rider, open **Settings | Plugins**, choose **Install Plugin from Disk**, and select the ZIP from `build/distributions/`. Restart Rider.
2. Disable any other CScript plugin that registers `.as` files or debugging. If the standalone **Clang-Format** plugin is installed, uninstall or disable it to prevent two formatters from handling the same file. Highlighting uses Rider's native lexer/PSI and color scheme system; **TextMate Bundles** is not required.
3. Open the Unreal project or its `Script` folder, then open an `.as` file.
4. In **Settings | Tools | CScript**, use the **Bundled** language server. Rider detects Node.js in common locations; if detection fails, set the full path to `node.exe`.
5. Configure formatting in **Settings | Tools | CScript Clang-Format**. The plugin bundles Clang-Format; you can override its executable or style file per project. The default CScript style is used when the project has no `.clang-format` file.
6. Make sure the connection address and port match Unreal. The default is `127.0.0.1:27099`; Unreal can use `-asdebugport=<port>` to select a port. Changing the setting restarts the language server; reconnect active debug sessions.
7. To debug, create a **CScript** Run/Debug Configuration, start Unreal Editor, then launch the configuration.

Use **Navigate | Declaration or Usages** for navigation (`Ctrl+B` in the default IntelliJ keymap). Stopping the debugger disconnects the debug session; it does not close Unreal Editor.

### C++ colors and native highlighting

CScript uses Rider's C++ color identities for both native highlighting and language-server semantic tokens. Change the active scheme or customize **Settings | Editor | Color Scheme | C++** to change CScript colors as well. There is no separate fixed CScript palette, and TextMate can remain disabled.

The supported categories include classes, structs, enums and enum values, functions and methods, class and struct members, local and global variables, parameters, namespaces, macros, Unreal reflection specifiers, and operators. Strings, raw strings, valid and invalid escapes, numbers, comments, and documentation commands also use the corresponding C++ categories. Resolved overloaded operators receive semantic highlighting when the language server is available.

Native highlighting works while the language server starts or is disconnected. C++ fallback relationships also resolve before Rider's backend registers its semantic keys, so functions, classes, and other symbols retain the scheme's intended colors. A C++ scheme may intentionally give variables or ordinary operators the default foreground; customizing those C++ entries changes their CScript appearance too.

### Bundled Clang-Format

Version 1.0.0 integrates the formatter into the main plugin and bundles Clang-Format 21.1.8. Use Rider's **Reformat Code** action for a file or selection, or enable on-type formatting in **Settings | Tools | CScript Clang-Format**. The formatter protects CScript-specific syntax and strings, handles Unicode offsets, and supports saved Rider C++ brace preferences and optional EditorConfig rules.

The nearest project `.clang-format` takes precedence over the bundled style unless you select an explicit style file. To attach references and pointers to the type, set these options in the project's style file:

```yaml
DerivePointerAlignment: false
PointerAlignment: Left
ReferenceAlignment: Left
```

For example, this produces `TMap<FOverloadValue, FNonPOD>& Target`. Commit the project's `.clang-format` if the whole team should share these rules.

## Release

Push a tag matching `pluginVersion` in `gradle.properties` to create a GitHub Release. CI builds and tests on Windows and Linux and runs Plugin Verifier on Linux before publishing the installable ZIP. Branch and pull-request builds validate changes but do not publish releases.

```powershell
git tag -a v1.0.1 -m "Release 1.0.1"
git push origin v1.0.1
```

Update and commit `pluginVersion` before tagging a new release. Release notes can be added under `docs/releases/`; otherwise GitHub generates them. Download the plugin ZIP from [GitHub Releases](https://github.com/Bazhicc/rider-unreal-cscript/releases), not the automatically generated source archive.

## Development and verification

```powershell
# Build and run the project checks
.\gradlew.bat check '-PlocalPlatformPath=C:\Program Files\JetBrains\JetBrains Rider'

# Include optional, read-only UE source regression checks
.\gradlew.bat test '-PlocalPlatformPath=C:\Program Files\JetBrains\JetBrains Rider' '-PtestEngineSource=C:\UE\Engine\Source'

# Audit accepted source in the modified engine project (expected-failure probes are reported separately)
.\gradlew.bat test '-PlocalPlatformPath=C:\Program Files\JetBrains\JetBrains Rider' '-PhotfixScriptRoot=F:\Projects\UE-Angelscript-Hotfix\XGame\Script'

# Check Rider API compatibility
.\gradlew.bat verifyPlugin '-PlocalPlatformPath=C:\Program Files\JetBrains\JetBrains Rider'

# Run the plugin in a Rider sandbox
.\gradlew.bat runIde '-PlocalPlatformPath=C:\Program Files\JetBrains\JetBrains Rider'

# Test the language server
npm --prefix language-server ci
npm --prefix language-server test

# Type-check both TypeScript projects without emitting files
npm run typecheck

# Build the VS Code extension and language server, including their type checks
npm run compile
```

The `check` task covers the Kotlin plugin and language-server integration. Both TypeScript projects pin TypeScript 5.9.3 and Node.js 22 type declarations; each npm build runs `tsc --noEmit` first, including the server build invoked by Gradle. CI also builds and type-checks the VS Code extension. `testNativeBackend` runs the focused C++ usage-search tests. After changing the shared PEG grammar, regenerate the TypeScript parser with `npm --prefix language-server run generate:grammar`.

The declared Rider compatibility range is `261.25134` through `261.*`; CI uses Rider 2026.1.3. A passing automated check does not replace hands-on validation in Rider and Unreal. In particular, debugging behavior and navigation results in a real UE project still need in-editor verification.

## Project layout

| Path | Contents |
| --- | --- |
| `src/main/kotlin/` | Kotlin lexer, parser, PSI, Rider integration, LSP, debugger, and formatter |
| `src/main/resources/` | Plugin registration and formatter styles |
| `src/test/` | Kotlin tests and parser migration baselines |
| `language-server/` | Hazelight TypeScript language server and integration tests |
| `backend/` | C# ReSharper C++ usage-search extension |
| `extension/` | Adapted VS Code extension |
| `docs/` | Implementation notes, validation records, and release notes |
| `build/distributions/` | Installable Rider plugin ZIPs |

Third-party sources and licenses are listed in [`THIRD_PARTY_NOTICES.md`](THIRD_PARTY_NOTICES.md). The original Hazelight MIT license is preserved in [`LICENSE`](LICENSE).
