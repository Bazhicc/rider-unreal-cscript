// Native Kotlin PSI; preserves the complete grammar and tree layout of the pre-migration parser.
package com.bazhicc.cscript.psi

import com.intellij.psi.PsiElement
import com.bazhicc.cscript.CScriptNamedElement

interface CScriptAddExpr : CScriptExpr {
    val exprList: List<CScriptExpr>
}

interface CScriptArgList : PsiElement {
    val argumentList: List<CScriptArgument>
}

interface CScriptArgument : PsiElement {
    val expr: CScriptExpr
    val identifier: PsiElement?
}

interface CScriptAssetDecl : CScriptNamedElement {
    val compoundStatement: CScriptCompoundStatement
    val typeRef: CScriptTypeRef
    val identifier: PsiElement
}

interface CScriptAssignmentExpr : CScriptExpr {
    val exprList: List<CScriptExpr>
}

interface CScriptBitwiseAndExpr : CScriptExpr {
    val exprList: List<CScriptExpr>
}

interface CScriptBreakStatement : PsiElement {
}

interface CScriptCaseStatement : PsiElement {
    val breakStatementList: List<CScriptBreakStatement>
    val compoundStatementList: List<CScriptCompoundStatement>
    val continueStatementList: List<CScriptContinueStatement>
    val doStatementList: List<CScriptDoStatement>
    val expr: CScriptExpr?
    val expressionStatementList: List<CScriptExpressionStatement>
    val forStatementList: List<CScriptForStatement>
    val foreachStatementList: List<CScriptForeachStatement>
    val ifStatementList: List<CScriptIfStatement>
    val returnStatementList: List<CScriptReturnStatement>
    val switchStatementList: List<CScriptSwitchStatement>
    val variableDeclList: List<CScriptVariableDecl>
    val whileStatementList: List<CScriptWhileStatement>
}

interface CScriptCastExpr : CScriptExpr {
    val expr: CScriptExpr
    val typeRef: CScriptTypeRef?
}

interface CScriptClassDecl : CScriptNamedElement {
    val commentList: List<CScriptComment>
    val constructorDeclList: List<CScriptConstructorDecl>
    val defaultValueDeclList: List<CScriptDefaultValueDecl>
    val functionDeclList: List<CScriptFunctionDecl>
    val ifDefBlockList: List<CScriptIfDefBlock>
    val typeRefList: List<CScriptTypeRef>
    val uClassDecl: CScriptUClassDecl?
    val variableDeclList: List<CScriptVariableDecl>
    val identifier: PsiElement
}

interface CScriptCommaExpr : CScriptExpr {
    val exprList: List<CScriptExpr>
}

interface CScriptComment : PsiElement {
    val comment: PsiElement
}

interface CScriptCompoundStatement : PsiElement {
    val assetDeclList: List<CScriptAssetDecl>
    val classDeclList: List<CScriptClassDecl>
    val commentList: List<CScriptComment>
    val defaultValueDeclList: List<CScriptDefaultValueDecl>
    val delegateDeclList: List<CScriptDelegateDecl>
    val enumDeclList: List<CScriptEnumDecl>
    val eventDeclList: List<CScriptEventDecl>
    val functionDeclList: List<CScriptFunctionDecl>
    val ifDefBlockList: List<CScriptIfDefBlock>
    val interfaceDeclList: List<CScriptInterfaceDecl>
    val mixinDeclList: List<CScriptMixinDecl>
    val namespaceDeclList: List<CScriptNamespaceDecl>
    val statementList: List<CScriptStatement>
    val structDeclList: List<CScriptStructDecl>
    val typedefDeclList: List<CScriptTypedefDecl>
    val variableDeclList: List<CScriptVariableDecl>
}

interface CScriptConditionalExpr : CScriptExpr {
    val exprList: List<CScriptExpr>
}

interface CScriptConstructorDecl : CScriptNamedElement {
    val compoundStatement: CScriptCompoundStatement?
    val parameterList: CScriptParameterList
    val identifier: PsiElement
}

interface CScriptContinueStatement : PsiElement {
}

interface CScriptDefaultValueDecl : PsiElement {
    val expr: CScriptExpr
}

interface CScriptDelegateDecl : CScriptNamedElement {
    val functionDecl: CScriptFunctionDecl
}

interface CScriptDoStatement : PsiElement {
    val parenthesizedExpr: CScriptParenthesizedExpr
    val statement: CScriptStatement
}

interface CScriptElseClause : PsiElement {
    val statement: CScriptStatement
}

interface CScriptEnumDecl : CScriptNamedElement {
    val enumVariantList: List<CScriptEnumVariant>
    val uEnumDecl: CScriptUEnumDecl?
    val identifier: PsiElement?
}

interface CScriptEnumVariant : CScriptNamedElement {
    val expr: CScriptExpr?
    val identifier: PsiElement
}

interface CScriptEqualityExpr : CScriptExpr {
    val exprList: List<CScriptExpr>
}

interface CScriptEventDecl : CScriptNamedElement {
    val functionDecl: CScriptFunctionDecl
}

interface CScriptExclusiveOrExpr : CScriptExpr {
    val exprList: List<CScriptExpr>
}

interface CScriptExpr : PsiElement {
}

interface CScriptExpressionStatement : PsiElement {
    val expr: CScriptExpr
}

interface CScriptForeachStatement : PsiElement {
    val expr: CScriptExpr
    val statement: CScriptStatement
    val typeRef: CScriptTypeRef
    val identifier: PsiElement
}

interface CScriptForStatement : PsiElement {
    val exprList: List<CScriptExpr>
    val statement: CScriptStatement
    val variableDecl: CScriptVariableDecl?
}

interface CScriptFStringExpr : CScriptExpr {
    val fStringInterpList: List<CScriptFStringInterp>
    val fstringEnd: PsiElement?
    val fstringStart: PsiElement
}

interface CScriptFStringFormatSpec : PsiElement {
    val fstringColon: PsiElement
    val fstringFormatText: PsiElement?
}

interface CScriptFStringInterp : PsiElement {
    val expr: CScriptExpr?
    val fStringFormatSpec: CScriptFStringFormatSpec?
    val fstringLbrace: PsiElement
    val fstringRbrace: PsiElement?
}

interface CScriptFunctionDecl : CScriptNamedElement {
    val compoundStatement: CScriptCompoundStatement?
    val parameterList: CScriptParameterList
    val typeRef: CScriptTypeRef?
    val uFunctionDecl: CScriptUFunctionDecl?
    val identifier: PsiElement
}

interface CScriptIfDefBlock : PsiElement {
    val ifDefBranchList: List<CScriptIfDefBranch>
    val ppElse: PsiElement?
    val ppEndif: PsiElement?
    val ppIf: PsiElement
}

interface CScriptIfDefBranch : PsiElement {
    val assetDeclList: List<CScriptAssetDecl>
    val classDeclList: List<CScriptClassDecl>
    val commentList: List<CScriptComment>
    val defaultValueDeclList: List<CScriptDefaultValueDecl>
    val delegateDeclList: List<CScriptDelegateDecl>
    val enumDeclList: List<CScriptEnumDecl>
    val eventDeclList: List<CScriptEventDecl>
    val functionDeclList: List<CScriptFunctionDecl>
    val ifDefBlockList: List<CScriptIfDefBlock>
    val interfaceDeclList: List<CScriptInterfaceDecl>
    val mixinDeclList: List<CScriptMixinDecl>
    val namespaceDeclList: List<CScriptNamespaceDecl>
    val statementList: List<CScriptStatement>
    val structDeclList: List<CScriptStructDecl>
    val typedefDeclList: List<CScriptTypedefDecl>
    val variableDeclList: List<CScriptVariableDecl>
}

interface CScriptIfStatement : PsiElement {
    val elseClause: CScriptElseClause?
    val parenthesizedExpr: CScriptParenthesizedExpr
    val statement: CScriptStatement
}

interface CScriptInclusiveOrExpr : CScriptExpr {
    val exprList: List<CScriptExpr>
}

interface CScriptInitListExpr : CScriptExpr {
    val exprList: List<CScriptExpr>
    val typeRef: CScriptTypeRef?
}

interface CScriptInterfaceDecl : CScriptNamedElement {
    val commentList: List<CScriptComment>
    val constructorDeclList: List<CScriptConstructorDecl>
    val defaultValueDeclList: List<CScriptDefaultValueDecl>
    val functionDeclList: List<CScriptFunctionDecl>
    val ifDefBlockList: List<CScriptIfDefBlock>
    val typeRefList: List<CScriptTypeRef>
    val uInterfaceDecl: CScriptUInterfaceDecl?
    val variableDeclList: List<CScriptVariableDecl>
    val identifier: PsiElement
}

interface CScriptLogicalAndExpr : CScriptExpr {
    val exprList: List<CScriptExpr>
}

interface CScriptLogicalOrExpr : CScriptExpr {
    val exprList: List<CScriptExpr>
}

interface CScriptMixinDecl : CScriptNamedElement {
    val functionDecl: CScriptFunctionDecl
    val uFunctionDecl: CScriptUFunctionDecl?
}

interface CScriptMultiplyExpr : CScriptExpr {
    val exprList: List<CScriptExpr>
}

interface CScriptNamespaceDecl : CScriptNamedElement {
    val assetDeclList: List<CScriptAssetDecl>
    val classDeclList: List<CScriptClassDecl>
    val commentList: List<CScriptComment>
    val defaultValueDeclList: List<CScriptDefaultValueDecl>
    val delegateDeclList: List<CScriptDelegateDecl>
    val enumDeclList: List<CScriptEnumDecl>
    val eventDeclList: List<CScriptEventDecl>
    val functionDeclList: List<CScriptFunctionDecl>
    val ifDefBlockList: List<CScriptIfDefBlock>
    val interfaceDeclList: List<CScriptInterfaceDecl>
    val mixinDeclList: List<CScriptMixinDecl>
    val namespaceDeclList: List<CScriptNamespaceDecl>
    val statementList: List<CScriptStatement>
    val structDeclList: List<CScriptStructDecl>
    val typedefDeclList: List<CScriptTypedefDecl>
    val variableDeclList: List<CScriptVariableDecl>
}

interface CScriptParameterDecl : CScriptNamedElement {
    val expr: CScriptExpr?
    val typeRef: CScriptTypeRef
    val identifier: PsiElement?
}

interface CScriptParameterList : PsiElement {
    val parameterDeclList: List<CScriptParameterDecl>
}

interface CScriptParenthesizedExpr : CScriptExpr {
    val expr: CScriptExpr
}

interface CScriptPostfixExpr : CScriptExpr {
    val argListList: List<CScriptArgList>
    val exprList: List<CScriptExpr>
    val typeArgumentList: List<CScriptTypeArgument>
}

interface CScriptPPDefineDirective : PsiElement {
    val ppDefine: PsiElement
}

interface CScriptPrimaryExpr : CScriptExpr {
    val boolLiteral: PsiElement?
    val numberLiteral: PsiElement?
    val stringLiteral: PsiElement?
}

interface CScriptRelationalExpr : CScriptExpr {
    val exprList: List<CScriptExpr>
}

interface CScriptReturnStatement : PsiElement {
    val expr: CScriptExpr?
}

interface CScriptScopeRef : PsiElement {
    val typeArgumentList: List<CScriptTypeArgument>
}

interface CScriptShiftExpr : CScriptExpr {
    val exprList: List<CScriptExpr>
}

interface CScriptStatement : PsiElement {
    val breakStatement: CScriptBreakStatement?
    val caseStatement: CScriptCaseStatement?
    val compoundStatement: CScriptCompoundStatement?
    val continueStatement: CScriptContinueStatement?
    val doStatement: CScriptDoStatement?
    val expressionStatement: CScriptExpressionStatement?
    val forStatement: CScriptForStatement?
    val foreachStatement: CScriptForeachStatement?
    val ifStatement: CScriptIfStatement?
    val returnStatement: CScriptReturnStatement?
    val switchStatement: CScriptSwitchStatement?
    val variableDecl: CScriptVariableDecl?
    val whileStatement: CScriptWhileStatement?
}

interface CScriptStringConcatExpr : CScriptExpr {
}

interface CScriptStructDecl : CScriptNamedElement {
    val commentList: List<CScriptComment>
    val constructorDeclList: List<CScriptConstructorDecl>
    val defaultValueDeclList: List<CScriptDefaultValueDecl>
    val functionDeclList: List<CScriptFunctionDecl>
    val ifDefBlockList: List<CScriptIfDefBlock>
    val uStructDecl: CScriptUStructDecl?
    val variableDeclList: List<CScriptVariableDecl>
    val identifier: PsiElement
}

interface CScriptSwitchStatement : PsiElement {
    val compoundStatement: CScriptCompoundStatement
    val parenthesizedExpr: CScriptParenthesizedExpr
}

interface CScriptTypeArgument : PsiElement {
    val typeRefList: List<CScriptTypeRef>
}

interface CScriptTypedefDecl : CScriptNamedElement {
    val identifier: PsiElement
}

interface CScriptTypeRef : PsiElement {
    val scopeRef: CScriptScopeRef?
    val typeArgumentList: List<CScriptTypeArgument>
    val identifier: PsiElement?
}

interface CScriptUClassDecl : PsiElement {
    val exprList: List<CScriptExpr>
}

interface CScriptUEnumDecl : PsiElement {
    val exprList: List<CScriptExpr>
}

interface CScriptUFunctionDecl : PsiElement {
    val exprList: List<CScriptExpr>
}

interface CScriptUInterfaceDecl : PsiElement {
    val exprList: List<CScriptExpr>
}

interface CScriptUnaryExpr : CScriptExpr {
    val expr: CScriptExpr?
}

interface CScriptUPropertyDecl : PsiElement {
    val exprList: List<CScriptExpr>
}

interface CScriptUStructDecl : PsiElement {
    val exprList: List<CScriptExpr>
}

interface CScriptVariableAccessExpr : CScriptExpr {
    val scopeRef: CScriptScopeRef?
    val identifier: PsiElement
}

interface CScriptVariableDecl : CScriptNamedElement {
    val argListList: List<CScriptArgList>
    val exprList: List<CScriptExpr>
    val typeRef: CScriptTypeRef
    val uPropertyDecl: CScriptUPropertyDecl?
}

interface CScriptWhileStatement : PsiElement {
    val parenthesizedExpr: CScriptParenthesizedExpr
    val statement: CScriptStatement
}
