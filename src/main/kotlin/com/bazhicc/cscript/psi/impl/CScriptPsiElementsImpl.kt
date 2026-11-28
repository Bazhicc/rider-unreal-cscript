// Native Kotlin PSI; preserves the complete grammar and tree layout of the pre-migration parser.
package com.bazhicc.cscript.psi.impl

import com.intellij.lang.ASTNode
import com.intellij.psi.PsiElement
import com.intellij.psi.PsiElementVisitor
import com.intellij.psi.util.PsiTreeUtil
import com.intellij.extapi.psi.ASTWrapperPsiElement
import com.bazhicc.cscript.*
import com.bazhicc.cscript.psi.*

open class CScriptAddExprImpl(node: ASTNode) : CScriptExprImpl(node), CScriptAddExpr {
    override fun accept(visitor: CScriptVisitor) { visitor.visitAddExpr(this) }
    override fun accept(visitor: PsiElementVisitor) {
        if (visitor is CScriptVisitor) accept(visitor) else super.accept(visitor)
    }
    override val exprList: List<CScriptExpr>
        get() = PsiTreeUtil.getChildrenOfTypeAsList(this, CScriptExpr::class.java)
}

open class CScriptArgListImpl(node: ASTNode) : ASTWrapperPsiElement(node), CScriptArgList {
    open fun accept(visitor: CScriptVisitor) { visitor.visitArgList(this) }
    override fun accept(visitor: PsiElementVisitor) {
        if (visitor is CScriptVisitor) accept(visitor) else super.accept(visitor)
    }
    override val argumentList: List<CScriptArgument>
        get() = PsiTreeUtil.getChildrenOfTypeAsList(this, CScriptArgument::class.java)
}

open class CScriptArgumentImpl(node: ASTNode) : ASTWrapperPsiElement(node), CScriptArgument {
    open fun accept(visitor: CScriptVisitor) { visitor.visitArgument(this) }
    override fun accept(visitor: PsiElementVisitor) {
        if (visitor is CScriptVisitor) accept(visitor) else super.accept(visitor)
    }
    override val expr: CScriptExpr
        get() = findNotNullChildByClass(CScriptExpr::class.java)

    override val identifier: PsiElement?
        get() = findChildByType(CScriptTypes.IDENTIFIER)
}

open class CScriptAssetDeclImpl(node: ASTNode) : CScriptNamedElementImpl(node), CScriptAssetDecl {
    open fun accept(visitor: CScriptVisitor) { visitor.visitAssetDecl(this) }
    override fun accept(visitor: PsiElementVisitor) {
        if (visitor is CScriptVisitor) accept(visitor) else super.accept(visitor)
    }
    override val compoundStatement: CScriptCompoundStatement
        get() = findNotNullChildByClass(CScriptCompoundStatement::class.java)

    override val typeRef: CScriptTypeRef
        get() = findNotNullChildByClass(CScriptTypeRef::class.java)

    override val identifier: PsiElement
        get() = findNotNullChildByType(CScriptTypes.IDENTIFIER)
}

open class CScriptAssignmentExprImpl(node: ASTNode) : CScriptExprImpl(node), CScriptAssignmentExpr {
    override fun accept(visitor: CScriptVisitor) { visitor.visitAssignmentExpr(this) }
    override fun accept(visitor: PsiElementVisitor) {
        if (visitor is CScriptVisitor) accept(visitor) else super.accept(visitor)
    }
    override val exprList: List<CScriptExpr>
        get() = PsiTreeUtil.getChildrenOfTypeAsList(this, CScriptExpr::class.java)
}

open class CScriptBitwiseAndExprImpl(node: ASTNode) : CScriptExprImpl(node), CScriptBitwiseAndExpr {
    override fun accept(visitor: CScriptVisitor) { visitor.visitBitwiseAndExpr(this) }
    override fun accept(visitor: PsiElementVisitor) {
        if (visitor is CScriptVisitor) accept(visitor) else super.accept(visitor)
    }
    override val exprList: List<CScriptExpr>
        get() = PsiTreeUtil.getChildrenOfTypeAsList(this, CScriptExpr::class.java)
}

open class CScriptBreakStatementImpl(node: ASTNode) : ASTWrapperPsiElement(node), CScriptBreakStatement {
    open fun accept(visitor: CScriptVisitor) { visitor.visitBreakStatement(this) }
    override fun accept(visitor: PsiElementVisitor) {
        if (visitor is CScriptVisitor) accept(visitor) else super.accept(visitor)
    }
}

open class CScriptCaseStatementImpl(node: ASTNode) : ASTWrapperPsiElement(node), CScriptCaseStatement {
    open fun accept(visitor: CScriptVisitor) { visitor.visitCaseStatement(this) }
    override fun accept(visitor: PsiElementVisitor) {
        if (visitor is CScriptVisitor) accept(visitor) else super.accept(visitor)
    }
    override val breakStatementList: List<CScriptBreakStatement>
        get() = PsiTreeUtil.getChildrenOfTypeAsList(this, CScriptBreakStatement::class.java)

    override val compoundStatementList: List<CScriptCompoundStatement>
        get() = PsiTreeUtil.getChildrenOfTypeAsList(this, CScriptCompoundStatement::class.java)

    override val continueStatementList: List<CScriptContinueStatement>
        get() = PsiTreeUtil.getChildrenOfTypeAsList(this, CScriptContinueStatement::class.java)

    override val doStatementList: List<CScriptDoStatement>
        get() = PsiTreeUtil.getChildrenOfTypeAsList(this, CScriptDoStatement::class.java)

    override val expr: CScriptExpr?
        get() = findChildByClass(CScriptExpr::class.java)

    override val expressionStatementList: List<CScriptExpressionStatement>
        get() = PsiTreeUtil.getChildrenOfTypeAsList(this, CScriptExpressionStatement::class.java)

    override val forStatementList: List<CScriptForStatement>
        get() = PsiTreeUtil.getChildrenOfTypeAsList(this, CScriptForStatement::class.java)

    override val foreachStatementList: List<CScriptForeachStatement>
        get() = PsiTreeUtil.getChildrenOfTypeAsList(this, CScriptForeachStatement::class.java)

    override val ifStatementList: List<CScriptIfStatement>
        get() = PsiTreeUtil.getChildrenOfTypeAsList(this, CScriptIfStatement::class.java)

    override val returnStatementList: List<CScriptReturnStatement>
        get() = PsiTreeUtil.getChildrenOfTypeAsList(this, CScriptReturnStatement::class.java)

    override val switchStatementList: List<CScriptSwitchStatement>
        get() = PsiTreeUtil.getChildrenOfTypeAsList(this, CScriptSwitchStatement::class.java)

    override val variableDeclList: List<CScriptVariableDecl>
        get() = PsiTreeUtil.getChildrenOfTypeAsList(this, CScriptVariableDecl::class.java)

    override val whileStatementList: List<CScriptWhileStatement>
        get() = PsiTreeUtil.getChildrenOfTypeAsList(this, CScriptWhileStatement::class.java)
}

open class CScriptCastExprImpl(node: ASTNode) : CScriptExprImpl(node), CScriptCastExpr {
    override fun accept(visitor: CScriptVisitor) { visitor.visitCastExpr(this) }
    override fun accept(visitor: PsiElementVisitor) {
        if (visitor is CScriptVisitor) accept(visitor) else super.accept(visitor)
    }
    override val expr: CScriptExpr
        get() = findNotNullChildByClass(CScriptExpr::class.java)

    override val typeRef: CScriptTypeRef?
        get() = findChildByClass(CScriptTypeRef::class.java)
}

open class CScriptClassDeclImpl(node: ASTNode) : CScriptNamedElementImpl(node), CScriptClassDecl {
    open fun accept(visitor: CScriptVisitor) { visitor.visitClassDecl(this) }
    override fun accept(visitor: PsiElementVisitor) {
        if (visitor is CScriptVisitor) accept(visitor) else super.accept(visitor)
    }
    override val commentList: List<CScriptComment>
        get() = PsiTreeUtil.getChildrenOfTypeAsList(this, CScriptComment::class.java)

    override val constructorDeclList: List<CScriptConstructorDecl>
        get() = PsiTreeUtil.getChildrenOfTypeAsList(this, CScriptConstructorDecl::class.java)

    override val defaultValueDeclList: List<CScriptDefaultValueDecl>
        get() = PsiTreeUtil.getChildrenOfTypeAsList(this, CScriptDefaultValueDecl::class.java)

    override val functionDeclList: List<CScriptFunctionDecl>
        get() = PsiTreeUtil.getChildrenOfTypeAsList(this, CScriptFunctionDecl::class.java)

    override val ifDefBlockList: List<CScriptIfDefBlock>
        get() = PsiTreeUtil.getChildrenOfTypeAsList(this, CScriptIfDefBlock::class.java)

    override val typeRefList: List<CScriptTypeRef>
        get() = PsiTreeUtil.getChildrenOfTypeAsList(this, CScriptTypeRef::class.java)

    override val uClassDecl: CScriptUClassDecl?
        get() = findChildByClass(CScriptUClassDecl::class.java)

    override val variableDeclList: List<CScriptVariableDecl>
        get() = PsiTreeUtil.getChildrenOfTypeAsList(this, CScriptVariableDecl::class.java)

    override val identifier: PsiElement
        get() = findNotNullChildByType(CScriptTypes.IDENTIFIER)
}

open class CScriptCommaExprImpl(node: ASTNode) : CScriptExprImpl(node), CScriptCommaExpr {
    override fun accept(visitor: CScriptVisitor) { visitor.visitCommaExpr(this) }
    override fun accept(visitor: PsiElementVisitor) {
        if (visitor is CScriptVisitor) accept(visitor) else super.accept(visitor)
    }
    override val exprList: List<CScriptExpr>
        get() = PsiTreeUtil.getChildrenOfTypeAsList(this, CScriptExpr::class.java)
}

open class CScriptCommentImpl(node: ASTNode) : ASTWrapperPsiElement(node), CScriptComment {
    open fun accept(visitor: CScriptVisitor) { visitor.visitComment(this) }
    override fun accept(visitor: PsiElementVisitor) {
        if (visitor is CScriptVisitor) accept(visitor) else super.accept(visitor)
    }
    override val comment: PsiElement
        get() = findNotNullChildByType(CScriptTypes.COMMENT)
}

open class CScriptCompoundStatementImpl(node: ASTNode) : ASTWrapperPsiElement(node), CScriptCompoundStatement {
    open fun accept(visitor: CScriptVisitor) { visitor.visitCompoundStatement(this) }
    override fun accept(visitor: PsiElementVisitor) {
        if (visitor is CScriptVisitor) accept(visitor) else super.accept(visitor)
    }
    override val assetDeclList: List<CScriptAssetDecl>
        get() = PsiTreeUtil.getChildrenOfTypeAsList(this, CScriptAssetDecl::class.java)

    override val classDeclList: List<CScriptClassDecl>
        get() = PsiTreeUtil.getChildrenOfTypeAsList(this, CScriptClassDecl::class.java)

    override val commentList: List<CScriptComment>
        get() = PsiTreeUtil.getChildrenOfTypeAsList(this, CScriptComment::class.java)

    override val defaultValueDeclList: List<CScriptDefaultValueDecl>
        get() = PsiTreeUtil.getChildrenOfTypeAsList(this, CScriptDefaultValueDecl::class.java)

    override val delegateDeclList: List<CScriptDelegateDecl>
        get() = PsiTreeUtil.getChildrenOfTypeAsList(this, CScriptDelegateDecl::class.java)

    override val enumDeclList: List<CScriptEnumDecl>
        get() = PsiTreeUtil.getChildrenOfTypeAsList(this, CScriptEnumDecl::class.java)

    override val eventDeclList: List<CScriptEventDecl>
        get() = PsiTreeUtil.getChildrenOfTypeAsList(this, CScriptEventDecl::class.java)

    override val functionDeclList: List<CScriptFunctionDecl>
        get() = PsiTreeUtil.getChildrenOfTypeAsList(this, CScriptFunctionDecl::class.java)

    override val ifDefBlockList: List<CScriptIfDefBlock>
        get() = PsiTreeUtil.getChildrenOfTypeAsList(this, CScriptIfDefBlock::class.java)

    override val interfaceDeclList: List<CScriptInterfaceDecl>
        get() = PsiTreeUtil.getChildrenOfTypeAsList(this, CScriptInterfaceDecl::class.java)

    override val mixinDeclList: List<CScriptMixinDecl>
        get() = PsiTreeUtil.getChildrenOfTypeAsList(this, CScriptMixinDecl::class.java)

    override val namespaceDeclList: List<CScriptNamespaceDecl>
        get() = PsiTreeUtil.getChildrenOfTypeAsList(this, CScriptNamespaceDecl::class.java)

    override val statementList: List<CScriptStatement>
        get() = PsiTreeUtil.getChildrenOfTypeAsList(this, CScriptStatement::class.java)

    override val structDeclList: List<CScriptStructDecl>
        get() = PsiTreeUtil.getChildrenOfTypeAsList(this, CScriptStructDecl::class.java)

    override val typedefDeclList: List<CScriptTypedefDecl>
        get() = PsiTreeUtil.getChildrenOfTypeAsList(this, CScriptTypedefDecl::class.java)

    override val variableDeclList: List<CScriptVariableDecl>
        get() = PsiTreeUtil.getChildrenOfTypeAsList(this, CScriptVariableDecl::class.java)
}

open class CScriptConditionalExprImpl(node: ASTNode) : CScriptExprImpl(node), CScriptConditionalExpr {
    override fun accept(visitor: CScriptVisitor) { visitor.visitConditionalExpr(this) }
    override fun accept(visitor: PsiElementVisitor) {
        if (visitor is CScriptVisitor) accept(visitor) else super.accept(visitor)
    }
    override val exprList: List<CScriptExpr>
        get() = PsiTreeUtil.getChildrenOfTypeAsList(this, CScriptExpr::class.java)
}

open class CScriptConstructorDeclImpl(node: ASTNode) : CScriptNamedElementImpl(node), CScriptConstructorDecl {
    open fun accept(visitor: CScriptVisitor) { visitor.visitConstructorDecl(this) }
    override fun accept(visitor: PsiElementVisitor) {
        if (visitor is CScriptVisitor) accept(visitor) else super.accept(visitor)
    }
    override val compoundStatement: CScriptCompoundStatement?
        get() = findChildByClass(CScriptCompoundStatement::class.java)

    override val parameterList: CScriptParameterList
        get() = findNotNullChildByClass(CScriptParameterList::class.java)

    override val identifier: PsiElement
        get() = findNotNullChildByType(CScriptTypes.IDENTIFIER)
}

open class CScriptContinueStatementImpl(node: ASTNode) : ASTWrapperPsiElement(node), CScriptContinueStatement {
    open fun accept(visitor: CScriptVisitor) { visitor.visitContinueStatement(this) }
    override fun accept(visitor: PsiElementVisitor) {
        if (visitor is CScriptVisitor) accept(visitor) else super.accept(visitor)
    }
}

open class CScriptDefaultValueDeclImpl(node: ASTNode) : ASTWrapperPsiElement(node), CScriptDefaultValueDecl {
    open fun accept(visitor: CScriptVisitor) { visitor.visitDefaultValueDecl(this) }
    override fun accept(visitor: PsiElementVisitor) {
        if (visitor is CScriptVisitor) accept(visitor) else super.accept(visitor)
    }
    override val expr: CScriptExpr
        get() = findNotNullChildByClass(CScriptExpr::class.java)
}

open class CScriptDelegateDeclImpl(node: ASTNode) : CScriptNamedElementImpl(node), CScriptDelegateDecl {
    open fun accept(visitor: CScriptVisitor) { visitor.visitDelegateDecl(this) }
    override fun accept(visitor: PsiElementVisitor) {
        if (visitor is CScriptVisitor) accept(visitor) else super.accept(visitor)
    }
    override val functionDecl: CScriptFunctionDecl
        get() = findNotNullChildByClass(CScriptFunctionDecl::class.java)
}

open class CScriptDoStatementImpl(node: ASTNode) : ASTWrapperPsiElement(node), CScriptDoStatement {
    open fun accept(visitor: CScriptVisitor) { visitor.visitDoStatement(this) }
    override fun accept(visitor: PsiElementVisitor) {
        if (visitor is CScriptVisitor) accept(visitor) else super.accept(visitor)
    }
    override val parenthesizedExpr: CScriptParenthesizedExpr
        get() = findNotNullChildByClass(CScriptParenthesizedExpr::class.java)

    override val statement: CScriptStatement
        get() = findNotNullChildByClass(CScriptStatement::class.java)
}

open class CScriptElseClauseImpl(node: ASTNode) : ASTWrapperPsiElement(node), CScriptElseClause {
    open fun accept(visitor: CScriptVisitor) { visitor.visitElseClause(this) }
    override fun accept(visitor: PsiElementVisitor) {
        if (visitor is CScriptVisitor) accept(visitor) else super.accept(visitor)
    }
    override val statement: CScriptStatement
        get() = findNotNullChildByClass(CScriptStatement::class.java)
}

open class CScriptEnumDeclImpl(node: ASTNode) : CScriptNamedElementImpl(node), CScriptEnumDecl {
    open fun accept(visitor: CScriptVisitor) { visitor.visitEnumDecl(this) }
    override fun accept(visitor: PsiElementVisitor) {
        if (visitor is CScriptVisitor) accept(visitor) else super.accept(visitor)
    }
    override val enumVariantList: List<CScriptEnumVariant>
        get() = PsiTreeUtil.getChildrenOfTypeAsList(this, CScriptEnumVariant::class.java)

    override val uEnumDecl: CScriptUEnumDecl?
        get() = findChildByClass(CScriptUEnumDecl::class.java)

    override val identifier: PsiElement?
        get() = findChildByType(CScriptTypes.IDENTIFIER)
}

open class CScriptEnumVariantImpl(node: ASTNode) : CScriptNamedElementImpl(node), CScriptEnumVariant {
    open fun accept(visitor: CScriptVisitor) { visitor.visitEnumVariant(this) }
    override fun accept(visitor: PsiElementVisitor) {
        if (visitor is CScriptVisitor) accept(visitor) else super.accept(visitor)
    }
    override val expr: CScriptExpr?
        get() = findChildByClass(CScriptExpr::class.java)

    override val identifier: PsiElement
        get() = findNotNullChildByType(CScriptTypes.IDENTIFIER)
}

open class CScriptEqualityExprImpl(node: ASTNode) : CScriptExprImpl(node), CScriptEqualityExpr {
    override fun accept(visitor: CScriptVisitor) { visitor.visitEqualityExpr(this) }
    override fun accept(visitor: PsiElementVisitor) {
        if (visitor is CScriptVisitor) accept(visitor) else super.accept(visitor)
    }
    override val exprList: List<CScriptExpr>
        get() = PsiTreeUtil.getChildrenOfTypeAsList(this, CScriptExpr::class.java)
}

open class CScriptEventDeclImpl(node: ASTNode) : CScriptNamedElementImpl(node), CScriptEventDecl {
    open fun accept(visitor: CScriptVisitor) { visitor.visitEventDecl(this) }
    override fun accept(visitor: PsiElementVisitor) {
        if (visitor is CScriptVisitor) accept(visitor) else super.accept(visitor)
    }
    override val functionDecl: CScriptFunctionDecl
        get() = findNotNullChildByClass(CScriptFunctionDecl::class.java)
}

open class CScriptExclusiveOrExprImpl(node: ASTNode) : CScriptExprImpl(node), CScriptExclusiveOrExpr {
    override fun accept(visitor: CScriptVisitor) { visitor.visitExclusiveOrExpr(this) }
    override fun accept(visitor: PsiElementVisitor) {
        if (visitor is CScriptVisitor) accept(visitor) else super.accept(visitor)
    }
    override val exprList: List<CScriptExpr>
        get() = PsiTreeUtil.getChildrenOfTypeAsList(this, CScriptExpr::class.java)
}

open class CScriptExpressionStatementImpl(node: ASTNode) : ASTWrapperPsiElement(node), CScriptExpressionStatement {
    open fun accept(visitor: CScriptVisitor) { visitor.visitExpressionStatement(this) }
    override fun accept(visitor: PsiElementVisitor) {
        if (visitor is CScriptVisitor) accept(visitor) else super.accept(visitor)
    }
    override val expr: CScriptExpr
        get() = findNotNullChildByClass(CScriptExpr::class.java)
}

abstract class CScriptExprImpl(node: ASTNode) : ASTWrapperPsiElement(node), CScriptExpr {
    open fun accept(visitor: CScriptVisitor) { visitor.visitExpr(this) }
    override fun accept(visitor: PsiElementVisitor) {
        if (visitor is CScriptVisitor) accept(visitor) else super.accept(visitor)
    }
}

open class CScriptForeachStatementImpl(node: ASTNode) : ASTWrapperPsiElement(node), CScriptForeachStatement {
    open fun accept(visitor: CScriptVisitor) { visitor.visitForeachStatement(this) }
    override fun accept(visitor: PsiElementVisitor) {
        if (visitor is CScriptVisitor) accept(visitor) else super.accept(visitor)
    }
    override val expr: CScriptExpr
        get() = findNotNullChildByClass(CScriptExpr::class.java)

    override val statement: CScriptStatement
        get() = findNotNullChildByClass(CScriptStatement::class.java)

    override val typeRef: CScriptTypeRef
        get() = findNotNullChildByClass(CScriptTypeRef::class.java)

    override val identifier: PsiElement
        get() = findNotNullChildByType(CScriptTypes.IDENTIFIER)
}

open class CScriptForStatementImpl(node: ASTNode) : ASTWrapperPsiElement(node), CScriptForStatement {
    open fun accept(visitor: CScriptVisitor) { visitor.visitForStatement(this) }
    override fun accept(visitor: PsiElementVisitor) {
        if (visitor is CScriptVisitor) accept(visitor) else super.accept(visitor)
    }
    override val exprList: List<CScriptExpr>
        get() = PsiTreeUtil.getChildrenOfTypeAsList(this, CScriptExpr::class.java)

    override val statement: CScriptStatement
        get() = findNotNullChildByClass(CScriptStatement::class.java)

    override val variableDecl: CScriptVariableDecl?
        get() = findChildByClass(CScriptVariableDecl::class.java)
}

open class CScriptFStringExprImpl(node: ASTNode) : CScriptExprImpl(node), CScriptFStringExpr {
    override fun accept(visitor: CScriptVisitor) { visitor.visitFStringExpr(this) }
    override fun accept(visitor: PsiElementVisitor) {
        if (visitor is CScriptVisitor) accept(visitor) else super.accept(visitor)
    }
    override val fStringInterpList: List<CScriptFStringInterp>
        get() = PsiTreeUtil.getChildrenOfTypeAsList(this, CScriptFStringInterp::class.java)

    override val fstringEnd: PsiElement?
        get() = findChildByType(CScriptTypes.FSTRING_END)

    override val fstringStart: PsiElement
        get() = findNotNullChildByType(CScriptTypes.FSTRING_START)
}

open class CScriptFStringFormatSpecImpl(node: ASTNode) : ASTWrapperPsiElement(node), CScriptFStringFormatSpec {
    open fun accept(visitor: CScriptVisitor) { visitor.visitFStringFormatSpec(this) }
    override fun accept(visitor: PsiElementVisitor) {
        if (visitor is CScriptVisitor) accept(visitor) else super.accept(visitor)
    }
    override val fstringColon: PsiElement
        get() = findNotNullChildByType(CScriptTypes.FSTRING_COLON)

    override val fstringFormatText: PsiElement?
        get() = findChildByType(CScriptTypes.FSTRING_FORMAT_TEXT)
}

open class CScriptFStringInterpImpl(node: ASTNode) : ASTWrapperPsiElement(node), CScriptFStringInterp {
    open fun accept(visitor: CScriptVisitor) { visitor.visitFStringInterp(this) }
    override fun accept(visitor: PsiElementVisitor) {
        if (visitor is CScriptVisitor) accept(visitor) else super.accept(visitor)
    }
    override val expr: CScriptExpr?
        get() = findChildByClass(CScriptExpr::class.java)

    override val fStringFormatSpec: CScriptFStringFormatSpec?
        get() = findChildByClass(CScriptFStringFormatSpec::class.java)

    override val fstringLbrace: PsiElement
        get() = findNotNullChildByType(CScriptTypes.FSTRING_LBRACE)

    override val fstringRbrace: PsiElement?
        get() = findChildByType(CScriptTypes.FSTRING_RBRACE)
}

open class CScriptFunctionDeclImpl(node: ASTNode) : CScriptNamedElementImpl(node), CScriptFunctionDecl {
    open fun accept(visitor: CScriptVisitor) { visitor.visitFunctionDecl(this) }
    override fun accept(visitor: PsiElementVisitor) {
        if (visitor is CScriptVisitor) accept(visitor) else super.accept(visitor)
    }
    override val compoundStatement: CScriptCompoundStatement?
        get() = findChildByClass(CScriptCompoundStatement::class.java)

    override val parameterList: CScriptParameterList
        get() = findNotNullChildByClass(CScriptParameterList::class.java)

    override val typeRef: CScriptTypeRef?
        get() = findChildByClass(CScriptTypeRef::class.java)

    override val uFunctionDecl: CScriptUFunctionDecl?
        get() = findChildByClass(CScriptUFunctionDecl::class.java)

    override val identifier: PsiElement
        get() = findNotNullChildByType(CScriptTypes.IDENTIFIER)
}

open class CScriptIfDefBlockImpl(node: ASTNode) : ASTWrapperPsiElement(node), CScriptIfDefBlock {
    open fun accept(visitor: CScriptVisitor) { visitor.visitIfDefBlock(this) }
    override fun accept(visitor: PsiElementVisitor) {
        if (visitor is CScriptVisitor) accept(visitor) else super.accept(visitor)
    }
    override val ifDefBranchList: List<CScriptIfDefBranch>
        get() = PsiTreeUtil.getChildrenOfTypeAsList(this, CScriptIfDefBranch::class.java)

    override val ppElse: PsiElement?
        get() = findChildByType(CScriptTypes.PP_ELSE)

    override val ppEndif: PsiElement?
        get() = findChildByType(CScriptTypes.PP_ENDIF)

    override val ppIf: PsiElement
        get() = findNotNullChildByType(CScriptTypes.PP_IF)
}

open class CScriptIfDefBranchImpl(node: ASTNode) : ASTWrapperPsiElement(node), CScriptIfDefBranch {
    open fun accept(visitor: CScriptVisitor) { visitor.visitIfDefBranch(this) }
    override fun accept(visitor: PsiElementVisitor) {
        if (visitor is CScriptVisitor) accept(visitor) else super.accept(visitor)
    }
    override val assetDeclList: List<CScriptAssetDecl>
        get() = PsiTreeUtil.getChildrenOfTypeAsList(this, CScriptAssetDecl::class.java)

    override val classDeclList: List<CScriptClassDecl>
        get() = PsiTreeUtil.getChildrenOfTypeAsList(this, CScriptClassDecl::class.java)

    override val commentList: List<CScriptComment>
        get() = PsiTreeUtil.getChildrenOfTypeAsList(this, CScriptComment::class.java)

    override val defaultValueDeclList: List<CScriptDefaultValueDecl>
        get() = PsiTreeUtil.getChildrenOfTypeAsList(this, CScriptDefaultValueDecl::class.java)

    override val delegateDeclList: List<CScriptDelegateDecl>
        get() = PsiTreeUtil.getChildrenOfTypeAsList(this, CScriptDelegateDecl::class.java)

    override val enumDeclList: List<CScriptEnumDecl>
        get() = PsiTreeUtil.getChildrenOfTypeAsList(this, CScriptEnumDecl::class.java)

    override val eventDeclList: List<CScriptEventDecl>
        get() = PsiTreeUtil.getChildrenOfTypeAsList(this, CScriptEventDecl::class.java)

    override val functionDeclList: List<CScriptFunctionDecl>
        get() = PsiTreeUtil.getChildrenOfTypeAsList(this, CScriptFunctionDecl::class.java)

    override val ifDefBlockList: List<CScriptIfDefBlock>
        get() = PsiTreeUtil.getChildrenOfTypeAsList(this, CScriptIfDefBlock::class.java)

    override val interfaceDeclList: List<CScriptInterfaceDecl>
        get() = PsiTreeUtil.getChildrenOfTypeAsList(this, CScriptInterfaceDecl::class.java)

    override val mixinDeclList: List<CScriptMixinDecl>
        get() = PsiTreeUtil.getChildrenOfTypeAsList(this, CScriptMixinDecl::class.java)

    override val namespaceDeclList: List<CScriptNamespaceDecl>
        get() = PsiTreeUtil.getChildrenOfTypeAsList(this, CScriptNamespaceDecl::class.java)

    override val statementList: List<CScriptStatement>
        get() = PsiTreeUtil.getChildrenOfTypeAsList(this, CScriptStatement::class.java)

    override val structDeclList: List<CScriptStructDecl>
        get() = PsiTreeUtil.getChildrenOfTypeAsList(this, CScriptStructDecl::class.java)

    override val typedefDeclList: List<CScriptTypedefDecl>
        get() = PsiTreeUtil.getChildrenOfTypeAsList(this, CScriptTypedefDecl::class.java)

    override val variableDeclList: List<CScriptVariableDecl>
        get() = PsiTreeUtil.getChildrenOfTypeAsList(this, CScriptVariableDecl::class.java)
}

open class CScriptIfStatementImpl(node: ASTNode) : ASTWrapperPsiElement(node), CScriptIfStatement {
    open fun accept(visitor: CScriptVisitor) { visitor.visitIfStatement(this) }
    override fun accept(visitor: PsiElementVisitor) {
        if (visitor is CScriptVisitor) accept(visitor) else super.accept(visitor)
    }
    override val elseClause: CScriptElseClause?
        get() = findChildByClass(CScriptElseClause::class.java)

    override val parenthesizedExpr: CScriptParenthesizedExpr
        get() = findNotNullChildByClass(CScriptParenthesizedExpr::class.java)

    override val statement: CScriptStatement
        get() = findNotNullChildByClass(CScriptStatement::class.java)
}

open class CScriptInclusiveOrExprImpl(node: ASTNode) : CScriptExprImpl(node), CScriptInclusiveOrExpr {
    override fun accept(visitor: CScriptVisitor) { visitor.visitInclusiveOrExpr(this) }
    override fun accept(visitor: PsiElementVisitor) {
        if (visitor is CScriptVisitor) accept(visitor) else super.accept(visitor)
    }
    override val exprList: List<CScriptExpr>
        get() = PsiTreeUtil.getChildrenOfTypeAsList(this, CScriptExpr::class.java)
}

open class CScriptInitListExprImpl(node: ASTNode) : CScriptExprImpl(node), CScriptInitListExpr {
    override fun accept(visitor: CScriptVisitor) { visitor.visitInitListExpr(this) }
    override fun accept(visitor: PsiElementVisitor) {
        if (visitor is CScriptVisitor) accept(visitor) else super.accept(visitor)
    }
    override val exprList: List<CScriptExpr>
        get() = PsiTreeUtil.getChildrenOfTypeAsList(this, CScriptExpr::class.java)

    override val typeRef: CScriptTypeRef?
        get() = findChildByClass(CScriptTypeRef::class.java)
}

open class CScriptInterfaceDeclImpl(node: ASTNode) : CScriptNamedElementImpl(node), CScriptInterfaceDecl {
    open fun accept(visitor: CScriptVisitor) { visitor.visitInterfaceDecl(this) }
    override fun accept(visitor: PsiElementVisitor) {
        if (visitor is CScriptVisitor) accept(visitor) else super.accept(visitor)
    }
    override val commentList: List<CScriptComment>
        get() = PsiTreeUtil.getChildrenOfTypeAsList(this, CScriptComment::class.java)

    override val constructorDeclList: List<CScriptConstructorDecl>
        get() = PsiTreeUtil.getChildrenOfTypeAsList(this, CScriptConstructorDecl::class.java)

    override val defaultValueDeclList: List<CScriptDefaultValueDecl>
        get() = PsiTreeUtil.getChildrenOfTypeAsList(this, CScriptDefaultValueDecl::class.java)

    override val functionDeclList: List<CScriptFunctionDecl>
        get() = PsiTreeUtil.getChildrenOfTypeAsList(this, CScriptFunctionDecl::class.java)

    override val ifDefBlockList: List<CScriptIfDefBlock>
        get() = PsiTreeUtil.getChildrenOfTypeAsList(this, CScriptIfDefBlock::class.java)

    override val typeRefList: List<CScriptTypeRef>
        get() = PsiTreeUtil.getChildrenOfTypeAsList(this, CScriptTypeRef::class.java)

    override val uInterfaceDecl: CScriptUInterfaceDecl?
        get() = findChildByClass(CScriptUInterfaceDecl::class.java)

    override val variableDeclList: List<CScriptVariableDecl>
        get() = PsiTreeUtil.getChildrenOfTypeAsList(this, CScriptVariableDecl::class.java)

    override val identifier: PsiElement
        get() = findNotNullChildByType(CScriptTypes.IDENTIFIER)
}

open class CScriptLogicalAndExprImpl(node: ASTNode) : CScriptExprImpl(node), CScriptLogicalAndExpr {
    override fun accept(visitor: CScriptVisitor) { visitor.visitLogicalAndExpr(this) }
    override fun accept(visitor: PsiElementVisitor) {
        if (visitor is CScriptVisitor) accept(visitor) else super.accept(visitor)
    }
    override val exprList: List<CScriptExpr>
        get() = PsiTreeUtil.getChildrenOfTypeAsList(this, CScriptExpr::class.java)
}

open class CScriptLogicalOrExprImpl(node: ASTNode) : CScriptExprImpl(node), CScriptLogicalOrExpr {
    override fun accept(visitor: CScriptVisitor) { visitor.visitLogicalOrExpr(this) }
    override fun accept(visitor: PsiElementVisitor) {
        if (visitor is CScriptVisitor) accept(visitor) else super.accept(visitor)
    }
    override val exprList: List<CScriptExpr>
        get() = PsiTreeUtil.getChildrenOfTypeAsList(this, CScriptExpr::class.java)
}

open class CScriptMixinDeclImpl(node: ASTNode) : CScriptNamedElementImpl(node), CScriptMixinDecl {
    open fun accept(visitor: CScriptVisitor) { visitor.visitMixinDecl(this) }
    override fun accept(visitor: PsiElementVisitor) {
        if (visitor is CScriptVisitor) accept(visitor) else super.accept(visitor)
    }
    override val functionDecl: CScriptFunctionDecl
        get() = findNotNullChildByClass(CScriptFunctionDecl::class.java)

    override val uFunctionDecl: CScriptUFunctionDecl?
        get() = findChildByClass(CScriptUFunctionDecl::class.java)
}

open class CScriptMultiplyExprImpl(node: ASTNode) : CScriptExprImpl(node), CScriptMultiplyExpr {
    override fun accept(visitor: CScriptVisitor) { visitor.visitMultiplyExpr(this) }
    override fun accept(visitor: PsiElementVisitor) {
        if (visitor is CScriptVisitor) accept(visitor) else super.accept(visitor)
    }
    override val exprList: List<CScriptExpr>
        get() = PsiTreeUtil.getChildrenOfTypeAsList(this, CScriptExpr::class.java)
}

open class CScriptNamespaceDeclImpl(node: ASTNode) : CScriptNamedElementImpl(node), CScriptNamespaceDecl {
    open fun accept(visitor: CScriptVisitor) { visitor.visitNamespaceDecl(this) }
    override fun accept(visitor: PsiElementVisitor) {
        if (visitor is CScriptVisitor) accept(visitor) else super.accept(visitor)
    }
    override val assetDeclList: List<CScriptAssetDecl>
        get() = PsiTreeUtil.getChildrenOfTypeAsList(this, CScriptAssetDecl::class.java)

    override val classDeclList: List<CScriptClassDecl>
        get() = PsiTreeUtil.getChildrenOfTypeAsList(this, CScriptClassDecl::class.java)

    override val commentList: List<CScriptComment>
        get() = PsiTreeUtil.getChildrenOfTypeAsList(this, CScriptComment::class.java)

    override val defaultValueDeclList: List<CScriptDefaultValueDecl>
        get() = PsiTreeUtil.getChildrenOfTypeAsList(this, CScriptDefaultValueDecl::class.java)

    override val delegateDeclList: List<CScriptDelegateDecl>
        get() = PsiTreeUtil.getChildrenOfTypeAsList(this, CScriptDelegateDecl::class.java)

    override val enumDeclList: List<CScriptEnumDecl>
        get() = PsiTreeUtil.getChildrenOfTypeAsList(this, CScriptEnumDecl::class.java)

    override val eventDeclList: List<CScriptEventDecl>
        get() = PsiTreeUtil.getChildrenOfTypeAsList(this, CScriptEventDecl::class.java)

    override val functionDeclList: List<CScriptFunctionDecl>
        get() = PsiTreeUtil.getChildrenOfTypeAsList(this, CScriptFunctionDecl::class.java)

    override val ifDefBlockList: List<CScriptIfDefBlock>
        get() = PsiTreeUtil.getChildrenOfTypeAsList(this, CScriptIfDefBlock::class.java)

    override val interfaceDeclList: List<CScriptInterfaceDecl>
        get() = PsiTreeUtil.getChildrenOfTypeAsList(this, CScriptInterfaceDecl::class.java)

    override val mixinDeclList: List<CScriptMixinDecl>
        get() = PsiTreeUtil.getChildrenOfTypeAsList(this, CScriptMixinDecl::class.java)

    override val namespaceDeclList: List<CScriptNamespaceDecl>
        get() = PsiTreeUtil.getChildrenOfTypeAsList(this, CScriptNamespaceDecl::class.java)

    override val statementList: List<CScriptStatement>
        get() = PsiTreeUtil.getChildrenOfTypeAsList(this, CScriptStatement::class.java)

    override val structDeclList: List<CScriptStructDecl>
        get() = PsiTreeUtil.getChildrenOfTypeAsList(this, CScriptStructDecl::class.java)

    override val typedefDeclList: List<CScriptTypedefDecl>
        get() = PsiTreeUtil.getChildrenOfTypeAsList(this, CScriptTypedefDecl::class.java)

    override val variableDeclList: List<CScriptVariableDecl>
        get() = PsiTreeUtil.getChildrenOfTypeAsList(this, CScriptVariableDecl::class.java)
}

open class CScriptParameterDeclImpl(node: ASTNode) : CScriptNamedElementImpl(node), CScriptParameterDecl {
    open fun accept(visitor: CScriptVisitor) { visitor.visitParameterDecl(this) }
    override fun accept(visitor: PsiElementVisitor) {
        if (visitor is CScriptVisitor) accept(visitor) else super.accept(visitor)
    }
    override val expr: CScriptExpr?
        get() = findChildByClass(CScriptExpr::class.java)

    override val typeRef: CScriptTypeRef
        get() = findNotNullChildByClass(CScriptTypeRef::class.java)

    override val identifier: PsiElement?
        get() = findChildByType(CScriptTypes.IDENTIFIER)
}

open class CScriptParameterListImpl(node: ASTNode) : ASTWrapperPsiElement(node), CScriptParameterList {
    open fun accept(visitor: CScriptVisitor) { visitor.visitParameterList(this) }
    override fun accept(visitor: PsiElementVisitor) {
        if (visitor is CScriptVisitor) accept(visitor) else super.accept(visitor)
    }
    override val parameterDeclList: List<CScriptParameterDecl>
        get() = PsiTreeUtil.getChildrenOfTypeAsList(this, CScriptParameterDecl::class.java)
}

open class CScriptParenthesizedExprImpl(node: ASTNode) : CScriptExprImpl(node), CScriptParenthesizedExpr {
    override fun accept(visitor: CScriptVisitor) { visitor.visitParenthesizedExpr(this) }
    override fun accept(visitor: PsiElementVisitor) {
        if (visitor is CScriptVisitor) accept(visitor) else super.accept(visitor)
    }
    override val expr: CScriptExpr
        get() = findNotNullChildByClass(CScriptExpr::class.java)
}

open class CScriptPostfixExprImpl(node: ASTNode) : CScriptExprImpl(node), CScriptPostfixExpr {
    override fun accept(visitor: CScriptVisitor) { visitor.visitPostfixExpr(this) }
    override fun accept(visitor: PsiElementVisitor) {
        if (visitor is CScriptVisitor) accept(visitor) else super.accept(visitor)
    }
    override val argListList: List<CScriptArgList>
        get() = PsiTreeUtil.getChildrenOfTypeAsList(this, CScriptArgList::class.java)

    override val exprList: List<CScriptExpr>
        get() = PsiTreeUtil.getChildrenOfTypeAsList(this, CScriptExpr::class.java)

    override val typeArgumentList: List<CScriptTypeArgument>
        get() = PsiTreeUtil.getChildrenOfTypeAsList(this, CScriptTypeArgument::class.java)
}

open class CScriptPPDefineDirectiveImpl(node: ASTNode) : ASTWrapperPsiElement(node), CScriptPPDefineDirective {
    open fun accept(visitor: CScriptVisitor) { visitor.visitPPDefineDirective(this) }
    override fun accept(visitor: PsiElementVisitor) {
        if (visitor is CScriptVisitor) accept(visitor) else super.accept(visitor)
    }
    override val ppDefine: PsiElement
        get() = findNotNullChildByType(CScriptTypes.PP_DEFINE)
}

open class CScriptPrimaryExprImpl(node: ASTNode) : CScriptExprImpl(node), CScriptPrimaryExpr {
    override fun accept(visitor: CScriptVisitor) { visitor.visitPrimaryExpr(this) }
    override fun accept(visitor: PsiElementVisitor) {
        if (visitor is CScriptVisitor) accept(visitor) else super.accept(visitor)
    }
    override val boolLiteral: PsiElement?
        get() = findChildByType(CScriptTypes.BOOL_LITERAL)

    override val numberLiteral: PsiElement?
        get() = findChildByType(CScriptTypes.NUMBER_LITERAL)

    override val stringLiteral: PsiElement?
        get() = findChildByType(CScriptTypes.STRING_LITERAL)
}

open class CScriptRelationalExprImpl(node: ASTNode) : CScriptExprImpl(node), CScriptRelationalExpr {
    override fun accept(visitor: CScriptVisitor) { visitor.visitRelationalExpr(this) }
    override fun accept(visitor: PsiElementVisitor) {
        if (visitor is CScriptVisitor) accept(visitor) else super.accept(visitor)
    }
    override val exprList: List<CScriptExpr>
        get() = PsiTreeUtil.getChildrenOfTypeAsList(this, CScriptExpr::class.java)
}

open class CScriptReturnStatementImpl(node: ASTNode) : ASTWrapperPsiElement(node), CScriptReturnStatement {
    open fun accept(visitor: CScriptVisitor) { visitor.visitReturnStatement(this) }
    override fun accept(visitor: PsiElementVisitor) {
        if (visitor is CScriptVisitor) accept(visitor) else super.accept(visitor)
    }
    override val expr: CScriptExpr?
        get() = findChildByClass(CScriptExpr::class.java)
}

open class CScriptScopeRefImpl(node: ASTNode) : ASTWrapperPsiElement(node), CScriptScopeRef {
    open fun accept(visitor: CScriptVisitor) { visitor.visitScopeRef(this) }
    override fun accept(visitor: PsiElementVisitor) {
        if (visitor is CScriptVisitor) accept(visitor) else super.accept(visitor)
    }
    override val typeArgumentList: List<CScriptTypeArgument>
        get() = PsiTreeUtil.getChildrenOfTypeAsList(this, CScriptTypeArgument::class.java)
}

open class CScriptShiftExprImpl(node: ASTNode) : CScriptExprImpl(node), CScriptShiftExpr {
    override fun accept(visitor: CScriptVisitor) { visitor.visitShiftExpr(this) }
    override fun accept(visitor: PsiElementVisitor) {
        if (visitor is CScriptVisitor) accept(visitor) else super.accept(visitor)
    }
    override val exprList: List<CScriptExpr>
        get() = PsiTreeUtil.getChildrenOfTypeAsList(this, CScriptExpr::class.java)
}

open class CScriptStatementImpl(node: ASTNode) : ASTWrapperPsiElement(node), CScriptStatement {
    open fun accept(visitor: CScriptVisitor) { visitor.visitStatement(this) }
    override fun accept(visitor: PsiElementVisitor) {
        if (visitor is CScriptVisitor) accept(visitor) else super.accept(visitor)
    }
    override val breakStatement: CScriptBreakStatement?
        get() = findChildByClass(CScriptBreakStatement::class.java)

    override val caseStatement: CScriptCaseStatement?
        get() = findChildByClass(CScriptCaseStatement::class.java)

    override val compoundStatement: CScriptCompoundStatement?
        get() = findChildByClass(CScriptCompoundStatement::class.java)

    override val continueStatement: CScriptContinueStatement?
        get() = findChildByClass(CScriptContinueStatement::class.java)

    override val doStatement: CScriptDoStatement?
        get() = findChildByClass(CScriptDoStatement::class.java)

    override val expressionStatement: CScriptExpressionStatement?
        get() = findChildByClass(CScriptExpressionStatement::class.java)

    override val forStatement: CScriptForStatement?
        get() = findChildByClass(CScriptForStatement::class.java)

    override val foreachStatement: CScriptForeachStatement?
        get() = findChildByClass(CScriptForeachStatement::class.java)

    override val ifStatement: CScriptIfStatement?
        get() = findChildByClass(CScriptIfStatement::class.java)

    override val returnStatement: CScriptReturnStatement?
        get() = findChildByClass(CScriptReturnStatement::class.java)

    override val switchStatement: CScriptSwitchStatement?
        get() = findChildByClass(CScriptSwitchStatement::class.java)

    override val variableDecl: CScriptVariableDecl?
        get() = findChildByClass(CScriptVariableDecl::class.java)

    override val whileStatement: CScriptWhileStatement?
        get() = findChildByClass(CScriptWhileStatement::class.java)
}

open class CScriptStringConcatExprImpl(node: ASTNode) : CScriptExprImpl(node), CScriptStringConcatExpr {
    override fun accept(visitor: CScriptVisitor) { visitor.visitStringConcatExpr(this) }
    override fun accept(visitor: PsiElementVisitor) {
        if (visitor is CScriptVisitor) accept(visitor) else super.accept(visitor)
    }
}

open class CScriptStructDeclImpl(node: ASTNode) : CScriptNamedElementImpl(node), CScriptStructDecl {
    open fun accept(visitor: CScriptVisitor) { visitor.visitStructDecl(this) }
    override fun accept(visitor: PsiElementVisitor) {
        if (visitor is CScriptVisitor) accept(visitor) else super.accept(visitor)
    }
    override val commentList: List<CScriptComment>
        get() = PsiTreeUtil.getChildrenOfTypeAsList(this, CScriptComment::class.java)

    override val constructorDeclList: List<CScriptConstructorDecl>
        get() = PsiTreeUtil.getChildrenOfTypeAsList(this, CScriptConstructorDecl::class.java)

    override val defaultValueDeclList: List<CScriptDefaultValueDecl>
        get() = PsiTreeUtil.getChildrenOfTypeAsList(this, CScriptDefaultValueDecl::class.java)

    override val functionDeclList: List<CScriptFunctionDecl>
        get() = PsiTreeUtil.getChildrenOfTypeAsList(this, CScriptFunctionDecl::class.java)

    override val ifDefBlockList: List<CScriptIfDefBlock>
        get() = PsiTreeUtil.getChildrenOfTypeAsList(this, CScriptIfDefBlock::class.java)

    override val uStructDecl: CScriptUStructDecl?
        get() = findChildByClass(CScriptUStructDecl::class.java)

    override val variableDeclList: List<CScriptVariableDecl>
        get() = PsiTreeUtil.getChildrenOfTypeAsList(this, CScriptVariableDecl::class.java)

    override val identifier: PsiElement
        get() = findNotNullChildByType(CScriptTypes.IDENTIFIER)
}

open class CScriptSwitchStatementImpl(node: ASTNode) : ASTWrapperPsiElement(node), CScriptSwitchStatement {
    open fun accept(visitor: CScriptVisitor) { visitor.visitSwitchStatement(this) }
    override fun accept(visitor: PsiElementVisitor) {
        if (visitor is CScriptVisitor) accept(visitor) else super.accept(visitor)
    }
    override val compoundStatement: CScriptCompoundStatement
        get() = findNotNullChildByClass(CScriptCompoundStatement::class.java)

    override val parenthesizedExpr: CScriptParenthesizedExpr
        get() = findNotNullChildByClass(CScriptParenthesizedExpr::class.java)
}

open class CScriptTypeArgumentImpl(node: ASTNode) : ASTWrapperPsiElement(node), CScriptTypeArgument {
    open fun accept(visitor: CScriptVisitor) { visitor.visitTypeArgument(this) }
    override fun accept(visitor: PsiElementVisitor) {
        if (visitor is CScriptVisitor) accept(visitor) else super.accept(visitor)
    }
    override val typeRefList: List<CScriptTypeRef>
        get() = PsiTreeUtil.getChildrenOfTypeAsList(this, CScriptTypeRef::class.java)
}

open class CScriptTypedefDeclImpl(node: ASTNode) : CScriptNamedElementImpl(node), CScriptTypedefDecl {
    open fun accept(visitor: CScriptVisitor) { visitor.visitTypedefDecl(this) }
    override fun accept(visitor: PsiElementVisitor) {
        if (visitor is CScriptVisitor) accept(visitor) else super.accept(visitor)
    }
    override val identifier: PsiElement
        get() = findNotNullChildByType(CScriptTypes.IDENTIFIER)
}

open class CScriptTypeRefImpl(node: ASTNode) : CScriptTypeRefMixin(node), CScriptTypeRef {
    open fun accept(visitor: CScriptVisitor) { visitor.visitTypeRef(this) }
    override fun accept(visitor: PsiElementVisitor) {
        if (visitor is CScriptVisitor) accept(visitor) else super.accept(visitor)
    }
    override val scopeRef: CScriptScopeRef?
        get() = findChildByClass(CScriptScopeRef::class.java)

    override val typeArgumentList: List<CScriptTypeArgument>
        get() = PsiTreeUtil.getChildrenOfTypeAsList(this, CScriptTypeArgument::class.java)

    override val identifier: PsiElement?
        get() = findChildByType(CScriptTypes.IDENTIFIER)
}

open class CScriptUClassDeclImpl(node: ASTNode) : ASTWrapperPsiElement(node), CScriptUClassDecl {
    open fun accept(visitor: CScriptVisitor) { visitor.visitUClassDecl(this) }
    override fun accept(visitor: PsiElementVisitor) {
        if (visitor is CScriptVisitor) accept(visitor) else super.accept(visitor)
    }
    override val exprList: List<CScriptExpr>
        get() = PsiTreeUtil.getChildrenOfTypeAsList(this, CScriptExpr::class.java)
}

open class CScriptUEnumDeclImpl(node: ASTNode) : ASTWrapperPsiElement(node), CScriptUEnumDecl {
    open fun accept(visitor: CScriptVisitor) { visitor.visitUEnumDecl(this) }
    override fun accept(visitor: PsiElementVisitor) {
        if (visitor is CScriptVisitor) accept(visitor) else super.accept(visitor)
    }
    override val exprList: List<CScriptExpr>
        get() = PsiTreeUtil.getChildrenOfTypeAsList(this, CScriptExpr::class.java)
}

open class CScriptUFunctionDeclImpl(node: ASTNode) : ASTWrapperPsiElement(node), CScriptUFunctionDecl {
    open fun accept(visitor: CScriptVisitor) { visitor.visitUFunctionDecl(this) }
    override fun accept(visitor: PsiElementVisitor) {
        if (visitor is CScriptVisitor) accept(visitor) else super.accept(visitor)
    }
    override val exprList: List<CScriptExpr>
        get() = PsiTreeUtil.getChildrenOfTypeAsList(this, CScriptExpr::class.java)
}

open class CScriptUInterfaceDeclImpl(node: ASTNode) : ASTWrapperPsiElement(node), CScriptUInterfaceDecl {
    open fun accept(visitor: CScriptVisitor) { visitor.visitUInterfaceDecl(this) }
    override fun accept(visitor: PsiElementVisitor) {
        if (visitor is CScriptVisitor) accept(visitor) else super.accept(visitor)
    }
    override val exprList: List<CScriptExpr>
        get() = PsiTreeUtil.getChildrenOfTypeAsList(this, CScriptExpr::class.java)
}

open class CScriptUnaryExprImpl(node: ASTNode) : CScriptExprImpl(node), CScriptUnaryExpr {
    override fun accept(visitor: CScriptVisitor) { visitor.visitUnaryExpr(this) }
    override fun accept(visitor: PsiElementVisitor) {
        if (visitor is CScriptVisitor) accept(visitor) else super.accept(visitor)
    }
    override val expr: CScriptExpr?
        get() = findChildByClass(CScriptExpr::class.java)
}

open class CScriptUPropertyDeclImpl(node: ASTNode) : ASTWrapperPsiElement(node), CScriptUPropertyDecl {
    open fun accept(visitor: CScriptVisitor) { visitor.visitUPropertyDecl(this) }
    override fun accept(visitor: PsiElementVisitor) {
        if (visitor is CScriptVisitor) accept(visitor) else super.accept(visitor)
    }
    override val exprList: List<CScriptExpr>
        get() = PsiTreeUtil.getChildrenOfTypeAsList(this, CScriptExpr::class.java)
}

open class CScriptUStructDeclImpl(node: ASTNode) : ASTWrapperPsiElement(node), CScriptUStructDecl {
    open fun accept(visitor: CScriptVisitor) { visitor.visitUStructDecl(this) }
    override fun accept(visitor: PsiElementVisitor) {
        if (visitor is CScriptVisitor) accept(visitor) else super.accept(visitor)
    }
    override val exprList: List<CScriptExpr>
        get() = PsiTreeUtil.getChildrenOfTypeAsList(this, CScriptExpr::class.java)
}

open class CScriptVariableAccessExprImpl(node: ASTNode) : CScriptVariableAccessExprMixin(node), CScriptVariableAccessExpr {
    open fun accept(visitor: CScriptVisitor) { visitor.visitVariableAccessExpr(this) }
    override fun accept(visitor: PsiElementVisitor) {
        if (visitor is CScriptVisitor) accept(visitor) else super.accept(visitor)
    }
    override val scopeRef: CScriptScopeRef?
        get() = findChildByClass(CScriptScopeRef::class.java)

    override val identifier: PsiElement
        get() = findNotNullChildByType(CScriptTypes.IDENTIFIER)
}

open class CScriptVariableDeclImpl(node: ASTNode) : CScriptNamedElementImpl(node), CScriptVariableDecl {
    open fun accept(visitor: CScriptVisitor) { visitor.visitVariableDecl(this) }
    override fun accept(visitor: PsiElementVisitor) {
        if (visitor is CScriptVisitor) accept(visitor) else super.accept(visitor)
    }
    override val argListList: List<CScriptArgList>
        get() = PsiTreeUtil.getChildrenOfTypeAsList(this, CScriptArgList::class.java)

    override val exprList: List<CScriptExpr>
        get() = PsiTreeUtil.getChildrenOfTypeAsList(this, CScriptExpr::class.java)

    override val typeRef: CScriptTypeRef
        get() = findNotNullChildByClass(CScriptTypeRef::class.java)

    override val uPropertyDecl: CScriptUPropertyDecl?
        get() = findChildByClass(CScriptUPropertyDecl::class.java)
}

open class CScriptWhileStatementImpl(node: ASTNode) : ASTWrapperPsiElement(node), CScriptWhileStatement {
    open fun accept(visitor: CScriptVisitor) { visitor.visitWhileStatement(this) }
    override fun accept(visitor: PsiElementVisitor) {
        if (visitor is CScriptVisitor) accept(visitor) else super.accept(visitor)
    }
    override val parenthesizedExpr: CScriptParenthesizedExpr
        get() = findNotNullChildByClass(CScriptParenthesizedExpr::class.java)

    override val statement: CScriptStatement
        get() = findNotNullChildByClass(CScriptStatement::class.java)
}
