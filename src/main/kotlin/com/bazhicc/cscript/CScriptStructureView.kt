package com.bazhicc.cscript

import com.bazhicc.cscript.psi.CScriptClassDecl
import com.bazhicc.cscript.psi.CScriptAssetDecl
import com.bazhicc.cscript.psi.CScriptConstructorDecl
import com.bazhicc.cscript.psi.CScriptDelegateDecl
import com.bazhicc.cscript.psi.CScriptEnumDecl
import com.bazhicc.cscript.psi.CScriptEnumVariant
import com.bazhicc.cscript.psi.CScriptEventDecl
import com.bazhicc.cscript.psi.CScriptFunctionDecl
import com.bazhicc.cscript.psi.CScriptInterfaceDecl
import com.bazhicc.cscript.psi.CScriptMixinDecl
import com.bazhicc.cscript.psi.CScriptNamespaceDecl
import com.bazhicc.cscript.psi.CScriptStructDecl
import com.bazhicc.cscript.psi.CScriptTypedefDecl
import com.bazhicc.cscript.psi.CScriptVariableDecl
import com.intellij.icons.AllIcons
import com.intellij.ide.structureView.StructureViewModel
import com.intellij.ide.structureView.StructureViewModelBase
import com.intellij.ide.structureView.StructureViewTreeElement
import com.intellij.ide.structureView.TreeBasedStructureViewBuilder
import com.intellij.ide.util.treeView.smartTree.TreeElement
import com.intellij.lang.PsiStructureViewFactory
import com.intellij.navigation.ItemPresentation
import com.intellij.openapi.editor.Editor
import com.intellij.pom.Navigatable
import com.intellij.psi.PsiElement
import com.intellij.psi.PsiFile
import com.intellij.psi.util.PsiTreeUtil
import javax.swing.Icon

class CScriptStructureViewFactory : PsiStructureViewFactory {
    override fun getStructureViewBuilder(psiFile: PsiFile) =
        object : TreeBasedStructureViewBuilder() {
            override fun createStructureViewModel(editor: Editor?) =
                CScriptStructureViewModel(psiFile, editor)
        }
}

class CScriptStructureViewModel(psiFile: PsiFile, editor: Editor?)
    : StructureViewModelBase(psiFile, editor, CScriptStructureViewElement(psiFile)),
      StructureViewModel.ElementInfoProvider {

    init {
        withSuitableClasses(
            CScriptNamespaceDecl::class.java,
            CScriptAssetDecl::class.java,
            CScriptClassDecl::class.java,
            CScriptStructDecl::class.java,
            CScriptInterfaceDecl::class.java,
            CScriptEnumDecl::class.java,
            CScriptEnumVariant::class.java,
            CScriptFunctionDecl::class.java,
            CScriptConstructorDecl::class.java,
            CScriptEventDecl::class.java,
            CScriptDelegateDecl::class.java,
            CScriptMixinDecl::class.java,
            CScriptTypedefDecl::class.java,
            CScriptVariableDecl::class.java,
        )
    }

    override fun isAlwaysShowsPlus(element: StructureViewTreeElement) = false

    override fun isAlwaysLeaf(element: StructureViewTreeElement) = when (element.value) {
        is CScriptFunctionDecl,
        is CScriptAssetDecl,
        is CScriptConstructorDecl,
        is CScriptEventDecl,
        is CScriptDelegateDecl,
        is CScriptMixinDecl,
        is CScriptTypedefDecl,
        is CScriptVariableDecl,
        is CScriptEnumVariant -> true
        else -> false
    }
}

class CScriptStructureViewElement(private val psi: PsiElement) : StructureViewTreeElement {

    override fun getValue(): PsiElement = psi

    override fun navigate(requestFocus: Boolean) { (psi as? Navigatable)?.navigate(requestFocus) }
    override fun canNavigate(): Boolean = (psi as? Navigatable)?.canNavigate() ?: false
    override fun canNavigateToSource(): Boolean = (psi as? Navigatable)?.canNavigateToSource() ?: false

    override fun getPresentation(): ItemPresentation = object : ItemPresentation {
        override fun getPresentableText(): String? = when (psi) {
            is PsiFile                 -> psi.name
            is CScriptNamedElement -> psi.name
            else                       -> null
        }
        override fun getLocationString(): String? = null
        override fun getIcon(unused: Boolean): Icon? = iconFor(psi)
    }

    override fun getChildren(): Array<TreeElement> = when (psi) {
        is PsiFile -> PsiTreeUtil.getChildrenOfAnyType(
            psi,
            CScriptNamespaceDecl::class.java,
            CScriptAssetDecl::class.java,
            CScriptClassDecl::class.java,
            CScriptStructDecl::class.java,
            CScriptInterfaceDecl::class.java,
            CScriptEnumDecl::class.java,
            CScriptFunctionDecl::class.java,
            CScriptEventDecl::class.java,
            CScriptDelegateDecl::class.java,
            CScriptMixinDecl::class.java,
            CScriptTypedefDecl::class.java,
            CScriptVariableDecl::class.java,
        ).map { CScriptStructureViewElement(it) }.toTypedArray()

        is CScriptNamespaceDecl -> namespaceChildren(psi)
        is CScriptClassDecl     -> typeMembers(psi.constructorDeclList, psi.functionDeclList, psi.variableDeclList)
        is CScriptStructDecl    -> typeMembers(psi.constructorDeclList, psi.functionDeclList, psi.variableDeclList)
        is CScriptInterfaceDecl -> typeMembers(psi.constructorDeclList, psi.functionDeclList, psi.variableDeclList)
        is CScriptEnumDecl      -> psi.enumVariantList.map { CScriptStructureViewElement(it) }.toTypedArray()
        else -> emptyArray()
    }

    private fun namespaceChildren(psi: CScriptNamespaceDecl): Array<TreeElement> =
        (psi.namespaceDeclList +
         psi.assetDeclList +
         psi.classDeclList +
         psi.structDeclList +
         psi.interfaceDeclList +
         psi.enumDeclList +
         psi.functionDeclList +
         psi.eventDeclList +
         psi.delegateDeclList +
         psi.mixinDeclList +
         psi.typedefDeclList +
         psi.variableDeclList)
            .sortedBy { it.textOffset }
            .map { CScriptStructureViewElement(it) }
            .toTypedArray()

    private fun typeMembers(
        constructors: List<CScriptConstructorDecl>,
        functions: List<CScriptFunctionDecl>,
        variables: List<CScriptVariableDecl>,
    ): Array<TreeElement> = (constructors + functions + variables)
        .sortedBy { it.textOffset }
        .map { CScriptStructureViewElement(it) }
        .toTypedArray()

    companion object {
        fun iconFor(psi: PsiElement): Icon? = when (psi) {
            is CScriptNamespaceDecl             -> AllIcons.Nodes.Package
            is CScriptAssetDecl                 -> AllIcons.Nodes.Variable
            is CScriptClassDecl                 -> AllIcons.Nodes.Class
            is CScriptInterfaceDecl             -> AllIcons.Nodes.Interface
            is CScriptStructDecl                -> AllIcons.Nodes.Record
            is CScriptEnumDecl                  -> AllIcons.Nodes.Enum
            is CScriptEnumVariant               -> AllIcons.Nodes.Constant
            is CScriptFunctionDecl,
            is CScriptConstructorDecl           -> AllIcons.Nodes.Function
            is CScriptEventDecl,
            is CScriptDelegateDecl,
            is CScriptMixinDecl                 -> AllIcons.Nodes.Function
            is CScriptTypedefDecl               -> AllIcons.Nodes.Alias
            is CScriptVariableDecl              -> {
                val p = psi.parent
                if (p is CScriptClassDecl || p is CScriptStructDecl || p is CScriptInterfaceDecl)
                    AllIcons.Nodes.Field else AllIcons.Nodes.Variable
            }
            else -> null
        }
    }
}
