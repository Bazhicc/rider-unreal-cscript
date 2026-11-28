// Native Kotlin PSI; preserves the complete grammar and tree layout of the pre-migration parser.
package com.bazhicc.cscript

import com.intellij.lang.ASTNode
import com.intellij.lang.PsiBuilder
import com.intellij.lang.PsiParser
import com.intellij.lang.LightPsiParser
import com.intellij.lang.parser.GeneratedParserUtilBase.*
import com.intellij.psi.tree.IElementType

/** Recursive descent parser with full precedence, pinned sections and recovery rules. */
class CScriptParser : PsiParser, LightPsiParser {
    override fun parse(root: IElementType, builder: PsiBuilder): ASTNode {
        parseLight(root, builder)
        return builder.treeBuilt
    }

    override fun parseLight(root: IElementType, originalBuilder: PsiBuilder) {
        val builder = adapt_builder_(root, originalBuilder, this, EXTENDS_SETS)
        val marker = enter_section_(builder, 0, _COLLAPSE_, null)
        val result = Script(builder, 1)
        exit_section_(builder, 0, marker, root, result, true, TRUE_CONDITION)
    }

    companion object {
        // Keep individual '>' tokens for nested template closers; combine only adjacent operators in expressions.
        private fun repeatedToken(builder: PsiBuilder, token: IElementType, count: Int): Boolean {
            if ((0 until count).any { builder.rawLookup(it) != token }) return false
            repeat(count) { builder.advanceLexer() }
            return true
        }

        private fun AccessLabel(builder: PsiBuilder): Boolean {
            if (builder.tokenType !in setOf(CScriptTypes.PUBLIC, CScriptTypes.PRIVATE_KW, CScriptTypes.PROTECTED_KW) ||
                builder.lookAhead(1) != CScriptTypes.COLON) return false
            builder.advanceLexer()
            builder.advanceLexer()
            return true
        }

        /** Preserve an operator-function-id as the declaration/reference name, including conversion types. */
        private fun FunctionName(builder: PsiBuilder, level: Int): Boolean {
            if (builder.tokenText != "operator") return identifier(builder, level)
            val name = builder.mark()
            builder.advanceLexer()
            val token = builder.tokenType
            val success = when {
                token == CScriptTypes.LPAREN && builder.lookAhead(1) == CScriptTypes.RPAREN ||
                    token == CScriptTypes.LBRACK && builder.lookAhead(1) == CScriptTypes.RBRACK -> {
                    builder.advanceLexer(); builder.advanceLexer(); true
                }
                token in OPERATOR_TOKENS -> {
                    builder.advanceLexer()
                    if (token == CScriptTypes.GT && builder.tokenType == CScriptTypes.GT) builder.advanceLexer()
                    true
                }
                else -> TypeRef(builder, level + 1).also { if (it) TypeMod(builder, level + 1) }
            }
            if (!success) { name.rollbackTo(); return false }
            name.collapse(CScriptTypes.IDENTIFIER)
            return true
        }

        private val OPERATOR_TOKENS = setOf(CScriptTypes.PLUS, CScriptTypes.MINUS, CScriptTypes.MUL,
            CScriptTypes.DIV, CScriptTypes.REM, CScriptTypes.AND, CScriptTypes.OR, CScriptTypes.XOR,
            CScriptTypes.TILDE, CScriptTypes.EXCL, CScriptTypes.PLUSPLUS, CScriptTypes.MINUSMINUS,
            CScriptTypes.EQ, CScriptTypes.PLUSEQ, CScriptTypes.MINUSEQ, CScriptTypes.MULEQ,
            CScriptTypes.DIVEQ, CScriptTypes.REMEQ, CScriptTypes.ANDEQ, CScriptTypes.OREQ,
            CScriptTypes.XOREQ, CScriptTypes.LSHIFTEQ, CScriptTypes.RSHIFTEQ,
            CScriptTypes.EQEQ, CScriptTypes.EXCLEQ, CScriptTypes.LT, CScriptTypes.GT,
            CScriptTypes.LTEQ, CScriptTypes.GTEQ, CScriptTypes.THREE_WAY, CScriptTypes.LTLT,
            CScriptTypes.ANDAND, CScriptTypes.OROR, CScriptTypes.COMMA)

        private fun UsingDecl(builder: PsiBuilder, level: Int): Boolean {
            if (builder.tokenText != "using") return false
            val marker = builder.mark()
            builder.remapCurrentToken(CScriptTypes.TYPEDEF_KW)
            builder.advanceLexer()
            if (builder.tokenType == CScriptTypes.SUPER) builder.remapCurrentToken(CScriptTypes.IDENTIFIER)
            val result = identifier(builder, level + 1) && consumeToken(builder, CScriptTypes.EQ) &&
                TypeRef(builder, level + 1) && consumeToken(builder, CScriptTypes.SEMICOLON)
            if (result) marker.done(CScriptTypes.TYPEDEF_DECL) else marker.rollbackTo()
            return result
        }

        private fun DelegateMacro(builder: PsiBuilder, level: Int): Boolean {
            val spelling = builder.tokenText ?: return false
            if (!DELEGATE_MACRO.matches(spelling)) return false
            val declaration = builder.mark()
            val event = spelling.contains("MULTICAST")
            builder.remapCurrentToken(if (event) CScriptTypes.EVENT_KW else CScriptTypes.DELEGATE_KW)
            builder.advanceLexer()
            var success = consumeToken(builder, CScriptTypes.LPAREN)
            val function = builder.mark()
            if (spelling.contains("RetVal")) success = success && TypeRef(builder, level + 1) &&
                consumeToken(builder, CScriptTypes.COMMA)
            success = success && identifier(builder, level + 1)
            val parameters = builder.mark()
            while (success && builder.tokenType == CScriptTypes.COMMA) {
                builder.advanceLexer()
                val parameter = builder.mark()
                success = DeclarationSpecifier(builder, level + 1) && consumeToken(builder, CScriptTypes.COMMA) &&
                    identifier(builder, level + 1)
                if (success) parameter.done(CScriptTypes.PARAMETER_DECL) else parameter.drop()
            }
            parameters.done(CScriptTypes.PARAMETER_LIST)
            function.done(CScriptTypes.FUNCTION_DECL)
            success = success && consumeToken(builder, CScriptTypes.RPAREN) && consumeToken(builder, CScriptTypes.SEMICOLON)
            if (success) declaration.done(if (event) CScriptTypes.EVENT_DECL else CScriptTypes.DELEGATE_DECL)
            else declaration.rollbackTo()
            return success
        }

        private val DELEGATE_MACRO = Regex("DECLARE_DYNAMIC_(?:MULTICAST_)?DELEGATE(?:_RetVal)?(?:_(?:OneParam|TwoParams|ThreeParams|FourParams|FiveParams|SixParams|SevenParams|EightParams|NineParams))?")

        private fun FallthroughAttribute(builder: PsiBuilder): Boolean {
            if (builder.tokenType != CScriptTypes.LBRACK || builder.lookAhead(1) != CScriptTypes.LBRACK) return false
            val marker = builder.mark()
            builder.advanceLexer(); builder.advanceLexer()
            val result = builder.tokenText == "fallthrough"
            if (result) builder.advanceLexer()
            val complete = result && consumeToken(builder, CScriptTypes.RBRACK) && consumeToken(builder, CScriptTypes.RBRACK) &&
                consumeToken(builder, CScriptTypes.SEMICOLON)
            if (complete) marker.done(CScriptTypes.STATEMENT) else marker.rollbackTo()
            return complete
        }

        private fun ThreeWayExpr(builder: PsiBuilder, level: Int): Boolean {
            val marker = builder.mark()
            if (!ShiftExpr(builder, level + 1)) { marker.rollbackTo(); return false }
            var comparison = false
            while (builder.tokenType == CScriptTypes.THREE_WAY) {
                comparison = true
                builder.advanceLexer()
                if (!report_error_(builder, ShiftExpr(builder, level + 1))) break
            }
            if (comparison) marker.done(CScriptTypes.RELATIONAL_EXPR) else marker.drop()
            return true
        }

        private val EXTENDS_SETS = arrayOf(
    create_token_set_(CScriptTypes.ADD_EXPR, CScriptTypes.ASSIGNMENT_EXPR, CScriptTypes.BITWISE_AND_EXPR, CScriptTypes.CAST_EXPR,
      CScriptTypes.COMMA_EXPR, CScriptTypes.CONDITIONAL_EXPR, CScriptTypes.EQUALITY_EXPR, CScriptTypes.EXCLUSIVE_OR_EXPR,
      CScriptTypes.EXPR, CScriptTypes.F_STRING_EXPR, CScriptTypes.INCLUSIVE_OR_EXPR, CScriptTypes.INIT_LIST_EXPR,
      CScriptTypes.LOGICAL_AND_EXPR, CScriptTypes.LOGICAL_OR_EXPR, CScriptTypes.MULTIPLY_EXPR, CScriptTypes.PARENTHESIZED_EXPR,
      CScriptTypes.POSTFIX_EXPR, CScriptTypes.PRIMARY_EXPR, CScriptTypes.RELATIONAL_EXPR, CScriptTypes.SHIFT_EXPR,
      CScriptTypes.STRING_CONCAT_EXPR, CScriptTypes.UNARY_EXPR, CScriptTypes.VARIABLE_ACCESS_EXPR),
        )
      /* ********************************************************** */
      // CScriptTypes.PRIVATE_KW | CScriptTypes.PROTECTED_KW
      private fun AccessSpecifier(builder_: PsiBuilder, level_: Int): Boolean {
        if (!recursion_guard_(builder_, level_, "AccessSpecifier")) return false
        if (builder_.tokenType == CScriptTypes.IDENTIFIER && builder_.tokenText == "access") {
          val marker_ = builder_.mark()
          builder_.advanceLexer()
          if (builder_.tokenType == CScriptTypes.COLON) {
            builder_.advanceLexer()
            val result_ = identifier(builder_, level_ + 1)
            marker_.drop()
            return result_
          }
          marker_.rollbackTo()
        }
        if (!nextTokenIs(builder_, "", CScriptTypes.PRIVATE_KW, CScriptTypes.PROTECTED_KW)) return false
        var result_: Boolean
        result_ = consumeToken(builder_, CScriptTypes.PRIVATE_KW)
        if (!result_) result_ = consumeToken(builder_, CScriptTypes.PROTECTED_KW)
        return result_
      }

      /* ********************************************************** */
      // MultiplyExpr ((CScriptTypes.PLUS | CScriptTypes.MINUS) MultiplyExpr)*
      private fun AddExpr(builder_: PsiBuilder, level_: Int): Boolean {
        if (!recursion_guard_(builder_, level_, "AddExpr")) return false
        var result_: Boolean
        val marker_ = enter_section_(builder_, level_, _COLLAPSE_, CScriptTypes.ADD_EXPR, "<add expr>")
        result_ = MultiplyExpr(builder_, level_ + 1)
        result_ = result_ && AddExpr_1(builder_, level_ + 1)
        exit_section_(builder_, level_, marker_, result_, false, null)
        return result_
      }

      // ((CScriptTypes.PLUS | CScriptTypes.MINUS) MultiplyExpr)*
      private fun AddExpr_1(builder_: PsiBuilder, level_: Int): Boolean {
        if (!recursion_guard_(builder_, level_, "AddExpr_1")) return false
        while (true) {
          val pos_ = current_position_(builder_)
          if (!AddExpr_1_0(builder_, level_ + 1)) break
          if (!empty_element_parsed_guard_(builder_, "AddExpr_1", pos_)) break
        }
        return true
      }

      // (CScriptTypes.PLUS | CScriptTypes.MINUS) MultiplyExpr
      private fun AddExpr_1_0(builder_: PsiBuilder, level_: Int): Boolean {
        if (!recursion_guard_(builder_, level_, "AddExpr_1_0")) return false
        var result_: Boolean
        val marker_ = enter_section_(builder_)
        result_ = AddExpr_1_0_0(builder_, level_ + 1)
        result_ = result_ && MultiplyExpr(builder_, level_ + 1)
        exit_section_(builder_, marker_, null, result_)
        return result_
      }

      // CScriptTypes.PLUS | CScriptTypes.MINUS
      private fun AddExpr_1_0_0(builder_: PsiBuilder, level_: Int): Boolean {
        if (!recursion_guard_(builder_, level_, "AddExpr_1_0_0")) return false
        var result_: Boolean
        result_ = consumeToken(builder_, CScriptTypes.PLUS)
        if (!result_) result_ = consumeToken(builder_, CScriptTypes.MINUS)
        return result_
      }

      /* ********************************************************** */
      // CScriptTypes.LPAREN [ Argument (CScriptTypes.COMMA Argument)* ] CScriptTypes.RPAREN
      private fun ArgList(builder_: PsiBuilder, level_: Int): Boolean {
        if (!recursion_guard_(builder_, level_, "ArgList")) return false
        if (!nextTokenIs(builder_, CScriptTypes.LPAREN)) return false
        var result_: Boolean
        val marker_ = enter_section_(builder_)
        result_ = consumeToken(builder_, CScriptTypes.LPAREN)
        result_ = result_ && ArgList_1(builder_, level_ + 1)
        result_ = result_ && consumeToken(builder_, CScriptTypes.RPAREN)
        exit_section_(builder_, marker_, CScriptTypes.ARG_LIST, result_)
        return result_
      }

      // [ Argument (CScriptTypes.COMMA Argument)* ]
      private fun ArgList_1(builder_: PsiBuilder, level_: Int): Boolean {
        if (!recursion_guard_(builder_, level_, "ArgList_1")) return false
        ArgList_1_0(builder_, level_ + 1)
        return true
      }

      // Argument (CScriptTypes.COMMA Argument)*
      private fun ArgList_1_0(builder_: PsiBuilder, level_: Int): Boolean {
        if (!recursion_guard_(builder_, level_, "ArgList_1_0")) return false
        var result_: Boolean
        val marker_ = enter_section_(builder_)
        result_ = Argument(builder_, level_ + 1)
        result_ = result_ && ArgList_1_0_1(builder_, level_ + 1)
        exit_section_(builder_, marker_, null, result_)
        return result_
      }

      // (CScriptTypes.COMMA Argument)*
      private fun ArgList_1_0_1(builder_: PsiBuilder, level_: Int): Boolean {
        if (!recursion_guard_(builder_, level_, "ArgList_1_0_1")) return false
        while (true) {
          val pos_ = current_position_(builder_)
          if (!ArgList_1_0_1_0(builder_, level_ + 1)) break
          if (!empty_element_parsed_guard_(builder_, "ArgList_1_0_1", pos_)) break
        }
        return true
      }

      // CScriptTypes.COMMA Argument
      private fun ArgList_1_0_1_0(builder_: PsiBuilder, level_: Int): Boolean {
        if (!recursion_guard_(builder_, level_, "ArgList_1_0_1_0")) return false
        var result_: Boolean
        val marker_ = enter_section_(builder_)
        result_ = consumeToken(builder_, CScriptTypes.COMMA)
        result_ = result_ && Argument(builder_, level_ + 1)
        exit_section_(builder_, marker_, null, result_)
        return result_
      }

      /* ********************************************************** */
      // [ identifier CScriptTypes.COLON ] AssignmentExpr
      private fun Argument(builder_: PsiBuilder, level_: Int): Boolean {
        if (!recursion_guard_(builder_, level_, "Argument")) return false
        var result_: Boolean
        val marker_ = enter_section_(builder_, level_, _NONE_, CScriptTypes.ARGUMENT, "<argument>")
        result_ = Argument_0(builder_, level_ + 1)
        result_ = result_ && AssignmentExpr(builder_, level_ + 1)
        exit_section_(builder_, level_, marker_, result_, false, null)
        return result_
      }

      // [ identifier CScriptTypes.COLON ]
      private fun Argument_0(builder_: PsiBuilder, level_: Int): Boolean {
        if (!recursion_guard_(builder_, level_, "Argument_0")) return false
        Argument_0_0(builder_, level_ + 1)
        return true
      }

      // identifier CScriptTypes.COLON
      private fun Argument_0_0(builder_: PsiBuilder, level_: Int): Boolean {
        if (!recursion_guard_(builder_, level_, "Argument_0_0")) return false
        var result_: Boolean
        val marker_ = enter_section_(builder_)
        result_ = identifier(builder_, level_ + 1)
        result_ = result_ && consumeToken(builder_, CScriptTypes.COLON)
        exit_section_(builder_, marker_, null, result_)
        return result_
      }

      /* ********************************************************** */
      // CScriptTypes.ASSET_KW identifier CScriptTypes.OF_KW TypeRef CompoundStatement CScriptTypes.SEMICOLON?
      private fun AssetDecl(builder_: PsiBuilder, level_: Int): Boolean {
        if (!recursion_guard_(builder_, level_, "AssetDecl")) return false
        if (!nextTokenIs(builder_, CScriptTypes.ASSET_KW)) return false
        var result_: Boolean
        val marker_ = enter_section_(builder_)
        result_ = consumeToken(builder_, CScriptTypes.ASSET_KW)
        result_ = result_ && identifier(builder_, level_ + 1)
        result_ = result_ && consumeToken(builder_, CScriptTypes.OF_KW)
        result_ = result_ && TypeRef(builder_, level_ + 1)
        result_ = result_ && CompoundStatement(builder_, level_ + 1)
        result_ = result_ && AssetDecl_5(builder_, level_ + 1)
        exit_section_(builder_, marker_, CScriptTypes.ASSET_DECL, result_)
        return result_
      }

      // CScriptTypes.SEMICOLON?
      private fun AssetDecl_5(builder_: PsiBuilder, level_: Int): Boolean {
        if (!recursion_guard_(builder_, level_, "AssetDecl_5")) return false
        consumeToken(builder_, CScriptTypes.SEMICOLON)
        return true
      }

      /* ********************************************************** */
      // ConditionalExpr (AssignmentOp AssignmentExpr)?
      private fun AssignmentExpr(builder_: PsiBuilder, level_: Int): Boolean {
        if (!recursion_guard_(builder_, level_, "AssignmentExpr")) return false
        var result_: Boolean
        val marker_ = enter_section_(builder_, level_, _COLLAPSE_, CScriptTypes.ASSIGNMENT_EXPR, "<assignment expr>")
        result_ = ConditionalExpr(builder_, level_ + 1)
        result_ = result_ && AssignmentExpr_1(builder_, level_ + 1)
        exit_section_(builder_, level_, marker_, result_, false, null)
        return result_
      }

      // (AssignmentOp AssignmentExpr)?
      private fun AssignmentExpr_1(builder_: PsiBuilder, level_: Int): Boolean {
        if (!recursion_guard_(builder_, level_, "AssignmentExpr_1")) return false
        AssignmentExpr_1_0(builder_, level_ + 1)
        return true
      }

      // AssignmentOp AssignmentExpr
      private fun AssignmentExpr_1_0(builder_: PsiBuilder, level_: Int): Boolean {
        if (!recursion_guard_(builder_, level_, "AssignmentExpr_1_0")) return false
        var result_: Boolean
        val marker_ = enter_section_(builder_)
        result_ = AssignmentOp(builder_, level_ + 1)
        result_ = result_ && AssignmentExpr(builder_, level_ + 1)
        exit_section_(builder_, marker_, null, result_)
        return result_
      }

      /* ********************************************************** */
      // CScriptTypes.EQ | CScriptTypes.MULEQ | CScriptTypes.POWEREQ | CScriptTypes.DIVEQ | CScriptTypes.REMEQ | CScriptTypes.PLUSEQ | CScriptTypes.MINUSEQ

      //                        | CScriptTypes.LSHIFTEQ | CScriptTypes.RSHIFTEQ | CScriptTypes.RRSHIFTEQ | CScriptTypes.ANDEQ | CScriptTypes.XOREQ | CScriptTypes.OREQ
      private fun AssignmentOp(builder_: PsiBuilder, level_: Int): Boolean {
        if (!recursion_guard_(builder_, level_, "AssignmentOp")) return false
        var result_: Boolean
        result_ = consumeToken(builder_, CScriptTypes.EQ)
        if (!result_) result_ = consumeToken(builder_, CScriptTypes.MULEQ)
        if (!result_) result_ = consumeToken(builder_, CScriptTypes.POWEREQ)
        if (!result_) result_ = consumeToken(builder_, CScriptTypes.DIVEQ)
        if (!result_) result_ = consumeToken(builder_, CScriptTypes.REMEQ)
        if (!result_) result_ = consumeToken(builder_, CScriptTypes.PLUSEQ)
        if (!result_) result_ = consumeToken(builder_, CScriptTypes.MINUSEQ)
        if (!result_) result_ = consumeToken(builder_, CScriptTypes.LSHIFTEQ)
        if (!result_) result_ = consumeToken(builder_, CScriptTypes.RSHIFTEQ)
        if (!result_) result_ = consumeToken(builder_, CScriptTypes.RRSHIFTEQ)
        if (!result_) result_ = consumeToken(builder_, CScriptTypes.ANDEQ)
        if (!result_) result_ = consumeToken(builder_, CScriptTypes.XOREQ)
        if (!result_) result_ = consumeToken(builder_, CScriptTypes.OREQ)
        return result_
      }

      /* ********************************************************** */
      // EqualityExpr (CScriptTypes.AND EqualityExpr)*
      private fun BitwiseAndExpr(builder_: PsiBuilder, level_: Int): Boolean {
        if (!recursion_guard_(builder_, level_, "BitwiseAndExpr")) return false
        var result_: Boolean
        val marker_ = enter_section_(builder_, level_, _COLLAPSE_, CScriptTypes.BITWISE_AND_EXPR, "<bitwise and expr>")
        result_ = EqualityExpr(builder_, level_ + 1)
        result_ = result_ && BitwiseAndExpr_1(builder_, level_ + 1)
        exit_section_(builder_, level_, marker_, result_, false, null)
        return result_
      }

      // (CScriptTypes.AND EqualityExpr)*
      private fun BitwiseAndExpr_1(builder_: PsiBuilder, level_: Int): Boolean {
        if (!recursion_guard_(builder_, level_, "BitwiseAndExpr_1")) return false
        while (true) {
          val pos_ = current_position_(builder_)
          if (!BitwiseAndExpr_1_0(builder_, level_ + 1)) break
          if (!empty_element_parsed_guard_(builder_, "BitwiseAndExpr_1", pos_)) break
        }
        return true
      }

      // CScriptTypes.AND EqualityExpr
      private fun BitwiseAndExpr_1_0(builder_: PsiBuilder, level_: Int): Boolean {
        if (!recursion_guard_(builder_, level_, "BitwiseAndExpr_1_0")) return false
        var result_: Boolean
        val marker_ = enter_section_(builder_)
        result_ = consumeToken(builder_, CScriptTypes.AND)
        result_ = result_ && EqualityExpr(builder_, level_ + 1)
        exit_section_(builder_, marker_, null, result_)
        return result_
      }

      /* ********************************************************** */
      // IfDefBlock | Declaration | Statement | Comment
      private fun BlockItem(builder_: PsiBuilder, level_: Int): Boolean {
        if (!recursion_guard_(builder_, level_, "BlockItem")) return false
        var result_: Boolean
        result_ = IfDefBlock(builder_, level_ + 1)
        if (!result_) result_ = Declaration(builder_, level_ + 1, allowLocal = false)
        if (!result_) result_ = Statement(builder_, level_ + 1)
        if (!result_) result_ = Comment(builder_, level_ + 1)
        return result_
      }

      /* ********************************************************** */
      // !(CScriptTypes.RBRACE | CScriptTypes.IF | CScriptTypes.WHILE | CScriptTypes.FOR | CScriptTypes.RETURN | CScriptTypes.BREAK | CScriptTypes.CONTINUE

      //                                | CScriptTypes.SWITCH_KW | CScriptTypes.DO_KW | CScriptTypes.CASE_KW | CScriptTypes.DEFAULT_KW | CScriptTypes.LBRACE

      //                                | CScriptTypes.CONST | CScriptTypes.VOID_KW

      //                                | CScriptTypes.INT_KW | CScriptTypes.INT8_KW | CScriptTypes.INT16_KW | CScriptTypes.INT32_KW | CScriptTypes.INT64_KW

      //                                | CScriptTypes.UINT_KW | CScriptTypes.UINT8_KW | CScriptTypes.UINT16_KW | CScriptTypes.UINT32_KW | CScriptTypes.UINT64_KW

      //                                | CScriptTypes.FLOAT_KW | CScriptTypes.DOUBLE_KW | CScriptTypes.BOOL_KW | CScriptTypes.AUTO_KW | CScriptTypes.AUTO

      //                                | CScriptTypes.PLUSPLUS | CScriptTypes.MINUSMINUS | CScriptTypes.MINUS | CScriptTypes.EXCL | CScriptTypes.AT | CScriptTypes.TILDE | CScriptTypes.LPAREN

      //                                | CScriptTypes.NUMBER_LITERAL | CScriptTypes.STRING_LITERAL | CScriptTypes.FSTRING_START | CScriptTypes.BOOL_LITERAL | CScriptTypes.NULLPTR_KW

      //                                | CScriptTypes.IDENTIFIER | CScriptTypes.COMMENT

      //                                | CScriptTypes.PP_IF | CScriptTypes.PP_ELIF | CScriptTypes.PP_ELSE | CScriptTypes.PP_ENDIF | CScriptTypes.PP_DEFINE | <<eof>>)
      private fun BlockItem_recover(builder_: PsiBuilder, level_: Int): Boolean {
        if (!recursion_guard_(builder_, level_, "BlockItem_recover")) return false
        var result_: Boolean
        val marker_ = enter_section_(builder_, level_, _NOT_)
        result_ = !BlockItem_recover_0(builder_, level_ + 1)
        exit_section_(builder_, level_, marker_, result_, false, null)
        return result_
      }

      // CScriptTypes.RBRACE | CScriptTypes.IF | CScriptTypes.WHILE | CScriptTypes.FOR | CScriptTypes.RETURN | CScriptTypes.BREAK | CScriptTypes.CONTINUE

      //                                | CScriptTypes.SWITCH_KW | CScriptTypes.DO_KW | CScriptTypes.CASE_KW | CScriptTypes.DEFAULT_KW | CScriptTypes.LBRACE

      //                                | CScriptTypes.CONST | CScriptTypes.VOID_KW

      //                                | CScriptTypes.INT_KW | CScriptTypes.INT8_KW | CScriptTypes.INT16_KW | CScriptTypes.INT32_KW | CScriptTypes.INT64_KW

      //                                | CScriptTypes.UINT_KW | CScriptTypes.UINT8_KW | CScriptTypes.UINT16_KW | CScriptTypes.UINT32_KW | CScriptTypes.UINT64_KW

      //                                | CScriptTypes.FLOAT_KW | CScriptTypes.DOUBLE_KW | CScriptTypes.BOOL_KW | CScriptTypes.AUTO_KW | CScriptTypes.AUTO

      //                                | CScriptTypes.PLUSPLUS | CScriptTypes.MINUSMINUS | CScriptTypes.MINUS | CScriptTypes.EXCL | CScriptTypes.AT | CScriptTypes.TILDE | CScriptTypes.LPAREN

      //                                | CScriptTypes.NUMBER_LITERAL | CScriptTypes.STRING_LITERAL | CScriptTypes.FSTRING_START | CScriptTypes.BOOL_LITERAL | CScriptTypes.NULLPTR_KW

      //                                | CScriptTypes.IDENTIFIER | CScriptTypes.COMMENT

      //                                | CScriptTypes.PP_IF | CScriptTypes.PP_ELIF | CScriptTypes.PP_ELSE | CScriptTypes.PP_ENDIF | CScriptTypes.PP_DEFINE | <<eof>>
      private fun BlockItem_recover_0(builder_: PsiBuilder, level_: Int): Boolean {
        if (!recursion_guard_(builder_, level_, "BlockItem_recover_0")) return false
        if (builder_.tokenType in setOf(CScriptTypes.STATIC, CScriptTypes.EXPLICIT_KW, CScriptTypes.PUBLIC, CScriptTypes.AND, CScriptTypes.MUL, CScriptTypes.LBRACE, CScriptTypes.COLONCOLON)) return true
        var result_: Boolean
        val marker_ = enter_section_(builder_)
        result_ = consumeToken(builder_, CScriptTypes.RBRACE)
        if (!result_) result_ = consumeToken(builder_, CScriptTypes.IF)
        if (!result_) result_ = consumeToken(builder_, CScriptTypes.WHILE)
        if (!result_) result_ = consumeToken(builder_, CScriptTypes.FOR)
        if (!result_) result_ = consumeToken(builder_, CScriptTypes.RETURN)
        if (!result_) result_ = consumeToken(builder_, CScriptTypes.BREAK)
        if (!result_) result_ = consumeToken(builder_, CScriptTypes.CONTINUE)
        if (!result_) result_ = consumeToken(builder_, CScriptTypes.SWITCH_KW)
        if (!result_) result_ = consumeToken(builder_, CScriptTypes.DO_KW)
        if (!result_) result_ = consumeToken(builder_, CScriptTypes.CASE_KW)
        if (!result_) result_ = consumeToken(builder_, CScriptTypes.DEFAULT_KW)
        if (!result_) result_ = consumeToken(builder_, CScriptTypes.LBRACE)
        if (!result_) result_ = consumeToken(builder_, CScriptTypes.CONST)
        if (!result_) result_ = consumeToken(builder_, CScriptTypes.VOID_KW)
        if (!result_) result_ = consumeToken(builder_, CScriptTypes.INT_KW)
        if (!result_) result_ = consumeToken(builder_, CScriptTypes.INT8_KW)
        if (!result_) result_ = consumeToken(builder_, CScriptTypes.INT16_KW)
        if (!result_) result_ = consumeToken(builder_, CScriptTypes.INT32_KW)
        if (!result_) result_ = consumeToken(builder_, CScriptTypes.INT64_KW)
        if (!result_) result_ = consumeToken(builder_, CScriptTypes.UINT_KW)
        if (!result_) result_ = consumeToken(builder_, CScriptTypes.UINT8_KW)
        if (!result_) result_ = consumeToken(builder_, CScriptTypes.UINT16_KW)
        if (!result_) result_ = consumeToken(builder_, CScriptTypes.UINT32_KW)
        if (!result_) result_ = consumeToken(builder_, CScriptTypes.UINT64_KW)
        if (!result_) result_ = consumeToken(builder_, CScriptTypes.FLOAT_KW)
        if (!result_) result_ = consumeToken(builder_, CScriptTypes.DOUBLE_KW)
        if (!result_) result_ = consumeToken(builder_, CScriptTypes.BOOL_KW)
        if (!result_) result_ = consumeToken(builder_, CScriptTypes.AUTO_KW)
        if (!result_) result_ = consumeToken(builder_, CScriptTypes.AUTO)
        if (!result_) result_ = consumeToken(builder_, CScriptTypes.PLUSPLUS)
        if (!result_) result_ = consumeToken(builder_, CScriptTypes.MINUSMINUS)
        if (!result_) result_ = consumeToken(builder_, CScriptTypes.MINUS)
        if (!result_) result_ = consumeToken(builder_, CScriptTypes.EXCL)
        if (!result_) result_ = consumeToken(builder_, CScriptTypes.AT)
        if (!result_) result_ = consumeToken(builder_, CScriptTypes.TILDE)
        if (!result_) result_ = consumeToken(builder_, CScriptTypes.LPAREN)
        if (!result_) result_ = consumeToken(builder_, CScriptTypes.NUMBER_LITERAL)
        if (!result_) result_ = consumeToken(builder_, CScriptTypes.STRING_LITERAL)
        if (!result_) result_ = consumeToken(builder_, CScriptTypes.FSTRING_START)
        if (!result_) result_ = consumeToken(builder_, CScriptTypes.BOOL_LITERAL)
        if (!result_) result_ = consumeToken(builder_, CScriptTypes.NULLPTR_KW)
        if (!result_) result_ = consumeToken(builder_, CScriptTypes.IDENTIFIER)
        if (!result_) result_ = consumeToken(builder_, CScriptTypes.COMMENT)
        if (!result_) result_ = consumeToken(builder_, CScriptTypes.PP_IF)
        if (!result_) result_ = consumeToken(builder_, CScriptTypes.PP_ELIF)
        if (!result_) result_ = consumeToken(builder_, CScriptTypes.PP_ELSE)
        if (!result_) result_ = consumeToken(builder_, CScriptTypes.PP_ENDIF)
        if (!result_) result_ = consumeToken(builder_, CScriptTypes.PP_DEFINE)
        if (!result_) result_ = eof(builder_, level_ + 1)
        exit_section_(builder_, marker_, null, result_)
        return result_
      }

      /* ********************************************************** */
      // !(CScriptTypes.RBRACE | <<eof>>) BlockItem
      private fun BlockItem_with_recover(builder_: PsiBuilder, level_: Int): Boolean {
        if (!recursion_guard_(builder_, level_, "BlockItem_with_recover")) return false
        var result_: Boolean
        var pinned_: Boolean
        val marker_ = enter_section_(builder_, level_, _NONE_)
        result_ = BlockItem_with_recover_0(builder_, level_ + 1)
        pinned_ = result_ // pin = 1
        result_ = result_ && BlockItem(builder_, level_ + 1)
        exit_section_(builder_, level_, marker_, result_, pinned_, Parser { b, l -> BlockItem_recover(b, l) })
        return result_ || pinned_
      }

      // !(CScriptTypes.RBRACE | <<eof>>)
      private fun BlockItem_with_recover_0(builder_: PsiBuilder, level_: Int): Boolean {
        if (!recursion_guard_(builder_, level_, "BlockItem_with_recover_0")) return false
        var result_: Boolean
        val marker_ = enter_section_(builder_, level_, _NOT_)
        result_ = !BlockItem_with_recover_0_0(builder_, level_ + 1)
        exit_section_(builder_, level_, marker_, result_, false, null)
        return result_
      }

      // CScriptTypes.RBRACE | <<eof>>
      private fun BlockItem_with_recover_0_0(builder_: PsiBuilder, level_: Int): Boolean {
        if (!recursion_guard_(builder_, level_, "BlockItem_with_recover_0_0")) return false
        var result_: Boolean
        val marker_ = enter_section_(builder_)
        result_ = consumeToken(builder_, CScriptTypes.RBRACE)
        if (!result_) result_ = eof(builder_, level_ + 1)
        exit_section_(builder_, marker_, null, result_)
        return result_
      }

      /* ********************************************************** */
      // CScriptTypes.BREAK    CScriptTypes.SEMICOLON
      private fun BreakStatement(builder_: PsiBuilder, level_: Int): Boolean {
        if (!recursion_guard_(builder_, level_, "BreakStatement")) return false
        if (!nextTokenIs(builder_, CScriptTypes.BREAK)) return false
        var result_: Boolean
        val marker_ = enter_section_(builder_)
        result_ = consumeTokens(builder_, 0, CScriptTypes.BREAK, CScriptTypes.SEMICOLON)
        exit_section_(builder_, marker_, CScriptTypes.BREAK_STATEMENT, result_)
        return result_
      }

      /* ********************************************************** */
      // TypeArgument? ArgList
      private fun CallSuffix(builder_: PsiBuilder, level_: Int): Boolean {
        if (!recursion_guard_(builder_, level_, "CallSuffix")) return false
        if (!nextTokenIs(builder_, "", CScriptTypes.LPAREN, CScriptTypes.LT)) return false
        var result_: Boolean
        val marker_ = enter_section_(builder_)
        result_ = CallSuffix_0(builder_, level_ + 1)
        result_ = result_ && ArgList(builder_, level_ + 1)
        exit_section_(builder_, marker_, null, result_)
        return result_
      }

      // TypeArgument?
      private fun CallSuffix_0(builder_: PsiBuilder, level_: Int): Boolean {
        if (!recursion_guard_(builder_, level_, "CallSuffix_0")) return false
        TypeArgument(builder_, level_ + 1)
        return true
      }

      /* ********************************************************** */
      // ( CScriptTypes.CASE_KW Expr | CScriptTypes.DEFAULT_KW ) CScriptTypes.COLON (NonCaseStatement | VariableDecl)*
      private fun CaseStatement(builder_: PsiBuilder, level_: Int): Boolean {
        if (!recursion_guard_(builder_, level_, "CaseStatement")) return false
        if (!nextTokenIs(builder_, "<case statement>", CScriptTypes.CASE_KW, CScriptTypes.DEFAULT_KW)) return false
        var result_: Boolean
        val marker_ = enter_section_(builder_, level_, _NONE_, CScriptTypes.CASE_STATEMENT, "<case statement>")
        result_ = CaseStatement_0(builder_, level_ + 1)
        result_ = result_ && consumeToken(builder_, CScriptTypes.COLON)
        result_ = result_ && CaseStatement_2(builder_, level_ + 1)
        exit_section_(builder_, level_, marker_, result_, false, null)
        return result_
      }

      // CScriptTypes.CASE_KW Expr | CScriptTypes.DEFAULT_KW
      private fun CaseStatement_0(builder_: PsiBuilder, level_: Int): Boolean {
        if (!recursion_guard_(builder_, level_, "CaseStatement_0")) return false
        var result_: Boolean
        val marker_ = enter_section_(builder_)
        result_ = CaseStatement_0_0(builder_, level_ + 1)
        if (!result_) result_ = consumeToken(builder_, CScriptTypes.DEFAULT_KW)
        exit_section_(builder_, marker_, null, result_)
        return result_
      }

      // CScriptTypes.CASE_KW Expr
      private fun CaseStatement_0_0(builder_: PsiBuilder, level_: Int): Boolean {
        if (!recursion_guard_(builder_, level_, "CaseStatement_0_0")) return false
        var result_: Boolean
        val marker_ = enter_section_(builder_)
        result_ = consumeToken(builder_, CScriptTypes.CASE_KW)
        result_ = result_ && Expr(builder_, level_ + 1)
        exit_section_(builder_, marker_, null, result_)
        return result_
      }

      // (NonCaseStatement | VariableDecl)*
      private fun CaseStatement_2(builder_: PsiBuilder, level_: Int): Boolean {
        if (!recursion_guard_(builder_, level_, "CaseStatement_2")) return false
        while (true) {
          val pos_ = current_position_(builder_)
          if (!CaseStatement_2_0(builder_, level_ + 1)) break
          if (!empty_element_parsed_guard_(builder_, "CaseStatement_2", pos_)) break
        }
        return true
      }

      // NonCaseStatement | VariableDecl
      private fun CaseStatement_2_0(builder_: PsiBuilder, level_: Int): Boolean {
        if (!recursion_guard_(builder_, level_, "CaseStatement_2_0")) return false
        var result_: Boolean
        result_ = NonCaseStatement(builder_, level_ + 1)
        if (!result_) result_ = VariableDecl(builder_, level_ + 1)
        return result_
      }

      /* ********************************************************** */
      // CScriptTypes.LPAREN TypeRef CScriptTypes.RPAREN UnaryExpr

      //            | PrimitiveType CScriptTypes.LPAREN Expr CScriptTypes.RPAREN
      private fun CastExpr(builder_: PsiBuilder, level_: Int): Boolean {
        if (!recursion_guard_(builder_, level_, "CastExpr")) return false
        var result_: Boolean
        val marker_ = enter_section_(builder_, level_, _NONE_, CScriptTypes.CAST_EXPR, "<cast expr>")
        result_ = CastExpr_0(builder_, level_ + 1)
        if (!result_) result_ = CastExpr_1(builder_, level_ + 1)
        exit_section_(builder_, level_, marker_, result_, false, null)
        return result_
      }

      // CScriptTypes.LPAREN TypeRef CScriptTypes.RPAREN UnaryExpr
      private fun CastExpr_0(builder_: PsiBuilder, level_: Int): Boolean {
        if (!recursion_guard_(builder_, level_, "CastExpr_0")) return false
        var result_: Boolean
        val marker_ = enter_section_(builder_)
        result_ = consumeToken(builder_, CScriptTypes.LPAREN)
        result_ = result_ && TypeRef(builder_, level_ + 1)
        result_ = result_ && consumeToken(builder_, CScriptTypes.RPAREN)
        result_ = result_ && UnaryExpr(builder_, level_ + 1)
        exit_section_(builder_, marker_, null, result_)
        return result_
      }

      // PrimitiveType CScriptTypes.LPAREN Expr CScriptTypes.RPAREN
      private fun CastExpr_1(builder_: PsiBuilder, level_: Int): Boolean {
        if (!recursion_guard_(builder_, level_, "CastExpr_1")) return false
        var result_: Boolean
        val marker_ = enter_section_(builder_)
        result_ = PrimitiveType(builder_, level_ + 1)
        result_ = result_ && consumeToken(builder_, CScriptTypes.LPAREN)
        result_ = result_ && Expr(builder_, level_ + 1)
        result_ = result_ && consumeToken(builder_, CScriptTypes.RPAREN)
        exit_section_(builder_, marker_, null, result_)
        return result_
      }

      /* ********************************************************** */
      // UClassDecl? CScriptTypes.CLASS identifier InheritanceList? CScriptTypes.LBRACE ClassMember_with_recover* CScriptTypes.RBRACE CScriptTypes.SEMICOLON?
      private fun ClassDecl(builder_: PsiBuilder, level_: Int): Boolean {
        if (!recursion_guard_(builder_, level_, "ClassDecl")) return false
        if (!nextTokenIs(builder_, "<class decl>", CScriptTypes.CLASS, CScriptTypes.UCLASS_KW)) return false
        var result_: Boolean
        val marker_ = enter_section_(builder_, level_, _NONE_, CScriptTypes.CLASS_DECL, "<class decl>")
        result_ = ClassDecl_0(builder_, level_ + 1)
        result_ = result_ && consumeToken(builder_, CScriptTypes.CLASS)
        result_ = result_ && identifier(builder_, level_ + 1)
        result_ = result_ && ClassDecl_3(builder_, level_ + 1)
        result_ = result_ && consumeToken(builder_, CScriptTypes.LBRACE)
        result_ = result_ && ClassDecl_5(builder_, level_ + 1)
        result_ = result_ && consumeToken(builder_, CScriptTypes.RBRACE)
        result_ = result_ && ClassDecl_7(builder_, level_ + 1)
        exit_section_(builder_, level_, marker_, result_, false, null)
        return result_
      }

      // UClassDecl?
      private fun ClassDecl_0(builder_: PsiBuilder, level_: Int): Boolean {
        if (!recursion_guard_(builder_, level_, "ClassDecl_0")) return false
        UClassDecl(builder_, level_ + 1)
        return true
      }

      // InheritanceList?
      private fun ClassDecl_3(builder_: PsiBuilder, level_: Int): Boolean {
        if (!recursion_guard_(builder_, level_, "ClassDecl_3")) return false
        InheritanceList(builder_, level_ + 1)
        return true
      }

      // ClassMember_with_recover*
      private fun ClassDecl_5(builder_: PsiBuilder, level_: Int): Boolean {
        if (!recursion_guard_(builder_, level_, "ClassDecl_5")) return false
        while (true) {
          val pos_ = current_position_(builder_)
          if (!ClassMember_with_recover(builder_, level_ + 1)) break
          if (!empty_element_parsed_guard_(builder_, "ClassDecl_5", pos_)) break
        }
        return true
      }

      // CScriptTypes.SEMICOLON?
      private fun ClassDecl_7(builder_: PsiBuilder, level_: Int): Boolean {
        if (!recursion_guard_(builder_, level_, "ClassDecl_7")) return false
        consumeToken(builder_, CScriptTypes.SEMICOLON)
        return true
      }

      /* ********************************************************** */
      // IfDefBlock | ConstructorDecl | FunctionDecl | DefaultValueDecl | VariableDecl | Comment
      private fun ClassMember(builder_: PsiBuilder, level_: Int): Boolean {
        if (!recursion_guard_(builder_, level_, "ClassMember")) return false
        if (AccessLabel(builder_) || UsingDecl(builder_, level_ + 1) || DelegateMacro(builder_, level_ + 1)) return true
        var result_: Boolean
        result_ = IfDefBlock(builder_, level_ + 1)
        if (!result_) result_ = AccessMaskDecl(builder_, level_ + 1)
        if (!result_) result_ = ConstructorDecl(builder_, level_ + 1)
        if (!result_) result_ = FunctionDecl(builder_, level_ + 1)
        if (!result_) result_ = DefaultValueDecl(builder_, level_ + 1)
        if (!result_) result_ = VariableDecl(builder_, level_ + 1)
        if (!result_) result_ = Comment(builder_, level_ + 1)
        return result_
      }

      /* ********************************************************** */
      // !(CScriptTypes.RBRACE | CScriptTypes.UFUNCTION_KW | CScriptTypes.UPROPERTY_KW | CScriptTypes.PRIVATE_KW | CScriptTypes.PROTECTED_KW

      //                                 | CScriptTypes.STATIC | CScriptTypes.CONST | CScriptTypes.SHARED_KW | CScriptTypes.EXTERNAL_KW | CScriptTypes.DEFAULT_KW | CScriptTypes.VOID_KW

      //                                 | CScriptTypes.INT_KW | CScriptTypes.INT8_KW | CScriptTypes.INT16_KW | CScriptTypes.INT32_KW | CScriptTypes.INT64_KW

      //                                 | CScriptTypes.UINT_KW | CScriptTypes.UINT8_KW | CScriptTypes.UINT16_KW | CScriptTypes.UINT32_KW | CScriptTypes.UINT64_KW

      //                                 | CScriptTypes.FLOAT_KW | CScriptTypes.DOUBLE_KW | CScriptTypes.BOOL_KW | CScriptTypes.AUTO_KW | CScriptTypes.AUTO

      //                                 | CScriptTypes.TILDE | CScriptTypes.IDENTIFIER | CScriptTypes.COMMENT

      //                                 | CScriptTypes.PP_IF | CScriptTypes.PP_ELIF | CScriptTypes.PP_ELSE | CScriptTypes.PP_ENDIF | CScriptTypes.PP_DEFINE | <<eof>>)
      private fun ClassMember_recover(builder_: PsiBuilder, level_: Int): Boolean {
        if (!recursion_guard_(builder_, level_, "ClassMember_recover")) return false
        var result_: Boolean
        val marker_ = enter_section_(builder_, level_, _NOT_)
        result_ = !ClassMember_recover_0(builder_, level_ + 1)
        exit_section_(builder_, level_, marker_, result_, false, null)
        return result_
      }

      // CScriptTypes.RBRACE | CScriptTypes.UFUNCTION_KW | CScriptTypes.UPROPERTY_KW | CScriptTypes.PRIVATE_KW | CScriptTypes.PROTECTED_KW

      //                                 | CScriptTypes.STATIC | CScriptTypes.CONST | CScriptTypes.SHARED_KW | CScriptTypes.EXTERNAL_KW | CScriptTypes.DEFAULT_KW | CScriptTypes.VOID_KW

      //                                 | CScriptTypes.INT_KW | CScriptTypes.INT8_KW | CScriptTypes.INT16_KW | CScriptTypes.INT32_KW | CScriptTypes.INT64_KW

      //                                 | CScriptTypes.UINT_KW | CScriptTypes.UINT8_KW | CScriptTypes.UINT16_KW | CScriptTypes.UINT32_KW | CScriptTypes.UINT64_KW

      //                                 | CScriptTypes.FLOAT_KW | CScriptTypes.DOUBLE_KW | CScriptTypes.BOOL_KW | CScriptTypes.AUTO_KW | CScriptTypes.AUTO

      //                                 | CScriptTypes.TILDE | CScriptTypes.IDENTIFIER | CScriptTypes.COMMENT

      //                                 | CScriptTypes.PP_IF | CScriptTypes.PP_ELIF | CScriptTypes.PP_ELSE | CScriptTypes.PP_ENDIF | CScriptTypes.PP_DEFINE | <<eof>>
      private fun ClassMember_recover_0(builder_: PsiBuilder, level_: Int): Boolean {
        if (!recursion_guard_(builder_, level_, "ClassMember_recover_0")) return false
        if (builder_.tokenType in setOf(CScriptTypes.STATIC, CScriptTypes.EXPLICIT_KW, CScriptTypes.PUBLIC, CScriptTypes.AND, CScriptTypes.MUL, CScriptTypes.LBRACE, CScriptTypes.COLONCOLON)) return true
        var result_: Boolean
        val marker_ = enter_section_(builder_)
        result_ = consumeToken(builder_, CScriptTypes.RBRACE)
        if (!result_) result_ = consumeToken(builder_, CScriptTypes.UFUNCTION_KW)
        if (!result_) result_ = consumeToken(builder_, CScriptTypes.UPROPERTY_KW)
        if (!result_) result_ = consumeToken(builder_, CScriptTypes.PRIVATE_KW)
        if (!result_) result_ = consumeToken(builder_, CScriptTypes.PROTECTED_KW)
        if (!result_) result_ = consumeToken(builder_, CScriptTypes.STATIC)
        if (!result_) result_ = consumeToken(builder_, CScriptTypes.CONST)
        if (!result_) result_ = consumeToken(builder_, CScriptTypes.SHARED_KW)
        if (!result_) result_ = consumeToken(builder_, CScriptTypes.EXTERNAL_KW)
        if (!result_) result_ = consumeToken(builder_, CScriptTypes.DEFAULT_KW)
        if (!result_) result_ = consumeToken(builder_, CScriptTypes.VOID_KW)
        if (!result_) result_ = consumeToken(builder_, CScriptTypes.INT_KW)
        if (!result_) result_ = consumeToken(builder_, CScriptTypes.INT8_KW)
        if (!result_) result_ = consumeToken(builder_, CScriptTypes.INT16_KW)
        if (!result_) result_ = consumeToken(builder_, CScriptTypes.INT32_KW)
        if (!result_) result_ = consumeToken(builder_, CScriptTypes.INT64_KW)
        if (!result_) result_ = consumeToken(builder_, CScriptTypes.UINT_KW)
        if (!result_) result_ = consumeToken(builder_, CScriptTypes.UINT8_KW)
        if (!result_) result_ = consumeToken(builder_, CScriptTypes.UINT16_KW)
        if (!result_) result_ = consumeToken(builder_, CScriptTypes.UINT32_KW)
        if (!result_) result_ = consumeToken(builder_, CScriptTypes.UINT64_KW)
        if (!result_) result_ = consumeToken(builder_, CScriptTypes.FLOAT_KW)
        if (!result_) result_ = consumeToken(builder_, CScriptTypes.DOUBLE_KW)
        if (!result_) result_ = consumeToken(builder_, CScriptTypes.BOOL_KW)
        if (!result_) result_ = consumeToken(builder_, CScriptTypes.AUTO_KW)
        if (!result_) result_ = consumeToken(builder_, CScriptTypes.AUTO)
        if (!result_) result_ = consumeToken(builder_, CScriptTypes.TILDE)
        if (!result_) result_ = consumeToken(builder_, CScriptTypes.IDENTIFIER)
        if (!result_) result_ = consumeToken(builder_, CScriptTypes.COMMENT)
        if (!result_) result_ = consumeToken(builder_, CScriptTypes.PP_IF)
        if (!result_) result_ = consumeToken(builder_, CScriptTypes.PP_ELIF)
        if (!result_) result_ = consumeToken(builder_, CScriptTypes.PP_ELSE)
        if (!result_) result_ = consumeToken(builder_, CScriptTypes.PP_ENDIF)
        if (!result_) result_ = consumeToken(builder_, CScriptTypes.PP_DEFINE)
        if (!result_) result_ = eof(builder_, level_ + 1)
        exit_section_(builder_, marker_, null, result_)
        return result_
      }

      /* ********************************************************** */
      // !(CScriptTypes.RBRACE | <<eof>>) ClassMember
      private fun ClassMember_with_recover(builder_: PsiBuilder, level_: Int): Boolean {
        if (!recursion_guard_(builder_, level_, "ClassMember_with_recover")) return false
        var result_: Boolean
        var pinned_: Boolean
        val marker_ = enter_section_(builder_, level_, _NONE_)
        result_ = ClassMember_with_recover_0(builder_, level_ + 1)
        pinned_ = result_ // pin = 1
        result_ = result_ && ClassMember(builder_, level_ + 1)
        exit_section_(builder_, level_, marker_, result_, pinned_, Parser { b, l -> ClassMember_recover(b, l) })
        return result_ || pinned_
      }

      // !(CScriptTypes.RBRACE | <<eof>>)
      private fun ClassMember_with_recover_0(builder_: PsiBuilder, level_: Int): Boolean {
        if (!recursion_guard_(builder_, level_, "ClassMember_with_recover_0")) return false
        var result_: Boolean
        val marker_ = enter_section_(builder_, level_, _NOT_)
        result_ = !ClassMember_with_recover_0_0(builder_, level_ + 1)
        exit_section_(builder_, level_, marker_, result_, false, null)
        return result_
      }

      // CScriptTypes.RBRACE | <<eof>>
      private fun ClassMember_with_recover_0_0(builder_: PsiBuilder, level_: Int): Boolean {
        if (!recursion_guard_(builder_, level_, "ClassMember_with_recover_0_0")) return false
        var result_: Boolean
        val marker_ = enter_section_(builder_)
        result_ = consumeToken(builder_, CScriptTypes.RBRACE)
        if (!result_) result_ = eof(builder_, level_ + 1)
        exit_section_(builder_, marker_, null, result_)
        return result_
      }

      /* ********************************************************** */
      // AssignmentExpr (CScriptTypes.COMMA AssignmentExpr)*
      private fun CommaExpr(builder_: PsiBuilder, level_: Int): Boolean {
        if (!recursion_guard_(builder_, level_, "CommaExpr")) return false
        var result_: Boolean
        val marker_ = enter_section_(builder_, level_, _COLLAPSE_, CScriptTypes.COMMA_EXPR, "<comma expr>")
        result_ = AssignmentExpr(builder_, level_ + 1)
        result_ = result_ && CommaExpr_1(builder_, level_ + 1)
        exit_section_(builder_, level_, marker_, result_, false, null)
        return result_
      }

      // (CScriptTypes.COMMA AssignmentExpr)*
      private fun CommaExpr_1(builder_: PsiBuilder, level_: Int): Boolean {
        if (!recursion_guard_(builder_, level_, "CommaExpr_1")) return false
        while (true) {
          val pos_ = current_position_(builder_)
          if (!CommaExpr_1_0(builder_, level_ + 1)) break
          if (!empty_element_parsed_guard_(builder_, "CommaExpr_1", pos_)) break
        }
        return true
      }

      // CScriptTypes.COMMA AssignmentExpr
      private fun CommaExpr_1_0(builder_: PsiBuilder, level_: Int): Boolean {
        if (!recursion_guard_(builder_, level_, "CommaExpr_1_0")) return false
        var result_: Boolean
        val marker_ = enter_section_(builder_)
        result_ = consumeToken(builder_, CScriptTypes.COMMA)
        result_ = result_ && AssignmentExpr(builder_, level_ + 1)
        exit_section_(builder_, marker_, null, result_)
        return result_
      }

      /* ********************************************************** */
      // CScriptTypes.COMMENT
      private fun Comment(builder_: PsiBuilder, level_: Int): Boolean {
        if (!recursion_guard_(builder_, level_, "Comment")) return false
        if (!nextTokenIs(builder_, CScriptTypes.COMMENT)) return false
        var result_: Boolean
        val marker_ = enter_section_(builder_)
        result_ = consumeToken(builder_, CScriptTypes.COMMENT)
        exit_section_(builder_, marker_, CScriptTypes.COMMENT_NODE, result_)
        return result_
      }

      /* ********************************************************** */
      // CScriptTypes.LBRACE BlockItem_with_recover* CScriptTypes.RBRACE
      private fun CompoundStatement(builder_: PsiBuilder, level_: Int): Boolean {
        if (!recursion_guard_(builder_, level_, "CompoundStatement")) return false
        if (!nextTokenIs(builder_, CScriptTypes.LBRACE)) return false
        var result_: Boolean
        val marker_ = enter_section_(builder_)
        result_ = consumeToken(builder_, CScriptTypes.LBRACE)
        result_ = result_ && CompoundStatement_1(builder_, level_ + 1)
        result_ = result_ && consumeToken(builder_, CScriptTypes.RBRACE)
        exit_section_(builder_, marker_, CScriptTypes.COMPOUND_STATEMENT, result_)
        return result_
      }

      // BlockItem_with_recover*
      private fun CompoundStatement_1(builder_: PsiBuilder, level_: Int): Boolean {
        if (!recursion_guard_(builder_, level_, "CompoundStatement_1")) return false
        while (true) {
          val pos_ = current_position_(builder_)
          if (!BlockItem_with_recover(builder_, level_ + 1)) break
          if (!empty_element_parsed_guard_(builder_, "CompoundStatement_1", pos_)) break
        }
        return true
      }

      /* ********************************************************** */
      // LogicalOrExpr (CScriptTypes.QUEST Expr? CScriptTypes.COLON AssignmentExpr)?
      private fun ConditionalExpr(builder_: PsiBuilder, level_: Int): Boolean {
        if (!recursion_guard_(builder_, level_, "ConditionalExpr")) return false
        var result_: Boolean
        val marker_ = enter_section_(builder_, level_, _COLLAPSE_, CScriptTypes.CONDITIONAL_EXPR, "<conditional expr>")
        result_ = LogicalOrExpr(builder_, level_ + 1)
        result_ = result_ && ConditionalExpr_1(builder_, level_ + 1)
        exit_section_(builder_, level_, marker_, result_, false, null)
        return result_
      }

      // (CScriptTypes.QUEST Expr? CScriptTypes.COLON AssignmentExpr)?
      private fun ConditionalExpr_1(builder_: PsiBuilder, level_: Int): Boolean {
        if (!recursion_guard_(builder_, level_, "ConditionalExpr_1")) return false
        ConditionalExpr_1_0(builder_, level_ + 1)
        return true
      }

      // CScriptTypes.QUEST Expr? CScriptTypes.COLON AssignmentExpr
      private fun ConditionalExpr_1_0(builder_: PsiBuilder, level_: Int): Boolean {
        if (!recursion_guard_(builder_, level_, "ConditionalExpr_1_0")) return false
        var result_: Boolean
        val marker_ = enter_section_(builder_)
        result_ = consumeToken(builder_, CScriptTypes.QUEST)
        result_ = result_ && ConditionalExpr_1_0_1(builder_, level_ + 1)
        result_ = result_ && consumeToken(builder_, CScriptTypes.COLON)
        result_ = result_ && AssignmentExpr(builder_, level_ + 1)
        exit_section_(builder_, marker_, null, result_)
        return result_
      }

      // Expr?
      private fun ConditionalExpr_1_0_1(builder_: PsiBuilder, level_: Int): Boolean {
        if (!recursion_guard_(builder_, level_, "ConditionalExpr_1_0_1")) return false
        Expr(builder_, level_ + 1)
        return true
      }

      /* ********************************************************** */
      // AccessSpecifier?

      //                     identifier

      //                     ParameterList

      //                     (CScriptTypes.SEMICOLON | CompoundStatement CScriptTypes.SEMICOLON?)
      private fun ConstructorDecl(builder_: PsiBuilder, level_: Int): Boolean {
        if (!recursion_guard_(builder_, level_, "ConstructorDecl")) return false
        var result_: Boolean
        val marker_ = enter_section_(builder_, level_, _NONE_, CScriptTypes.CONSTRUCTOR_DECL, "<constructor decl>")
        result_ = ConstructorDecl_0(builder_, level_ + 1)
        result_ = result_ && identifier(builder_, level_ + 1)
        result_ = result_ && ParameterList(builder_, level_ + 1)
        if (result_ && builder_.tokenType == CScriptTypes.COLON) {
          builder_.advanceLexer()
          if (builder_.tokenType == CScriptTypes.SUPER) builder_.remapCurrentToken(CScriptTypes.IDENTIFIER)
          result_ = TypeRef(builder_, level_ + 1) && CallSuffix(builder_, level_ + 1)
        }
        result_ = result_ && ConstructorDecl_3(builder_, level_ + 1)
        exit_section_(builder_, level_, marker_, result_, false, null)
        return result_
      }

      // AccessSpecifier?
      private fun ConstructorDecl_0(builder_: PsiBuilder, level_: Int): Boolean {
        if (!recursion_guard_(builder_, level_, "ConstructorDecl_0")) return false
        AccessSpecifier(builder_, level_ + 1)
        return true
      }

      // CScriptTypes.SEMICOLON | CompoundStatement CScriptTypes.SEMICOLON?
      private fun ConstructorDecl_3(builder_: PsiBuilder, level_: Int): Boolean {
        if (!recursion_guard_(builder_, level_, "ConstructorDecl_3")) return false
        var result_: Boolean
        val marker_ = enter_section_(builder_)
        result_ = consumeToken(builder_, CScriptTypes.SEMICOLON)
        if (!result_) result_ = ConstructorDecl_3_1(builder_, level_ + 1)
        exit_section_(builder_, marker_, null, result_)
        return result_
      }

      // CompoundStatement CScriptTypes.SEMICOLON?
      private fun ConstructorDecl_3_1(builder_: PsiBuilder, level_: Int): Boolean {
        if (!recursion_guard_(builder_, level_, "ConstructorDecl_3_1")) return false
        var result_: Boolean
        val marker_ = enter_section_(builder_)
        result_ = CompoundStatement(builder_, level_ + 1)
        result_ = result_ && ConstructorDecl_3_1_1(builder_, level_ + 1)
        exit_section_(builder_, marker_, null, result_)
        return result_
      }

      // CScriptTypes.SEMICOLON?
      private fun ConstructorDecl_3_1_1(builder_: PsiBuilder, level_: Int): Boolean {
        if (!recursion_guard_(builder_, level_, "ConstructorDecl_3_1_1")) return false
        consumeToken(builder_, CScriptTypes.SEMICOLON)
        return true
      }

      /* ********************************************************** */
      // CScriptTypes.CONTINUE CScriptTypes.SEMICOLON
      private fun ContinueStatement(builder_: PsiBuilder, level_: Int): Boolean {
        if (!recursion_guard_(builder_, level_, "ContinueStatement")) return false
        if (!nextTokenIs(builder_, CScriptTypes.CONTINUE)) return false
        var result_: Boolean
        val marker_ = enter_section_(builder_)
        result_ = consumeTokens(builder_, 0, CScriptTypes.CONTINUE, CScriptTypes.SEMICOLON)
        exit_section_(builder_, marker_, CScriptTypes.CONTINUE_STATEMENT, result_)
        return result_
      }

      /* ********************************************************** */
      // PrimitiveType | CScriptTypes.QUEST | CScriptTypes.AUTO_KW | CScriptTypes.AUTO | identifier
      private fun DataType(builder_: PsiBuilder, level_: Int): Boolean {
        if (!recursion_guard_(builder_, level_, "DataType")) return false
        var result_: Boolean
        result_ = PrimitiveType(builder_, level_ + 1)
        if (!result_) result_ = consumeToken(builder_, CScriptTypes.QUEST)
        if (!result_) result_ = consumeToken(builder_, CScriptTypes.AUTO_KW)
        if (!result_) result_ = consumeToken(builder_, CScriptTypes.AUTO)
        if (!result_) result_ = identifier(builder_, level_ + 1)
        return result_
      }

      /* ********************************************************** */
      // NamespaceDecl

      //                       | AssetDecl

      //                       | EnumDecl

      //                       | TypedefDecl

      //                       | ClassDecl

      //                       | StructDecl

      //                       | InterfaceDecl

      //                       | EventDecl

      //                       | DelegateDecl

      //                       | MixinDecl

      //                       | FunctionDecl

      //                       | DefaultValueDecl

      //                       | VariableDecl

      //                       | Comment
      private fun Declaration(builder_: PsiBuilder, level_: Int, allowLocal: Boolean = true): Boolean {
        if (!recursion_guard_(builder_, level_, "Declaration")) return false
        var result_: Boolean
        result_ = AccessMaskDecl(builder_, level_ + 1)
        if (!result_) result_ = NamespaceDecl(builder_, level_ + 1)
        if (!result_) result_ = AssetDecl(builder_, level_ + 1)
        if (!result_) result_ = EnumDecl(builder_, level_ + 1)
        if (!result_) result_ = TypedefDecl(builder_, level_ + 1)
        if (!result_) result_ = ClassDecl(builder_, level_ + 1)
        if (!result_) result_ = StructDecl(builder_, level_ + 1)
        if (!result_) result_ = InterfaceDecl(builder_, level_ + 1)
        if (!result_) result_ = EventDecl(builder_, level_ + 1)
        if (!result_) result_ = DelegateDecl(builder_, level_ + 1)
        if (!result_) result_ = MixinDecl(builder_, level_ + 1)
        if (!result_) result_ = FunctionDecl(builder_, level_ + 1, allowLocal)
        if (!result_) result_ = DefaultValueDecl(builder_, level_ + 1)
        if (!result_) result_ = VariableDecl(builder_, level_ + 1)
        if (!result_) result_ = Comment(builder_, level_ + 1)
        return result_
      }

      /* ********************************************************** */
      // 'access' identifier '=' ('private' | 'protected' | 'public') ';'
      private fun AccessMaskDecl(builder_: PsiBuilder, level_: Int): Boolean {
        if (!recursion_guard_(builder_, level_, "AccessMaskDecl")) return false
        if (builder_.tokenType != CScriptTypes.IDENTIFIER || builder_.tokenText != "access") return false
        val marker_ = builder_.mark()
        builder_.advanceLexer()
        var result_ = identifier(builder_, level_ + 1)
        result_ = result_ && consumeToken(builder_, CScriptTypes.EQ)
        result_ = result_ && (consumeToken(builder_, CScriptTypes.PRIVATE_KW) ||
            consumeToken(builder_, CScriptTypes.PROTECTED_KW) ||
            consumeToken(builder_, CScriptTypes.PUBLIC))
        result_ = result_ && consumeToken(builder_, CScriptTypes.SEMICOLON)
        if (result_) marker_.drop() else marker_.rollbackTo()
        return result_
      }

      /* ********************************************************** */
      // TypeRef TypeMod?
      private fun DeclarationSpecifier(builder_: PsiBuilder, level_: Int): Boolean {
        if (!recursion_guard_(builder_, level_, "DeclarationSpecifier")) return false
        var result_: Boolean
        val marker_ = enter_section_(builder_)
        result_ = TypeRef(builder_, level_ + 1)
        result_ = result_ && DeclarationSpecifier_1(builder_, level_ + 1)
        exit_section_(builder_, marker_, null, result_)
        return result_
      }

      // TypeMod?
      private fun DeclarationSpecifier_1(builder_: PsiBuilder, level_: Int): Boolean {
        if (!recursion_guard_(builder_, level_, "DeclarationSpecifier_1")) return false
        TypeMod(builder_, level_ + 1)
        return true
      }

      /* ********************************************************** */
      // CScriptTypes.DEFAULT_KW Expr CScriptTypes.SEMICOLON
      private fun DefaultValueDecl(builder_: PsiBuilder, level_: Int): Boolean {
        if (!recursion_guard_(builder_, level_, "DefaultValueDecl")) return false
        if (!nextTokenIs(builder_, CScriptTypes.DEFAULT_KW)) return false
        var result_: Boolean
        val marker_ = enter_section_(builder_)
        result_ = consumeToken(builder_, CScriptTypes.DEFAULT_KW)
        result_ = result_ && Expr(builder_, level_ + 1)
        result_ = result_ && consumeToken(builder_, CScriptTypes.SEMICOLON)
        exit_section_(builder_, marker_, CScriptTypes.DEFAULT_VALUE_DECL, result_)
        return result_
      }

      /* ********************************************************** */
      // CScriptTypes.DELEGATE_KW FunctionDecl
      private fun DelegateDecl(builder_: PsiBuilder, level_: Int): Boolean {
        if (!recursion_guard_(builder_, level_, "DelegateDecl")) return false
        if (!nextTokenIs(builder_, CScriptTypes.DELEGATE_KW)) return false
        var result_: Boolean
        val marker_ = enter_section_(builder_)
        result_ = consumeToken(builder_, CScriptTypes.DELEGATE_KW)
        result_ = result_ && FunctionDecl(builder_, level_ + 1)
        exit_section_(builder_, marker_, CScriptTypes.DELEGATE_DECL, result_)
        return result_
      }

      /* ********************************************************** */
      // CScriptTypes.DO_KW Statement CScriptTypes.WHILE ParenthesizedExpr CScriptTypes.SEMICOLON
      private fun DoStatement(builder_: PsiBuilder, level_: Int): Boolean {
        if (!recursion_guard_(builder_, level_, "DoStatement")) return false
        if (!nextTokenIs(builder_, CScriptTypes.DO_KW)) return false
        var result_: Boolean
        val marker_ = enter_section_(builder_)
        result_ = consumeToken(builder_, CScriptTypes.DO_KW)
        result_ = result_ && Statement(builder_, level_ + 1)
        result_ = result_ && consumeToken(builder_, CScriptTypes.WHILE)
        result_ = result_ && ParenthesizedExpr(builder_, level_ + 1)
        result_ = result_ && consumeToken(builder_, CScriptTypes.SEMICOLON)
        exit_section_(builder_, marker_, CScriptTypes.DO_STATEMENT, result_)
        return result_
      }

      /* ********************************************************** */
      // CScriptTypes.ELSE Statement
      private fun ElseClause(builder_: PsiBuilder, level_: Int): Boolean {
        if (!recursion_guard_(builder_, level_, "ElseClause")) return false
        if (!nextTokenIs(builder_, CScriptTypes.ELSE)) return false
        var result_: Boolean
        val marker_ = enter_section_(builder_)
        result_ = consumeToken(builder_, CScriptTypes.ELSE)
        result_ = result_ && Statement(builder_, level_ + 1)
        exit_section_(builder_, marker_, CScriptTypes.ELSE_CLAUSE, result_)
        return result_
      }

      /* ********************************************************** */
      // UEnumDecl? CScriptTypes.ENUM identifier CScriptTypes.LBRACE EnumVariant_with_recover* CScriptTypes.RBRACE CScriptTypes.SEMICOLON?
      private fun EnumDecl(builder_: PsiBuilder, level_: Int): Boolean {
        if (!recursion_guard_(builder_, level_, "EnumDecl")) return false
        if (!nextTokenIs(builder_, "<enum decl>", CScriptTypes.ENUM, CScriptTypes.UENUM_KW)) return false
        var result_: Boolean
        var pinned_: Boolean
        val marker_ = enter_section_(builder_, level_, _NONE_, CScriptTypes.ENUM_DECL, "<enum decl>")
        result_ = EnumDecl_0(builder_, level_ + 1)
        result_ = result_ && consumeToken(builder_, CScriptTypes.ENUM)
        pinned_ = result_ // pin = 2
        if (result_) consumeToken(builder_, CScriptTypes.CLASS)
        result_ = result_ && report_error_(builder_, identifier(builder_, level_ + 1))
        if (result_ && consumeToken(builder_, CScriptTypes.COLON)) result_ = TypeRef(builder_, level_ + 1)
        result_ = pinned_ && report_error_(builder_, consumeToken(builder_, CScriptTypes.LBRACE)) && result_
        result_ = pinned_ && report_error_(builder_, EnumDecl_4(builder_, level_ + 1)) && result_
        result_ = pinned_ && report_error_(builder_, consumeToken(builder_, CScriptTypes.RBRACE)) && result_
        result_ = pinned_ && EnumDecl_6(builder_, level_ + 1) && result_
        exit_section_(builder_, level_, marker_, result_, pinned_, null)
        return result_ || pinned_
      }

      // UEnumDecl?
      private fun EnumDecl_0(builder_: PsiBuilder, level_: Int): Boolean {
        if (!recursion_guard_(builder_, level_, "EnumDecl_0")) return false
        UEnumDecl(builder_, level_ + 1)
        return true
      }

      // EnumVariant_with_recover*
      private fun EnumDecl_4(builder_: PsiBuilder, level_: Int): Boolean {
        if (!recursion_guard_(builder_, level_, "EnumDecl_4")) return false
        while (true) {
          val pos_ = current_position_(builder_)
          if (!EnumVariant_with_recover(builder_, level_ + 1)) break
          if (!empty_element_parsed_guard_(builder_, "EnumDecl_4", pos_)) break
        }
        return true
      }

      // CScriptTypes.SEMICOLON?
      private fun EnumDecl_6(builder_: PsiBuilder, level_: Int): Boolean {
        if (!recursion_guard_(builder_, level_, "EnumDecl_6")) return false
        consumeToken(builder_, CScriptTypes.SEMICOLON)
        return true
      }

      /* ********************************************************** */
      // identifier (CScriptTypes.EQ Expr)? CScriptTypes.COMMA?
      private fun EnumVariant(builder_: PsiBuilder, level_: Int): Boolean {
        if (!recursion_guard_(builder_, level_, "EnumVariant")) return false
        if (!nextTokenIs(builder_, CScriptTypes.IDENTIFIER)) return false
        var result_: Boolean
        val marker_ = enter_section_(builder_)
        result_ = identifier(builder_, level_ + 1)
        result_ = result_ && EnumVariant_1(builder_, level_ + 1)
        result_ = result_ && EnumVariant_2(builder_, level_ + 1)
        exit_section_(builder_, marker_, CScriptTypes.ENUM_VARIANT, result_)
        return result_
      }

      // (CScriptTypes.EQ Expr)?
      private fun EnumVariant_1(builder_: PsiBuilder, level_: Int): Boolean {
        if (!recursion_guard_(builder_, level_, "EnumVariant_1")) return false
        EnumVariant_1_0(builder_, level_ + 1)
        return true
      }

      // CScriptTypes.EQ Expr
      private fun EnumVariant_1_0(builder_: PsiBuilder, level_: Int): Boolean {
        if (!recursion_guard_(builder_, level_, "EnumVariant_1_0")) return false
        var result_: Boolean
        val marker_ = enter_section_(builder_)
        result_ = consumeToken(builder_, CScriptTypes.EQ)
        result_ = result_ && Expr(builder_, level_ + 1)
        exit_section_(builder_, marker_, null, result_)
        return result_
      }

      // CScriptTypes.COMMA?
      private fun EnumVariant_2(builder_: PsiBuilder, level_: Int): Boolean {
        if (!recursion_guard_(builder_, level_, "EnumVariant_2")) return false
        consumeToken(builder_, CScriptTypes.COMMA)
        return true
      }

      /* ********************************************************** */
      // !(CScriptTypes.RBRACE | CScriptTypes.IDENTIFIER | <<eof>>)
      private fun EnumVariant_recover(builder_: PsiBuilder, level_: Int): Boolean {
        if (!recursion_guard_(builder_, level_, "EnumVariant_recover")) return false
        var result_: Boolean
        val marker_ = enter_section_(builder_, level_, _NOT_)
        result_ = !EnumVariant_recover_0(builder_, level_ + 1)
        exit_section_(builder_, level_, marker_, result_, false, null)
        return result_
      }

      // CScriptTypes.RBRACE | CScriptTypes.IDENTIFIER | <<eof>>
      private fun EnumVariant_recover_0(builder_: PsiBuilder, level_: Int): Boolean {
        if (!recursion_guard_(builder_, level_, "EnumVariant_recover_0")) return false
        var result_: Boolean
        val marker_ = enter_section_(builder_)
        result_ = consumeToken(builder_, CScriptTypes.RBRACE)
        if (!result_) result_ = consumeToken(builder_, CScriptTypes.IDENTIFIER)
        if (!result_) result_ = eof(builder_, level_ + 1)
        exit_section_(builder_, marker_, null, result_)
        return result_
      }

      /* ********************************************************** */
      // !(CScriptTypes.RBRACE | <<eof>>) EnumVariant
      private fun EnumVariant_with_recover(builder_: PsiBuilder, level_: Int): Boolean {
        if (!recursion_guard_(builder_, level_, "EnumVariant_with_recover")) return false
        var result_: Boolean
        var pinned_: Boolean
        val marker_ = enter_section_(builder_, level_, _NONE_)
        result_ = EnumVariant_with_recover_0(builder_, level_ + 1)
        pinned_ = result_ // pin = 1
        result_ = result_ && EnumVariant(builder_, level_ + 1)
        exit_section_(builder_, level_, marker_, result_, pinned_, Parser { b, l -> EnumVariant_recover(b, l) })
        return result_ || pinned_
      }

      // !(CScriptTypes.RBRACE | <<eof>>)
      private fun EnumVariant_with_recover_0(builder_: PsiBuilder, level_: Int): Boolean {
        if (!recursion_guard_(builder_, level_, "EnumVariant_with_recover_0")) return false
        var result_: Boolean
        val marker_ = enter_section_(builder_, level_, _NOT_)
        result_ = !EnumVariant_with_recover_0_0(builder_, level_ + 1)
        exit_section_(builder_, level_, marker_, result_, false, null)
        return result_
      }

      // CScriptTypes.RBRACE | <<eof>>
      private fun EnumVariant_with_recover_0_0(builder_: PsiBuilder, level_: Int): Boolean {
        if (!recursion_guard_(builder_, level_, "EnumVariant_with_recover_0_0")) return false
        var result_: Boolean
        val marker_ = enter_section_(builder_)
        result_ = consumeToken(builder_, CScriptTypes.RBRACE)
        if (!result_) result_ = eof(builder_, level_ + 1)
        exit_section_(builder_, marker_, null, result_)
        return result_
      }

      /* ********************************************************** */
      // RelationalExpr ((CScriptTypes.EQEQ | CScriptTypes.EXCLEQ) RelationalExpr)*
      private fun EqualityExpr(builder_: PsiBuilder, level_: Int): Boolean {
        if (!recursion_guard_(builder_, level_, "EqualityExpr")) return false
        var result_: Boolean
        val marker_ = enter_section_(builder_, level_, _COLLAPSE_, CScriptTypes.EQUALITY_EXPR, "<equality expr>")
        result_ = RelationalExpr(builder_, level_ + 1)
        result_ = result_ && EqualityExpr_1(builder_, level_ + 1)
        exit_section_(builder_, level_, marker_, result_, false, null)
        return result_
      }

      // ((CScriptTypes.EQEQ | CScriptTypes.EXCLEQ) RelationalExpr)*
      private fun EqualityExpr_1(builder_: PsiBuilder, level_: Int): Boolean {
        if (!recursion_guard_(builder_, level_, "EqualityExpr_1")) return false
        while (true) {
          val pos_ = current_position_(builder_)
          if (!EqualityExpr_1_0(builder_, level_ + 1)) break
          if (!empty_element_parsed_guard_(builder_, "EqualityExpr_1", pos_)) break
        }
        return true
      }

      // (CScriptTypes.EQEQ | CScriptTypes.EXCLEQ) RelationalExpr
      private fun EqualityExpr_1_0(builder_: PsiBuilder, level_: Int): Boolean {
        if (!recursion_guard_(builder_, level_, "EqualityExpr_1_0")) return false
        var result_: Boolean
        val marker_ = enter_section_(builder_)
        result_ = EqualityExpr_1_0_0(builder_, level_ + 1)
        result_ = result_ && RelationalExpr(builder_, level_ + 1)
        exit_section_(builder_, marker_, null, result_)
        return result_
      }

      // CScriptTypes.EQEQ | CScriptTypes.EXCLEQ
      private fun EqualityExpr_1_0_0(builder_: PsiBuilder, level_: Int): Boolean {
        if (!recursion_guard_(builder_, level_, "EqualityExpr_1_0_0")) return false
        var result_: Boolean
        result_ = consumeToken(builder_, CScriptTypes.EQEQ)
        if (!result_) result_ = consumeToken(builder_, CScriptTypes.EXCLEQ)
        if (!result_) result_ = repeatedToken(builder_, CScriptTypes.XOR, 2)
        return result_
      }

      /* ********************************************************** */
      // CScriptTypes.EVENT_KW FunctionDecl
      private fun EventDecl(builder_: PsiBuilder, level_: Int): Boolean {
        if (!recursion_guard_(builder_, level_, "EventDecl")) return false
        if (!nextTokenIs(builder_, CScriptTypes.EVENT_KW)) return false
        var result_: Boolean
        val marker_ = enter_section_(builder_)
        result_ = consumeToken(builder_, CScriptTypes.EVENT_KW)
        result_ = result_ && FunctionDecl(builder_, level_ + 1)
        exit_section_(builder_, marker_, CScriptTypes.EVENT_DECL, result_)
        return result_
      }

      /* ********************************************************** */
      // BitwiseAndExpr ((CScriptTypes.XOR | CScriptTypes.XOR_KW) BitwiseAndExpr)*
      private fun ExclusiveOrExpr(builder_: PsiBuilder, level_: Int): Boolean {
        if (!recursion_guard_(builder_, level_, "ExclusiveOrExpr")) return false
        var result_: Boolean
        val marker_ = enter_section_(builder_, level_, _COLLAPSE_, CScriptTypes.EXCLUSIVE_OR_EXPR, "<exclusive or expr>")
        result_ = BitwiseAndExpr(builder_, level_ + 1)
        result_ = result_ && ExclusiveOrExpr_1(builder_, level_ + 1)
        exit_section_(builder_, level_, marker_, result_, false, null)
        return result_
      }

      // ((CScriptTypes.XOR | CScriptTypes.XOR_KW) BitwiseAndExpr)*
      private fun ExclusiveOrExpr_1(builder_: PsiBuilder, level_: Int): Boolean {
        if (!recursion_guard_(builder_, level_, "ExclusiveOrExpr_1")) return false
        while (true) {
          val pos_ = current_position_(builder_)
          if (!ExclusiveOrExpr_1_0(builder_, level_ + 1)) break
          if (!empty_element_parsed_guard_(builder_, "ExclusiveOrExpr_1", pos_)) break
        }
        return true
      }

      // (CScriptTypes.XOR | CScriptTypes.XOR_KW) BitwiseAndExpr
      private fun ExclusiveOrExpr_1_0(builder_: PsiBuilder, level_: Int): Boolean {
        if (!recursion_guard_(builder_, level_, "ExclusiveOrExpr_1_0")) return false
        var result_: Boolean
        val marker_ = enter_section_(builder_)
        result_ = ExclusiveOrExpr_1_0_0(builder_, level_ + 1)
        result_ = result_ && BitwiseAndExpr(builder_, level_ + 1)
        exit_section_(builder_, marker_, null, result_)
        return result_
      }

      // CScriptTypes.XOR | CScriptTypes.XOR_KW
      private fun ExclusiveOrExpr_1_0_0(builder_: PsiBuilder, level_: Int): Boolean {
        if (!recursion_guard_(builder_, level_, "ExclusiveOrExpr_1_0_0")) return false
        var result_: Boolean
        result_ = consumeToken(builder_, CScriptTypes.XOR)
        if (!result_) result_ = consumeToken(builder_, CScriptTypes.XOR_KW)
        return result_
      }

      /* ********************************************************** */
      // CommaExpr
      private fun Expr(builder_: PsiBuilder, level_: Int): Boolean {
        if (!recursion_guard_(builder_, level_, "Expr")) return false
        var result_: Boolean
        val marker_ = enter_section_(builder_, level_, _COLLAPSE_, CScriptTypes.EXPR, "<expr>")
        result_ = CommaExpr(builder_, level_ + 1)
        exit_section_(builder_, level_, marker_, result_, false, null)
        return result_
      }

      /* ********************************************************** */
      // Expr CScriptTypes.SEMICOLON
      private fun ExpressionStatement(builder_: PsiBuilder, level_: Int): Boolean {
        if (!recursion_guard_(builder_, level_, "ExpressionStatement")) return false
        var result_: Boolean
        val marker_ = enter_section_(builder_, level_, _NONE_, CScriptTypes.EXPRESSION_STATEMENT, "<expression statement>")
        result_ = Expr(builder_, level_ + 1)
        result_ = result_ && consumeToken(builder_, CScriptTypes.SEMICOLON)
        exit_section_(builder_, level_, marker_, result_, false, null)
        return result_
      }

      /* ********************************************************** */
      // CScriptTypes.FSTRING_START fstring_content* CScriptTypes.FSTRING_END
      private fun FStringExpr(builder_: PsiBuilder, level_: Int): Boolean {
        if (!recursion_guard_(builder_, level_, "FStringExpr")) return false
        if (!nextTokenIs(builder_, CScriptTypes.FSTRING_START)) return false
        var result_: Boolean
        var pinned_: Boolean
        val marker_ = enter_section_(builder_, level_, _NONE_, CScriptTypes.F_STRING_EXPR, null)
        result_ = consumeToken(builder_, CScriptTypes.FSTRING_START)
        pinned_ = result_ // pin = 1
        result_ = result_ && report_error_(builder_, FStringExpr_1(builder_, level_ + 1))
        result_ = pinned_ && consumeToken(builder_, CScriptTypes.FSTRING_END) && result_
        exit_section_(builder_, level_, marker_, result_, pinned_, null)
        return result_ || pinned_
      }

      // fstring_content*
      private fun FStringExpr_1(builder_: PsiBuilder, level_: Int): Boolean {
        if (!recursion_guard_(builder_, level_, "FStringExpr_1")) return false
        while (true) {
          val pos_ = current_position_(builder_)
          if (!fstring_content(builder_, level_ + 1)) break
          if (!empty_element_parsed_guard_(builder_, "FStringExpr_1", pos_)) break
        }
        return true
      }

      /* ********************************************************** */
      // CScriptTypes.FSTRING_COLON CScriptTypes.FSTRING_FORMAT_TEXT?
      private fun FStringFormatSpec(builder_: PsiBuilder, level_: Int): Boolean {
        if (!recursion_guard_(builder_, level_, "FStringFormatSpec")) return false
        if (!nextTokenIs(builder_, CScriptTypes.FSTRING_COLON)) return false
        var result_: Boolean
        var pinned_: Boolean
        val marker_ = enter_section_(builder_, level_, _NONE_, CScriptTypes.F_STRING_FORMAT_SPEC, null)
        result_ = consumeToken(builder_, CScriptTypes.FSTRING_COLON)
        pinned_ = result_ // pin = 1
        result_ = result_ && FStringFormatSpec_1(builder_, level_ + 1)
        exit_section_(builder_, level_, marker_, result_, pinned_, null)
        return result_ || pinned_
      }

      // CScriptTypes.FSTRING_FORMAT_TEXT?
      private fun FStringFormatSpec_1(builder_: PsiBuilder, level_: Int): Boolean {
        if (!recursion_guard_(builder_, level_, "FStringFormatSpec_1")) return false
        consumeToken(builder_, CScriptTypes.FSTRING_FORMAT_TEXT)
        return true
      }

      /* ********************************************************** */
      // CScriptTypes.FSTRING_LBRACE Expr CScriptTypes.EQ? FStringFormatSpec? CScriptTypes.FSTRING_RBRACE
      private fun FStringInterp(builder_: PsiBuilder, level_: Int): Boolean {
        if (!recursion_guard_(builder_, level_, "FStringInterp")) return false
        if (!nextTokenIs(builder_, CScriptTypes.FSTRING_LBRACE)) return false
        var result_: Boolean
        var pinned_: Boolean
        val marker_ = enter_section_(builder_, level_, _NONE_, CScriptTypes.F_STRING_INTERP, null)
        result_ = consumeToken(builder_, CScriptTypes.FSTRING_LBRACE)
        pinned_ = result_ // pin = 1
        result_ = result_ && report_error_(builder_, Expr(builder_, level_ + 1))
        result_ = pinned_ && report_error_(builder_, FStringInterp_2(builder_, level_ + 1)) && result_
        result_ = pinned_ && report_error_(builder_, FStringInterp_3(builder_, level_ + 1)) && result_
        result_ = pinned_ && consumeToken(builder_, CScriptTypes.FSTRING_RBRACE) && result_
        exit_section_(builder_, level_, marker_, result_, pinned_, null)
        return result_ || pinned_
      }

      // CScriptTypes.EQ?
      private fun FStringInterp_2(builder_: PsiBuilder, level_: Int): Boolean {
        if (!recursion_guard_(builder_, level_, "FStringInterp_2")) return false
        consumeToken(builder_, CScriptTypes.EQ)
        return true
      }

      // FStringFormatSpec?
      private fun FStringInterp_3(builder_: PsiBuilder, level_: Int): Boolean {
        if (!recursion_guard_(builder_, level_, "FStringInterp_3")) return false
        FStringFormatSpec(builder_, level_ + 1)
        return true
      }

      /* ********************************************************** */
      // CScriptTypes.DOT identifier
      private fun FieldSuffix(builder_: PsiBuilder, level_: Int): Boolean {
        if (!recursion_guard_(builder_, level_, "FieldSuffix")) return false
        if (!nextTokenIs(builder_, CScriptTypes.DOT)) return false
        var result_: Boolean
        val marker_ = enter_section_(builder_)
        result_ = consumeToken(builder_, CScriptTypes.DOT)
        result_ = result_ && FunctionName(builder_, level_ + 1)
        exit_section_(builder_, marker_, null, result_)
        return result_
      }

      /* ********************************************************** */
      // ( VariableDecl | Expr? CScriptTypes.SEMICOLON ) Expr? CScriptTypes.SEMICOLON Expr?
      private fun ForHeader(builder_: PsiBuilder, level_: Int): Boolean {
        if (!recursion_guard_(builder_, level_, "ForHeader")) return false
        var result_: Boolean
        val marker_ = enter_section_(builder_)
        result_ = ForHeader_0(builder_, level_ + 1)
        result_ = result_ && ForHeader_1(builder_, level_ + 1)
        result_ = result_ && consumeToken(builder_, CScriptTypes.SEMICOLON)
        result_ = result_ && ForHeader_3(builder_, level_ + 1)
        exit_section_(builder_, marker_, null, result_)
        return result_
      }

      // VariableDecl | Expr? CScriptTypes.SEMICOLON
      private fun ForHeader_0(builder_: PsiBuilder, level_: Int): Boolean {
        if (!recursion_guard_(builder_, level_, "ForHeader_0")) return false
        var result_: Boolean
        val marker_ = enter_section_(builder_)
        result_ = VariableDecl(builder_, level_ + 1)
        if (!result_) result_ = ForHeader_0_1(builder_, level_ + 1)
        exit_section_(builder_, marker_, null, result_)
        return result_
      }

      // Expr? CScriptTypes.SEMICOLON
      private fun ForHeader_0_1(builder_: PsiBuilder, level_: Int): Boolean {
        if (!recursion_guard_(builder_, level_, "ForHeader_0_1")) return false
        var result_: Boolean
        val marker_ = enter_section_(builder_)
        result_ = ForHeader_0_1_0(builder_, level_ + 1)
        result_ = result_ && consumeToken(builder_, CScriptTypes.SEMICOLON)
        exit_section_(builder_, marker_, null, result_)
        return result_
      }

      // Expr?
      private fun ForHeader_0_1_0(builder_: PsiBuilder, level_: Int): Boolean {
        if (!recursion_guard_(builder_, level_, "ForHeader_0_1_0")) return false
        Expr(builder_, level_ + 1)
        return true
      }

      // Expr?
      private fun ForHeader_1(builder_: PsiBuilder, level_: Int): Boolean {
        if (!recursion_guard_(builder_, level_, "ForHeader_1")) return false
        Expr(builder_, level_ + 1)
        return true
      }

      // Expr?
      private fun ForHeader_3(builder_: PsiBuilder, level_: Int): Boolean {
        if (!recursion_guard_(builder_, level_, "ForHeader_3")) return false
        Expr(builder_, level_ + 1)
        return true
      }

      /* ********************************************************** */
      // CScriptTypes.FOR CScriptTypes.LPAREN ForHeader CScriptTypes.RPAREN Statement
      private fun ForStatement(builder_: PsiBuilder, level_: Int): Boolean {
        if (!recursion_guard_(builder_, level_, "ForStatement")) return false
        if (!nextTokenIs(builder_, CScriptTypes.FOR)) return false
        var result_: Boolean
        val marker_ = enter_section_(builder_)
        result_ = consumeTokens(builder_, 0, CScriptTypes.FOR, CScriptTypes.LPAREN)
        result_ = result_ && ForHeader(builder_, level_ + 1)
        result_ = result_ && consumeToken(builder_, CScriptTypes.RPAREN)
        result_ = result_ && Statement(builder_, level_ + 1)
        exit_section_(builder_, marker_, CScriptTypes.FOR_STATEMENT, result_)
        return result_
      }

      /* ********************************************************** */
      // CScriptTypes.FOR CScriptTypes.LPAREN ForeachVarDecl CScriptTypes.COLON Expr CScriptTypes.RPAREN Statement
      private fun ForeachStatement(builder_: PsiBuilder, level_: Int): Boolean {
        if (!recursion_guard_(builder_, level_, "ForeachStatement")) return false
        if (!nextTokenIs(builder_, CScriptTypes.FOR)) return false
        var result_: Boolean
        val marker_ = enter_section_(builder_)
        result_ = consumeTokens(builder_, 0, CScriptTypes.FOR, CScriptTypes.LPAREN)
        result_ = result_ && ForeachVarDecl(builder_, level_ + 1)
        result_ = result_ && consumeToken(builder_, CScriptTypes.COLON)
        result_ = result_ && Expr(builder_, level_ + 1)
        result_ = result_ && consumeToken(builder_, CScriptTypes.RPAREN)
        result_ = result_ && Statement(builder_, level_ + 1)
        exit_section_(builder_, marker_, CScriptTypes.FOREACH_STATEMENT, result_)
        return result_
      }

      /* ********************************************************** */
      // DeclarationSpecifier identifier
      private fun ForeachVarDecl(builder_: PsiBuilder, level_: Int): Boolean {
        if (!recursion_guard_(builder_, level_, "ForeachVarDecl")) return false
        var result_: Boolean
        val marker_ = enter_section_(builder_)
        result_ = DeclarationSpecifier(builder_, level_ + 1)
        result_ = result_ && identifier(builder_, level_ + 1)
        exit_section_(builder_, marker_, null, result_)
        return result_
      }

      /* ********************************************************** */
      // CScriptTypes.OVERRIDE_KW | CScriptTypes.FINAL_KW | CScriptTypes.EXPLICIT_KW | CScriptTypes.PROPERTY_KW
      private fun FuncAttr(builder_: PsiBuilder, level_: Int): Boolean {
        if (!recursion_guard_(builder_, level_, "FuncAttr")) return false
        var result_: Boolean
        result_ = consumeToken(builder_, CScriptTypes.OVERRIDE_KW)
        if (!result_) result_ = consumeToken(builder_, CScriptTypes.FINAL_KW)
        if (!result_) result_ = consumeToken(builder_, CScriptTypes.EXPLICIT_KW)
        if (!result_) result_ = consumeToken(builder_, CScriptTypes.PROPERTY_KW)
        return result_
      }

      /* ********************************************************** */
      // AccessSpecifier?

      //                  UFunctionDecl?

      //                  'local'? (global/namespace declarations only)

      //                  AccessSpecifier?

      //                  FunctionLocation?

      //                  AccessSpecifier?

      //                  (TypeRef CScriptTypes.AND? | CScriptTypes.TILDE)?

      //                  identifier

      //                  ParameterList

      //                  CScriptTypes.CONST?

      //                  FuncAttr?

      //                  (CScriptTypes.SEMICOLON | CompoundStatement CScriptTypes.SEMICOLON?)
      private fun FunctionDecl(builder_: PsiBuilder, level_: Int, allowLocal: Boolean = false): Boolean {
        if (!recursion_guard_(builder_, level_, "FunctionDecl")) return false
        var result_: Boolean
        val marker_ = enter_section_(builder_, level_, _NONE_, CScriptTypes.FUNCTION_DECL, "<function decl>")
        result_ = FunctionDecl_0(builder_, level_ + 1)
        result_ = result_ && FunctionDecl_1(builder_, level_ + 1)
        // The modified engine spells file-local functions 'static'.
        if (result_ && allowLocal && !consumeToken(builder_, CScriptTypes.STATIC)) consumeToken(builder_, CScriptTypes.LOCAL_KW)
        result_ = result_ && FunctionDecl_2(builder_, level_ + 1)
        result_ = result_ && FunctionDecl_3(builder_, level_ + 1)
        result_ = result_ && FunctionDecl_4(builder_, level_ + 1)
        if (result_ && builder_.tokenText == "virtual") builder_.advanceLexer()
        if (result_) consumeToken(builder_, CScriptTypes.EXPLICIT_KW)
        if (builder_.tokenText != "operator") result_ = result_ && FunctionDecl_5(builder_, level_ + 1)
        result_ = result_ && FunctionName(builder_, level_ + 1)
        result_ = result_ && ParameterList(builder_, level_ + 1)
        result_ = result_ && FunctionDecl_8(builder_, level_ + 1)
        result_ = result_ && FunctionDecl_9(builder_, level_ + 1)
        result_ = result_ && FunctionDecl_10(builder_, level_ + 1)
        exit_section_(builder_, level_, marker_, result_, false, null)
        return result_
      }

      // AccessSpecifier?
      private fun FunctionDecl_0(builder_: PsiBuilder, level_: Int): Boolean {
        if (!recursion_guard_(builder_, level_, "FunctionDecl_0")) return false
        AccessSpecifier(builder_, level_ + 1)
        return true
      }

      // UFunctionDecl?
      private fun FunctionDecl_1(builder_: PsiBuilder, level_: Int): Boolean {
        if (!recursion_guard_(builder_, level_, "FunctionDecl_1")) return false
        UFunctionDecl(builder_, level_ + 1)
        return true
      }

      // AccessSpecifier?
      private fun FunctionDecl_2(builder_: PsiBuilder, level_: Int): Boolean {
        if (!recursion_guard_(builder_, level_, "FunctionDecl_2")) return false
        AccessSpecifier(builder_, level_ + 1)
        return true
      }

      // FunctionLocation?
      private fun FunctionDecl_3(builder_: PsiBuilder, level_: Int): Boolean {
        if (!recursion_guard_(builder_, level_, "FunctionDecl_3")) return false
        FunctionLocation(builder_, level_ + 1)
        return true
      }

      // AccessSpecifier?
      private fun FunctionDecl_4(builder_: PsiBuilder, level_: Int): Boolean {
        if (!recursion_guard_(builder_, level_, "FunctionDecl_4")) return false
        AccessSpecifier(builder_, level_ + 1)
        return true
      }

      // (TypeRef CScriptTypes.AND? | CScriptTypes.TILDE)?
      private fun FunctionDecl_5(builder_: PsiBuilder, level_: Int): Boolean {
        if (!recursion_guard_(builder_, level_, "FunctionDecl_5")) return false
        FunctionDecl_5_0(builder_, level_ + 1)
        return true
      }

      // TypeRef CScriptTypes.AND? | CScriptTypes.TILDE
      private fun FunctionDecl_5_0(builder_: PsiBuilder, level_: Int): Boolean {
        if (!recursion_guard_(builder_, level_, "FunctionDecl_5_0")) return false
        var result_: Boolean
        val marker_ = enter_section_(builder_)
        result_ = FunctionDecl_5_0_0(builder_, level_ + 1)
        if (!result_) result_ = consumeToken(builder_, CScriptTypes.TILDE)
        exit_section_(builder_, marker_, null, result_)
        return result_
      }

      // TypeRef CScriptTypes.AND?
      private fun FunctionDecl_5_0_0(builder_: PsiBuilder, level_: Int): Boolean {
        if (!recursion_guard_(builder_, level_, "FunctionDecl_5_0_0")) return false
        var result_: Boolean
        val marker_ = enter_section_(builder_)
        result_ = TypeRef(builder_, level_ + 1)
        result_ = result_ && FunctionDecl_5_0_0_1(builder_, level_ + 1)
        exit_section_(builder_, marker_, null, result_)
        return result_
      }

      // CScriptTypes.AND?
      private fun FunctionDecl_5_0_0_1(builder_: PsiBuilder, level_: Int): Boolean {
        if (!recursion_guard_(builder_, level_, "FunctionDecl_5_0_0_1")) return false
        consumeToken(builder_, CScriptTypes.AND)
        return true
      }

      // CScriptTypes.CONST?
      private fun FunctionDecl_8(builder_: PsiBuilder, level_: Int): Boolean {
        if (!recursion_guard_(builder_, level_, "FunctionDecl_8")) return false
        consumeToken(builder_, CScriptTypes.CONST)
        return true
      }

      // FuncAttr*
      private fun FunctionDecl_9(builder_: PsiBuilder, level_: Int): Boolean {
        if (!recursion_guard_(builder_, level_, "FunctionDecl_9")) return false
        while (builder_.tokenType == CScriptTypes.OVERRIDE_KW ||
            builder_.tokenType == CScriptTypes.FINAL_KW ||
            builder_.tokenType == CScriptTypes.EXPLICIT_KW ||
            builder_.tokenType == CScriptTypes.PROPERTY_KW) {
          if (!FuncAttr(builder_, level_ + 1)) break
        }
        return true
      }

      // CScriptTypes.SEMICOLON | CompoundStatement CScriptTypes.SEMICOLON?
      private fun FunctionDecl_10(builder_: PsiBuilder, level_: Int): Boolean {
        if (!recursion_guard_(builder_, level_, "FunctionDecl_10")) return false
        if (builder_.tokenType in setOf(CScriptTypes.PP_ELIF, CScriptTypes.PP_ELSE, CScriptTypes.PP_ENDIF)) return true
        if (builder_.tokenType == CScriptTypes.EQ) {
          val deleted = builder_.mark()
          builder_.advanceLexer()
          val result = builder_.tokenText == "delete"
          if (result) builder_.advanceLexer()
          if (result && consumeToken(builder_, CScriptTypes.SEMICOLON)) { deleted.drop(); return true }
          deleted.rollbackTo()
          return false
        }
        var result_: Boolean
        val marker_ = enter_section_(builder_)
        result_ = consumeToken(builder_, CScriptTypes.SEMICOLON)
        if (!result_) result_ = FunctionDecl_10_1(builder_, level_ + 1)
        exit_section_(builder_, marker_, null, result_)
        return result_
      }

      // CompoundStatement CScriptTypes.SEMICOLON?
      private fun FunctionDecl_10_1(builder_: PsiBuilder, level_: Int): Boolean {
        if (!recursion_guard_(builder_, level_, "FunctionDecl_10_1")) return false
        var result_: Boolean
        val marker_ = enter_section_(builder_)
        result_ = CompoundStatement(builder_, level_ + 1)
        result_ = result_ && FunctionDecl_10_1_1(builder_, level_ + 1)
        exit_section_(builder_, marker_, null, result_)
        return result_
      }

      // CScriptTypes.SEMICOLON?
      private fun FunctionDecl_10_1_1(builder_: PsiBuilder, level_: Int): Boolean {
        if (!recursion_guard_(builder_, level_, "FunctionDecl_10_1_1")) return false
        consumeToken(builder_, CScriptTypes.SEMICOLON)
        return true
      }

      /* ********************************************************** */
      // (CScriptTypes.SHARED_KW | CScriptTypes.EXTERNAL_KW)+
      private fun FunctionLocation(builder_: PsiBuilder, level_: Int): Boolean {
        if (!recursion_guard_(builder_, level_, "FunctionLocation")) return false
        if (!nextTokenIs(builder_, "", CScriptTypes.EXTERNAL_KW, CScriptTypes.SHARED_KW)) return false
        var result_: Boolean
        val marker_ = enter_section_(builder_)
        result_ = FunctionLocation_0(builder_, level_ + 1)
        while (result_) {
          val pos_ = current_position_(builder_)
          if (!FunctionLocation_0(builder_, level_ + 1)) break
          if (!empty_element_parsed_guard_(builder_, "FunctionLocation", pos_)) break
        }
        exit_section_(builder_, marker_, null, result_)
        return result_
      }

      // CScriptTypes.SHARED_KW | CScriptTypes.EXTERNAL_KW
      private fun FunctionLocation_0(builder_: PsiBuilder, level_: Int): Boolean {
        if (!recursion_guard_(builder_, level_, "FunctionLocation_0")) return false
        var result_: Boolean
        result_ = consumeToken(builder_, CScriptTypes.SHARED_KW)
        if (!result_) result_ = consumeToken(builder_, CScriptTypes.EXTERNAL_KW)
        return result_
      }

      /* ********************************************************** */
      // CScriptTypes.PP_IF IfDefBranch (CScriptTypes.PP_ELIF IfDefBranch)* (CScriptTypes.PP_ELSE IfDefBranch)? CScriptTypes.PP_ENDIF
      private fun IfDefBlock(builder_: PsiBuilder, level_: Int): Boolean {
        if (!recursion_guard_(builder_, level_, "IfDefBlock")) return false
        if (!nextTokenIs(builder_, CScriptTypes.PP_IF)) return false
        var result_: Boolean
        var pinned_: Boolean
        val marker_ = enter_section_(builder_, level_, _NONE_, CScriptTypes.IF_DEF_BLOCK, null)
        result_ = consumeToken(builder_, CScriptTypes.PP_IF)
        pinned_ = result_ // pin = 1
        result_ = result_ && report_error_(builder_, IfDefBranch(builder_, level_ + 1))
        result_ = pinned_ && report_error_(builder_, IfDefBlock_2(builder_, level_ + 1)) && result_
        result_ = pinned_ && report_error_(builder_, IfDefBlock_3(builder_, level_ + 1)) && result_
        result_ = pinned_ && consumeToken(builder_, CScriptTypes.PP_ENDIF) && result_
        exit_section_(builder_, level_, marker_, result_, pinned_, null)
        return result_ || pinned_
      }

      // (CScriptTypes.PP_ELIF IfDefBranch)*
      private fun IfDefBlock_2(builder_: PsiBuilder, level_: Int): Boolean {
        if (!recursion_guard_(builder_, level_, "IfDefBlock_2")) return false
        while (true) {
          val pos_ = current_position_(builder_)
          if (!IfDefBlock_2_0(builder_, level_ + 1)) break
          if (!empty_element_parsed_guard_(builder_, "IfDefBlock_2", pos_)) break
        }
        return true
      }

      // CScriptTypes.PP_ELIF IfDefBranch
      private fun IfDefBlock_2_0(builder_: PsiBuilder, level_: Int): Boolean {
        if (!recursion_guard_(builder_, level_, "IfDefBlock_2_0")) return false
        var result_: Boolean
        val marker_ = enter_section_(builder_)
        result_ = consumeToken(builder_, CScriptTypes.PP_ELIF)
        result_ = result_ && IfDefBranch(builder_, level_ + 1)
        exit_section_(builder_, marker_, null, result_)
        return result_
      }

      // (CScriptTypes.PP_ELSE IfDefBranch)?
      private fun IfDefBlock_3(builder_: PsiBuilder, level_: Int): Boolean {
        if (!recursion_guard_(builder_, level_, "IfDefBlock_3")) return false
        IfDefBlock_3_0(builder_, level_ + 1)
        return true
      }

      // CScriptTypes.PP_ELSE IfDefBranch
      private fun IfDefBlock_3_0(builder_: PsiBuilder, level_: Int): Boolean {
        if (!recursion_guard_(builder_, level_, "IfDefBlock_3_0")) return false
        var result_: Boolean
        val marker_ = enter_section_(builder_)
        result_ = consumeToken(builder_, CScriptTypes.PP_ELSE)
        result_ = result_ && IfDefBranch(builder_, level_ + 1)
        exit_section_(builder_, marker_, null, result_)
        return result_
      }

      /* ********************************************************** */
      // Item*
      private fun IfDefBranch(builder_: PsiBuilder, level_: Int): Boolean {
        if (!recursion_guard_(builder_, level_, "IfDefBranch")) return false
        val marker_ = enter_section_(builder_, level_, _NONE_, CScriptTypes.IF_DEF_BRANCH, "<if def branch>")
        while (true) {
          val pos_ = current_position_(builder_)
          if (!Item(builder_, level_ + 1)) break
          if (!empty_element_parsed_guard_(builder_, "IfDefBranch", pos_)) break
        }
        exit_section_(builder_, level_, marker_, true, false, null)
        return true
      }

      /* ********************************************************** */
      // CScriptTypes.IF ParenthesizedExpr Statement ElseClause?
      private fun IfStatement(builder_: PsiBuilder, level_: Int): Boolean {
        if (!recursion_guard_(builder_, level_, "IfStatement")) return false
        if (!nextTokenIs(builder_, CScriptTypes.IF)) return false
        var result_: Boolean
        val marker_ = enter_section_(builder_)
        result_ = consumeToken(builder_, CScriptTypes.IF)
        result_ = result_ && ParenthesizedExpr(builder_, level_ + 1)
        result_ = result_ && Statement(builder_, level_ + 1)
        result_ = result_ && IfStatement_3(builder_, level_ + 1)
        exit_section_(builder_, marker_, CScriptTypes.IF_STATEMENT, result_)
        return result_
      }

      // ElseClause?
      private fun IfStatement_3(builder_: PsiBuilder, level_: Int): Boolean {
        if (!recursion_guard_(builder_, level_, "IfStatement_3")) return false
        ElseClause(builder_, level_ + 1)
        return true
      }

      /* ********************************************************** */
      // ExclusiveOrExpr (CScriptTypes.OR ExclusiveOrExpr)*
      private fun InclusiveOrExpr(builder_: PsiBuilder, level_: Int): Boolean {
        if (!recursion_guard_(builder_, level_, "InclusiveOrExpr")) return false
        var result_: Boolean
        val marker_ = enter_section_(builder_, level_, _COLLAPSE_, CScriptTypes.INCLUSIVE_OR_EXPR, "<inclusive or expr>")
        result_ = ExclusiveOrExpr(builder_, level_ + 1)
        result_ = result_ && InclusiveOrExpr_1(builder_, level_ + 1)
        exit_section_(builder_, level_, marker_, result_, false, null)
        return result_
      }

      // (CScriptTypes.OR ExclusiveOrExpr)*
      private fun InclusiveOrExpr_1(builder_: PsiBuilder, level_: Int): Boolean {
        if (!recursion_guard_(builder_, level_, "InclusiveOrExpr_1")) return false
        while (true) {
          val pos_ = current_position_(builder_)
          if (!InclusiveOrExpr_1_0(builder_, level_ + 1)) break
          if (!empty_element_parsed_guard_(builder_, "InclusiveOrExpr_1", pos_)) break
        }
        return true
      }

      // CScriptTypes.OR ExclusiveOrExpr
      private fun InclusiveOrExpr_1_0(builder_: PsiBuilder, level_: Int): Boolean {
        if (!recursion_guard_(builder_, level_, "InclusiveOrExpr_1_0")) return false
        var result_: Boolean
        val marker_ = enter_section_(builder_)
        result_ = consumeToken(builder_, CScriptTypes.OR)
        result_ = result_ && ExclusiveOrExpr(builder_, level_ + 1)
        exit_section_(builder_, marker_, null, result_)
        return result_
      }

      /* ********************************************************** */
      // CScriptTypes.COLON TypeRef (CScriptTypes.COMMA TypeRef)*
      private fun InheritanceList(builder_: PsiBuilder, level_: Int): Boolean {
        if (!recursion_guard_(builder_, level_, "InheritanceList")) return false
        if (!nextTokenIs(builder_, CScriptTypes.COLON)) return false
        var result_: Boolean
        val marker_ = enter_section_(builder_)
        result_ = consumeToken(builder_, CScriptTypes.COLON)
        if (builder_.tokenType in setOf(CScriptTypes.PUBLIC, CScriptTypes.PRIVATE_KW, CScriptTypes.PROTECTED_KW)) builder_.advanceLexer()
        result_ = result_ && TypeRef(builder_, level_ + 1)
        result_ = result_ && InheritanceList_2(builder_, level_ + 1)
        exit_section_(builder_, marker_, null, result_)
        return result_
      }

      // (CScriptTypes.COMMA TypeRef)*
      private fun InheritanceList_2(builder_: PsiBuilder, level_: Int): Boolean {
        if (!recursion_guard_(builder_, level_, "InheritanceList_2")) return false
        while (true) {
          val pos_ = current_position_(builder_)
          if (!InheritanceList_2_0(builder_, level_ + 1)) break
          if (!empty_element_parsed_guard_(builder_, "InheritanceList_2", pos_)) break
        }
        return true
      }

      // CScriptTypes.COMMA TypeRef
      private fun InheritanceList_2_0(builder_: PsiBuilder, level_: Int): Boolean {
        if (!recursion_guard_(builder_, level_, "InheritanceList_2_0")) return false
        var result_: Boolean
        val marker_ = enter_section_(builder_)
        result_ = consumeToken(builder_, CScriptTypes.COMMA)
        if (result_ && builder_.tokenType in setOf(CScriptTypes.PUBLIC, CScriptTypes.PRIVATE_KW, CScriptTypes.PROTECTED_KW)) builder_.advanceLexer()
        result_ = result_ && TypeRef(builder_, level_ + 1)
        exit_section_(builder_, marker_, null, result_)
        return result_
      }

      /* ********************************************************** */
      // [TypeRef CScriptTypes.EQ] CScriptTypes.LBRACE [ Expr (CScriptTypes.COMMA Expr)* ] CScriptTypes.RBRACE
      private fun InitListExpr(builder_: PsiBuilder, level_: Int): Boolean {
        if (!recursion_guard_(builder_, level_, "InitListExpr")) return false
        var result_: Boolean
        val marker_ = enter_section_(builder_, level_, _NONE_, CScriptTypes.INIT_LIST_EXPR, "<init list expr>")
        result_ = InitListExpr_0(builder_, level_ + 1)
        result_ = result_ && consumeToken(builder_, CScriptTypes.LBRACE)
        result_ = result_ && InitListExpr_2(builder_, level_ + 1)
        result_ = result_ && consumeToken(builder_, CScriptTypes.RBRACE)
        exit_section_(builder_, level_, marker_, result_, false, null)
        return result_
      }

      // [TypeRef CScriptTypes.EQ]
      private fun InitListExpr_0(builder_: PsiBuilder, level_: Int): Boolean {
        if (!recursion_guard_(builder_, level_, "InitListExpr_0")) return false
        InitListExpr_0_0(builder_, level_ + 1)
        return true
      }

      // TypeRef CScriptTypes.EQ
      private fun InitListExpr_0_0(builder_: PsiBuilder, level_: Int): Boolean {
        if (!recursion_guard_(builder_, level_, "InitListExpr_0_0")) return false
        var result_: Boolean
        val marker_ = enter_section_(builder_)
        result_ = TypeRef(builder_, level_ + 1)
        result_ = result_ && consumeToken(builder_, CScriptTypes.EQ)
        exit_section_(builder_, marker_, null, result_)
        return result_
      }

      // [ Expr (CScriptTypes.COMMA Expr)* ]
      private fun InitListExpr_2(builder_: PsiBuilder, level_: Int): Boolean {
        if (!recursion_guard_(builder_, level_, "InitListExpr_2")) return false
        InitListExpr_2_0(builder_, level_ + 1)
        return true
      }

      // Expr (CScriptTypes.COMMA Expr)*
      private fun InitListExpr_2_0(builder_: PsiBuilder, level_: Int): Boolean {
        if (!recursion_guard_(builder_, level_, "InitListExpr_2_0")) return false
        var result_: Boolean
        val marker_ = enter_section_(builder_)
        result_ = Expr(builder_, level_ + 1)
        result_ = result_ && InitListExpr_2_0_1(builder_, level_ + 1)
        exit_section_(builder_, marker_, null, result_)
        return result_
      }

      // (CScriptTypes.COMMA Expr)*
      private fun InitListExpr_2_0_1(builder_: PsiBuilder, level_: Int): Boolean {
        if (!recursion_guard_(builder_, level_, "InitListExpr_2_0_1")) return false
        while (true) {
          val pos_ = current_position_(builder_)
          if (!InitListExpr_2_0_1_0(builder_, level_ + 1)) break
          if (!empty_element_parsed_guard_(builder_, "InitListExpr_2_0_1", pos_)) break
        }
        return true
      }

      // CScriptTypes.COMMA Expr
      private fun InitListExpr_2_0_1_0(builder_: PsiBuilder, level_: Int): Boolean {
        if (!recursion_guard_(builder_, level_, "InitListExpr_2_0_1_0")) return false
        var result_: Boolean
        val marker_ = enter_section_(builder_)
        result_ = consumeToken(builder_, CScriptTypes.COMMA)
        result_ = result_ && Expr(builder_, level_ + 1)
        exit_section_(builder_, marker_, null, result_)
        return result_
      }

      /* ********************************************************** */
      // UInterfaceDecl? CScriptTypes.INTERFACE_KW identifier InheritanceList? CScriptTypes.LBRACE ClassMember_with_recover* CScriptTypes.RBRACE CScriptTypes.SEMICOLON?
      private fun InterfaceDecl(builder_: PsiBuilder, level_: Int): Boolean {
        if (!recursion_guard_(builder_, level_, "InterfaceDecl")) return false
        if (!nextTokenIs(builder_, "<interface decl>", CScriptTypes.INTERFACE_KW, CScriptTypes.UINTERFACE_KW)) return false
        var result_: Boolean
        val marker_ = enter_section_(builder_, level_, _NONE_, CScriptTypes.INTERFACE_DECL, "<interface decl>")
        result_ = InterfaceDecl_0(builder_, level_ + 1)
        result_ = result_ && consumeToken(builder_, CScriptTypes.INTERFACE_KW)
        result_ = result_ && identifier(builder_, level_ + 1)
        result_ = result_ && InterfaceDecl_3(builder_, level_ + 1)
        result_ = result_ && consumeToken(builder_, CScriptTypes.LBRACE)
        result_ = result_ && InterfaceDecl_5(builder_, level_ + 1)
        result_ = result_ && consumeToken(builder_, CScriptTypes.RBRACE)
        result_ = result_ && InterfaceDecl_7(builder_, level_ + 1)
        exit_section_(builder_, level_, marker_, result_, false, null)
        return result_
      }

      // UInterfaceDecl?
      private fun InterfaceDecl_0(builder_: PsiBuilder, level_: Int): Boolean {
        if (!recursion_guard_(builder_, level_, "InterfaceDecl_0")) return false
        UInterfaceDecl(builder_, level_ + 1)
        return true
      }

      // InheritanceList?
      private fun InterfaceDecl_3(builder_: PsiBuilder, level_: Int): Boolean {
        if (!recursion_guard_(builder_, level_, "InterfaceDecl_3")) return false
        InheritanceList(builder_, level_ + 1)
        return true
      }

      // ClassMember_with_recover*
      private fun InterfaceDecl_5(builder_: PsiBuilder, level_: Int): Boolean {
        if (!recursion_guard_(builder_, level_, "InterfaceDecl_5")) return false
        while (true) {
          val pos_ = current_position_(builder_)
          if (!ClassMember_with_recover(builder_, level_ + 1)) break
          if (!empty_element_parsed_guard_(builder_, "InterfaceDecl_5", pos_)) break
        }
        return true
      }

      // CScriptTypes.SEMICOLON?
      private fun InterfaceDecl_7(builder_: PsiBuilder, level_: Int): Boolean {
        if (!recursion_guard_(builder_, level_, "InterfaceDecl_7")) return false
        consumeToken(builder_, CScriptTypes.SEMICOLON)
        return true
      }

      /* ********************************************************** */
      // IfDefBlock

      //                | Declaration

      //                | Statement

      //                | Comment

      //                | CScriptTypes.SEMICOLON
      private fun Item(builder_: PsiBuilder, level_: Int): Boolean {
        if (!recursion_guard_(builder_, level_, "Item")) return false
        if (DelegateMacro(builder_, level_ + 1)) return true
        var result_: Boolean
        result_ = IfDefBlock(builder_, level_ + 1)
        if (!result_) result_ = Declaration(builder_, level_ + 1)
        if (!result_) result_ = Statement(builder_, level_ + 1)
        if (!result_) result_ = Comment(builder_, level_ + 1)
        if (!result_) result_ = consumeToken(builder_, CScriptTypes.SEMICOLON)
        return result_
      }

      /* ********************************************************** */
      // InclusiveOrExpr ((CScriptTypes.ANDAND | CScriptTypes.AND_KW) InclusiveOrExpr)*
      private fun LogicalAndExpr(builder_: PsiBuilder, level_: Int): Boolean {
        if (!recursion_guard_(builder_, level_, "LogicalAndExpr")) return false
        var result_: Boolean
        val marker_ = enter_section_(builder_, level_, _COLLAPSE_, CScriptTypes.LOGICAL_AND_EXPR, "<logical and expr>")
        result_ = InclusiveOrExpr(builder_, level_ + 1)
        result_ = result_ && LogicalAndExpr_1(builder_, level_ + 1)
        exit_section_(builder_, level_, marker_, result_, false, null)
        return result_
      }

      // ((CScriptTypes.ANDAND | CScriptTypes.AND_KW) InclusiveOrExpr)*
      private fun LogicalAndExpr_1(builder_: PsiBuilder, level_: Int): Boolean {
        if (!recursion_guard_(builder_, level_, "LogicalAndExpr_1")) return false
        while (true) {
          val pos_ = current_position_(builder_)
          if (!LogicalAndExpr_1_0(builder_, level_ + 1)) break
          if (!empty_element_parsed_guard_(builder_, "LogicalAndExpr_1", pos_)) break
        }
        return true
      }

      // (CScriptTypes.ANDAND | CScriptTypes.AND_KW) InclusiveOrExpr
      private fun LogicalAndExpr_1_0(builder_: PsiBuilder, level_: Int): Boolean {
        if (!recursion_guard_(builder_, level_, "LogicalAndExpr_1_0")) return false
        var result_: Boolean
        val marker_ = enter_section_(builder_)
        result_ = LogicalAndExpr_1_0_0(builder_, level_ + 1)
        result_ = result_ && InclusiveOrExpr(builder_, level_ + 1)
        exit_section_(builder_, marker_, null, result_)
        return result_
      }

      // CScriptTypes.ANDAND | CScriptTypes.AND_KW
      private fun LogicalAndExpr_1_0_0(builder_: PsiBuilder, level_: Int): Boolean {
        if (!recursion_guard_(builder_, level_, "LogicalAndExpr_1_0_0")) return false
        var result_: Boolean
        result_ = consumeToken(builder_, CScriptTypes.ANDAND)
        if (!result_) result_ = consumeToken(builder_, CScriptTypes.AND_KW)
        return result_
      }

      /* ********************************************************** */
      // LogicalAndExpr ((CScriptTypes.OROR | CScriptTypes.OR_KW) LogicalAndExpr)*
      private fun LogicalOrExpr(builder_: PsiBuilder, level_: Int): Boolean {
        if (!recursion_guard_(builder_, level_, "LogicalOrExpr")) return false
        var result_: Boolean
        val marker_ = enter_section_(builder_, level_, _COLLAPSE_, CScriptTypes.LOGICAL_OR_EXPR, "<logical or expr>")
        result_ = LogicalAndExpr(builder_, level_ + 1)
        result_ = result_ && LogicalOrExpr_1(builder_, level_ + 1)
        exit_section_(builder_, level_, marker_, result_, false, null)
        return result_
      }

      // ((CScriptTypes.OROR | CScriptTypes.OR_KW) LogicalAndExpr)*
      private fun LogicalOrExpr_1(builder_: PsiBuilder, level_: Int): Boolean {
        if (!recursion_guard_(builder_, level_, "LogicalOrExpr_1")) return false
        while (true) {
          val pos_ = current_position_(builder_)
          if (!LogicalOrExpr_1_0(builder_, level_ + 1)) break
          if (!empty_element_parsed_guard_(builder_, "LogicalOrExpr_1", pos_)) break
        }
        return true
      }

      // (CScriptTypes.OROR | CScriptTypes.OR_KW) LogicalAndExpr
      private fun LogicalOrExpr_1_0(builder_: PsiBuilder, level_: Int): Boolean {
        if (!recursion_guard_(builder_, level_, "LogicalOrExpr_1_0")) return false
        var result_: Boolean
        val marker_ = enter_section_(builder_)
        result_ = LogicalOrExpr_1_0_0(builder_, level_ + 1)
        result_ = result_ && LogicalAndExpr(builder_, level_ + 1)
        exit_section_(builder_, marker_, null, result_)
        return result_
      }

      // CScriptTypes.OROR | CScriptTypes.OR_KW
      private fun LogicalOrExpr_1_0_0(builder_: PsiBuilder, level_: Int): Boolean {
        if (!recursion_guard_(builder_, level_, "LogicalOrExpr_1_0_0")) return false
        var result_: Boolean
        result_ = consumeToken(builder_, CScriptTypes.OROR)
        if (!result_) result_ = consumeToken(builder_, CScriptTypes.OR_KW)
        return result_
      }

      /* ********************************************************** */
      // identifier (CScriptTypes.EQ MetaArgValue)?
      private fun MetaArg(builder_: PsiBuilder, level_: Int): Boolean {
        if (!recursion_guard_(builder_, level_, "MetaArg")) return false
        if (!nextTokenIs(builder_, CScriptTypes.IDENTIFIER)) return false
        var result_: Boolean
        val marker_ = enter_section_(builder_)
        result_ = identifier(builder_, level_ + 1)
        result_ = result_ && MetaArg_1(builder_, level_ + 1)
        exit_section_(builder_, marker_, null, result_)
        return result_
      }

      // (CScriptTypes.EQ MetaArgValue)?
      private fun MetaArg_1(builder_: PsiBuilder, level_: Int): Boolean {
        if (!recursion_guard_(builder_, level_, "MetaArg_1")) return false
        MetaArg_1_0(builder_, level_ + 1)
        return true
      }

      // CScriptTypes.EQ MetaArgValue
      private fun MetaArg_1_0(builder_: PsiBuilder, level_: Int): Boolean {
        if (!recursion_guard_(builder_, level_, "MetaArg_1_0")) return false
        var result_: Boolean
        val marker_ = enter_section_(builder_)
        result_ = consumeToken(builder_, CScriptTypes.EQ)
        result_ = result_ && MetaArgValue(builder_, level_ + 1)
        exit_section_(builder_, marker_, null, result_)
        return result_
      }

      /* ********************************************************** */
      // CScriptTypes.LPAREN [ MetaArg (CScriptTypes.COMMA MetaArg)* CScriptTypes.COMMA? ] CScriptTypes.RPAREN
      private fun MetaArgList(builder_: PsiBuilder, level_: Int): Boolean {
        if (!recursion_guard_(builder_, level_, "MetaArgList")) return false
        if (!nextTokenIs(builder_, CScriptTypes.LPAREN)) return false
        var result_: Boolean
        val marker_ = enter_section_(builder_)
        result_ = consumeToken(builder_, CScriptTypes.LPAREN)
        result_ = result_ && MetaArgList_1(builder_, level_ + 1)
        result_ = result_ && consumeToken(builder_, CScriptTypes.RPAREN)
        exit_section_(builder_, marker_, null, result_)
        return result_
      }

      // [ MetaArg (CScriptTypes.COMMA MetaArg)* CScriptTypes.COMMA? ]
      private fun MetaArgList_1(builder_: PsiBuilder, level_: Int): Boolean {
        if (!recursion_guard_(builder_, level_, "MetaArgList_1")) return false
        MetaArgList_1_0(builder_, level_ + 1)
        return true
      }

      // MetaArg (CScriptTypes.COMMA MetaArg)* CScriptTypes.COMMA?
      private fun MetaArgList_1_0(builder_: PsiBuilder, level_: Int): Boolean {
        if (!recursion_guard_(builder_, level_, "MetaArgList_1_0")) return false
        var result_: Boolean
        val marker_ = enter_section_(builder_)
        result_ = MetaArg(builder_, level_ + 1)
        result_ = result_ && MetaArgList_1_0_1(builder_, level_ + 1)
        result_ = result_ && MetaArgList_1_0_2(builder_, level_ + 1)
        exit_section_(builder_, marker_, null, result_)
        return result_
      }

      // (CScriptTypes.COMMA MetaArg)*
      private fun MetaArgList_1_0_1(builder_: PsiBuilder, level_: Int): Boolean {
        if (!recursion_guard_(builder_, level_, "MetaArgList_1_0_1")) return false
        while (true) {
          val pos_ = current_position_(builder_)
          if (!MetaArgList_1_0_1_0(builder_, level_ + 1)) break
          if (!empty_element_parsed_guard_(builder_, "MetaArgList_1_0_1", pos_)) break
        }
        return true
      }

      // CScriptTypes.COMMA MetaArg
      private fun MetaArgList_1_0_1_0(builder_: PsiBuilder, level_: Int): Boolean {
        if (!recursion_guard_(builder_, level_, "MetaArgList_1_0_1_0")) return false
        var result_: Boolean
        val marker_ = enter_section_(builder_)
        result_ = consumeToken(builder_, CScriptTypes.COMMA)
        result_ = result_ && MetaArg(builder_, level_ + 1)
        exit_section_(builder_, marker_, null, result_)
        return result_
      }

      // CScriptTypes.COMMA?
      private fun MetaArgList_1_0_2(builder_: PsiBuilder, level_: Int): Boolean {
        if (!recursion_guard_(builder_, level_, "MetaArgList_1_0_2")) return false
        consumeToken(builder_, CScriptTypes.COMMA)
        return true
      }

      /* ********************************************************** */
      // CScriptTypes.LPAREN [ MetaArg (CScriptTypes.COMMA MetaArg)* CScriptTypes.COMMA? ] CScriptTypes.RPAREN

      //                        | Expr
      private fun MetaArgValue(builder_: PsiBuilder, level_: Int): Boolean {
        if (!recursion_guard_(builder_, level_, "MetaArgValue")) return false
        var result_: Boolean
        val marker_ = enter_section_(builder_)
        result_ = MetaArgValue_0(builder_, level_ + 1)
        if (!result_) result_ = Expr(builder_, level_ + 1)
        exit_section_(builder_, marker_, null, result_)
        return result_
      }

      // CScriptTypes.LPAREN [ MetaArg (CScriptTypes.COMMA MetaArg)* CScriptTypes.COMMA? ] CScriptTypes.RPAREN
      private fun MetaArgValue_0(builder_: PsiBuilder, level_: Int): Boolean {
        if (!recursion_guard_(builder_, level_, "MetaArgValue_0")) return false
        var result_: Boolean
        val marker_ = enter_section_(builder_)
        result_ = consumeToken(builder_, CScriptTypes.LPAREN)
        result_ = result_ && MetaArgValue_0_1(builder_, level_ + 1)
        result_ = result_ && consumeToken(builder_, CScriptTypes.RPAREN)
        exit_section_(builder_, marker_, null, result_)
        return result_
      }

      // [ MetaArg (CScriptTypes.COMMA MetaArg)* CScriptTypes.COMMA? ]
      private fun MetaArgValue_0_1(builder_: PsiBuilder, level_: Int): Boolean {
        if (!recursion_guard_(builder_, level_, "MetaArgValue_0_1")) return false
        MetaArgValue_0_1_0(builder_, level_ + 1)
        return true
      }

      // MetaArg (CScriptTypes.COMMA MetaArg)* CScriptTypes.COMMA?
      private fun MetaArgValue_0_1_0(builder_: PsiBuilder, level_: Int): Boolean {
        if (!recursion_guard_(builder_, level_, "MetaArgValue_0_1_0")) return false
        var result_: Boolean
        val marker_ = enter_section_(builder_)
        result_ = MetaArg(builder_, level_ + 1)
        result_ = result_ && MetaArgValue_0_1_0_1(builder_, level_ + 1)
        result_ = result_ && MetaArgValue_0_1_0_2(builder_, level_ + 1)
        exit_section_(builder_, marker_, null, result_)
        return result_
      }

      // (CScriptTypes.COMMA MetaArg)*
      private fun MetaArgValue_0_1_0_1(builder_: PsiBuilder, level_: Int): Boolean {
        if (!recursion_guard_(builder_, level_, "MetaArgValue_0_1_0_1")) return false
        while (true) {
          val pos_ = current_position_(builder_)
          if (!MetaArgValue_0_1_0_1_0(builder_, level_ + 1)) break
          if (!empty_element_parsed_guard_(builder_, "MetaArgValue_0_1_0_1", pos_)) break
        }
        return true
      }

      // CScriptTypes.COMMA MetaArg
      private fun MetaArgValue_0_1_0_1_0(builder_: PsiBuilder, level_: Int): Boolean {
        if (!recursion_guard_(builder_, level_, "MetaArgValue_0_1_0_1_0")) return false
        var result_: Boolean
        val marker_ = enter_section_(builder_)
        result_ = consumeToken(builder_, CScriptTypes.COMMA)
        result_ = result_ && MetaArg(builder_, level_ + 1)
        exit_section_(builder_, marker_, null, result_)
        return result_
      }

      // CScriptTypes.COMMA?
      private fun MetaArgValue_0_1_0_2(builder_: PsiBuilder, level_: Int): Boolean {
        if (!recursion_guard_(builder_, level_, "MetaArgValue_0_1_0_2")) return false
        consumeToken(builder_, CScriptTypes.COMMA)
        return true
      }

      /* ********************************************************** */
      // UFunctionDecl? CScriptTypes.MIXIN_KW FunctionDecl
      private fun MixinDecl(builder_: PsiBuilder, level_: Int): Boolean {
        if (!recursion_guard_(builder_, level_, "MixinDecl")) return false
        if (!nextTokenIs(builder_, "<mixin decl>", CScriptTypes.MIXIN_KW, CScriptTypes.UFUNCTION_KW)) return false
        var result_: Boolean
        val marker_ = enter_section_(builder_, level_, _NONE_, CScriptTypes.MIXIN_DECL, "<mixin decl>")
        result_ = MixinDecl_0(builder_, level_ + 1)
        result_ = result_ && consumeToken(builder_, CScriptTypes.MIXIN_KW)
        result_ = result_ && FunctionDecl(builder_, level_ + 1)
        exit_section_(builder_, level_, marker_, result_, false, null)
        return result_
      }

      // UFunctionDecl?
      private fun MixinDecl_0(builder_: PsiBuilder, level_: Int): Boolean {
        if (!recursion_guard_(builder_, level_, "MixinDecl_0")) return false
        UFunctionDecl(builder_, level_ + 1)
        return true
      }

      /* ********************************************************** */
      // UnaryExpr ((CScriptTypes.MUL | CScriptTypes.POWER | CScriptTypes.DIV | CScriptTypes.REM) UnaryExpr)*
      private fun MultiplyExpr(builder_: PsiBuilder, level_: Int): Boolean {
        if (!recursion_guard_(builder_, level_, "MultiplyExpr")) return false
        var result_: Boolean
        val marker_ = enter_section_(builder_, level_, _COLLAPSE_, CScriptTypes.MULTIPLY_EXPR, "<multiply expr>")
        result_ = UnaryExpr(builder_, level_ + 1)
        result_ = result_ && MultiplyExpr_1(builder_, level_ + 1)
        exit_section_(builder_, level_, marker_, result_, false, null)
        return result_
      }

      // ((CScriptTypes.MUL | CScriptTypes.POWER | CScriptTypes.DIV | CScriptTypes.REM) UnaryExpr)*
      private fun MultiplyExpr_1(builder_: PsiBuilder, level_: Int): Boolean {
        if (!recursion_guard_(builder_, level_, "MultiplyExpr_1")) return false
        while (true) {
          val pos_ = current_position_(builder_)
          if (!MultiplyExpr_1_0(builder_, level_ + 1)) break
          if (!empty_element_parsed_guard_(builder_, "MultiplyExpr_1", pos_)) break
        }
        return true
      }

      // (CScriptTypes.MUL | CScriptTypes.POWER | CScriptTypes.DIV | CScriptTypes.REM) UnaryExpr
      private fun MultiplyExpr_1_0(builder_: PsiBuilder, level_: Int): Boolean {
        if (!recursion_guard_(builder_, level_, "MultiplyExpr_1_0")) return false
        var result_: Boolean
        val marker_ = enter_section_(builder_)
        result_ = MultiplyExpr_1_0_0(builder_, level_ + 1)
        result_ = result_ && UnaryExpr(builder_, level_ + 1)
        exit_section_(builder_, marker_, null, result_)
        return result_
      }

      // CScriptTypes.MUL | CScriptTypes.POWER | CScriptTypes.DIV | CScriptTypes.REM
      private fun MultiplyExpr_1_0_0(builder_: PsiBuilder, level_: Int): Boolean {
        if (!recursion_guard_(builder_, level_, "MultiplyExpr_1_0_0")) return false
        var result_: Boolean
        result_ = consumeToken(builder_, CScriptTypes.MUL)
        if (!result_) result_ = consumeToken(builder_, CScriptTypes.POWER)
        if (!result_) result_ = consumeToken(builder_, CScriptTypes.DIV)
        if (!result_) result_ = consumeToken(builder_, CScriptTypes.REM)
        return result_
      }

      /* ********************************************************** */
      // CScriptTypes.NAMESPACE_KW NamespacePath CScriptTypes.LBRACE NamespaceItem_with_recover* CScriptTypes.RBRACE CScriptTypes.SEMICOLON?
      private fun NamespaceDecl(builder_: PsiBuilder, level_: Int): Boolean {
        if (!recursion_guard_(builder_, level_, "NamespaceDecl")) return false
        if (!nextTokenIs(builder_, CScriptTypes.NAMESPACE_KW)) return false
        var result_: Boolean
        var pinned_: Boolean
        val marker_ = enter_section_(builder_, level_, _NONE_, CScriptTypes.NAMESPACE_DECL, null)
        result_ = consumeToken(builder_, CScriptTypes.NAMESPACE_KW)
        pinned_ = result_ // pin = 1
        result_ = result_ && report_error_(builder_, NamespacePath(builder_, level_ + 1))
        result_ = pinned_ && report_error_(builder_, consumeToken(builder_, CScriptTypes.LBRACE)) && result_
        result_ = pinned_ && report_error_(builder_, NamespaceDecl_3(builder_, level_ + 1)) && result_
        result_ = pinned_ && report_error_(builder_, consumeToken(builder_, CScriptTypes.RBRACE)) && result_
        result_ = pinned_ && NamespaceDecl_5(builder_, level_ + 1) && result_
        exit_section_(builder_, level_, marker_, result_, pinned_, null)
        return result_ || pinned_
      }

      // NamespaceItem_with_recover*
      private fun NamespaceDecl_3(builder_: PsiBuilder, level_: Int): Boolean {
        if (!recursion_guard_(builder_, level_, "NamespaceDecl_3")) return false
        while (true) {
          val pos_ = current_position_(builder_)
          if (!NamespaceItem_with_recover(builder_, level_ + 1)) break
          if (!empty_element_parsed_guard_(builder_, "NamespaceDecl_3", pos_)) break
        }
        return true
      }

      // CScriptTypes.SEMICOLON?
      private fun NamespaceDecl_5(builder_: PsiBuilder, level_: Int): Boolean {
        if (!recursion_guard_(builder_, level_, "NamespaceDecl_5")) return false
        consumeToken(builder_, CScriptTypes.SEMICOLON)
        return true
      }

      /* ********************************************************** */
      // !(CScriptTypes.RBRACE | CScriptTypes.CLASS | CScriptTypes.STRUCT | CScriptTypes.ENUM | CScriptTypes.INTERFACE_KW | CScriptTypes.EVENT_KW | CScriptTypes.DELEGATE_KW | CScriptTypes.MIXIN_KW | CScriptTypes.LOCAL_KW | CScriptTypes.ASSET_KW

      //                                   | CScriptTypes.TYPEDEF_KW | CScriptTypes.NAMESPACE_KW | CScriptTypes.UCLASS_KW | CScriptTypes.USTRUCT_KW | CScriptTypes.UENUM_KW | CScriptTypes.UINTERFACE_KW | CScriptTypes.UFUNCTION_KW | CScriptTypes.UPROPERTY_KW

      //                                   | CScriptTypes.DEFAULT_KW | CScriptTypes.IDENTIFIER | CScriptTypes.CONST | CScriptTypes.VOID_KW

      //                                   | CScriptTypes.INT_KW | CScriptTypes.INT8_KW | CScriptTypes.INT16_KW | CScriptTypes.INT32_KW | CScriptTypes.INT64_KW

      //                                   | CScriptTypes.UINT_KW | CScriptTypes.UINT8_KW | CScriptTypes.UINT16_KW | CScriptTypes.UINT32_KW | CScriptTypes.UINT64_KW

      //                                   | CScriptTypes.FLOAT_KW | CScriptTypes.DOUBLE_KW | CScriptTypes.BOOL_KW | CScriptTypes.AUTO_KW | CScriptTypes.AUTO

      //                                   | CScriptTypes.PP_IF | CScriptTypes.PP_ELIF | CScriptTypes.PP_ELSE | CScriptTypes.PP_ENDIF | CScriptTypes.PP_DEFINE | <<eof>>)
      private fun NamespaceItem_recover(builder_: PsiBuilder, level_: Int): Boolean {
        if (!recursion_guard_(builder_, level_, "NamespaceItem_recover")) return false
        var result_: Boolean
        val marker_ = enter_section_(builder_, level_, _NOT_)
        result_ = !NamespaceItem_recover_0(builder_, level_ + 1)
        exit_section_(builder_, level_, marker_, result_, false, null)
        return result_
      }

      // CScriptTypes.RBRACE | CScriptTypes.CLASS | CScriptTypes.STRUCT | CScriptTypes.ENUM | CScriptTypes.INTERFACE_KW | CScriptTypes.EVENT_KW | CScriptTypes.DELEGATE_KW | CScriptTypes.MIXIN_KW | CScriptTypes.LOCAL_KW | CScriptTypes.ASSET_KW

      //                                   | CScriptTypes.TYPEDEF_KW | CScriptTypes.NAMESPACE_KW | CScriptTypes.UCLASS_KW | CScriptTypes.USTRUCT_KW | CScriptTypes.UENUM_KW | CScriptTypes.UINTERFACE_KW | CScriptTypes.UFUNCTION_KW | CScriptTypes.UPROPERTY_KW

      //                                   | CScriptTypes.DEFAULT_KW | CScriptTypes.IDENTIFIER | CScriptTypes.CONST | CScriptTypes.VOID_KW

      //                                   | CScriptTypes.INT_KW | CScriptTypes.INT8_KW | CScriptTypes.INT16_KW | CScriptTypes.INT32_KW | CScriptTypes.INT64_KW

      //                                   | CScriptTypes.UINT_KW | CScriptTypes.UINT8_KW | CScriptTypes.UINT16_KW | CScriptTypes.UINT32_KW | CScriptTypes.UINT64_KW

      //                                   | CScriptTypes.FLOAT_KW | CScriptTypes.DOUBLE_KW | CScriptTypes.BOOL_KW | CScriptTypes.AUTO_KW | CScriptTypes.AUTO

      //                                   | CScriptTypes.PP_IF | CScriptTypes.PP_ELIF | CScriptTypes.PP_ELSE | CScriptTypes.PP_ENDIF | CScriptTypes.PP_DEFINE | <<eof>>
      private fun NamespaceItem_recover_0(builder_: PsiBuilder, level_: Int): Boolean {
        if (!recursion_guard_(builder_, level_, "NamespaceItem_recover_0")) return false
        if (builder_.tokenType in setOf(CScriptTypes.STATIC, CScriptTypes.EXPLICIT_KW, CScriptTypes.PUBLIC, CScriptTypes.AND, CScriptTypes.MUL, CScriptTypes.LBRACE, CScriptTypes.COLONCOLON)) return true
        var result_: Boolean
        val marker_ = enter_section_(builder_)
        result_ = consumeToken(builder_, CScriptTypes.RBRACE)
        if (!result_) result_ = consumeToken(builder_, CScriptTypes.CLASS)
        if (!result_) result_ = consumeToken(builder_, CScriptTypes.STRUCT)
        if (!result_) result_ = consumeToken(builder_, CScriptTypes.ENUM)
        if (!result_) result_ = consumeToken(builder_, CScriptTypes.INTERFACE_KW)
        if (!result_) result_ = consumeToken(builder_, CScriptTypes.EVENT_KW)
        if (!result_) result_ = consumeToken(builder_, CScriptTypes.DELEGATE_KW)
        if (!result_) result_ = consumeToken(builder_, CScriptTypes.MIXIN_KW)
        if (!result_) result_ = consumeToken(builder_, CScriptTypes.LOCAL_KW)
        if (!result_) result_ = consumeToken(builder_, CScriptTypes.ASSET_KW)
        if (!result_) result_ = consumeToken(builder_, CScriptTypes.TYPEDEF_KW)
        if (!result_) result_ = consumeToken(builder_, CScriptTypes.NAMESPACE_KW)
        if (!result_) result_ = consumeToken(builder_, CScriptTypes.UCLASS_KW)
        if (!result_) result_ = consumeToken(builder_, CScriptTypes.USTRUCT_KW)
        if (!result_) result_ = consumeToken(builder_, CScriptTypes.UENUM_KW)
        if (!result_) result_ = consumeToken(builder_, CScriptTypes.UINTERFACE_KW)
        if (!result_) result_ = consumeToken(builder_, CScriptTypes.UFUNCTION_KW)
        if (!result_) result_ = consumeToken(builder_, CScriptTypes.UPROPERTY_KW)
        if (!result_) result_ = consumeToken(builder_, CScriptTypes.DEFAULT_KW)
        if (!result_) result_ = consumeToken(builder_, CScriptTypes.IDENTIFIER)
        if (!result_) result_ = consumeToken(builder_, CScriptTypes.CONST)
        if (!result_) result_ = consumeToken(builder_, CScriptTypes.VOID_KW)
        if (!result_) result_ = consumeToken(builder_, CScriptTypes.INT_KW)
        if (!result_) result_ = consumeToken(builder_, CScriptTypes.INT8_KW)
        if (!result_) result_ = consumeToken(builder_, CScriptTypes.INT16_KW)
        if (!result_) result_ = consumeToken(builder_, CScriptTypes.INT32_KW)
        if (!result_) result_ = consumeToken(builder_, CScriptTypes.INT64_KW)
        if (!result_) result_ = consumeToken(builder_, CScriptTypes.UINT_KW)
        if (!result_) result_ = consumeToken(builder_, CScriptTypes.UINT8_KW)
        if (!result_) result_ = consumeToken(builder_, CScriptTypes.UINT16_KW)
        if (!result_) result_ = consumeToken(builder_, CScriptTypes.UINT32_KW)
        if (!result_) result_ = consumeToken(builder_, CScriptTypes.UINT64_KW)
        if (!result_) result_ = consumeToken(builder_, CScriptTypes.FLOAT_KW)
        if (!result_) result_ = consumeToken(builder_, CScriptTypes.DOUBLE_KW)
        if (!result_) result_ = consumeToken(builder_, CScriptTypes.BOOL_KW)
        if (!result_) result_ = consumeToken(builder_, CScriptTypes.AUTO_KW)
        if (!result_) result_ = consumeToken(builder_, CScriptTypes.AUTO)
        if (!result_) result_ = consumeToken(builder_, CScriptTypes.PP_IF)
        if (!result_) result_ = consumeToken(builder_, CScriptTypes.PP_ELIF)
        if (!result_) result_ = consumeToken(builder_, CScriptTypes.PP_ELSE)
        if (!result_) result_ = consumeToken(builder_, CScriptTypes.PP_ENDIF)
        if (!result_) result_ = consumeToken(builder_, CScriptTypes.PP_DEFINE)
        if (!result_) result_ = eof(builder_, level_ + 1)
        exit_section_(builder_, marker_, null, result_)
        return result_
      }

      /* ********************************************************** */
      // !(CScriptTypes.RBRACE | <<eof>>) Item
      private fun NamespaceItem_with_recover(builder_: PsiBuilder, level_: Int): Boolean {
        if (!recursion_guard_(builder_, level_, "NamespaceItem_with_recover")) return false
        var result_: Boolean
        var pinned_: Boolean
        val marker_ = enter_section_(builder_, level_, _NONE_)
        result_ = NamespaceItem_with_recover_0(builder_, level_ + 1)
        pinned_ = result_ // pin = 1
        result_ = result_ && Item(builder_, level_ + 1)
        exit_section_(builder_, level_, marker_, result_, pinned_, Parser { b, l -> NamespaceItem_recover(b, l) })
        return result_ || pinned_
      }

      // !(CScriptTypes.RBRACE | <<eof>>)
      private fun NamespaceItem_with_recover_0(builder_: PsiBuilder, level_: Int): Boolean {
        if (!recursion_guard_(builder_, level_, "NamespaceItem_with_recover_0")) return false
        var result_: Boolean
        val marker_ = enter_section_(builder_, level_, _NOT_)
        result_ = !NamespaceItem_with_recover_0_0(builder_, level_ + 1)
        exit_section_(builder_, level_, marker_, result_, false, null)
        return result_
      }

      // CScriptTypes.RBRACE | <<eof>>
      private fun NamespaceItem_with_recover_0_0(builder_: PsiBuilder, level_: Int): Boolean {
        if (!recursion_guard_(builder_, level_, "NamespaceItem_with_recover_0_0")) return false
        var result_: Boolean
        val marker_ = enter_section_(builder_)
        result_ = consumeToken(builder_, CScriptTypes.RBRACE)
        if (!result_) result_ = eof(builder_, level_ + 1)
        exit_section_(builder_, marker_, null, result_)
        return result_
      }

      /* ********************************************************** */
      // identifier (CScriptTypes.COLONCOLON identifier)*
      private fun NamespacePath(builder_: PsiBuilder, level_: Int): Boolean {
        if (!recursion_guard_(builder_, level_, "NamespacePath")) return false
        if (!nextTokenIs(builder_, CScriptTypes.IDENTIFIER)) return false
        var result_: Boolean
        val marker_ = enter_section_(builder_)
        result_ = identifier(builder_, level_ + 1)
        result_ = result_ && NamespacePath_1(builder_, level_ + 1)
        exit_section_(builder_, marker_, null, result_)
        return result_
      }

      // (CScriptTypes.COLONCOLON identifier)*
      private fun NamespacePath_1(builder_: PsiBuilder, level_: Int): Boolean {
        if (!recursion_guard_(builder_, level_, "NamespacePath_1")) return false
        while (true) {
          val pos_ = current_position_(builder_)
          if (!NamespacePath_1_0(builder_, level_ + 1)) break
          if (!empty_element_parsed_guard_(builder_, "NamespacePath_1", pos_)) break
        }
        return true
      }

      // CScriptTypes.COLONCOLON identifier
      private fun NamespacePath_1_0(builder_: PsiBuilder, level_: Int): Boolean {
        if (!recursion_guard_(builder_, level_, "NamespacePath_1_0")) return false
        var result_: Boolean
        val marker_ = enter_section_(builder_)
        result_ = consumeToken(builder_, CScriptTypes.COLONCOLON)
        result_ = result_ && identifier(builder_, level_ + 1)
        exit_section_(builder_, marker_, null, result_)
        return result_
      }

      /* ********************************************************** */
      // CompoundStatement

      //                            | ExpressionStatement

      //                            | IfStatement

      //                            | SwitchStatement

      //                            | DoStatement

      //                            | WhileStatement

      //                            | ForStatement

      //                            | ForeachStatement

      //                            | ReturnStatement

      //                            | BreakStatement

      //                            | ContinueStatement

      //                            | VariableDecl
      private fun NonCaseStatement(builder_: PsiBuilder, level_: Int): Boolean {
        if (!recursion_guard_(builder_, level_, "NonCaseStatement")) return false
        if (FallthroughAttribute(builder_)) return true
        var result_: Boolean
        result_ = CompoundStatement(builder_, level_ + 1)
        if (!result_) result_ = ExpressionStatement(builder_, level_ + 1)
        if (!result_) result_ = IfStatement(builder_, level_ + 1)
        if (!result_) result_ = SwitchStatement(builder_, level_ + 1)
        if (!result_) result_ = DoStatement(builder_, level_ + 1)
        if (!result_) result_ = WhileStatement(builder_, level_ + 1)
        if (!result_) result_ = ForStatement(builder_, level_ + 1)
        if (!result_) result_ = ForeachStatement(builder_, level_ + 1)
        if (!result_) result_ = ReturnStatement(builder_, level_ + 1)
        if (!result_) result_ = BreakStatement(builder_, level_ + 1)
        if (!result_) result_ = ContinueStatement(builder_, level_ + 1)
        if (!result_) result_ = VariableDecl(builder_, level_ + 1)
        return result_
      }

      /* ********************************************************** */
      // CScriptTypes.PP_DEFINE
      private fun PP_DefineDirective(builder_: PsiBuilder, level_: Int): Boolean {
        if (!recursion_guard_(builder_, level_, "PP_DefineDirective")) return false
        if (!nextTokenIs(builder_, CScriptTypes.PP_DEFINE)) return false
        var result_: Boolean
        val marker_ = enter_section_(builder_)
        result_ = consumeToken(builder_, CScriptTypes.PP_DEFINE)
        exit_section_(builder_, marker_, CScriptTypes.PP_DEFINE_DIRECTIVE, result_)
        return result_
      }

      /* ********************************************************** */
      // DeclarationSpecifier identifier [ CScriptTypes.EQ ConditionalExpr ]
      private fun ParameterDecl(builder_: PsiBuilder, level_: Int): Boolean {
        if (!recursion_guard_(builder_, level_, "ParameterDecl")) return false
        var result_: Boolean
        val marker_ = enter_section_(builder_, level_, _NONE_, CScriptTypes.PARAMETER_DECL, "<parameter decl>")
        result_ = DeclarationSpecifier(builder_, level_ + 1)
        if (builder_.tokenType !in setOf(CScriptTypes.COMMA, CScriptTypes.RPAREN))
            result_ = result_ && identifier(builder_, level_ + 1)
        result_ = result_ && ParameterDecl_2(builder_, level_ + 1)
        exit_section_(builder_, level_, marker_, result_, false, null)
        return result_
      }

      // [ CScriptTypes.EQ ConditionalExpr ]
      private fun ParameterDecl_2(builder_: PsiBuilder, level_: Int): Boolean {
        if (!recursion_guard_(builder_, level_, "ParameterDecl_2")) return false
        ParameterDecl_2_0(builder_, level_ + 1)
        return true
      }

      // CScriptTypes.EQ ConditionalExpr
      private fun ParameterDecl_2_0(builder_: PsiBuilder, level_: Int): Boolean {
        if (!recursion_guard_(builder_, level_, "ParameterDecl_2_0")) return false
        var result_: Boolean
        val marker_ = enter_section_(builder_)
        result_ = consumeToken(builder_, CScriptTypes.EQ)
        result_ = result_ && ConditionalExpr(builder_, level_ + 1)
        exit_section_(builder_, marker_, null, result_)
        return result_
      }

      /* ********************************************************** */
      // CScriptTypes.LPAREN [ CScriptTypes.VOID_KW | ParameterDecl (CScriptTypes.COMMA ParameterDecl)* CScriptTypes.COMMA? ] CScriptTypes.RPAREN
      private fun ParameterList(builder_: PsiBuilder, level_: Int): Boolean {
        if (!recursion_guard_(builder_, level_, "ParameterList")) return false
        if (!nextTokenIs(builder_, CScriptTypes.LPAREN)) return false
        var result_: Boolean
        val marker_ = enter_section_(builder_)
        result_ = consumeToken(builder_, CScriptTypes.LPAREN)
        result_ = result_ && ParameterList_1(builder_, level_ + 1)
        result_ = result_ && consumeToken(builder_, CScriptTypes.RPAREN)
        exit_section_(builder_, marker_, CScriptTypes.PARAMETER_LIST, result_)
        return result_
      }

      // [ CScriptTypes.VOID_KW | ParameterDecl (CScriptTypes.COMMA ParameterDecl)* CScriptTypes.COMMA? ]
      private fun ParameterList_1(builder_: PsiBuilder, level_: Int): Boolean {
        if (!recursion_guard_(builder_, level_, "ParameterList_1")) return false
        ParameterList_1_0(builder_, level_ + 1)
        return true
      }

      // CScriptTypes.VOID_KW | ParameterDecl (CScriptTypes.COMMA ParameterDecl)* CScriptTypes.COMMA?
      private fun ParameterList_1_0(builder_: PsiBuilder, level_: Int): Boolean {
        if (!recursion_guard_(builder_, level_, "ParameterList_1_0")) return false
        var result_: Boolean
        val marker_ = enter_section_(builder_)
        result_ = consumeToken(builder_, CScriptTypes.VOID_KW)
        if (!result_) result_ = ParameterList_1_0_1(builder_, level_ + 1)
        exit_section_(builder_, marker_, null, result_)
        return result_
      }

      // ParameterDecl (CScriptTypes.COMMA ParameterDecl)* CScriptTypes.COMMA?
      private fun ParameterList_1_0_1(builder_: PsiBuilder, level_: Int): Boolean {
        if (!recursion_guard_(builder_, level_, "ParameterList_1_0_1")) return false
        var result_: Boolean
        val marker_ = enter_section_(builder_)
        result_ = ParameterDecl(builder_, level_ + 1)
        result_ = result_ && ParameterList_1_0_1_1(builder_, level_ + 1)
        result_ = result_ && ParameterList_1_0_1_2(builder_, level_ + 1)
        exit_section_(builder_, marker_, null, result_)
        return result_
      }

      // (CScriptTypes.COMMA ParameterDecl)*
      private fun ParameterList_1_0_1_1(builder_: PsiBuilder, level_: Int): Boolean {
        if (!recursion_guard_(builder_, level_, "ParameterList_1_0_1_1")) return false
        while (true) {
          val pos_ = current_position_(builder_)
          if (!ParameterList_1_0_1_1_0(builder_, level_ + 1)) break
          if (!empty_element_parsed_guard_(builder_, "ParameterList_1_0_1_1", pos_)) break
        }
        return true
      }

      // CScriptTypes.COMMA ParameterDecl
      private fun ParameterList_1_0_1_1_0(builder_: PsiBuilder, level_: Int): Boolean {
        if (!recursion_guard_(builder_, level_, "ParameterList_1_0_1_1_0")) return false
        var result_: Boolean
        val marker_ = enter_section_(builder_)
        result_ = consumeToken(builder_, CScriptTypes.COMMA)
        result_ = result_ && ParameterDecl(builder_, level_ + 1)
        exit_section_(builder_, marker_, null, result_)
        return result_
      }

      // CScriptTypes.COMMA?
      private fun ParameterList_1_0_1_2(builder_: PsiBuilder, level_: Int): Boolean {
        if (!recursion_guard_(builder_, level_, "ParameterList_1_0_1_2")) return false
        consumeToken(builder_, CScriptTypes.COMMA)
        return true
      }

      /* ********************************************************** */
      // CScriptTypes.LPAREN Expr CScriptTypes.RPAREN
      private fun ParenthesizedExpr(builder_: PsiBuilder, level_: Int): Boolean {
        if (!recursion_guard_(builder_, level_, "ParenthesizedExpr")) return false
        if (!nextTokenIs(builder_, CScriptTypes.LPAREN)) return false
        var result_: Boolean
        val marker_ = enter_section_(builder_)
        result_ = consumeToken(builder_, CScriptTypes.LPAREN)
        result_ = result_ && Expr(builder_, level_ + 1)
        result_ = result_ && consumeToken(builder_, CScriptTypes.RPAREN)
        exit_section_(builder_, marker_, CScriptTypes.PARENTHESIZED_EXPR, result_)
        return result_
      }

      /* ********************************************************** */
      // PrimaryExpr PostfixPart* PostfixUpdate?
      private fun PostfixExpr(builder_: PsiBuilder, level_: Int): Boolean {
        if (!recursion_guard_(builder_, level_, "PostfixExpr")) return false
        var result_: Boolean
        val marker_ = enter_section_(builder_, level_, _COLLAPSE_, CScriptTypes.POSTFIX_EXPR, "<postfix expr>")
        result_ = PrimaryExpr(builder_, level_ + 1)
        result_ = result_ && PostfixExpr_1(builder_, level_ + 1)
        result_ = result_ && PostfixExpr_2(builder_, level_ + 1)
        exit_section_(builder_, level_, marker_, result_, false, null)
        return result_
      }

      // PostfixPart*
      private fun PostfixExpr_1(builder_: PsiBuilder, level_: Int): Boolean {
        if (!recursion_guard_(builder_, level_, "PostfixExpr_1")) return false
        while (true) {
          val pos_ = current_position_(builder_)
          if (!PostfixPart(builder_, level_ + 1)) break
          if (!empty_element_parsed_guard_(builder_, "PostfixExpr_1", pos_)) break
        }
        return true
      }

      // PostfixUpdate?
      private fun PostfixExpr_2(builder_: PsiBuilder, level_: Int): Boolean {
        if (!recursion_guard_(builder_, level_, "PostfixExpr_2")) return false
        PostfixUpdate(builder_, level_ + 1)
        return true
      }

      /* ********************************************************** */
      // ScopeSuffix

      //                       | FieldSuffix

      //                       | SubscriptSuffix

      //                       | CallSuffix
      private fun PostfixPart(builder_: PsiBuilder, level_: Int): Boolean {
        if (!recursion_guard_(builder_, level_, "PostfixPart")) return false
        var result_: Boolean
        result_ = ScopeSuffix(builder_, level_ + 1)
        if (!result_) result_ = FieldSuffix(builder_, level_ + 1)
        if (!result_) result_ = SubscriptSuffix(builder_, level_ + 1)
        if (!result_) result_ = CallSuffix(builder_, level_ + 1)
        return result_
      }

      /* ********************************************************** */
      // CScriptTypes.MINUSMINUS | CScriptTypes.PLUSPLUS
      private fun PostfixUpdate(builder_: PsiBuilder, level_: Int): Boolean {
        if (!recursion_guard_(builder_, level_, "PostfixUpdate")) return false
        if (!nextTokenIs(builder_, "", CScriptTypes.MINUSMINUS, CScriptTypes.PLUSPLUS)) return false
        var result_: Boolean
        result_ = consumeToken(builder_, CScriptTypes.MINUSMINUS)
        if (!result_) result_ = consumeToken(builder_, CScriptTypes.PLUSPLUS)
        return result_
      }

      /* ********************************************************** */
      // CScriptTypes.AT | CScriptTypes.NOT_KW | CScriptTypes.EXCL | CScriptTypes.TILDE | CScriptTypes.MINUS | CScriptTypes.PLUS
      private fun PrefixOp(builder_: PsiBuilder, level_: Int): Boolean {
        if (!recursion_guard_(builder_, level_, "PrefixOp")) return false
        var result_: Boolean
        result_ = consumeToken(builder_, CScriptTypes.AT)
        if (!result_) result_ = consumeToken(builder_, CScriptTypes.NOT_KW)
        if (!result_) result_ = consumeToken(builder_, CScriptTypes.EXCL)
        if (!result_) result_ = consumeToken(builder_, CScriptTypes.TILDE)
        if (!result_) result_ = consumeToken(builder_, CScriptTypes.MINUS)
        if (!result_) result_ = consumeToken(builder_, CScriptTypes.PLUS)
        if (!result_) result_ = consumeToken(builder_, CScriptTypes.MUL)
        if (!result_) result_ = consumeToken(builder_, CScriptTypes.AND)
        return result_
      }

      /* ********************************************************** */
      // (CScriptTypes.MINUSMINUS | CScriptTypes.PLUSPLUS) UnaryExpr
      private fun PrefixUpdateExpr(builder_: PsiBuilder, level_: Int): Boolean {
        if (!recursion_guard_(builder_, level_, "PrefixUpdateExpr")) return false
        if (!nextTokenIs(builder_, "", CScriptTypes.MINUSMINUS, CScriptTypes.PLUSPLUS)) return false
        var result_: Boolean
        val marker_ = enter_section_(builder_)
        result_ = PrefixUpdateExpr_0(builder_, level_ + 1)
        result_ = result_ && UnaryExpr(builder_, level_ + 1)
        exit_section_(builder_, marker_, null, result_)
        return result_
      }

      // CScriptTypes.MINUSMINUS | CScriptTypes.PLUSPLUS
      private fun PrefixUpdateExpr_0(builder_: PsiBuilder, level_: Int): Boolean {
        if (!recursion_guard_(builder_, level_, "PrefixUpdateExpr_0")) return false
        var result_: Boolean
        result_ = consumeToken(builder_, CScriptTypes.MINUSMINUS)
        if (!result_) result_ = consumeToken(builder_, CScriptTypes.PLUSPLUS)
        return result_
      }

      /* ********************************************************** */
      // VariableAccessExpr

      //               | InitListExpr

      //               | StringConcatExpr

      //               | FStringExpr

      //               | number_literal

      //               | string_literal

      //               | bool_literal

      //               | null_literal

      //               | ParenthesizedExpr
      private fun PrimaryExpr(builder_: PsiBuilder, level_: Int): Boolean {
        if (!recursion_guard_(builder_, level_, "PrimaryExpr")) return false
        var result_: Boolean
        val marker_ = enter_section_(builder_, level_, _COLLAPSE_, CScriptTypes.PRIMARY_EXPR, "<primary expr>")
        result_ = StringConcatExpr(builder_, level_ + 1)
        if (!result_) result_ = VariableAccessExpr(builder_, level_ + 1)
        if (!result_) result_ = InitListExpr(builder_, level_ + 1)
        if (!result_) result_ = FStringExpr(builder_, level_ + 1)
        if (!result_) result_ = number_literal(builder_, level_ + 1)
        if (!result_) result_ = string_literal(builder_, level_ + 1)
        if (!result_) result_ = bool_literal(builder_, level_ + 1)
        if (!result_) result_ = null_literal(builder_, level_ + 1)
        if (!result_) result_ = ParenthesizedExpr(builder_, level_ + 1)
        exit_section_(builder_, level_, marker_, result_, false, null)
        return result_
      }

      /* ********************************************************** */
      // CScriptTypes.VOID_KW

      //                         | CScriptTypes.INT_KW | CScriptTypes.INT8_KW | CScriptTypes.INT16_KW | CScriptTypes.INT32_KW | CScriptTypes.INT64_KW

      //                         | CScriptTypes.UINT_KW | CScriptTypes.UINT8_KW | CScriptTypes.UINT16_KW | CScriptTypes.UINT32_KW | CScriptTypes.UINT64_KW

      //                         | CScriptTypes.FLOAT_KW | CScriptTypes.DOUBLE_KW | CScriptTypes.BOOL_KW
      private fun PrimitiveType(builder_: PsiBuilder, level_: Int): Boolean {
        if (!recursion_guard_(builder_, level_, "PrimitiveType")) return false
        var result_: Boolean
        result_ = consumeToken(builder_, CScriptTypes.VOID_KW)
        if (!result_) result_ = consumeToken(builder_, CScriptTypes.INT_KW)
        if (!result_) result_ = consumeToken(builder_, CScriptTypes.INT8_KW)
        if (!result_) result_ = consumeToken(builder_, CScriptTypes.INT16_KW)
        if (!result_) result_ = consumeToken(builder_, CScriptTypes.INT32_KW)
        if (!result_) result_ = consumeToken(builder_, CScriptTypes.INT64_KW)
        if (!result_) result_ = consumeToken(builder_, CScriptTypes.UINT_KW)
        if (!result_) result_ = consumeToken(builder_, CScriptTypes.UINT8_KW)
        if (!result_) result_ = consumeToken(builder_, CScriptTypes.UINT16_KW)
        if (!result_) result_ = consumeToken(builder_, CScriptTypes.UINT32_KW)
        if (!result_) result_ = consumeToken(builder_, CScriptTypes.UINT64_KW)
        if (!result_) result_ = consumeToken(builder_, CScriptTypes.FLOAT_KW)
        if (!result_) result_ = consumeToken(builder_, CScriptTypes.DOUBLE_KW)
        if (!result_) result_ = consumeToken(builder_, CScriptTypes.BOOL_KW)
        return result_
      }

      /* ********************************************************** */
      // ShiftExpr ((CScriptTypes.GT | CScriptTypes.GTEQ | CScriptTypes.LTEQ | CScriptTypes.LT | CScriptTypes.IS_KW | CScriptTypes.EXCL CScriptTypes.IS_KW) ShiftExpr)*
      private fun RelationalExpr(builder_: PsiBuilder, level_: Int): Boolean {
        if (!recursion_guard_(builder_, level_, "RelationalExpr")) return false
        var result_: Boolean
        val marker_ = enter_section_(builder_, level_, _COLLAPSE_, CScriptTypes.RELATIONAL_EXPR, "<relational expr>")
        result_ = ThreeWayExpr(builder_, level_ + 1)
        result_ = result_ && RelationalExpr_1(builder_, level_ + 1)
        exit_section_(builder_, level_, marker_, result_, false, null)
        return result_
      }

      // ((CScriptTypes.GT | CScriptTypes.GTEQ | CScriptTypes.LTEQ | CScriptTypes.LT | CScriptTypes.IS_KW | CScriptTypes.EXCL CScriptTypes.IS_KW) ShiftExpr)*
      private fun RelationalExpr_1(builder_: PsiBuilder, level_: Int): Boolean {
        if (!recursion_guard_(builder_, level_, "RelationalExpr_1")) return false
        while (true) {
          val pos_ = current_position_(builder_)
          if (!RelationalExpr_1_0(builder_, level_ + 1)) break
          if (!empty_element_parsed_guard_(builder_, "RelationalExpr_1", pos_)) break
        }
        return true
      }

      // (CScriptTypes.GT | CScriptTypes.GTEQ | CScriptTypes.LTEQ | CScriptTypes.LT | CScriptTypes.IS_KW | CScriptTypes.EXCL CScriptTypes.IS_KW) ShiftExpr
      private fun RelationalExpr_1_0(builder_: PsiBuilder, level_: Int): Boolean {
        if (!recursion_guard_(builder_, level_, "RelationalExpr_1_0")) return false
        var result_: Boolean
        val marker_ = enter_section_(builder_)
        result_ = RelationalExpr_1_0_0(builder_, level_ + 1)
        result_ = result_ && ThreeWayExpr(builder_, level_ + 1)
        exit_section_(builder_, marker_, null, result_)
        return result_
      }

      // CScriptTypes.GT | CScriptTypes.GTEQ | CScriptTypes.LTEQ | CScriptTypes.LT | CScriptTypes.IS_KW | CScriptTypes.EXCL CScriptTypes.IS_KW
      private fun RelationalExpr_1_0_0(builder_: PsiBuilder, level_: Int): Boolean {
        if (!recursion_guard_(builder_, level_, "RelationalExpr_1_0_0")) return false
        var result_: Boolean
        val marker_ = enter_section_(builder_)
        result_ = consumeToken(builder_, CScriptTypes.GT)
        if (!result_) result_ = consumeToken(builder_, CScriptTypes.GTEQ)
        if (!result_) result_ = consumeToken(builder_, CScriptTypes.LTEQ)
        if (!result_) result_ = consumeToken(builder_, CScriptTypes.LT)
        if (!result_) result_ = consumeToken(builder_, CScriptTypes.IS_KW)
        if (!result_) result_ = parseTokens(builder_, 0, CScriptTypes.EXCL, CScriptTypes.IS_KW)
        exit_section_(builder_, marker_, null, result_)
        return result_
      }

      /* ********************************************************** */
      // CScriptTypes.RETURN Expr? CScriptTypes.SEMICOLON
      private fun ReturnStatement(builder_: PsiBuilder, level_: Int): Boolean {
        if (!recursion_guard_(builder_, level_, "ReturnStatement")) return false
        if (!nextTokenIs(builder_, CScriptTypes.RETURN)) return false
        var result_: Boolean
        val marker_ = enter_section_(builder_)
        result_ = consumeToken(builder_, CScriptTypes.RETURN)
        result_ = result_ && ReturnStatement_1(builder_, level_ + 1)
        result_ = result_ && consumeToken(builder_, CScriptTypes.SEMICOLON)
        exit_section_(builder_, marker_, CScriptTypes.RETURN_STATEMENT, result_)
        return result_
      }

      // Expr?
      private fun ReturnStatement_1(builder_: PsiBuilder, level_: Int): Boolean {
        if (!recursion_guard_(builder_, level_, "ReturnStatement_1")) return false
        Expr(builder_, level_ + 1)
        return true
      }

      /* ********************************************************** */
      // (identifier TypeArgument? CScriptTypes.COLONCOLON)+ | CScriptTypes.COLONCOLON
      private fun ScopeRef(builder_: PsiBuilder, level_: Int): Boolean {
        if (!recursion_guard_(builder_, level_, "ScopeRef")) return false
        if (!nextTokenIs(builder_, "<scope ref>", CScriptTypes.COLONCOLON, CScriptTypes.IDENTIFIER)) return false
        var result_: Boolean
        val marker_ = enter_section_(builder_, level_, _NONE_, CScriptTypes.SCOPE_REF, "<scope ref>")
        result_ = ScopeRef_0(builder_, level_ + 1)
        if (!result_) result_ = consumeToken(builder_, CScriptTypes.COLONCOLON)
        exit_section_(builder_, level_, marker_, result_, false, null)
        return result_
      }

      // (identifier TypeArgument? CScriptTypes.COLONCOLON)+
      private fun ScopeRef_0(builder_: PsiBuilder, level_: Int): Boolean {
        if (!recursion_guard_(builder_, level_, "ScopeRef_0")) return false
        var result_: Boolean
        val marker_ = enter_section_(builder_)
        result_ = ScopeRef_0_0(builder_, level_ + 1)
        while (result_) {
          val pos_ = current_position_(builder_)
          if (!ScopeRef_0_0(builder_, level_ + 1)) break
          if (!empty_element_parsed_guard_(builder_, "ScopeRef_0", pos_)) break
        }
        exit_section_(builder_, marker_, null, result_)
        return result_
      }

      // identifier TypeArgument? CScriptTypes.COLONCOLON
      private fun ScopeRef_0_0(builder_: PsiBuilder, level_: Int): Boolean {
        if (!recursion_guard_(builder_, level_, "ScopeRef_0_0")) return false
        var result_: Boolean
        val marker_ = enter_section_(builder_)
        result_ = identifier(builder_, level_ + 1)
        result_ = result_ && ScopeRef_0_0_1(builder_, level_ + 1)
        result_ = result_ && consumeToken(builder_, CScriptTypes.COLONCOLON)
        exit_section_(builder_, marker_, null, result_)
        return result_
      }

      // TypeArgument?
      private fun ScopeRef_0_0_1(builder_: PsiBuilder, level_: Int): Boolean {
        if (!recursion_guard_(builder_, level_, "ScopeRef_0_0_1")) return false
        TypeArgument(builder_, level_ + 1)
        return true
      }

      /* ********************************************************** */
      // CScriptTypes.COLONCOLON identifier
      private fun ScopeSuffix(builder_: PsiBuilder, level_: Int): Boolean {
        if (!recursion_guard_(builder_, level_, "ScopeSuffix")) return false
        if (!nextTokenIs(builder_, CScriptTypes.COLONCOLON)) return false
        var result_: Boolean
        val marker_ = enter_section_(builder_)
        result_ = consumeToken(builder_, CScriptTypes.COLONCOLON)
        result_ = result_ && identifier(builder_, level_ + 1)
        exit_section_(builder_, marker_, null, result_)
        return result_
      }

      /* ********************************************************** */
      // ScriptItem*
      private fun Script(builder_: PsiBuilder, level_: Int): Boolean {
        if (!recursion_guard_(builder_, level_, "Script")) return false
        while (true) {
          val pos_ = current_position_(builder_)
          if (!ScriptItem(builder_, level_ + 1)) break
          if (!empty_element_parsed_guard_(builder_, "Script", pos_)) break
        }
        return true
      }

      /* ********************************************************** */
      // !(<<eof>>) Item
      private fun ScriptItem(builder_: PsiBuilder, level_: Int): Boolean {
        if (!recursion_guard_(builder_, level_, "ScriptItem")) return false
        var result_: Boolean
        var pinned_: Boolean
        val marker_ = enter_section_(builder_, level_, _NONE_)
        result_ = ScriptItem_0(builder_, level_ + 1)
        pinned_ = result_ // pin = 1
        result_ = result_ && Item(builder_, level_ + 1)
        exit_section_(builder_, level_, marker_, result_, pinned_, Parser { b, l -> ScriptItem_recover(b, l) })
        return result_ || pinned_
      }

      // !(<<eof>>)
      private fun ScriptItem_0(builder_: PsiBuilder, level_: Int): Boolean {
        if (!recursion_guard_(builder_, level_, "ScriptItem_0")) return false
        var result_: Boolean
        val marker_ = enter_section_(builder_, level_, _NOT_)
        result_ = !ScriptItem_0_0(builder_, level_ + 1)
        exit_section_(builder_, level_, marker_, result_, false, null)
        return result_
      }

      // <<eof>>
      private fun ScriptItem_0_0(builder_: PsiBuilder, level_: Int): Boolean {
        return eof(builder_, level_ + 1)
      }

      /* ********************************************************** */
      // !(CScriptTypes.CLASS | CScriptTypes.STRUCT | CScriptTypes.ENUM | CScriptTypes.INTERFACE_KW | CScriptTypes.EVENT_KW | CScriptTypes.DELEGATE_KW | CScriptTypes.MIXIN_KW | CScriptTypes.LOCAL_KW | CScriptTypes.ASSET_KW

      //                                | CScriptTypes.TYPEDEF_KW | CScriptTypes.NAMESPACE_KW | CScriptTypes.UCLASS_KW | CScriptTypes.USTRUCT_KW | CScriptTypes.UENUM_KW | CScriptTypes.UINTERFACE_KW | CScriptTypes.UFUNCTION_KW | CScriptTypes.UPROPERTY_KW

      //                                | CScriptTypes.DEFAULT_KW | CScriptTypes.IDENTIFIER | CScriptTypes.CONST | CScriptTypes.VOID_KW

      //                                | CScriptTypes.INT_KW | CScriptTypes.INT8_KW | CScriptTypes.INT16_KW | CScriptTypes.INT32_KW | CScriptTypes.INT64_KW

      //                                | CScriptTypes.UINT_KW | CScriptTypes.UINT8_KW | CScriptTypes.UINT16_KW | CScriptTypes.UINT32_KW | CScriptTypes.UINT64_KW

      //                                | CScriptTypes.FLOAT_KW | CScriptTypes.DOUBLE_KW | CScriptTypes.BOOL_KW | CScriptTypes.AUTO_KW | CScriptTypes.AUTO

      //                                | CScriptTypes.PP_IF | CScriptTypes.PP_ELIF | CScriptTypes.PP_ELSE | CScriptTypes.PP_ENDIF | CScriptTypes.PP_DEFINE | <<eof>>)
      private fun ScriptItem_recover(builder_: PsiBuilder, level_: Int): Boolean {
        if (!recursion_guard_(builder_, level_, "ScriptItem_recover")) return false
        var result_: Boolean
        val marker_ = enter_section_(builder_, level_, _NOT_)
        result_ = !ScriptItem_recover_0(builder_, level_ + 1)
        exit_section_(builder_, level_, marker_, result_, false, null)
        return result_
      }

      // CScriptTypes.CLASS | CScriptTypes.STRUCT | CScriptTypes.ENUM | CScriptTypes.INTERFACE_KW | CScriptTypes.EVENT_KW | CScriptTypes.DELEGATE_KW | CScriptTypes.MIXIN_KW | CScriptTypes.LOCAL_KW | CScriptTypes.ASSET_KW

      //                                | CScriptTypes.TYPEDEF_KW | CScriptTypes.NAMESPACE_KW | CScriptTypes.UCLASS_KW | CScriptTypes.USTRUCT_KW | CScriptTypes.UENUM_KW | CScriptTypes.UINTERFACE_KW | CScriptTypes.UFUNCTION_KW | CScriptTypes.UPROPERTY_KW

      //                                | CScriptTypes.DEFAULT_KW | CScriptTypes.IDENTIFIER | CScriptTypes.CONST | CScriptTypes.VOID_KW

      //                                | CScriptTypes.INT_KW | CScriptTypes.INT8_KW | CScriptTypes.INT16_KW | CScriptTypes.INT32_KW | CScriptTypes.INT64_KW

      //                                | CScriptTypes.UINT_KW | CScriptTypes.UINT8_KW | CScriptTypes.UINT16_KW | CScriptTypes.UINT32_KW | CScriptTypes.UINT64_KW

      //                                | CScriptTypes.FLOAT_KW | CScriptTypes.DOUBLE_KW | CScriptTypes.BOOL_KW | CScriptTypes.AUTO_KW | CScriptTypes.AUTO

      //                                | CScriptTypes.PP_IF | CScriptTypes.PP_ELIF | CScriptTypes.PP_ELSE | CScriptTypes.PP_ENDIF | CScriptTypes.PP_DEFINE | <<eof>>
      private fun ScriptItem_recover_0(builder_: PsiBuilder, level_: Int): Boolean {
        if (!recursion_guard_(builder_, level_, "ScriptItem_recover_0")) return false
        if (builder_.tokenType in setOf(CScriptTypes.STATIC, CScriptTypes.EXPLICIT_KW, CScriptTypes.PUBLIC, CScriptTypes.AND, CScriptTypes.MUL, CScriptTypes.LBRACE, CScriptTypes.COLONCOLON)) return true
        var result_: Boolean
        val marker_ = enter_section_(builder_)
        result_ = consumeToken(builder_, CScriptTypes.CLASS)
        if (!result_) result_ = consumeToken(builder_, CScriptTypes.STRUCT)
        if (!result_) result_ = consumeToken(builder_, CScriptTypes.ENUM)
        if (!result_) result_ = consumeToken(builder_, CScriptTypes.INTERFACE_KW)
        if (!result_) result_ = consumeToken(builder_, CScriptTypes.EVENT_KW)
        if (!result_) result_ = consumeToken(builder_, CScriptTypes.DELEGATE_KW)
        if (!result_) result_ = consumeToken(builder_, CScriptTypes.MIXIN_KW)
        if (!result_) result_ = consumeToken(builder_, CScriptTypes.LOCAL_KW)
        if (!result_) result_ = consumeToken(builder_, CScriptTypes.ASSET_KW)
        if (!result_) result_ = consumeToken(builder_, CScriptTypes.TYPEDEF_KW)
        if (!result_) result_ = consumeToken(builder_, CScriptTypes.NAMESPACE_KW)
        if (!result_) result_ = consumeToken(builder_, CScriptTypes.UCLASS_KW)
        if (!result_) result_ = consumeToken(builder_, CScriptTypes.USTRUCT_KW)
        if (!result_) result_ = consumeToken(builder_, CScriptTypes.UENUM_KW)
        if (!result_) result_ = consumeToken(builder_, CScriptTypes.UINTERFACE_KW)
        if (!result_) result_ = consumeToken(builder_, CScriptTypes.UFUNCTION_KW)
        if (!result_) result_ = consumeToken(builder_, CScriptTypes.UPROPERTY_KW)
        if (!result_) result_ = consumeToken(builder_, CScriptTypes.DEFAULT_KW)
        if (!result_) result_ = consumeToken(builder_, CScriptTypes.IDENTIFIER)
        if (!result_) result_ = consumeToken(builder_, CScriptTypes.CONST)
        if (!result_) result_ = consumeToken(builder_, CScriptTypes.VOID_KW)
        if (!result_) result_ = consumeToken(builder_, CScriptTypes.INT_KW)
        if (!result_) result_ = consumeToken(builder_, CScriptTypes.INT8_KW)
        if (!result_) result_ = consumeToken(builder_, CScriptTypes.INT16_KW)
        if (!result_) result_ = consumeToken(builder_, CScriptTypes.INT32_KW)
        if (!result_) result_ = consumeToken(builder_, CScriptTypes.INT64_KW)
        if (!result_) result_ = consumeToken(builder_, CScriptTypes.UINT_KW)
        if (!result_) result_ = consumeToken(builder_, CScriptTypes.UINT8_KW)
        if (!result_) result_ = consumeToken(builder_, CScriptTypes.UINT16_KW)
        if (!result_) result_ = consumeToken(builder_, CScriptTypes.UINT32_KW)
        if (!result_) result_ = consumeToken(builder_, CScriptTypes.UINT64_KW)
        if (!result_) result_ = consumeToken(builder_, CScriptTypes.FLOAT_KW)
        if (!result_) result_ = consumeToken(builder_, CScriptTypes.DOUBLE_KW)
        if (!result_) result_ = consumeToken(builder_, CScriptTypes.BOOL_KW)
        if (!result_) result_ = consumeToken(builder_, CScriptTypes.AUTO_KW)
        if (!result_) result_ = consumeToken(builder_, CScriptTypes.AUTO)
        if (!result_) result_ = consumeToken(builder_, CScriptTypes.PP_IF)
        if (!result_) result_ = consumeToken(builder_, CScriptTypes.PP_ELIF)
        if (!result_) result_ = consumeToken(builder_, CScriptTypes.PP_ELSE)
        if (!result_) result_ = consumeToken(builder_, CScriptTypes.PP_ENDIF)
        if (!result_) result_ = consumeToken(builder_, CScriptTypes.PP_DEFINE)
        if (!result_) result_ = eof(builder_, level_ + 1)
        exit_section_(builder_, marker_, null, result_)
        return result_
      }

      /* ********************************************************** */
      // AddExpr ((CScriptTypes.LTLT | CScriptTypes.GT CScriptTypes.GT) AddExpr)*
      private fun ShiftExpr(builder_: PsiBuilder, level_: Int): Boolean {
        if (!recursion_guard_(builder_, level_, "ShiftExpr")) return false
        var result_: Boolean
        val marker_ = enter_section_(builder_, level_, _COLLAPSE_, CScriptTypes.SHIFT_EXPR, "<shift expr>")
        result_ = AddExpr(builder_, level_ + 1)
        result_ = result_ && ShiftExpr_1(builder_, level_ + 1)
        exit_section_(builder_, level_, marker_, result_, false, null)
        return result_
      }

      // ((CScriptTypes.LTLT | CScriptTypes.GT CScriptTypes.GT) AddExpr)*
      private fun ShiftExpr_1(builder_: PsiBuilder, level_: Int): Boolean {
        if (!recursion_guard_(builder_, level_, "ShiftExpr_1")) return false
        while (true) {
          val pos_ = current_position_(builder_)
          if (!ShiftExpr_1_0(builder_, level_ + 1)) break
          if (!empty_element_parsed_guard_(builder_, "ShiftExpr_1", pos_)) break
        }
        return true
      }

      // (CScriptTypes.LTLT | CScriptTypes.GT CScriptTypes.GT) AddExpr
      private fun ShiftExpr_1_0(builder_: PsiBuilder, level_: Int): Boolean {
        if (!recursion_guard_(builder_, level_, "ShiftExpr_1_0")) return false
        var result_: Boolean
        val marker_ = enter_section_(builder_)
        result_ = ShiftExpr_1_0_0(builder_, level_ + 1)
        result_ = result_ && AddExpr(builder_, level_ + 1)
        exit_section_(builder_, marker_, null, result_)
        return result_
      }

      // << | >>> | >> (longest first, with adjacent tokens)
      private fun ShiftExpr_1_0_0(builder_: PsiBuilder, level_: Int): Boolean {
        if (!recursion_guard_(builder_, level_, "ShiftExpr_1_0_0")) return false
        var result_: Boolean
        val marker_ = enter_section_(builder_)
        result_ = consumeToken(builder_, CScriptTypes.LTLT)
        if (!result_) result_ = repeatedToken(builder_, CScriptTypes.GT, 3)
        if (!result_) result_ = repeatedToken(builder_, CScriptTypes.GT, 2)
        exit_section_(builder_, marker_, null, result_)
        return result_
      }

      /* ********************************************************** */
      // CaseStatement | NonCaseStatement
      private fun Statement(builder_: PsiBuilder, level_: Int): Boolean {
        if (!recursion_guard_(builder_, level_, "Statement")) return false
        var result_: Boolean
        val marker_ = enter_section_(builder_, level_, _NONE_, CScriptTypes.STATEMENT, "<statement>")
        result_ = CaseStatement(builder_, level_ + 1)
        if (!result_) result_ = NonCaseStatement(builder_, level_ + 1)
        exit_section_(builder_, level_, marker_, result_, false, null)
        return result_
      }

      /* ********************************************************** */
      // string_literal string_literal+
      private fun StringConcatExpr(builder_: PsiBuilder, level_: Int): Boolean {
        if (!recursion_guard_(builder_, level_, "StringConcatExpr")) return false
        val textMacro = builder_.tokenText == "TEXT"
        if (!textMacro && builder_.tokenType != CScriptTypes.STRING_LITERAL) return false
        val marker = builder_.mark()
        if (!StringPart(builder_, level_ + 1)) { marker.rollbackTo(); return false }
        var joined = textMacro
        while (StringPart(builder_, level_ + 1)) joined = true
        if (joined) marker.done(CScriptTypes.STRING_CONCAT_EXPR) else marker.rollbackTo()
        return joined
      }

      private fun StringPart(builder: PsiBuilder, level: Int): Boolean {
        if (builder.tokenType == CScriptTypes.STRING_LITERAL) { builder.advanceLexer(); return true }
        if (builder.tokenText != "TEXT" || builder.lookAhead(1) != CScriptTypes.LPAREN) return false
        val marker = builder.mark()
        builder.advanceLexer(); builder.advanceLexer()
        var literal = false
        while (builder.tokenType == CScriptTypes.STRING_LITERAL) { literal = true; builder.advanceLexer() }
        if (literal && consumeToken(builder, CScriptTypes.RPAREN)) { marker.drop(); return true }
        marker.rollbackTo()
        return false
      }

      private fun StringConcatExpr_1(builder_: PsiBuilder, level_: Int): Boolean {
        if (!recursion_guard_(builder_, level_, "StringConcatExpr_1")) return false
        var result_: Boolean
        val marker_ = enter_section_(builder_)
        result_ = string_literal(builder_, level_ + 1)
        while (result_) {
          val pos_ = current_position_(builder_)
          if (!string_literal(builder_, level_ + 1)) break
          if (!empty_element_parsed_guard_(builder_, "StringConcatExpr_1", pos_)) break
        }
        exit_section_(builder_, marker_, null, result_)
        return result_
      }

      /* ********************************************************** */
      // UStructDecl? CScriptTypes.STRUCT identifier CScriptTypes.LBRACE StructMember_with_recover* CScriptTypes.RBRACE CScriptTypes.SEMICOLON?
      private fun StructDecl(builder_: PsiBuilder, level_: Int): Boolean {
        if (!recursion_guard_(builder_, level_, "StructDecl")) return false
        if (!nextTokenIs(builder_, "<struct decl>", CScriptTypes.STRUCT, CScriptTypes.USTRUCT_KW)) return false
        var result_: Boolean
        val marker_ = enter_section_(builder_, level_, _NONE_, CScriptTypes.STRUCT_DECL, "<struct decl>")
        result_ = StructDecl_0(builder_, level_ + 1)
        result_ = result_ && consumeToken(builder_, CScriptTypes.STRUCT)
        result_ = result_ && identifier(builder_, level_ + 1)
        if (result_) InheritanceList(builder_, level_ + 1)
        result_ = result_ && consumeToken(builder_, CScriptTypes.LBRACE)
        result_ = result_ && StructDecl_4(builder_, level_ + 1)
        result_ = result_ && consumeToken(builder_, CScriptTypes.RBRACE)
        result_ = result_ && StructDecl_6(builder_, level_ + 1)
        exit_section_(builder_, level_, marker_, result_, false, null)
        return result_
      }

      // UStructDecl?
      private fun StructDecl_0(builder_: PsiBuilder, level_: Int): Boolean {
        if (!recursion_guard_(builder_, level_, "StructDecl_0")) return false
        UStructDecl(builder_, level_ + 1)
        return true
      }

      // StructMember_with_recover*
      private fun StructDecl_4(builder_: PsiBuilder, level_: Int): Boolean {
        if (!recursion_guard_(builder_, level_, "StructDecl_4")) return false
        while (true) {
          val pos_ = current_position_(builder_)
          if (!StructMember_with_recover(builder_, level_ + 1)) break
          if (!empty_element_parsed_guard_(builder_, "StructDecl_4", pos_)) break
        }
        return true
      }

      // CScriptTypes.SEMICOLON?
      private fun StructDecl_6(builder_: PsiBuilder, level_: Int): Boolean {
        if (!recursion_guard_(builder_, level_, "StructDecl_6")) return false
        consumeToken(builder_, CScriptTypes.SEMICOLON)
        return true
      }

      /* ********************************************************** */
      // IfDefBlock | ConstructorDecl | FunctionDecl | DefaultValueDecl | VariableDecl | Comment
      private fun StructMember(builder_: PsiBuilder, level_: Int): Boolean {
        if (!recursion_guard_(builder_, level_, "StructMember")) return false
        if (AccessLabel(builder_) || UsingDecl(builder_, level_ + 1) || DelegateMacro(builder_, level_ + 1)) return true
        var result_: Boolean
        result_ = IfDefBlock(builder_, level_ + 1)
        if (!result_) result_ = AccessMaskDecl(builder_, level_ + 1)
        if (!result_) result_ = ConstructorDecl(builder_, level_ + 1)
        if (!result_) result_ = FunctionDecl(builder_, level_ + 1)
        if (!result_) result_ = DefaultValueDecl(builder_, level_ + 1)
        if (!result_) result_ = VariableDecl(builder_, level_ + 1)
        if (!result_) result_ = Comment(builder_, level_ + 1)
        return result_
      }

      /* ********************************************************** */
      // !(CScriptTypes.RBRACE | <<eof>>) StructMember
      private fun StructMember_with_recover(builder_: PsiBuilder, level_: Int): Boolean {
        if (!recursion_guard_(builder_, level_, "StructMember_with_recover")) return false
        var result_: Boolean
        var pinned_: Boolean
        val marker_ = enter_section_(builder_, level_, _NONE_)
        result_ = StructMember_with_recover_0(builder_, level_ + 1)
        pinned_ = result_ // pin = 1
        result_ = result_ && StructMember(builder_, level_ + 1)
        exit_section_(builder_, level_, marker_, result_, pinned_, Parser { b, l -> ClassMember_recover(b, l) })
        return result_ || pinned_
      }

      // !(CScriptTypes.RBRACE | <<eof>>)
      private fun StructMember_with_recover_0(builder_: PsiBuilder, level_: Int): Boolean {
        if (!recursion_guard_(builder_, level_, "StructMember_with_recover_0")) return false
        var result_: Boolean
        val marker_ = enter_section_(builder_, level_, _NOT_)
        result_ = !StructMember_with_recover_0_0(builder_, level_ + 1)
        exit_section_(builder_, level_, marker_, result_, false, null)
        return result_
      }

      // CScriptTypes.RBRACE | <<eof>>
      private fun StructMember_with_recover_0_0(builder_: PsiBuilder, level_: Int): Boolean {
        if (!recursion_guard_(builder_, level_, "StructMember_with_recover_0_0")) return false
        var result_: Boolean
        val marker_ = enter_section_(builder_)
        result_ = consumeToken(builder_, CScriptTypes.RBRACE)
        if (!result_) result_ = eof(builder_, level_ + 1)
        exit_section_(builder_, marker_, null, result_)
        return result_
      }

      /* ********************************************************** */
      // CScriptTypes.LBRACK Expr CScriptTypes.RBRACK
      private fun SubscriptSuffix(builder_: PsiBuilder, level_: Int): Boolean {
        if (!recursion_guard_(builder_, level_, "SubscriptSuffix")) return false
        if (!nextTokenIs(builder_, CScriptTypes.LBRACK)) return false
        var result_: Boolean
        val marker_ = enter_section_(builder_)
        result_ = consumeToken(builder_, CScriptTypes.LBRACK)
        result_ = result_ && Expr(builder_, level_ + 1)
        result_ = result_ && consumeToken(builder_, CScriptTypes.RBRACK)
        exit_section_(builder_, marker_, null, result_)
        return result_
      }

      /* ********************************************************** */
      // CScriptTypes.SWITCH_KW ParenthesizedExpr CompoundStatement
      private fun SwitchStatement(builder_: PsiBuilder, level_: Int): Boolean {
        if (!recursion_guard_(builder_, level_, "SwitchStatement")) return false
        if (!nextTokenIs(builder_, CScriptTypes.SWITCH_KW)) return false
        var result_: Boolean
        val marker_ = enter_section_(builder_)
        result_ = consumeToken(builder_, CScriptTypes.SWITCH_KW)
        result_ = result_ && ParenthesizedExpr(builder_, level_ + 1)
        result_ = result_ && CompoundStatement(builder_, level_ + 1)
        exit_section_(builder_, marker_, CScriptTypes.SWITCH_STATEMENT, result_)
        return result_
      }

      /* ********************************************************** */
      // CScriptTypes.LT TypeRef (CScriptTypes.COMMA TypeRef)* CScriptTypes.GT
      private fun TypeArgument(builder_: PsiBuilder, level_: Int): Boolean {
        if (!recursion_guard_(builder_, level_, "TypeArgument")) return false
        if (!nextTokenIs(builder_, CScriptTypes.LT)) return false
        var result_: Boolean
        val marker_ = enter_section_(builder_)
        result_ = consumeToken(builder_, CScriptTypes.LT)
        result_ = result_ && TypeRef(builder_, level_ + 1)
        result_ = result_ && TypeArgument_2(builder_, level_ + 1)
        result_ = result_ && consumeToken(builder_, CScriptTypes.GT)
        exit_section_(builder_, marker_, CScriptTypes.TYPE_ARGUMENT, result_)
        return result_
      }

      // (CScriptTypes.COMMA TypeRef)*
      private fun TypeArgument_2(builder_: PsiBuilder, level_: Int): Boolean {
        if (!recursion_guard_(builder_, level_, "TypeArgument_2")) return false
        while (true) {
          val pos_ = current_position_(builder_)
          if (!TypeArgument_2_0(builder_, level_ + 1)) break
          if (!empty_element_parsed_guard_(builder_, "TypeArgument_2", pos_)) break
        }
        return true
      }

      // CScriptTypes.COMMA TypeRef
      private fun TypeArgument_2_0(builder_: PsiBuilder, level_: Int): Boolean {
        if (!recursion_guard_(builder_, level_, "TypeArgument_2_0")) return false
        var result_: Boolean
        val marker_ = enter_section_(builder_)
        result_ = consumeToken(builder_, CScriptTypes.COMMA)
        result_ = result_ && TypeRef(builder_, level_ + 1)
        exit_section_(builder_, marker_, null, result_)
        return result_
      }

      /* ********************************************************** */
      // CScriptTypes.AND (CScriptTypes.IN | CScriptTypes.OUT | CScriptTypes.INOUT_KW)?
      private fun TypeMod(builder_: PsiBuilder, level_: Int): Boolean {
        if (!recursion_guard_(builder_, level_, "TypeMod")) return false
        if (!nextTokenIs(builder_, CScriptTypes.AND)) return false
        var result_: Boolean
        val marker_ = enter_section_(builder_)
        result_ = consumeToken(builder_, CScriptTypes.AND)
        result_ = result_ && TypeMod_1(builder_, level_ + 1)
        exit_section_(builder_, marker_, null, result_)
        return result_
      }

      // (CScriptTypes.IN | CScriptTypes.OUT | CScriptTypes.INOUT_KW)?
      private fun TypeMod_1(builder_: PsiBuilder, level_: Int): Boolean {
        if (!recursion_guard_(builder_, level_, "TypeMod_1")) return false
        TypeMod_1_0(builder_, level_ + 1)
        return true
      }

      // CScriptTypes.IN | CScriptTypes.OUT | CScriptTypes.INOUT_KW
      private fun TypeMod_1_0(builder_: PsiBuilder, level_: Int): Boolean {
        if (!recursion_guard_(builder_, level_, "TypeMod_1_0")) return false
        var result_: Boolean
        result_ = consumeToken(builder_, CScriptTypes.IN)
        if (!result_) result_ = consumeToken(builder_, CScriptTypes.OUT)
        if (!result_) result_ = consumeToken(builder_, CScriptTypes.INOUT_KW)
        return result_
      }

      /* ********************************************************** */
      // CScriptTypes.CONST?

      //             ScopeRef?

      //             DataType

      //             TypeArgument*

      //             ( CScriptTypes.LBRACK CScriptTypes.RBRACK | CScriptTypes.AT CScriptTypes.CONST? )*
      private fun TypeRef(builder_: PsiBuilder, level_: Int): Boolean {
        if (!recursion_guard_(builder_, level_, "TypeRef")) return false
        var result_: Boolean
        val marker_ = enter_section_(builder_, level_, _NONE_, CScriptTypes.TYPE_REF, "<type ref>")
        result_ = TypeRef_0(builder_, level_ + 1)
        result_ = result_ && TypeRef_1(builder_, level_ + 1)
        result_ = result_ && DataType(builder_, level_ + 1)
        result_ = result_ && TypeRef_3(builder_, level_ + 1)
        result_ = result_ && TypeRef_4(builder_, level_ + 1)
        exit_section_(builder_, level_, marker_, result_, false, null)
        return result_
      }

      // CScriptTypes.CONST?
      private fun TypeRef_0(builder_: PsiBuilder, level_: Int): Boolean {
        if (!recursion_guard_(builder_, level_, "TypeRef_0")) return false
        consumeToken(builder_, CScriptTypes.CONST)
        return true
      }

      // ScopeRef?
      private fun TypeRef_1(builder_: PsiBuilder, level_: Int): Boolean {
        if (!recursion_guard_(builder_, level_, "TypeRef_1")) return false
        ScopeRef(builder_, level_ + 1)
        return true
      }

      // TypeArgument*
      private fun TypeRef_3(builder_: PsiBuilder, level_: Int): Boolean {
        if (!recursion_guard_(builder_, level_, "TypeRef_3")) return false
        while (true) {
          val pos_ = current_position_(builder_)
          if (!TypeArgument(builder_, level_ + 1)) break
          if (!empty_element_parsed_guard_(builder_, "TypeRef_3", pos_)) break
        }
        return true
      }

      // ( CScriptTypes.LBRACK CScriptTypes.RBRACK | CScriptTypes.AT CScriptTypes.CONST? )*
      private fun TypeRef_4(builder_: PsiBuilder, level_: Int): Boolean {
        if (!recursion_guard_(builder_, level_, "TypeRef_4")) return false
        while (true) {
          val pos_ = current_position_(builder_)
          if (!TypeRef_4_0(builder_, level_ + 1)) break
          if (!empty_element_parsed_guard_(builder_, "TypeRef_4", pos_)) break
        }
        return true
      }

      // CScriptTypes.LBRACK CScriptTypes.RBRACK | CScriptTypes.AT CScriptTypes.CONST?
      private fun TypeRef_4_0(builder_: PsiBuilder, level_: Int): Boolean {
        if (!recursion_guard_(builder_, level_, "TypeRef_4_0")) return false
        var result_: Boolean
        val marker_ = enter_section_(builder_)
        result_ = parseTokens(builder_, 0, CScriptTypes.LBRACK, CScriptTypes.RBRACK)
        if (!result_) result_ = TypeRef_4_0_1(builder_, level_ + 1)
        exit_section_(builder_, marker_, null, result_)
        return result_
      }

      // CScriptTypes.AT CScriptTypes.CONST?
      private fun TypeRef_4_0_1(builder_: PsiBuilder, level_: Int): Boolean {
        if (!recursion_guard_(builder_, level_, "TypeRef_4_0_1")) return false
        var result_: Boolean
        val marker_ = enter_section_(builder_)
        result_ = consumeToken(builder_, CScriptTypes.AT)
        result_ = result_ && TypeRef_4_0_1_1(builder_, level_ + 1)
        exit_section_(builder_, marker_, null, result_)
        return result_
      }

      // CScriptTypes.CONST?
      private fun TypeRef_4_0_1_1(builder_: PsiBuilder, level_: Int): Boolean {
        if (!recursion_guard_(builder_, level_, "TypeRef_4_0_1_1")) return false
        consumeToken(builder_, CScriptTypes.CONST)
        return true
      }

      /* ********************************************************** */
      // CScriptTypes.TYPEDEF_KW PrimitiveType identifier CScriptTypes.SEMICOLON
      private fun TypedefDecl(builder_: PsiBuilder, level_: Int): Boolean {
        if (!recursion_guard_(builder_, level_, "TypedefDecl")) return false
        if (!nextTokenIs(builder_, CScriptTypes.TYPEDEF_KW)) return false
        var result_: Boolean
        val marker_ = enter_section_(builder_)
        result_ = consumeToken(builder_, CScriptTypes.TYPEDEF_KW)
        result_ = result_ && PrimitiveType(builder_, level_ + 1)
        result_ = result_ && identifier(builder_, level_ + 1)
        result_ = result_ && consumeToken(builder_, CScriptTypes.SEMICOLON)
        exit_section_(builder_, marker_, CScriptTypes.TYPEDEF_DECL, result_)
        return result_
      }

      /* ********************************************************** */
      // CScriptTypes.UCLASS_KW    MetaArgList
      private fun UClassDecl(builder_: PsiBuilder, level_: Int): Boolean {
        if (!recursion_guard_(builder_, level_, "UClassDecl")) return false
        if (!nextTokenIs(builder_, CScriptTypes.UCLASS_KW)) return false
        var result_: Boolean
        val marker_ = enter_section_(builder_)
        result_ = consumeToken(builder_, CScriptTypes.UCLASS_KW)
        result_ = result_ && MetaArgList(builder_, level_ + 1)
        exit_section_(builder_, marker_, CScriptTypes.U_CLASS_DECL, result_)
        return result_
      }

      /* ********************************************************** */
      // CScriptTypes.UENUM_KW     MetaArgList
      private fun UEnumDecl(builder_: PsiBuilder, level_: Int): Boolean {
        if (!recursion_guard_(builder_, level_, "UEnumDecl")) return false
        if (!nextTokenIs(builder_, CScriptTypes.UENUM_KW)) return false
        var result_: Boolean
        val marker_ = enter_section_(builder_)
        result_ = consumeToken(builder_, CScriptTypes.UENUM_KW)
        result_ = result_ && MetaArgList(builder_, level_ + 1)
        exit_section_(builder_, marker_, CScriptTypes.U_ENUM_DECL, result_)
        return result_
      }

      /* ********************************************************** */
      // CScriptTypes.UFUNCTION_KW MetaArgList
      private fun UFunctionDecl(builder_: PsiBuilder, level_: Int): Boolean {
        if (!recursion_guard_(builder_, level_, "UFunctionDecl")) return false
        if (!nextTokenIs(builder_, CScriptTypes.UFUNCTION_KW)) return false
        var result_: Boolean
        val marker_ = enter_section_(builder_)
        result_ = consumeToken(builder_, CScriptTypes.UFUNCTION_KW)
        result_ = result_ && MetaArgList(builder_, level_ + 1)
        exit_section_(builder_, marker_, CScriptTypes.U_FUNCTION_DECL, result_)
        return result_
      }

      /* ********************************************************** */
      // CScriptTypes.UINTERFACE_KW MetaArgList
      private fun UInterfaceDecl(builder_: PsiBuilder, level_: Int): Boolean {
        if (!recursion_guard_(builder_, level_, "UInterfaceDecl")) return false
        if (!nextTokenIs(builder_, CScriptTypes.UINTERFACE_KW)) return false
        var result_: Boolean
        val marker_ = enter_section_(builder_)
        result_ = consumeToken(builder_, CScriptTypes.UINTERFACE_KW)
        result_ = result_ && MetaArgList(builder_, level_ + 1)
        exit_section_(builder_, marker_, CScriptTypes.U_INTERFACE_DECL, result_)
        return result_
      }

      /* ********************************************************** */
      // CScriptTypes.UPROPERTY_KW MetaArgList
      private fun UPropertyDecl(builder_: PsiBuilder, level_: Int): Boolean {
        if (!recursion_guard_(builder_, level_, "UPropertyDecl")) return false
        if (!nextTokenIs(builder_, CScriptTypes.UPROPERTY_KW)) return false
        var result_: Boolean
        val marker_ = enter_section_(builder_)
        result_ = consumeToken(builder_, CScriptTypes.UPROPERTY_KW)
        result_ = result_ && MetaArgList(builder_, level_ + 1)
        exit_section_(builder_, marker_, CScriptTypes.U_PROPERTY_DECL, result_)
        return result_
      }

      /* ********************************************************** */
      // CScriptTypes.USTRUCT_KW   MetaArgList
      private fun UStructDecl(builder_: PsiBuilder, level_: Int): Boolean {
        if (!recursion_guard_(builder_, level_, "UStructDecl")) return false
        if (!nextTokenIs(builder_, CScriptTypes.USTRUCT_KW)) return false
        var result_: Boolean
        val marker_ = enter_section_(builder_)
        result_ = consumeToken(builder_, CScriptTypes.USTRUCT_KW)
        result_ = result_ && MetaArgList(builder_, level_ + 1)
        exit_section_(builder_, marker_, CScriptTypes.U_STRUCT_DECL, result_)
        return result_
      }

      /* ********************************************************** */
      // PrefixOp UnaryExpr

      //             | PrefixUpdateExpr

      //             | CastExpr

      //             | PostfixExpr
      private fun UnaryExpr(builder_: PsiBuilder, level_: Int): Boolean {
        if (!recursion_guard_(builder_, level_, "UnaryExpr")) return false
        var result_: Boolean
        val marker_ = enter_section_(builder_, level_, _COLLAPSE_, CScriptTypes.UNARY_EXPR, "<unary expr>")
        result_ = UnaryExpr_0(builder_, level_ + 1)
        if (!result_) result_ = PrefixUpdateExpr(builder_, level_ + 1)
        if (!result_) result_ = CastExpr(builder_, level_ + 1)
        if (!result_) result_ = PostfixExpr(builder_, level_ + 1)
        exit_section_(builder_, level_, marker_, result_, false, null)
        return result_
      }

      // PrefixOp UnaryExpr
      private fun UnaryExpr_0(builder_: PsiBuilder, level_: Int): Boolean {
        if (!recursion_guard_(builder_, level_, "UnaryExpr_0")) return false
        var result_: Boolean
        val marker_ = enter_section_(builder_)
        result_ = PrefixOp(builder_, level_ + 1)
        result_ = result_ && UnaryExpr(builder_, level_ + 1)
        exit_section_(builder_, marker_, null, result_)
        return result_
      }

      /* ********************************************************** */
      // ScopeRef? identifier
      private fun VariableAccessExpr(builder_: PsiBuilder, level_: Int): Boolean {
        if (!recursion_guard_(builder_, level_, "VariableAccessExpr")) return false
        if (builder_.tokenType in setOf(CScriptTypes.LOCAL_KW, CScriptTypes.MIXIN_KW, CScriptTypes.SUPER))
            builder_.remapCurrentToken(CScriptTypes.IDENTIFIER)
        if (!nextTokenIs(builder_, "<variable access expr>", CScriptTypes.COLONCOLON, CScriptTypes.IDENTIFIER)) return false
        var result_: Boolean
        val marker_ = enter_section_(builder_, level_, _NONE_, CScriptTypes.VARIABLE_ACCESS_EXPR, "<variable access expr>")
        result_ = VariableAccessExpr_0(builder_, level_ + 1)
        result_ = result_ && FunctionName(builder_, level_ + 1)
        exit_section_(builder_, level_, marker_, result_, false, null)
        return result_
      }

      // ScopeRef?
      private fun VariableAccessExpr_0(builder_: PsiBuilder, level_: Int): Boolean {
        if (!recursion_guard_(builder_, level_, "VariableAccessExpr_0")) return false
        ScopeRef(builder_, level_ + 1)
        return true
      }

      /* ********************************************************** */
      // AccessSpecifier?

      //                  UPropertyDecl?

      //                  AccessSpecifier?

      //                  TypeRef

      //                  TypeMod?

      //                  VariableItem (CScriptTypes.COMMA VariableItem)*

      //                  (CScriptTypes.SEMICOLON | InlinePropertyAccessorBlock)
      private fun VariableDecl(builder_: PsiBuilder, level_: Int): Boolean {
        if (!recursion_guard_(builder_, level_, "VariableDecl")) return false
        var result_: Boolean
        val marker_ = enter_section_(builder_, level_, _NONE_, CScriptTypes.VARIABLE_DECL, "<variable decl>")
        result_ = VariableDecl_0(builder_, level_ + 1)
        result_ = result_ && VariableDecl_1(builder_, level_ + 1)
        result_ = result_ && VariableDecl_2(builder_, level_ + 1)
        result_ = result_ && TypeRef(builder_, level_ + 1)
        result_ = result_ && VariableDecl_4(builder_, level_ + 1)
        result_ = result_ && VariableItem(builder_, level_ + 1)
        result_ = result_ && VariableDecl_6(builder_, level_ + 1)
        result_ = result_ && VariableDecl_7(builder_, level_ + 1)
        exit_section_(builder_, level_, marker_, result_, false, null)
        return result_
      }

      // CScriptTypes.SEMICOLON | InlinePropertyAccessorBlock
      private fun VariableDecl_7(builder_: PsiBuilder, level_: Int): Boolean {
        if (!recursion_guard_(builder_, level_, "VariableDecl_7")) return false
        var result_: Boolean
        val marker_ = enter_section_(builder_, level_, _NONE_)
        result_ = consumeToken(builder_, CScriptTypes.SEMICOLON)
        if (!result_) result_ = InlinePropertyAccessorBlock(builder_, level_ + 1)
        exit_section_(builder_, level_, marker_, result_, false, null)
        return result_
      }

      /* ********************************************************** */
      // '{' (('get' 'const'? CompoundStatement) | ('set' CompoundStatement))+ '}'
      private fun InlinePropertyAccessorBlock(builder_: PsiBuilder, level_: Int): Boolean {
        if (!recursion_guard_(builder_, level_, "InlinePropertyAccessorBlock")) return false
        if (!nextTokenIs(builder_, CScriptTypes.LBRACE)) return false
        var result_: Boolean
        val marker_ = enter_section_(builder_, level_, _NONE_)
        result_ = consumeToken(builder_, CScriptTypes.LBRACE)
        var accessorCount = 0
        while (result_ && builder_.tokenType == CScriptTypes.IDENTIFIER &&
            (builder_.tokenText == "get" || builder_.tokenText == "set")) {
          val isGetter = builder_.tokenText == "get"
          result_ = identifier(builder_, level_ + 1)
          if (result_ && isGetter) consumeToken(builder_, CScriptTypes.CONST)
          if (result_) result_ = CompoundStatement(builder_, level_ + 1)
          if (result_) accessorCount++
        }
        result_ = result_ && accessorCount > 0
        result_ = result_ && consumeToken(builder_, CScriptTypes.RBRACE)
        exit_section_(builder_, level_, marker_, result_, false, null)
        return result_
      }

      // AccessSpecifier?
      private fun VariableDecl_0(builder_: PsiBuilder, level_: Int): Boolean {
        if (!recursion_guard_(builder_, level_, "VariableDecl_0")) return false
        AccessSpecifier(builder_, level_ + 1)
        return true
      }

      // UPropertyDecl?
      private fun VariableDecl_1(builder_: PsiBuilder, level_: Int): Boolean {
        if (!recursion_guard_(builder_, level_, "VariableDecl_1")) return false
        UPropertyDecl(builder_, level_ + 1)
        return true
      }

      // AccessSpecifier?
      private fun VariableDecl_2(builder_: PsiBuilder, level_: Int): Boolean {
        if (!recursion_guard_(builder_, level_, "VariableDecl_2")) return false
        AccessSpecifier(builder_, level_ + 1)
        return true
      }

      // TypeMod?
      private fun VariableDecl_4(builder_: PsiBuilder, level_: Int): Boolean {
        if (!recursion_guard_(builder_, level_, "VariableDecl_4")) return false
        TypeMod(builder_, level_ + 1)
        return true
      }

      // (CScriptTypes.COMMA VariableItem)*
      private fun VariableDecl_6(builder_: PsiBuilder, level_: Int): Boolean {
        if (!recursion_guard_(builder_, level_, "VariableDecl_6")) return false
        while (true) {
          val pos_ = current_position_(builder_)
          if (!VariableDecl_6_0(builder_, level_ + 1)) break
          if (!empty_element_parsed_guard_(builder_, "VariableDecl_6", pos_)) break
        }
        return true
      }

      // CScriptTypes.COMMA VariableItem
      private fun VariableDecl_6_0(builder_: PsiBuilder, level_: Int): Boolean {
        if (!recursion_guard_(builder_, level_, "VariableDecl_6_0")) return false
        var result_: Boolean
        val marker_ = enter_section_(builder_)
        result_ = consumeToken(builder_, CScriptTypes.COMMA)
        result_ = result_ && VariableItem(builder_, level_ + 1)
        exit_section_(builder_, marker_, null, result_)
        return result_
      }

      /* ********************************************************** */
      // identifier ( CScriptTypes.EQ Expr | ArgList )?
      private fun VariableItem(builder_: PsiBuilder, level_: Int): Boolean {
        if (!recursion_guard_(builder_, level_, "VariableItem")) return false
        if (!nextTokenIs(builder_, CScriptTypes.IDENTIFIER)) return false
        var result_: Boolean
        val marker_ = enter_section_(builder_)
        result_ = identifier(builder_, level_ + 1)
        result_ = result_ && VariableItem_1(builder_, level_ + 1)
        exit_section_(builder_, marker_, null, result_)
        return result_
      }

      // ( CScriptTypes.EQ AssignmentExpr | ArgList )?
      private fun VariableItem_1(builder_: PsiBuilder, level_: Int): Boolean {
        if (!recursion_guard_(builder_, level_, "VariableItem_1")) return false
        VariableItem_1_0(builder_, level_ + 1)
        return true
      }

      // CScriptTypes.EQ AssignmentExpr | ArgList
      private fun VariableItem_1_0(builder_: PsiBuilder, level_: Int): Boolean {
        if (!recursion_guard_(builder_, level_, "VariableItem_1_0")) return false
        var result_: Boolean
        val marker_ = enter_section_(builder_)
        result_ = VariableItem_1_0_0(builder_, level_ + 1)
        if (!result_) result_ = ArgList(builder_, level_ + 1)
        exit_section_(builder_, marker_, null, result_)
        return result_
      }

      // CScriptTypes.EQ AssignmentExpr
      private fun VariableItem_1_0_0(builder_: PsiBuilder, level_: Int): Boolean {
        if (!recursion_guard_(builder_, level_, "VariableItem_1_0_0")) return false
        var result_: Boolean
        val marker_ = enter_section_(builder_)
        result_ = consumeToken(builder_, CScriptTypes.EQ)
        // A top-level comma separates declarators. Parenthesized comma expressions
        // and commas inside function/constructor arguments still belong to the value.
        result_ = result_ && AssignmentExpr(builder_, level_ + 1)
        exit_section_(builder_, marker_, null, result_)
        return result_
      }

      /* ********************************************************** */
      // CScriptTypes.WHILE ParenthesizedExpr Statement
      private fun WhileStatement(builder_: PsiBuilder, level_: Int): Boolean {
        if (!recursion_guard_(builder_, level_, "WhileStatement")) return false
        if (!nextTokenIs(builder_, CScriptTypes.WHILE)) return false
        var result_: Boolean
        val marker_ = enter_section_(builder_)
        result_ = consumeToken(builder_, CScriptTypes.WHILE)
        result_ = result_ && ParenthesizedExpr(builder_, level_ + 1)
        result_ = result_ && Statement(builder_, level_ + 1)
        exit_section_(builder_, marker_, CScriptTypes.WHILE_STATEMENT, result_)
        return result_
      }

      /* ********************************************************** */
      // CScriptTypes.BOOL_LITERAL
      private fun bool_literal(builder_: PsiBuilder, level_: Int): Boolean {
        return consumeToken(builder_, CScriptTypes.BOOL_LITERAL)
      }

      /* ********************************************************** */
      // CScriptTypes.FSTRING_TEXT | FStringInterp
      private fun fstring_content(builder_: PsiBuilder, level_: Int): Boolean {
        if (!recursion_guard_(builder_, level_, "fstring_content")) return false
        if (!nextTokenIs(builder_, "", CScriptTypes.FSTRING_LBRACE, CScriptTypes.FSTRING_TEXT)) return false
        var result_: Boolean
        result_ = consumeToken(builder_, CScriptTypes.FSTRING_TEXT)
        if (!result_) result_ = FStringInterp(builder_, level_ + 1)
        return result_
      }

      /* ********************************************************** */
      // CScriptTypes.IDENTIFIER
      private fun identifier(builder_: PsiBuilder, level_: Int): Boolean {
        if (builder_.tokenType in setOf(CScriptTypes.LOCAL_KW, CScriptTypes.MIXIN_KW, CScriptTypes.SUPER))
            builder_.remapCurrentToken(CScriptTypes.IDENTIFIER)
        return consumeToken(builder_, CScriptTypes.IDENTIFIER)
      }

      /* ********************************************************** */
      // CScriptTypes.NULLPTR_KW
      private fun null_literal(builder_: PsiBuilder, level_: Int): Boolean {
        return consumeToken(builder_, CScriptTypes.NULLPTR_KW)
      }

      /* ********************************************************** */
      // CScriptTypes.NUMBER_LITERAL
      private fun number_literal(builder_: PsiBuilder, level_: Int): Boolean {
        return consumeToken(builder_, CScriptTypes.NUMBER_LITERAL)
      }

      /* ********************************************************** */
      // CScriptTypes.STRING_LITERAL
      private fun string_literal(builder_: PsiBuilder, level_: Int): Boolean {
        return consumeToken(builder_, CScriptTypes.STRING_LITERAL)
      }

    }
}
