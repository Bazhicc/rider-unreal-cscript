package com.bazhicc.cscript

import com.intellij.lexer.FlexLexer
import com.intellij.psi.TokenType
import com.intellij.psi.tree.IElementType

/** In-memory Unicode DFA scanner implemented in Kotlin, preserving all original lexical states. */
class CScriptLexer : FlexLexer {
    private var buffer: CharSequence = ""
    private var end = 0
    private var start = 0
    private var marked = 0
    private var lexicalState = YYINITIAL
    private var fstringBraceDepth = 0
    private var fstringParenDepth = 0
    private var fstringBracketDepth = 0
    private var fstringTernaryDepth = 0
    private var fstringIsDouble = false
    private var fstringReturnState = YYINITIAL

    override fun getTokenStart() = start
    override fun getTokenEnd() = marked
    override fun yystate() = lexicalState
    override fun yybegin(newState: Int) { lexicalState = newState }
    override fun reset(buffer: CharSequence, start: Int, end: Int, initialState: Int) {
        this.buffer = buffer
        this.end = end
        this.start = start
        this.marked = start
        if (initialState == YYINITIAL) {
            resetInterpolation()
            fstringIsDouble = false
            fstringReturnState = YYINITIAL
        }
        yybegin(initialState)
    }

    private fun resetInterpolation() {
        fstringBraceDepth = 0
        fstringParenDepth = 0
        fstringBracketDepth = 0
        fstringTernaryDepth = 0
    }

    private fun atInterpolationRoot() =
        fstringBraceDepth == 0 && fstringParenDepth == 0 && fstringBracketDepth == 0

    override fun advance(): IElementType? {
        val tables = CScriptLexerTables
        while (true) {
            start = marked
            if (start < end) {
                if (lexicalState == IN_STRING_DQ || lexicalState == IN_STRING_SQ) {
                    return quotedStringToken()
                }
                if (lexicalState == YYINITIAL && buffer[start] == '#') {
                    conditionalDirective()?.let { return it }
                }
                if (lexicalState == YYINITIAL) dialectToken()?.let { return it }
            }
            var current = start
            var state = tables.ZZ_LEXSTATE[lexicalState]
            var action = if ((tables.ZZ_ATTRIBUTE[state] and 1) == 1) state else -1
            while (current < end) {
                val codePoint = Character.codePointAt(buffer, current)
                current += Character.charCount(codePoint)
                val low = codePoint and 255
                val charClass = tables.ZZ_CMAP_BLOCKS[if (low == codePoint) low else tables.ZZ_CMAP_TOP[codePoint shr 8] or low]
                val next = tables.ZZ_TRANS[tables.ZZ_ROWMAP[state] + charClass]
                if (next == -1) break
                state = next
                val attributes = tables.ZZ_ATTRIBUTE[state]
                if ((attributes and 1) == 1) {
                    action = state
                    marked = current
                    if ((attributes and 8) == 8) break
                }
            }
            if (start == end) {
                val token = when (lexicalState) {
                    IN_BLOCK_COMMENT -> CScriptTypes.COMMENT
                    IN_STRING_DQ, IN_STRING_SQ, IN_RAW_STRING -> CScriptTypes.STRING_LITERAL
                    IN_FSTRING_DQ, IN_FSTRING_SQ, IN_FSTRING_FORMAT -> CScriptTypes.FSTRING_END
                    else -> return null
                }
                yybegin(YYINITIAL)
                fstringReturnState = YYINITIAL
                return token
            }
            when (if (action < 0) action else tables.ZZ_ACTION[action]) {
                1 -> { return TokenType.BAD_CHARACTER; }
                2 -> { return TokenType.WHITE_SPACE; }
                3 -> { return CScriptTypes.EXCL; }
                4 -> { yybegin(IN_STRING_DQ); return CScriptTypes.STRING_LITERAL; }
                5 -> { return CScriptTypes.SHA; }
                6 -> { return CScriptTypes.REM; }
                7 -> { return CScriptTypes.AND; }
                8 -> { yybegin(IN_STRING_SQ); return CScriptTypes.STRING_LITERAL; }
                9 -> { if (lexicalState == IN_FSTRING_INTERP) fstringParenDepth++; return CScriptTypes.LPAREN; }
                10 -> { if (lexicalState == IN_FSTRING_INTERP && fstringParenDepth > 0) fstringParenDepth--; return CScriptTypes.RPAREN; }
                11 -> { return CScriptTypes.MUL; }
                12 -> { return CScriptTypes.PLUS; }
                13 -> { return CScriptTypes.COMMA; }
                14 -> { return CScriptTypes.MINUS; }
                15 -> { return CScriptTypes.DOT; }
                16 -> { return CScriptTypes.DIV; }
                17 -> { return CScriptTypes.NUMBER_LITERAL; }
                18 -> { return CScriptTypes.COLON; }
                19 -> { return CScriptTypes.SEMICOLON; }
                20 -> { return CScriptTypes.LT; }
                21 -> { return CScriptTypes.EQ; }
                22 -> { return CScriptTypes.GT; }
                23 -> { if (lexicalState == IN_FSTRING_INTERP && atInterpolationRoot()) fstringTernaryDepth++; return CScriptTypes.QUEST; }
                24 -> { return CScriptTypes.AT; }
                25 -> {
                    return if (marked - start == 5 && buffer.regionMatches(start, "local", 0, 5))
                        CScriptTypes.LOCAL_KW else CScriptTypes.IDENTIFIER
                }
                26 -> { if (lexicalState == IN_FSTRING_INTERP) fstringBracketDepth++; return CScriptTypes.LBRACK; }
                27 -> { if (lexicalState == IN_FSTRING_INTERP && fstringBracketDepth > 0) fstringBracketDepth--; return CScriptTypes.RBRACK; }
                28 -> { return CScriptTypes.XOR; }
                29 -> { return CScriptTypes.LBRACE; }
                30 -> { return CScriptTypes.OR; }
                31 -> { return CScriptTypes.RBRACE; }
                32 -> { return CScriptTypes.TILDE; }
                33 -> { return CScriptTypes.COMMENT; }
                34 -> { return CScriptTypes.STRING_LITERAL; }
                35 -> { val ret = fstringReturnState; fstringReturnState=YYINITIAL; yybegin(ret); return CScriptTypes.STRING_LITERAL; }
                36 -> { return CScriptTypes.FSTRING_TEXT; }
                37 -> { yybegin(YYINITIAL); return CScriptTypes.FSTRING_END; }
                38 -> { resetInterpolation(); yybegin(IN_FSTRING_INTERP); return CScriptTypes.FSTRING_LBRACE; }
                39 -> { fstringReturnState=IN_FSTRING_INTERP; yybegin(IN_STRING_DQ); return CScriptTypes.STRING_LITERAL; }
                40 -> { fstringReturnState=IN_FSTRING_INTERP; yybegin(IN_STRING_SQ); return CScriptTypes.STRING_LITERAL; }
                41 -> {
                    // Colons in calls, subscripts and conditional expressions belong to CScript.
                    // Only a colon after the complete interpolation starts a format suffix.
                    if (!atInterpolationRoot()) return CScriptTypes.COLON
                    if (fstringTernaryDepth > 0) {
                        fstringTernaryDepth--
                        return CScriptTypes.COLON
                    }
                    yybegin(IN_FSTRING_FORMAT)
                    return CScriptTypes.FSTRING_COLON
                }
                42 -> { fstringBraceDepth++; return CScriptTypes.LBRACE; }
                43 -> { if (fstringBraceDepth > 0) { fstringBraceDepth--; return CScriptTypes.RBRACE; }
	          yybegin(if (fstringIsDouble) IN_FSTRING_DQ else IN_FSTRING_SQ);
	          return CScriptTypes.FSTRING_RBRACE; }
                44 -> { return CScriptTypes.FSTRING_FORMAT_TEXT; }
                45 -> { yybegin(if (fstringIsDouble) IN_FSTRING_DQ else IN_FSTRING_SQ);
	            return CScriptTypes.FSTRING_RBRACE; }
                46 -> { return CScriptTypes.EXCLEQ; }
                47 -> { return CScriptTypes.REMEQ; }
                48 -> { return CScriptTypes.ANDAND; }
                49 -> { return CScriptTypes.ANDEQ; }
                50 -> { return CScriptTypes.POWER; }
                51 -> { return CScriptTypes.MULEQ; }
                52 -> { return CScriptTypes.PLUSPLUS; }
                53 -> { return CScriptTypes.PLUSEQ; }
                54 -> { return CScriptTypes.MINUSMINUS; }
                55 -> { return CScriptTypes.MINUSEQ; }
                56 -> { fstringReturnState=YYINITIAL; yybegin(IN_BLOCK_COMMENT); return CScriptTypes.COMMENT; }
                57 -> { return CScriptTypes.DIVEQ; }
                58 -> { return CScriptTypes.COLONCOLON; }
                59 -> { return CScriptTypes.LTLT; }
                60 -> { return CScriptTypes.LTEQ; }
                61 -> { return CScriptTypes.EQEQ; }
                62 -> { return CScriptTypes.GTEQ; }
                63 -> { return CScriptTypes.XOREQ; }
                64 -> { return CScriptTypes.DO_KW; }
                65 -> { fstringIsDouble=true;  yybegin(IN_FSTRING_DQ); return CScriptTypes.FSTRING_START; }
                66 -> { fstringIsDouble=false; yybegin(IN_FSTRING_SQ); return CScriptTypes.FSTRING_START; }
                67 -> { return CScriptTypes.IF; }
                68 -> { return CScriptTypes.IN; }
                69 -> { return CScriptTypes.IS_KW; }
                70 -> { return CScriptTypes.OF_KW; }
                71 -> { return CScriptTypes.OR_KW; }
                72 -> { return CScriptTypes.OREQ; }
                73 -> { return CScriptTypes.OROR; }
                74 -> { yybegin(fstringReturnState); fstringReturnState=YYINITIAL; return CScriptTypes.COMMENT; }
                75 -> { fstringReturnState=IN_FSTRING_INTERP; yybegin(IN_BLOCK_COMMENT); return CScriptTypes.COMMENT; }
                76 -> { yybegin(IN_RAW_STRING); return CScriptTypes.STRING_LITERAL; }
                77 -> { return CScriptTypes.POWEREQ; }
                78 -> { return CScriptTypes.LSHIFTEQ; }
                79 -> { return CScriptTypes.RSHIFTEQ; }
                80 -> { return CScriptTypes.AND_KW; }
                81 -> { return CScriptTypes.FOR; }
                82 -> { return CScriptTypes.INT_KW; }
                83 -> { return CScriptTypes.NOT_KW; }
                84 -> { return CScriptTypes.OUT; }
                85 -> { return CScriptTypes.XOR_KW; }
                86 -> { fstringReturnState=IN_FSTRING_INTERP; yybegin(IN_RAW_STRING); return CScriptTypes.STRING_LITERAL; }
                87 -> { return CScriptTypes.PP_IF; }
                88 -> { return CScriptTypes.RRSHIFTEQ; }
                89 -> { return CScriptTypes.AUTO; }
                90 -> { return CScriptTypes.NULLPTR_KW; }
                91 -> { return CScriptTypes.BOOL_LITERAL; }
                92 -> { return CScriptTypes.AUTO_KW; }
                93 -> { return CScriptTypes.BOOL_KW; }
                94 -> { return CScriptTypes.CASE_KW; }
                95 -> { return CScriptTypes.ELSE; }
                96 -> { return CScriptTypes.ENUM; }
                97 -> { return CScriptTypes.INT8_KW; }
                98 -> { return CScriptTypes.UINT_KW; }
                99 -> { return CScriptTypes.VOID_KW; }
                100 -> { return CScriptTypes.PP_ELSE; }
                101 -> { return CScriptTypes.UENUM_KW; }
                102 -> { return CScriptTypes.ASSET_KW; }
                103 -> { return CScriptTypes.BREAK; }
                104 -> { return CScriptTypes.CLASS; }
                105 -> { return CScriptTypes.CONST; }
                106 -> { return CScriptTypes.EVENT_KW; }
                107 -> { return CScriptTypes.FINAL_KW; }
                108 -> { return CScriptTypes.FLOAT_KW; }
                109 -> { return CScriptTypes.INOUT_KW; }
                110 -> { return CScriptTypes.INT16_KW; }
                111 -> { return CScriptTypes.INT32_KW; }
                112 -> { return CScriptTypes.INT64_KW; }
                113 -> { return CScriptTypes.MIXIN_KW; }
                114 -> { return CScriptTypes.SUPER; }
                115 -> { return CScriptTypes.UINT8_KW; }
                116 -> { return CScriptTypes.WHILE; }
                117 -> { return CScriptTypes.PP_ELIF; }
                118 -> { return CScriptTypes.PP_ENDIF; }
                119 -> { return CScriptTypes.UCLASS_KW; }
                120 -> { return CScriptTypes.DOUBLE_KW; }
                121 -> { return CScriptTypes.PUBLIC; }
                122 -> { return CScriptTypes.RETURN; }
                123 -> { return CScriptTypes.SHARED_KW; }
                124 -> { return CScriptTypes.STATIC; }
                125 -> { return CScriptTypes.STRUCT; }
                126 -> { return CScriptTypes.SWITCH_KW; }
                127 -> { return CScriptTypes.UINT16_KW; }
                128 -> { return CScriptTypes.UINT32_KW; }
                129 -> { return CScriptTypes.UINT64_KW; }
                130 -> { return CScriptTypes.USTRUCT_KW; }
                131 -> { return CScriptTypes.DEFAULT_KW; }
                132 -> { return CScriptTypes.PRIVATE_KW; }
                133 -> { return CScriptTypes.TYPEDEF_KW; }
                134 -> { return CScriptTypes.PP_DEFINE; }
                135 -> { return CScriptTypes.CONTINUE; }
                136 -> { return CScriptTypes.DELEGATE_KW; }
                137 -> { return CScriptTypes.EXPLICIT_KW; }
                138 -> { return CScriptTypes.EXTERNAL_KW; }
                139 -> { return CScriptTypes.OVERRIDE_KW; }
                140 -> { return CScriptTypes.PROPERTY_KW; }
                141 -> { return CScriptTypes.UFUNCTION_KW; }
                142 -> { return CScriptTypes.UPROPERTY_KW; }
                143 -> { return CScriptTypes.INTERFACE_KW; }
                144 -> { return CScriptTypes.NAMESPACE_KW; }
                145 -> { return CScriptTypes.PROTECTED_KW; }
                146 -> { return CScriptTypes.UINTERFACE_KW; }
                else -> error("Unable to scan token at $start")
            }
        }
    }

    /** Scan C++ literal spellings before the retained DFA, without changing source offsets. */
    private fun dialectToken(): IElementType? {
        if (buffer.startsWith("<=>", start)) {
            marked = start + 3
            return CScriptTypes.THREE_WAY
        }
        val rawPrefix = when {
            buffer.startsWith("LR\"", start) -> 3
            buffer.startsWith("R\"", start) -> 2
            else -> 0
        }
        if (rawPrefix != 0) {
            var open = start + rawPrefix
            while (open < end && open - start - rawPrefix <= 16 && buffer[open] !in "(\r\n \\)\t") open++
            if (open < end && buffer[open] == '(') {
                val delimiter = buffer.subSequence(start + rawPrefix, open).toString()
                val closing = ")$delimiter\""
                val close = buffer.indexOf(closing, open + 1)
                marked = if (close < 0 || close + closing.length > end) end else close + closing.length
                return CScriptTypes.STRING_LITERAL
            }
        }
        if (buffer[start] == 'L' && start + 1 < end && buffer[start + 1] in "\"'") {
            val quote = buffer[start + 1]
            var i = start + 2
            while (i < end) {
                if (buffer[i] == '\\') i = (i + 2).coerceAtMost(end)
                else if (buffer[i++] == quote) break
            }
            marked = i
            return CScriptTypes.STRING_LITERAL
        }
        if (buffer[start].isDigit() || buffer[start] == '.' && start + 1 < end && buffer[start + 1].isDigit()) {
            val number = CPP_NUMBER.find(buffer, start)
            if (number != null && number.range.first == start) {
                marked = (number.range.last + 1).coerceAtMost(end)
                return CScriptTypes.NUMBER_LITERAL
            }
        }
        return null
    }

    private fun quotedStringToken(): IElementType {
        val quote = if (lexicalState == IN_STRING_DQ) '"' else '\''
        if (buffer[marked] == quote) {
            marked++
            yybegin(fstringReturnState)
            fstringReturnState = YYINITIAL
        } else {
            // Consume escape pairs together: an odd run of backslashes escapes the
            // quote, while an even run leaves it as the closing delimiter.
            while (marked < end && buffer[marked] != quote) {
                marked += if (buffer[marked] == '\\' && marked + 1 < end) 2 else 1
            }
        }
        return CScriptTypes.STRING_LITERAL
    }

    private fun conditionalDirective(): IElementType? {
        // The retained DFA handles #if, but lacks the engine's #ifdef/#ifndef forms.
        val directive = when {
            buffer.regionMatches(start, "#ifdef", 0, 6) -> "#ifdef"
            buffer.regionMatches(start, "#ifndef", 0, 7) -> "#ifndef"
            else -> return null
        }
        val after = start + directive.length
        if (after > end || (after < end && !buffer[after].isWhitespace())) return null
        marked = after
        while (marked < end && buffer[marked] != '\r' && buffer[marked] != '\n') marked++
        return CScriptTypes.PP_IF
    }

    companion object {
        private val CPP_NUMBER = Regex("""(?:0[xX](?:[0-9a-fA-F]+(?:\.[0-9a-fA-F]*)?|\.[0-9a-fA-F]+)[pP][+-]?[0-9]+[fFlL]?|(?:[0-9]+\.[0-9]*|\.[0-9]+)(?:[eE][+-]?[0-9]+)?[fF]?|[0-9]+[eE][+-]?[0-9]+[fF]?|0[xX][0-9a-fA-F]+[uUlL]*|0[bB][01]+[uUlL]*|[0-9]+[uUlL]*)""")
        const val YYINITIAL = 0
        const val IN_BLOCK_COMMENT = 2
        const val IN_STRING_DQ = 4
        const val IN_STRING_SQ = 6
        const val IN_RAW_STRING = 8
        const val IN_FSTRING_DQ = 10
        const val IN_FSTRING_SQ = 12
        const val IN_FSTRING_INTERP = 14
        const val IN_FSTRING_FORMAT = 16
    }
}
