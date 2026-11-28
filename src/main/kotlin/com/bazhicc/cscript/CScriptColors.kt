package com.bazhicc.cscript

import com.intellij.icons.AllIcons
import com.intellij.openapi.editor.DefaultLanguageHighlighterColors as Colors
import com.intellij.openapi.editor.colors.TextAttributesKey
import com.intellij.openapi.editor.colors.EditorColorsScheme
import com.intellij.openapi.fileTypes.SyntaxHighlighterFactory
import com.intellij.openapi.options.colors.AttributesDescriptor
import com.intellij.openapi.options.colors.ColorDescriptor
import com.intellij.openapi.options.colors.EditorHighlightingProvidingColorSettingsPage
import com.intellij.openapi.project.Project
import com.intellij.openapi.vfs.VirtualFile
import com.intellij.openapi.editor.ex.util.LexerEditorHighlighter

internal object CScriptColors {
    // Names/order match the official semantic_highlighting.ts legend. Custom
    // as_* tokens otherwise have no useful default mapping in Rider.
    val semantic = mapOf(
        "namespace" to CScriptSyntaxHighlighter.NAMESPACE_KEY,
        "template_base_type" to CScriptSyntaxHighlighter.TYPE_REF_KEY,
        "parameter" to CScriptSyntaxHighlighter.PARAMETER_KEY,
        "local_variable" to CScriptSyntaxHighlighter.LOCAL_VARIABLE_KEY,
        "member_variable" to CScriptSyntaxHighlighter.INSTANCE_FIELD_KEY,
        "member_accessor" to CScriptSyntaxHighlighter.INSTANCE_FIELD_KEY,
        "global_variable" to CScriptSyntaxHighlighter.GLOBAL_VARIABLE_KEY,
        "global_accessor" to CScriptSyntaxHighlighter.GLOBAL_VARIABLE_KEY,
        "member_function" to CScriptSyntaxHighlighter.MEMBER_FUNCTION_KEY,
        "global_function" to CScriptSyntaxHighlighter.FUNCTION_CALL_KEY,
        "unknown_error" to Colors.IDENTIFIER,
        "typename" to CScriptSyntaxHighlighter.CLASS_NAME_KEY,
        "typename_actor" to CScriptSyntaxHighlighter.UNREAL_TYPE_KEY,
        "typename_component" to CScriptSyntaxHighlighter.UNREAL_TYPE_KEY,
        "typename_struct" to CScriptCppColors.STRUCT,
        "typename_event" to CScriptCppColors.TYPEDEF,
        "typename_delegate" to CScriptCppColors.TYPEDEF,
        "typename_primitive" to CScriptCppColors.BUILTIN_TYPE,
        "access_specifier" to CScriptCppColors.KEYWORD,
        "typename_enum" to CScriptCppColors.ENUM,
        "enum_constant" to CScriptCppColors.ENUM_CONSTANT,
        "struct_member_variable" to CScriptCppColors.STRUCT_FIELD,
        "struct_member_accessor" to CScriptCppColors.STRUCT_FIELD,
        "overloaded_operator" to CScriptCppColors.OVERLOADED_OPERATOR,
    ).mapKeys { "as_${it.key}" }

    // The editor and preview share the native PSI lexer and Rider's C++ color keys.
    fun highlighter() = CScriptSyntaxHighlighter()
}

internal class CScriptSyntaxHighlighterFactory : SyntaxHighlighterFactory() {
    override fun getSyntaxHighlighter(project: Project?, virtualFile: VirtualFile?) = CScriptColors.highlighter()
}

internal class CScriptColorSettingsPage : EditorHighlightingProvidingColorSettingsPage {
    override fun getDisplayName() = "CScript"
    override fun getIcon() = AllIcons.FileTypes.AS
    override fun getHighlighter() = CScriptColors.highlighter()
    override fun createEditorHighlighter(scheme: EditorColorsScheme) = LexerEditorHighlighter(highlighter, scheme)
    override fun getDemoText() = """
        // Native syntax and LSP semantic colors follow Rider's C++ color scheme
        namespace <namespace>Gameplay</namespace> {
        int <global>GlobalCount</global> = 0;
        UCLASS(<metadata>Abstract</metadata>, <metadata>Meta</metadata> = (<metadata>DisplayName</metadata> = "Example"))
        class <as_typename_actor>ATestActor</as_typename_actor> : <type>AActor</type>
        {
            int <as_member_variable>Count</as_member_variable> = 0;
            UPROPERTY(<metadata>EditAnywhere</metadata>, <metadata>Category</metadata> = "Example")
            float <as_member_variable>Speed</as_member_variable> = 1.0f;
            UFUNCTION(<metadata>BlueprintOverride</metadata>)
            void <as_member_function>Tick</as_member_function>(float <as_parameter>DeltaTime</as_parameter>)
            {
                int <local>LocalCount</local> = <as_member_variable>Count</as_member_variable> + 1;
                <global>GlobalCount</global> += <local>LocalCount</local>;
                <as_member_variable>Count</as_member_variable>++;
                <as_global_function>Print</as_global_function>(f"Count: {<local>LocalCount</local>:04d}");
            }
        }
        enum <as_typename_enum>EMode</as_typename_enum> { <enum>Idle</enum>, <enum>Running</enum> }
        }
    """.trimIndent()
    override fun getAdditionalHighlightingTagToDescriptorMap() = CScriptColors.semantic + mapOf(
        "local" to CScriptSyntaxHighlighter.LOCAL_VARIABLE_KEY,
        "global" to CScriptSyntaxHighlighter.GLOBAL_VARIABLE_KEY,
        "namespace" to CScriptSyntaxHighlighter.NAMESPACE_KEY,
        "type" to CScriptSyntaxHighlighter.UNREAL_TYPE_KEY,
        "metadata" to CScriptSyntaxHighlighter.METADATA_SPECIFIER_KEY,
        "enum" to CScriptSyntaxHighlighter.ENUM_CONSTANT_KEY)
    override fun getAttributeDescriptors(): Array<AttributesDescriptor> =
        (CScriptSyntaxHighlighter.TOKEN_KEYS.values.flatMap { it.toList() }.map { it.externalName to it } +
            CScriptSyntaxHighlighter.SEMANTIC_KEYS.toList() + CScriptColors.semantic.toList())
            .distinctBy { it.second.externalName }
            .map { (name, key) -> AttributesDescriptor(name.removePrefix("ReSharper.CPP_").removePrefix("as_"), key) }
            .toTypedArray()
    override fun getColorDescriptors(): Array<ColorDescriptor> = emptyArray()
}
