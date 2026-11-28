package com.bazhicc.cscript

import com.bazhicc.cscript.CScriptSyntaxHighlighter.Companion.TOKEN_KEYS
import com.intellij.icons.AllIcons
import com.intellij.lexer.Lexer
import com.intellij.lexer.FlexAdapter
import com.intellij.lexer.LayeredLexer
import com.intellij.lexer.LexerBase
import com.intellij.lexer.MergingLexerAdapter
import com.intellij.lexer.StringLiteralLexer
import com.intellij.psi.StringEscapesTokenTypes
import com.intellij.psi.tree.TokenSet
import com.intellij.openapi.editor.DefaultLanguageHighlighterColors
import com.intellij.openapi.editor.HighlighterColors
import com.intellij.openapi.editor.colors.TextAttributesKey
import com.intellij.openapi.editor.colors.TextAttributesKey.createTextAttributesKey
import com.intellij.openapi.fileTypes.SyntaxHighlighter
import com.intellij.openapi.fileTypes.SyntaxHighlighterBase
import com.intellij.openapi.fileTypes.SyntaxHighlighterFactory
import com.intellij.openapi.project.Project
import com.intellij.openapi.vfs.VirtualFile
import com.intellij.psi.TokenType
import com.intellij.psi.tree.IElementType
import com.intellij.openapi.options.colors.AttributesDescriptor
import com.intellij.openapi.options.colors.ColorDescriptor
import com.intellij.openapi.options.colors.ColorSettingsPage
import com.intellij.util.containers.stream
import javax.swing.Icon


class CScriptSyntaxHighlighter : SyntaxHighlighterBase() {
    override fun getHighlightingLexer(): Lexer {
        // These names remain identifiers in PSI for contextual parsing, but have
        // dedicated lexical colors in the editor, including while code is incomplete.
        val mapped = object : FlexAdapter(CScriptLexer()) {
            private var documentationBlock = false
            private fun startsDocumentationBlock() = tokenStart + 2 < bufferEnd &&
                bufferSequence[tokenStart] == '/' && bufferSequence[tokenStart + 1] == '*' &&
                bufferSequence[tokenStart + 2] in "*!"
            override fun start(buffer: CharSequence, startOffset: Int, endOffset: Int, initialState: Int) {
                documentationBlock = initialState and DOC_STATE != 0
                super.start(buffer, startOffset, endOffset, initialState and DOC_STATE.inv())
            }
            override fun getState() = super.getState() or if (documentationBlock) DOC_STATE else 0
            override fun advance() {
                if (super.getTokenType() == CScriptTypes.COMMENT) {
                    val text = bufferSequence.subSequence(tokenStart, tokenEnd).toString()
                    if (startsDocumentationBlock()) documentationBlock = true
                    if (text.endsWith("*/")) documentationBlock = false
                }
                super.advance()
            }
            override fun getTokenType(): IElementType? {
                val type = super.getTokenType()
                if (type == null) return null
                val text = bufferSequence.subSequence(tokenStart, tokenEnd).toString()
                if (type == CScriptTypes.COMMENT) {
                    if (documentationBlock || startsDocumentationBlock() ||
                        text.startsWith("///") || text.startsWith("//!")) return DOC_COMMENT_TOKEN
                    if (text.startsWith("/*") || super.getState() == CScriptLexer.IN_BLOCK_COMMENT)
                        return BLOCK_COMMENT_TOKEN
                }
                if (type == CScriptTypes.STRING_LITERAL &&
                    (super.getState() == CScriptLexer.IN_RAW_STRING || text.startsWith("\"\"\"") ||
                        text.startsWith("R\"") || text.startsWith("LR\""))) return RAW_STRING_TOKEN
                if (type == CScriptTypes.NUMBER_LITERAL && !text.startsWith("0x", true) &&
                    ('.' in text || 'e' in text.lowercase() || text.lastOrNull()?.lowercaseChar() in listOf('f', 'd')))
                    return FLOAT_TOKEN
                if (type != CScriptTypes.IDENTIFIER) return type
                return when (text) {
                    "this", "Super" -> CScriptTypes.SUPER
                    "Cast" -> CScriptTokens.KEYWORD
                    "operator", "virtual", "using", "delete", "sizeof" -> CScriptTokens.KEYWORD
                    "char" -> CScriptTypes.INT8_KW
                    "float32", "float64" -> CScriptTypes.FLOAT_KW
                    "UMETA" -> CScriptTypes.UENUM_KW
                    else -> type
                }
            }
        }
        // The PSI lexer emits string fragments. Merge them before applying the
        // platform escape lexer, so a multi-character escape is colored as one range.
        val layered = LayeredLexer(MergingLexerAdapter(mapped, TokenSet.create(
            CScriptTypes.STRING_LITERAL, CScriptTypes.FSTRING_TEXT, RAW_STRING_TOKEN, DOC_COMMENT_TOKEN)))
        for (type in listOf(CScriptTypes.STRING_LITERAL, CScriptTypes.FSTRING_TEXT))
            layered.registerSelfStoppingLayer(
                StringLiteralLexer(StringLiteralLexer.NO_QUOTE_CHAR, type, true, "av?", true, true),
                arrayOf(type), emptyArray())
        layered.registerSelfStoppingLayer(DocumentationLexer(), arrayOf(DOC_COMMENT_TOKEN), emptyArray())
        return layered
    }

    public override fun getTokenHighlights(tokenType: IElementType): Array<TextAttributesKey> {
        if (tokenType == TokenType.BAD_CHARACTER) return BAD_CHAR_KEYS
        return TOKEN_KEYS[tokenType] ?: EMPTY_KEYS
    }

    companion object {
        private const val DOC_STATE = 256
        private val BLOCK_COMMENT_TOKEN = CScriptTokenType("BLOCK_COMMENT_HIGHLIGHT")
        private val RAW_STRING_TOKEN = CScriptTokenType("RAW_STRING_HIGHLIGHT")
        private val DOC_COMMENT_TOKEN = CScriptTokenType("DOC_COMMENT_HIGHLIGHT")
        private val DOC_COMMAND_TOKEN = CScriptTokenType("DOC_COMMAND_HIGHLIGHT")
        private val FLOAT_TOKEN = CScriptTokenType("FLOAT_HIGHLIGHT")
        private val BAD_CHARACTER: TextAttributesKey =
            createTextAttributesKey("CSCRIPT_BAD_CHARACTER", HighlighterColors.BAD_CHARACTER)

        private val COMMENT: TextAttributesKey =
            CScriptCppColors.LINE_COMMENT

        private fun uniqueKey(typeName: String, fallback: TextAttributesKey): Array<TextAttributesKey> {
            return arrayOf(when (typeName) {
                "IF", "ELSE", "FOR", "WHILE", "SWITCH_KW", "CASE_KW", "DEFAULT_KW", "DO_KW" -> CScriptCppColors.CONTROL_FLOW
                "BREAK", "CONTINUE", "RETURN" -> CScriptCppColors.CONTROL_TRANSFER
                "VOID_KW", "INT_KW", "INT8_KW", "INT16_KW", "INT32_KW", "INT64_KW",
                "UINT_KW", "UINT8_KW", "UINT16_KW", "UINT32_KW", "UINT64_KW", "FLOAT_KW", "DOUBLE_KW", "BOOL_KW" -> CScriptCppColors.BUILTIN_TYPE
                "SUPER" -> CScriptCppColors.THIS
                else -> fallback
            })
        }

        private val PREPROCESSOR: TextAttributesKey =
            CScriptCppColors.DIRECTIVE

        val OPERATION_SIGN_KEY: TextAttributesKey =
            CScriptCppColors.OPERATOR
        val METADATA_KEY: TextAttributesKey =
            CScriptCppColors.MACRO
        val METADATA_SPECIFIER_KEY: TextAttributesKey = CScriptCppColors.REFLECTION_SPECIFIER
        val MEMBER_FUNCTION_KEY: TextAttributesKey = CScriptCppColors.METHOD

        private val BAD_CHAR_KEYS = arrayOf<TextAttributesKey>(BAD_CHARACTER)
        private val COMMENT_KEYS = arrayOf<TextAttributesKey>(COMMENT)
        private val PREPROCESSOR_KEYS = arrayOf<TextAttributesKey>(PREPROCESSOR)
        private val EMPTY_KEYS = emptyArray<TextAttributesKey>()

        // Lexer-level token highlighting (token types only — no PSI node types here)
        public val TOKEN_KEYS: Map<IElementType, Array<TextAttributesKey>> = mapOf(
            RAW_STRING_TOKEN to arrayOf(CScriptCppColors.RAW_STRING),
            DOC_COMMENT_TOKEN to arrayOf(CScriptCppColors.DOC_COMMENT),
            DOC_COMMAND_TOKEN to arrayOf(CScriptCppColors.DOC_COMMAND),
            StringEscapesTokenTypes.VALID_STRING_ESCAPE_TOKEN to arrayOf(CScriptCppColors.VALID_ESCAPE),
            StringEscapesTokenTypes.INVALID_CHARACTER_ESCAPE_TOKEN to arrayOf(CScriptCppColors.INVALID_ESCAPE),
            StringEscapesTokenTypes.INVALID_UNICODE_ESCAPE_TOKEN to arrayOf(CScriptCppColors.INVALID_ESCAPE),
            BLOCK_COMMENT_TOKEN to arrayOf(CScriptCppColors.BLOCK_COMMENT),
            FLOAT_TOKEN to arrayOf(CScriptCppColors.FLOAT),
            CScriptTokens.KEYWORD to arrayOf(CScriptCppColors.KEYWORD),
            CScriptTypes.IDENTIFIER to uniqueKey("IDENTIFIER", DefaultLanguageHighlighterColors.IDENTIFIER),
            CScriptTypes.NUMBER_LITERAL to uniqueKey("NUMBER_LITERAL", CScriptCppColors.INTEGER),
            CScriptTypes.STRING_LITERAL to uniqueKey("STRING_LITERAL", CScriptCppColors.STRING),
            CScriptTypes.FSTRING_START to uniqueKey("FSTRING_START", CScriptCppColors.STRING),
            CScriptTypes.FSTRING_END to uniqueKey("FSTRING_END", CScriptCppColors.STRING),
            CScriptTypes.FSTRING_TEXT to uniqueKey("FSTRING_TEXT", CScriptCppColors.STRING),
            CScriptTypes.FSTRING_LBRACE to uniqueKey("FSTRING_LBRACE", CScriptCppColors.BRACES),
            CScriptTypes.FSTRING_RBRACE to uniqueKey("FSTRING_RBRACE", CScriptCppColors.BRACES),
            CScriptTypes.FSTRING_COLON to uniqueKey("FSTRING_COLON", CScriptCppColors.STRING),
            CScriptTypes.FSTRING_FORMAT_TEXT to uniqueKey("FSTRING_FORMAT_TEXT", CScriptCppColors.STRING),
            CScriptTypes.BOOL_LITERAL to uniqueKey("BOOL_LITERAL", CScriptCppColors.KEYWORD),
            CScriptTypes.NULLPTR_KW to uniqueKey("NULLPTR_KW", CScriptCppColors.KEYWORD),
            CScriptTypes.COMMENT to COMMENT_KEYS,
            // Control flow
            CScriptTypes.BREAK to uniqueKey("BREAK", CScriptCppColors.KEYWORD),
            CScriptTypes.CONTINUE to uniqueKey("CONTINUE", CScriptCppColors.KEYWORD),
            CScriptTypes.ELSE to uniqueKey("ELSE", CScriptCppColors.KEYWORD),
            CScriptTypes.FOR to uniqueKey("FOR", CScriptCppColors.KEYWORD),
            CScriptTypes.IF to uniqueKey("IF", CScriptCppColors.KEYWORD),
            CScriptTypes.RETURN to uniqueKey("RETURN", CScriptCppColors.KEYWORD),
            CScriptTypes.WHILE to uniqueKey("WHILE", CScriptCppColors.KEYWORD),
            CScriptTypes.SWITCH_KW to uniqueKey("SWITCH_KW", CScriptCppColors.KEYWORD),
            CScriptTypes.CASE_KW to uniqueKey("CASE_KW", CScriptCppColors.KEYWORD),
            CScriptTypes.DEFAULT_KW to uniqueKey("DEFAULT_KW", CScriptCppColors.KEYWORD),
            CScriptTypes.DO_KW to uniqueKey("DO_KW", CScriptCppColors.KEYWORD),
            // Declaration keywords
            CScriptTypes.CONST to uniqueKey("CONST", CScriptCppColors.KEYWORD),
            CScriptTypes.ENUM to uniqueKey("ENUM", CScriptCppColors.KEYWORD),
            CScriptTypes.PUBLIC to uniqueKey("PUBLIC", CScriptCppColors.KEYWORD),
            CScriptTypes.STATIC to uniqueKey("STATIC", CScriptCppColors.KEYWORD),
            CScriptTypes.STRUCT to uniqueKey("STRUCT", CScriptCppColors.KEYWORD),
            CScriptTypes.CLASS to uniqueKey("CLASS", CScriptCppColors.KEYWORD),
            CScriptTypes.SUPER to uniqueKey("SUPER", CScriptCppColors.KEYWORD),
            CScriptTypes.TYPEDEF_KW to uniqueKey("TYPEDEF_KW", CScriptCppColors.KEYWORD),
            CScriptTypes.NAMESPACE_KW to uniqueKey("NAMESPACE_KW", CScriptCppColors.KEYWORD),
            CScriptTypes.EVENT_KW to uniqueKey("EVENT_KW", CScriptCppColors.KEYWORD),
            CScriptTypes.DELEGATE_KW to uniqueKey("DELEGATE_KW", CScriptCppColors.KEYWORD),
            CScriptTypes.MIXIN_KW to uniqueKey("MIXIN_KW", CScriptCppColors.KEYWORD),
            CScriptTypes.LOCAL_KW to uniqueKey("LOCAL_KW", CScriptCppColors.KEYWORD),
            CScriptTypes.ASSET_KW to uniqueKey("ASSET_KW", CScriptCppColors.KEYWORD),
            CScriptTypes.OF_KW to uniqueKey("OF_KW", CScriptCppColors.KEYWORD),
            CScriptTypes.SHARED_KW to uniqueKey("SHARED_KW", CScriptCppColors.KEYWORD),
            CScriptTypes.EXTERNAL_KW to uniqueKey("EXTERNAL_KW", CScriptCppColors.KEYWORD),
            CScriptTypes.PRIVATE_KW to uniqueKey("PRIVATE_KW", CScriptCppColors.KEYWORD),
            CScriptTypes.PROTECTED_KW to uniqueKey("PROTECTED_KW", CScriptCppColors.KEYWORD),
            CScriptTypes.OVERRIDE_KW to uniqueKey("OVERRIDE_KW", CScriptCppColors.KEYWORD),
            CScriptTypes.FINAL_KW to uniqueKey("FINAL_KW", CScriptCppColors.KEYWORD),
            CScriptTypes.EXPLICIT_KW to uniqueKey("EXPLICIT_KW", CScriptCppColors.KEYWORD),
            CScriptTypes.PROPERTY_KW to uniqueKey("PROPERTY_KW", CScriptCppColors.KEYWORD),
            // Type modifier keywords
            CScriptTypes.IN to uniqueKey("IN", CScriptCppColors.KEYWORD),
            CScriptTypes.OUT to uniqueKey("OUT", CScriptCppColors.KEYWORD),
            CScriptTypes.INOUT_KW to uniqueKey("INOUT_KW", CScriptCppColors.KEYWORD),
            CScriptTypes.AUTO to uniqueKey("AUTO", CScriptCppColors.KEYWORD),
            CScriptTypes.AUTO_KW to uniqueKey("AUTO_KW", CScriptCppColors.KEYWORD),
            // Primitive type keywords
            CScriptTypes.VOID_KW to uniqueKey("VOID_KW", CScriptCppColors.KEYWORD),
            CScriptTypes.INT_KW to uniqueKey("INT_KW", CScriptCppColors.KEYWORD),
            CScriptTypes.INT8_KW to uniqueKey("INT8_KW", CScriptCppColors.KEYWORD),
            CScriptTypes.INT16_KW to uniqueKey("INT16_KW", CScriptCppColors.KEYWORD),
            CScriptTypes.INT32_KW to uniqueKey("INT32_KW", CScriptCppColors.KEYWORD),
            CScriptTypes.INT64_KW to uniqueKey("INT64_KW", CScriptCppColors.KEYWORD),
            CScriptTypes.UINT_KW to uniqueKey("UINT_KW", CScriptCppColors.KEYWORD),
            CScriptTypes.UINT8_KW to uniqueKey("UINT8_KW", CScriptCppColors.KEYWORD),
            CScriptTypes.UINT16_KW to uniqueKey("UINT16_KW", CScriptCppColors.KEYWORD),
            CScriptTypes.UINT32_KW to uniqueKey("UINT32_KW", CScriptCppColors.KEYWORD),
            CScriptTypes.UINT64_KW to uniqueKey("UINT64_KW", CScriptCppColors.KEYWORD),
            CScriptTypes.FLOAT_KW to uniqueKey("FLOAT_KW", CScriptCppColors.KEYWORD),
            CScriptTypes.DOUBLE_KW to uniqueKey("DOUBLE_KW", CScriptCppColors.KEYWORD),
            CScriptTypes.BOOL_KW to uniqueKey("BOOL_KW", CScriptCppColors.KEYWORD),
            // Word operators
            CScriptTypes.NOT_KW to uniqueKey("NOT_KW", CScriptCppColors.KEYWORD),
            CScriptTypes.AND_KW to uniqueKey("AND_KW", CScriptCppColors.KEYWORD),
            CScriptTypes.OR_KW to uniqueKey("OR_KW", CScriptCppColors.KEYWORD),
            CScriptTypes.XOR_KW to uniqueKey("XOR_KW", CScriptCppColors.KEYWORD),
            CScriptTypes.IS_KW to uniqueKey("IS_KW", CScriptCppColors.KEYWORD),
            // Unreal metadata
            CScriptTypes.UFUNCTION_KW to uniqueKey("UFUNCTION_KW", METADATA_KEY),
            CScriptTypes.UPROPERTY_KW to uniqueKey("UPROPERTY_KW", METADATA_KEY),
            CScriptTypes.UCLASS_KW to uniqueKey("UCLASS_KW", METADATA_KEY),
            CScriptTypes.USTRUCT_KW to uniqueKey("USTRUCT_KW", METADATA_KEY),
            CScriptTypes.UENUM_KW to uniqueKey("UENUM_KW", METADATA_KEY),
            CScriptTypes.UINTERFACE_KW to uniqueKey("UINTERFACE_KW", METADATA_KEY),
            CScriptTypes.INTERFACE_KW to uniqueKey("INTERFACE_KW", CScriptCppColors.KEYWORD),
            CScriptTypes.PLUSPLUS to uniqueKey("PLUSPLUS", OPERATION_SIGN_KEY),
            CScriptTypes.MINUSMINUS to uniqueKey("MINUSMINUS", OPERATION_SIGN_KEY),
            CScriptTypes.QUEST to uniqueKey("QUEST", OPERATION_SIGN_KEY),
            CScriptTypes.TILDE to uniqueKey("TILDE", OPERATION_SIGN_KEY),
            CScriptTypes.AT to uniqueKey("AT", OPERATION_SIGN_KEY),
            CScriptTypes.SHA to PREPROCESSOR_KEYS,
            CScriptTypes.EQ to uniqueKey("EQ", OPERATION_SIGN_KEY),
            CScriptTypes.EQEQ to uniqueKey("EQEQ", OPERATION_SIGN_KEY),
            CScriptTypes.THREE_WAY to uniqueKey("THREE_WAY", OPERATION_SIGN_KEY),
            CScriptTypes.EXCLEQ to uniqueKey("EXCLEQ", OPERATION_SIGN_KEY),
            CScriptTypes.EXCL to uniqueKey("EXCL", OPERATION_SIGN_KEY),
            CScriptTypes.PLUS to uniqueKey("PLUS", OPERATION_SIGN_KEY),
            CScriptTypes.MINUS to uniqueKey("MINUS", OPERATION_SIGN_KEY),
            CScriptTypes.MUL to uniqueKey("MUL", OPERATION_SIGN_KEY),
            CScriptTypes.DIV to uniqueKey("DIV", OPERATION_SIGN_KEY),
            CScriptTypes.REM to uniqueKey("REM", OPERATION_SIGN_KEY),
            CScriptTypes.AND to uniqueKey("AND", OPERATION_SIGN_KEY),
            CScriptTypes.OR to uniqueKey("OR", OPERATION_SIGN_KEY),
            CScriptTypes.XOR to uniqueKey("XOR", OPERATION_SIGN_KEY),
            CScriptTypes.LT to uniqueKey("LT", OPERATION_SIGN_KEY),
            CScriptTypes.GT to uniqueKey("GT", OPERATION_SIGN_KEY),
            CScriptTypes.GTEQ to uniqueKey("GTEQ", OPERATION_SIGN_KEY),
            CScriptTypes.LTEQ to uniqueKey("LTEQ", OPERATION_SIGN_KEY),
            CScriptTypes.LTLT to uniqueKey("LTLT", OPERATION_SIGN_KEY),
            CScriptTypes.POWER to uniqueKey("POWER", OPERATION_SIGN_KEY),
            CScriptTypes.ANDAND to uniqueKey("ANDAND", OPERATION_SIGN_KEY),
            CScriptTypes.OROR to uniqueKey("OROR", OPERATION_SIGN_KEY),
            CScriptTypes.PLUSEQ to uniqueKey("PLUSEQ", OPERATION_SIGN_KEY),
            CScriptTypes.MINUSEQ to uniqueKey("MINUSEQ", OPERATION_SIGN_KEY),
            CScriptTypes.MULEQ to uniqueKey("MULEQ", OPERATION_SIGN_KEY),
            CScriptTypes.POWEREQ to uniqueKey("POWEREQ", OPERATION_SIGN_KEY),
            CScriptTypes.DIVEQ to uniqueKey("DIVEQ", OPERATION_SIGN_KEY),
            CScriptTypes.REMEQ to uniqueKey("REMEQ", OPERATION_SIGN_KEY),
            CScriptTypes.ANDEQ to uniqueKey("ANDEQ", OPERATION_SIGN_KEY),
            CScriptTypes.OREQ to uniqueKey("OREQ", OPERATION_SIGN_KEY),
            CScriptTypes.XOREQ to uniqueKey("XOREQ", OPERATION_SIGN_KEY),
            CScriptTypes.LSHIFTEQ to uniqueKey("LSHIFTEQ", OPERATION_SIGN_KEY),
            CScriptTypes.RSHIFTEQ to uniqueKey("RSHIFTEQ", OPERATION_SIGN_KEY),
            CScriptTypes.RRSHIFTEQ to uniqueKey("RRSHIFTEQ", OPERATION_SIGN_KEY),
            CScriptTypes.COLON to uniqueKey("COLON", OPERATION_SIGN_KEY),
            CScriptTypes.COLONCOLON to uniqueKey("COLONCOLON", OPERATION_SIGN_KEY),
            CScriptTypes.DOT to uniqueKey("DOT", CScriptCppColors.DOT),
            CScriptTypes.COMMA to uniqueKey("COMMA", CScriptCppColors.COMMA),
            CScriptTypes.SEMICOLON to uniqueKey("SEMICOLON", CScriptCppColors.SEMICOLON),
            CScriptTypes.LBRACE to uniqueKey("LBRACE", CScriptCppColors.BRACES),
            CScriptTypes.RBRACE to uniqueKey("RBRACE", CScriptCppColors.BRACES),
            CScriptTypes.LPAREN to uniqueKey("LPAREN", CScriptCppColors.PARENTHESES),
            CScriptTypes.RPAREN to uniqueKey("RPAREN", CScriptCppColors.PARENTHESES),
            CScriptTypes.LBRACK to uniqueKey("LBRACK", CScriptCppColors.BRACKETS),
            CScriptTypes.RBRACK to uniqueKey("RBRACK", CScriptCppColors.BRACKETS),
            // Preprocessor directives
            CScriptTypes.PP_IF to PREPROCESSOR_KEYS,
            CScriptTypes.PP_ELIF to PREPROCESSOR_KEYS,
            CScriptTypes.PP_ELSE to PREPROCESSOR_KEYS,
            CScriptTypes.PP_ENDIF to PREPROCESSOR_KEYS,
            CScriptTypes.PP_DEFINE to PREPROCESSOR_KEYS,
        )

        // Semantic color keys — used by CScriptAnnotator, not by the lexer highlighter
        val CLASS_NAME_KEY: TextAttributesKey =
            CScriptCppColors.CLASS
        val FUNCTION_DECLARATION_KEY: TextAttributesKey =
            CScriptCppColors.FUNCTION
        val FUNCTION_CALL_KEY: TextAttributesKey =
            CScriptCppColors.FUNCTION
        val PARAMETER_KEY: TextAttributesKey =
            CScriptCppColors.PARAMETER
        val INSTANCE_FIELD_KEY: TextAttributesKey =
            CScriptCppColors.FIELD
        val TYPE_REF_KEY: TextAttributesKey =
            CScriptCppColors.CLASS
        val UNREAL_TYPE_KEY: TextAttributesKey =
            CScriptCppColors.CLASS
        val LOCAL_VARIABLE_KEY: TextAttributesKey =
            CScriptCppColors.LOCAL
        val GLOBAL_VARIABLE_KEY: TextAttributesKey =
            CScriptCppColors.GLOBAL
        val NAMESPACE_KEY: TextAttributesKey =
            CScriptCppColors.NAMESPACE
        val ENUM_CONSTANT_KEY: TextAttributesKey =
            CScriptCppColors.ENUM_CONSTANT

        val SEMANTIC_KEYS: Map<String, TextAttributesKey> = mapOf(
            "Struct field" to CScriptCppColors.STRUCT_FIELD,
            "Overloaded operator" to CScriptCppColors.OVERLOADED_OPERATOR,
            "Class/struct name"       to CLASS_NAME_KEY,
            "Function declaration"    to FUNCTION_DECLARATION_KEY,
            "Function call"           to FUNCTION_CALL_KEY,
            "Member function"         to MEMBER_FUNCTION_KEY,
            "Struct type"             to CScriptCppColors.STRUCT,
            "Enum type"               to CScriptCppColors.ENUM,
            "Type alias"              to CScriptCppColors.TYPEDEF,
            "Parameter"               to PARAMETER_KEY,
            "Instance field"          to INSTANCE_FIELD_KEY,
            "Type reference"          to TYPE_REF_KEY,
            "Unreal type (U/A/F/E/T)" to UNREAL_TYPE_KEY,
            "Local variable"          to LOCAL_VARIABLE_KEY,
            "Global variable"         to GLOBAL_VARIABLE_KEY,
            "Namespace"               to NAMESPACE_KEY,
            "Enum constant"           to ENUM_CONSTANT_KEY,
            "Unreal macro"            to METADATA_KEY,
            "Unreal reflection specifier" to METADATA_SPECIFIER_KEY,
            "Operator"                to OPERATION_SIGN_KEY,
        )
    }

    private class DocumentationLexer : LexerBase() {
        private var buffer: CharSequence = ""
        private var end = 0
        private var offset = 0
        private var tokenEnd = 0
        private var command = false
        private val pattern = Regex("[\\\\@][A-Za-z]+")
        override fun start(buffer: CharSequence, startOffset: Int, endOffset: Int, initialState: Int) {
            this.buffer = buffer
            end = endOffset
            offset = startOffset
            locate()
        }
        private fun locate() {
            val match = pattern.find(buffer, offset)?.takeIf { it.range.last < end }
            command = match?.range?.first == offset
            tokenEnd = if (command) match!!.range.last + 1 else match?.range?.first ?: end
        }
        override fun getState() = 0
        override fun getTokenType(): IElementType? = if (offset >= end) null else if (command) DOC_COMMAND_TOKEN else DOC_COMMENT_TOKEN
        override fun getTokenStart() = offset
        override fun getTokenEnd() = tokenEnd
        override fun getBufferSequence() = buffer
        override fun getBufferEnd() = end
        override fun advance() { offset = tokenEnd; locate() }
    }
}
