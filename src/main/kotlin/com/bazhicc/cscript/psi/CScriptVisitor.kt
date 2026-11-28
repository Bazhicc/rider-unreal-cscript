// Native Kotlin PSI; preserves the complete grammar and tree layout of the pre-migration parser.
package com.bazhicc.cscript.psi

import com.intellij.psi.PsiElement
import com.intellij.psi.PsiElementVisitor
import com.bazhicc.cscript.CScriptNamedElement

open class CScriptVisitor : PsiElementVisitor() {
    open fun visitAddExpr(o: CScriptAddExpr) { visitExpr(o) }
    open fun visitArgList(o: CScriptArgList) { visitPsiElement(o) }
    open fun visitArgument(o: CScriptArgument) { visitPsiElement(o) }
    open fun visitAssetDecl(o: CScriptAssetDecl) { visitNamedElement(o) }
    open fun visitAssignmentExpr(o: CScriptAssignmentExpr) { visitExpr(o) }
    open fun visitBitwiseAndExpr(o: CScriptBitwiseAndExpr) { visitExpr(o) }
    open fun visitBreakStatement(o: CScriptBreakStatement) { visitPsiElement(o) }
    open fun visitCaseStatement(o: CScriptCaseStatement) { visitPsiElement(o) }
    open fun visitCastExpr(o: CScriptCastExpr) { visitExpr(o) }
    open fun visitClassDecl(o: CScriptClassDecl) { visitNamedElement(o) }
    open fun visitCommaExpr(o: CScriptCommaExpr) { visitExpr(o) }
    open fun visitComment(o: CScriptComment) { visitPsiElement(o) }
    open fun visitCompoundStatement(o: CScriptCompoundStatement) { visitPsiElement(o) }
    open fun visitConditionalExpr(o: CScriptConditionalExpr) { visitExpr(o) }
    open fun visitConstructorDecl(o: CScriptConstructorDecl) { visitNamedElement(o) }
    open fun visitContinueStatement(o: CScriptContinueStatement) { visitPsiElement(o) }
    open fun visitDefaultValueDecl(o: CScriptDefaultValueDecl) { visitPsiElement(o) }
    open fun visitDelegateDecl(o: CScriptDelegateDecl) { visitNamedElement(o) }
    open fun visitDoStatement(o: CScriptDoStatement) { visitPsiElement(o) }
    open fun visitElseClause(o: CScriptElseClause) { visitPsiElement(o) }
    open fun visitEnumDecl(o: CScriptEnumDecl) { visitNamedElement(o) }
    open fun visitEnumVariant(o: CScriptEnumVariant) { visitNamedElement(o) }
    open fun visitEqualityExpr(o: CScriptEqualityExpr) { visitExpr(o) }
    open fun visitEventDecl(o: CScriptEventDecl) { visitNamedElement(o) }
    open fun visitExclusiveOrExpr(o: CScriptExclusiveOrExpr) { visitExpr(o) }
    open fun visitExpr(o: CScriptExpr) { visitPsiElement(o) }
    open fun visitExpressionStatement(o: CScriptExpressionStatement) { visitPsiElement(o) }
    open fun visitFStringExpr(o: CScriptFStringExpr) { visitExpr(o) }
    open fun visitFStringFormatSpec(o: CScriptFStringFormatSpec) { visitPsiElement(o) }
    open fun visitFStringInterp(o: CScriptFStringInterp) { visitPsiElement(o) }
    open fun visitForStatement(o: CScriptForStatement) { visitPsiElement(o) }
    open fun visitForeachStatement(o: CScriptForeachStatement) { visitPsiElement(o) }
    open fun visitFunctionDecl(o: CScriptFunctionDecl) { visitNamedElement(o) }
    open fun visitIfDefBlock(o: CScriptIfDefBlock) { visitPsiElement(o) }
    open fun visitIfDefBranch(o: CScriptIfDefBranch) { visitPsiElement(o) }
    open fun visitIfStatement(o: CScriptIfStatement) { visitPsiElement(o) }
    open fun visitInclusiveOrExpr(o: CScriptInclusiveOrExpr) { visitExpr(o) }
    open fun visitInitListExpr(o: CScriptInitListExpr) { visitExpr(o) }
    open fun visitInterfaceDecl(o: CScriptInterfaceDecl) { visitNamedElement(o) }
    open fun visitLogicalAndExpr(o: CScriptLogicalAndExpr) { visitExpr(o) }
    open fun visitLogicalOrExpr(o: CScriptLogicalOrExpr) { visitExpr(o) }
    open fun visitMixinDecl(o: CScriptMixinDecl) { visitNamedElement(o) }
    open fun visitMultiplyExpr(o: CScriptMultiplyExpr) { visitExpr(o) }
    open fun visitNamespaceDecl(o: CScriptNamespaceDecl) { visitNamedElement(o) }
    open fun visitPPDefineDirective(o: CScriptPPDefineDirective) { visitPsiElement(o) }
    open fun visitParameterDecl(o: CScriptParameterDecl) { visitNamedElement(o) }
    open fun visitParameterList(o: CScriptParameterList) { visitPsiElement(o) }
    open fun visitParenthesizedExpr(o: CScriptParenthesizedExpr) { visitExpr(o) }
    open fun visitPostfixExpr(o: CScriptPostfixExpr) { visitExpr(o) }
    open fun visitPrimaryExpr(o: CScriptPrimaryExpr) { visitExpr(o) }
    open fun visitRelationalExpr(o: CScriptRelationalExpr) { visitExpr(o) }
    open fun visitReturnStatement(o: CScriptReturnStatement) { visitPsiElement(o) }
    open fun visitScopeRef(o: CScriptScopeRef) { visitPsiElement(o) }
    open fun visitShiftExpr(o: CScriptShiftExpr) { visitExpr(o) }
    open fun visitStatement(o: CScriptStatement) { visitPsiElement(o) }
    open fun visitStringConcatExpr(o: CScriptStringConcatExpr) { visitExpr(o) }
    open fun visitStructDecl(o: CScriptStructDecl) { visitNamedElement(o) }
    open fun visitSwitchStatement(o: CScriptSwitchStatement) { visitPsiElement(o) }
    open fun visitTypeArgument(o: CScriptTypeArgument) { visitPsiElement(o) }
    open fun visitTypeRef(o: CScriptTypeRef) { visitPsiElement(o) }
    open fun visitTypedefDecl(o: CScriptTypedefDecl) { visitNamedElement(o) }
    open fun visitUClassDecl(o: CScriptUClassDecl) { visitPsiElement(o) }
    open fun visitUEnumDecl(o: CScriptUEnumDecl) { visitPsiElement(o) }
    open fun visitUFunctionDecl(o: CScriptUFunctionDecl) { visitPsiElement(o) }
    open fun visitUInterfaceDecl(o: CScriptUInterfaceDecl) { visitPsiElement(o) }
    open fun visitUPropertyDecl(o: CScriptUPropertyDecl) { visitPsiElement(o) }
    open fun visitUStructDecl(o: CScriptUStructDecl) { visitPsiElement(o) }
    open fun visitUnaryExpr(o: CScriptUnaryExpr) { visitExpr(o) }
    open fun visitVariableAccessExpr(o: CScriptVariableAccessExpr) { visitExpr(o) }
    open fun visitVariableDecl(o: CScriptVariableDecl) { visitNamedElement(o) }
    open fun visitWhileStatement(o: CScriptWhileStatement) { visitPsiElement(o) }
    open fun visitNamedElement(o: CScriptNamedElement) { visitPsiElement(o) }
    open fun visitPsiElement(o: PsiElement) { visitElement(o) }
}
